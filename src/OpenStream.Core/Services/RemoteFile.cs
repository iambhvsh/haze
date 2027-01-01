using System.Collections.Concurrent;
using System.Net;
using System.Net.Http.Headers;
using System.Text;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// A film that is one large file on a web server. Its start and its index, which usually sits at
/// the end, are fetched together and ahead of time, because a player needs both before the first
/// picture. Reading continues by itself after a dropped connection.
/// </summary>
public sealed class RemoteFile
{
    private const int HeadBytes = 4 * 1024 * 1024;
    private const int TailBytes = 1024 * 1024;

    private readonly HttpClient _http;
    private readonly IReadOnlyDictionary<string, string> _headers;
    private readonly string _url;
    private byte[] _head = [];
    private byte[] _tail = [];

    public RemoteFile(HttpClient http, StreamSource source)
    {
        _http = http;
        _url = source.Url;
        _headers = source.Headers;
        Ready = Task.Run(PrepareAsync);
    }

    /// <summary>Whether this can be read as a file. False for a playlist, or a server that only
    /// sends the whole thing; the player then opens the address itself.</summary>
    public Task<bool> Ready { get; }

    public long Length { get; private set; }

    public DateTimeOffset Created { get; } = DateTimeOffset.UtcNow;

    private async Task<bool> PrepareAsync()
    {
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(15));
        // The size is unknown until the first answer, so the end is asked for as "the last part".
        var tail = FetchAsync(new RangeHeaderValue(null, TailBytes), TailBytes, timeout.Token);
        try
        {
            using var response = await SendAsync(new RangeHeaderValue(0, null), timeout.Token);
            if (response.StatusCode != HttpStatusCode.PartialContent ||
                response.Content.Headers.ContentRange?.Length is not { } length)
            {
                return false;
            }

            await using var body = await response.Content.ReadAsStreamAsync(timeout.Token);
            var head = new byte[Math.Min(HeadBytes, length)];
            // A little is enough to start; the rest of the head must not hold the film up.
            var read = await FillAsync(body, head, 512 * 1024, timeout.Token);
            var text = Encoding.ASCII.GetString(head, 0, Math.Min(16, read)).TrimStart();
            if (read == 0 || text.StartsWith("#EXTM3U", StringComparison.Ordinal) || text.StartsWith('<'))
            {
                return false;
            }

            Length = length;
            _head = head.AsSpan(0, read).ToArray();
            var end = await tail;
            _tail = end.Length <= length ? end : [];
            return true;
        }
        catch (Exception error) when (IsNetwork(error))
        {
            return false;
        }
        finally
        {
            _ = tail.ContinueWith(task => _ = task.Exception, TaskContinuationOptions.OnlyOnFaulted);
        }
    }

    private async Task<byte[]> FetchAsync(RangeHeaderValue range, int size, CancellationToken cancellation)
    {
        try
        {
            using var response = await SendAsync(range, cancellation);
            if (response.StatusCode != HttpStatusCode.PartialContent ||
                response.Content.Headers.ContentRange is not { From: { } from, Length: { } length } || length - from > size)
            {
                return [];
            }

            var buffer = new byte[length - from];
            await using var body = await response.Content.ReadAsStreamAsync(cancellation);
            return await FillAsync(body, buffer, buffer.Length, cancellation) == buffer.Length ? buffer : [];
        }
        catch (Exception error) when (IsNetwork(error))
        {
            return [];
        }
    }

    private static async Task<int> FillAsync(Stream body, byte[] buffer, int wanted, CancellationToken cancellation) =>
        await body.ReadAtLeastAsync(buffer, Math.Min(wanted, buffer.Length), throwOnEndOfStream: false, cancellation);

    private Task<HttpResponseMessage> SendAsync(RangeHeaderValue range, CancellationToken cancellation)
    {
        var request = new HttpRequestMessage(HttpMethod.Get, _url);
        foreach (var (name, value) in _headers)
        {
            request.Headers.TryAddWithoutValidation(name, value);
        }

        request.Headers.Range = range;
        return _http.SendAsync(request, HttpCompletionOption.ResponseHeadersRead, cancellation);
    }

    private static bool IsNetwork(Exception error) =>
        error is HttpRequestException or IOException or OperationCanceledException or InvalidOperationException;

    public Reader Open() => new(this);

    /// <summary>One position in the file. Used from one thread, except for <see cref="Cancel"/>.</summary>
    public sealed class Reader : IDisposable
    {
        private const int Attempts = 6;
        private static readonly TimeSpan Stalled = TimeSpan.FromSeconds(15);

        private readonly RemoteFile _file;
        private readonly CancellationTokenSource _cancelled = new();
        private HttpResponseMessage? _response;
        private Stream? _body;
        private long _bodyPosition;
        private long _position;

        internal Reader(RemoteFile file)
        {
            _file = file;
        }

        public long Length => _file.Length;

        public bool Seek(long position)
        {
            if (position < 0 || position > _file.Length)
            {
                return false;
            }

            _position = position;
            return true;
        }

        /// <summary>Unblocks a waiting read for good.</summary>
        public void Cancel() => _cancelled.Cancel();

        /// <summary>Bytes read, 0 at the end, or -1 when the server is gone.</summary>
        public int Read(Span<byte> target)
        {
            if (_position >= _file.Length || target.IsEmpty)
            {
                return 0;
            }

            var tailStart = _file.Length - _file._tail.Length;
            var kept = _position < _file._head.Length ? Copy(_file._head, _position, target)
                : _position >= tailStart ? Copy(_file._tail, _position - tailStart, target)
                : 0;
            if (kept > 0)
            {
                _position += kept;
                return kept;
            }

            var buffer = new byte[Math.Min(target.Length, 256 * 1024)];
            for (var attempt = 0; attempt < Attempts && !_cancelled.IsCancellationRequested; attempt++)
            {
                try
                {
                    if (attempt > 0)
                    {
                        Close();
                        _cancelled.Token.WaitHandle.WaitOne(TimeSpan.FromSeconds(attempt - 1));
                    }

                    var read = ReadAsync(buffer).GetAwaiter().GetResult();
                    if (read > 0)
                    {
                        buffer.AsSpan(0, read).CopyTo(target);
                        _position += read;
                        return read;
                    }
                }
                catch (Exception error) when (IsNetwork(error))
                {
                }
            }

            return -1;
        }

        private async Task<int> ReadAsync(byte[] buffer)
        {
            using var stalled = CancellationTokenSource.CreateLinkedTokenSource(_cancelled.Token);
            stalled.CancelAfter(Stalled);
            if (_body is null || _bodyPosition != _position)
            {
                Close();
                _response = await _file.SendAsync(new RangeHeaderValue(_position, null), stalled.Token).ConfigureAwait(false);
                if (_response.StatusCode != HttpStatusCode.PartialContent ||
                    _response.Content.Headers.ContentRange is not { } range ||
                    range.From != _position || range.Length != _file.Length)
                {
                    // Anything else would put the wrong bytes in the middle of the film.
                    throw new IOException("The server did not continue the file.");
                }

                _body = await _response.Content.ReadAsStreamAsync(stalled.Token).ConfigureAwait(false);
                _bodyPosition = _position;
            }

            var read = await _body.ReadAsync(buffer, stalled.Token).ConfigureAwait(false);
            _bodyPosition += read;
            return read;
        }

        private static int Copy(byte[] source, long offset, Span<byte> target)
        {
            var count = (int)Math.Min(target.Length, source.Length - offset);
            source.AsSpan((int)offset, count).CopyTo(target);
            return count;
        }

        private void Close()
        {
            _body?.Dispose();
            _response?.Dispose();
            _body = null;
            _response = null;
        }

        public void Dispose()
        {
            _cancelled.Cancel();
            Close();
        }
    }
}

/// <summary>The few files being prepared or played.</summary>
public sealed class RemoteFiles : IDisposable
{
    // Links stop working after a while, and each file holds a few megabytes.
    private static readonly TimeSpan Lifetime = TimeSpan.FromMinutes(10);
    private const int Kept = 6;

    private readonly ConcurrentDictionary<string, RemoteFile> _files = new(StringComparer.Ordinal);
    private readonly HttpClient _http = new(new SocketsHttpHandler
    {
        PooledConnectionLifetime = TimeSpan.FromMinutes(10),
        ConnectTimeout = TimeSpan.FromSeconds(10),
        ConnectCallback = Network.ConnectAsync,
    })
    {
        Timeout = Timeout.InfiniteTimeSpan,
    };

    public RemoteFile Get(StreamSource source)
    {
        lock (_files)
        {
            if (_files.TryGetValue(source.Url, out var known) && DateTimeOffset.UtcNow - known.Created < Lifetime &&
                !(known.Ready.IsCompleted && !known.Ready.Result))
            {
                return known;
            }

            foreach (var old in _files.OrderByDescending(pair => pair.Value.Created).Skip(Kept - 1).ToArray())
            {
                _files.TryRemove(old.Key, out _);
            }

            return _files[source.Url] = new RemoteFile(_http, source);
        }
    }

    public void Dispose() => _http.Dispose();
}
