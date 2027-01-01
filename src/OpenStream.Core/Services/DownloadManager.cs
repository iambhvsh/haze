using System.Diagnostics;
using System.Net;
using System.Net.Http.Headers;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

public sealed record DownloadRequest(
    MediaIdentity Identity,
    string Title,
    string? EpisodeTitle,
    string? PosterPath,
    string? BackdropPath);

public sealed class DownloadException : Exception
{
    public DownloadException(string message, Exception? inner = null) : base(message, inner)
    {
    }
}

/// <summary>
/// A small, honest download queue: direct files are written to disk, resumed with a Range
/// request and played from the file. HLS is not silently half-downloaded.
/// </summary>
public sealed class DownloadManager : IDisposable
{
    private readonly object _gate = new();
    private readonly SettingsStore _settings;
    private readonly StreamResolver _resolver;
    private readonly HttpClient _http;
    private readonly List<DownloadEntry> _entries;
    private CancellationTokenSource? _activeCancellation;
    private string? _activeId;
    private Task? _worker;
    private bool _disposed;

    public DownloadManager(SettingsStore settings, StreamResolver resolver)
    {
        _settings = settings;
        _resolver = resolver;
        DataPaths.EnsureCreated();
        _entries = JsonFile.Load(DataPaths.DownloadsFile, () => new List<DownloadEntry>());
        _http = new HttpClient(new SocketsHttpHandler
        {
            AutomaticDecompression = DecompressionMethods.All,
            PooledConnectionLifetime = TimeSpan.FromMinutes(10),
            ConnectCallback = Network.ConnectAsync,
        })
        {
            Timeout = Timeout.InfiniteTimeSpan,
        };
        _http.DefaultRequestHeaders.UserAgent.ParseAdd(
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");

        lock (_gate)
        {
            foreach (var entry in _entries)
            {
                // The app was closed in the middle of it: carry on where it stopped.
                if (entry.State == DownloadState.Downloading)
                {
                    entry.State = DownloadState.Queued;
                }

                if (entry.State == DownloadState.Completed && !File.Exists(entry.FilePath))
                {
                    entry.State = DownloadState.Failed;
                    entry.Error = "The file is no longer on this PC.";
                }
            }

            Save();
        }

        StartWorker();
    }

    public event Action? Changed;

    /// <summary>A download completed or gave up. Raised on a background thread.</summary>
    public event Action<DownloadEntry>? Finished;

    public IReadOnlyList<DownloadEntry> Downloads
    {
        get
        {
            lock (_gate)
            {
                return _entries
                    .OrderByDescending(entry => entry.CreatedAt)
                    .ToArray();
            }
        }
    }

    public DownloadEntry? Find(string key)
    {
        lock (_gate)
        {
            return _entries.FirstOrDefault(item => string.Equals(item.Key, key, StringComparison.OrdinalIgnoreCase));
        }
    }

    /// <summary>Adds a title to the queue at once. Its link is found when its turn comes, so the
    /// link is fresh and nobody waits on the button.</summary>
    public DownloadEntry Enqueue(DownloadRequest request)
    {
        var existing = Find(request.Identity.Key);
        if (existing is not null && existing.State is DownloadState.Queued or DownloadState.Downloading or DownloadState.Completed)
        {
            return existing;
        }

        var entry = new DownloadEntry
        {
            Key = request.Identity.Key,
            Kind = request.Identity.Kind,
            TmdbId = request.Identity.TmdbId,
            Season = request.Identity.Season,
            Episode = request.Identity.Episode,
            Title = request.Title,
            EpisodeTitle = request.EpisodeTitle,
            PosterPath = request.PosterPath,
            BackdropPath = request.BackdropPath,
            ImdbId = request.Identity.ImdbId,
            Year = request.Identity.Year,
            IsAnime = request.Identity.IsAnime,
            State = DownloadState.Queued,
            TotalBytes = 0,
            DownloadedBytes = 0,
        };

        lock (_gate)
        {
            var old = _entries.FindIndex(item => string.Equals(item.Key, entry.Key, StringComparison.OrdinalIgnoreCase));
            if (old >= 0)
            {
                var previous = _entries[old];
                if (previous.State == DownloadState.Completed && File.Exists(previous.FilePath))
                {
                    return previous;
                }

                DeleteFiles(previous);
                _entries.RemoveAt(old);
            }

            _entries.Insert(0, entry);
            Save();
        }

        Changed?.Invoke();
        StartWorker();
        return entry;
    }

    public void Pause(string id)
    {
        lock (_gate)
        {
            var entry = _entries.FirstOrDefault(item => item.Id == id);
            if (entry is null || entry.State != DownloadState.Downloading)
            {
                return;
            }

            entry.State = DownloadState.Paused;
            _activeCancellation?.Cancel();
            Save();
        }

        Changed?.Invoke();
    }

    public void Resume(string id)
    {
        lock (_gate)
        {
            var entry = _entries.FirstOrDefault(item => item.Id == id);
            if (entry is null || entry.State is not (DownloadState.Paused or DownloadState.Failed))
            {
                return;
            }

            entry.State = DownloadState.Queued;
            entry.Error = null;
            Save();
        }

        Changed?.Invoke();
        StartWorker();
    }

    public void Retry(string id) => Resume(id);

    public void Remove(string id)
    {
        lock (_gate)
        {
            var entry = _entries.FirstOrDefault(item => item.Id == id);
            if (entry is null)
            {
                return;
            }

            if (_activeId == id)
            {
                _activeCancellation?.Cancel();
            }

            DeleteFiles(entry);
            _entries.Remove(entry);
            Save();
        }

        Changed?.Invoke();
    }

    public void ClearCompleted()
    {
        lock (_gate)
        {
            foreach (var entry in _entries.Where(item => item.State == DownloadState.Completed).ToArray())
            {
                TryDelete(entry.FilePath);
                _entries.Remove(entry);
            }

            Save();
        }

        Changed?.Invoke();
    }

    private async Task<StreamSource> ResolveSourceAsync(MediaIdentity identity, CancellationToken cancellation)
    {
        var resolution = await _resolver.ResolveAsync(identity, cancellation);
        var settings = _settings.Current;
        var files = resolution.Ranked(settings.StreamQualityCap, settings.AudioFor(identity.IsAnime), StreamResolution.FirstFor(identity.IsAnime))
            .Where(item => item.IsDownloadable && !item.IsHls)
            .ToArray();
        foreach (var source in files)
        {
            if (await _resolver.Probe.CheckAsync(source, cancellation) == StreamHealth.Playable)
            {
                return source;
            }
        }

        throw new DownloadException(resolution.Sources.Count == 0
            ? "This title is not available to download right now."
            : files.Length == 0
                ? "This title can be watched but not downloaded."
                : "This title is not available to download right now. Try again later.");
    }

    private void StartWorker()
    {
        lock (_gate)
        {
            if (_disposed || (_worker is { IsCompleted: false }))
            {
                return;
            }

            _worker = Task.Run(ProcessQueueAsync);
        }
    }

    private async Task ProcessQueueAsync()
    {
        while (true)
        {
            DownloadEntry? next;
            CancellationToken token;
            lock (_gate)
            {
                if (_disposed)
                {
                    return;
                }

                next = _entries
                    .Where(entry => entry.State == DownloadState.Queued)
                    .OrderBy(entry => entry.CreatedAt)
                    .FirstOrDefault();
                if (next is null)
                {
                    _worker = null;
                    return;
                }

                next.State = DownloadState.Downloading;
                _activeId = next.Id;
                _activeCancellation = new CancellationTokenSource();
                token = _activeCancellation.Token;
                Save();
            }

            Changed?.Invoke();
            try
            {
                await DownloadAsync(next, token);
                lock (_gate)
                {
                    next.State = DownloadState.Completed;
                    next.DownloadedBytes = next.TotalBytes > 0 ? next.TotalBytes : next.DownloadedBytes;
                    next.Error = null;
                    Save();
                }
            }
            catch (OperationCanceledException)
            {
                lock (_gate)
                {
                    if (!_entries.Contains(next))
                    {
                        // Removed while it was running; the file was still open then.
                        DeleteFiles(next);
                    }
                    else if (next.State == DownloadState.Downloading && !_disposed)
                    {
                        next.State = DownloadState.Paused;
                    }

                    Save();
                }
            }
            catch (Exception error)
            {
                lock (_gate)
                {
                    next.State = DownloadState.Failed;
                    next.Error = error is DownloadException ? error.Message : "The download stopped. Press the button to carry on.";
                    Save();
                }
            }
            finally
            {
                lock (_gate)
                {
                    _activeId = null;
                    _activeCancellation?.Dispose();
                    _activeCancellation = null;
                }

                Changed?.Invoke();
                if (next.State is DownloadState.Completed or DownloadState.Failed)
                {
                    Finished?.Invoke(next);
                }
            }
        }
    }

    /// <summary>Finds a link when there is none, and gets a new one when it has expired. A dropped
    /// connection is picked up again by itself.</summary>
    private async Task DownloadAsync(DownloadEntry entry, CancellationToken cancellation)
    {
        for (var attempt = 0; ; attempt++)
        {
            var before = entry.DownloadedBytes;
            try
            {
                if (entry.Url.Length == 0)
                {
                    await FindLinkAsync(entry, cancellation);
                }

                await DownloadFileAsync(entry, cancellation);
                return;
            }
            catch (LinkExpiredException error)
            {
                entry.Url = "";
                if (attempt >= 5)
                {
                    throw new DownloadException("This title is not available to download right now. Try again later.", error);
                }
            }
            catch (Exception error) when (error is HttpRequestException or DroppedException ||
                                          (error is IOException && error is not FileNotFoundException))
            {
                // Only failures in a row count. A long film may drop many times and still arrive.
                if (entry.DownloadedBytes > before + (1024 * 1024))
                {
                    attempt = 0;
                }

                if (attempt >= 5)
                {
                    throw;
                }

                await Task.Delay(TimeSpan.FromSeconds(3 * (attempt + 1)), cancellation);
            }
        }
    }

    private async Task FindLinkAsync(DownloadEntry entry, CancellationToken cancellation)
    {
        var source = await ResolveSourceAsync(new MediaIdentity
        {
            TmdbId = entry.TmdbId,
            Kind = entry.Kind,
            Title = entry.Title,
            Year = entry.Year,
            ImdbId = entry.ImdbId,
            IsAnime = entry.IsAnime,
            Season = entry.Season,
            Episode = entry.Episode,
        }, cancellation);

        lock (_gate)
        {
            entry.Url = source.Url;
            entry.Headers = new Dictionary<string, string>(source.Headers, StringComparer.OrdinalIgnoreCase);
            if (entry.FilePath.Length == 0)
            {
                entry.FilePath = Path.Combine(
                    DataPaths.DownloadsFolder, SafeFileName($"{entry.Title}-{entry.Key}{ExtensionOf(source.Url)}"));
            }

            Save();
        }
    }

    private static void DeleteFiles(DownloadEntry entry)
    {
        if (entry.FilePath.Length > 0)
        {
            TryDelete(entry.FilePath);
            TryDelete(entry.FilePath + ".part");
        }
    }

    private sealed class LinkExpiredException : Exception;

    private sealed class DroppedException : Exception;

    private async Task DownloadFileAsync(DownloadEntry entry, CancellationToken cancellation)
    {
        Directory.CreateDirectory(DataPaths.DownloadsFolder);
        var part = entry.FilePath + ".part";
        var existing = File.Exists(part) ? new FileInfo(part).Length : 0;

        using var request = new HttpRequestMessage(HttpMethod.Get, entry.Url);
        foreach (var header in entry.Headers)
        {
            if (!request.Headers.TryAddWithoutValidation(header.Key, header.Value))
            {
                request.Content?.Headers.TryAddWithoutValidation(header.Key, header.Value);
            }
        }

        if (existing > 0)
        {
            request.Headers.Range = new RangeHeaderValue(existing, null);
        }

        using var response = await _http.SendAsync(request, HttpCompletionOption.ResponseHeadersRead, cancellation);
        if (!response.IsSuccessStatusCode)
        {
            if (response.StatusCode == HttpStatusCode.RequestedRangeNotSatisfiable)
            {
                TryDelete(part);
            }

            throw new LinkExpiredException();
        }

        // A link that expired often answers 200 with a web page. That must never become the film.
        if (response.Content.Headers.ContentType?.MediaType is { } type &&
            type.StartsWith("text/", StringComparison.OrdinalIgnoreCase))
        {
            throw new LinkExpiredException();
        }

        // A new link can lead to another copy of the film. Only the same size may be continued.
        var append = existing > 0 && response.StatusCode == HttpStatusCode.PartialContent;
        if (append && entry.TotalBytes > 0 && response.Content.Headers.ContentRange?.Length is { } size && size != entry.TotalBytes)
        {
            TryDelete(part);
            throw new DroppedException();
        }

        if (!append)
        {
            existing = 0;
            TryDelete(part);
        }

        var total = response.Content.Headers.ContentLength ?? 0;
        var free = new DriveInfo(Path.GetPathRoot(Path.GetFullPath(part))!).AvailableFreeSpace;
        if (total > 0 && free < total + (500L * 1024 * 1024))
        {
            throw new DownloadException(
                $"Not enough space. This needs {DownloadEntry.FormatBytes(total)} and {DownloadEntry.FormatBytes(free)} is free.");
        }

        lock (_gate)
        {
            entry.TotalBytes = total > 0 ? total + existing : 0;
            entry.DownloadedBytes = existing;
            Save();
        }

        Changed?.Invoke();
        await using var input = await response.Content.ReadAsStreamAsync(cancellation);
        await using var output = new FileStream(part, append ? FileMode.Append : FileMode.Create, FileAccess.Write, FileShare.None, 128 * 1024, true);

        var buffer = new byte[128 * 1024];
        var stopwatch = Stopwatch.StartNew();
        long lastReport = 0;

        while (true)
        {
            int read;
            using (var stalled = CancellationTokenSource.CreateLinkedTokenSource(cancellation))
            {
                stalled.CancelAfter(TimeSpan.FromSeconds(45));
                try
                {
                    read = await input.ReadAsync(buffer, stalled.Token);
                }
                catch (OperationCanceledException) when (!cancellation.IsCancellationRequested)
                {
                    throw new DroppedException();
                }
            }

            if (read <= 0)
            {
                break;
            }

            await output.WriteAsync(buffer.AsMemory(0, read), cancellation);
            entry.DownloadedBytes += read;

            if (stopwatch.ElapsedMilliseconds - lastReport >= 300)
            {
                lastReport = stopwatch.ElapsedMilliseconds;
                lock (_gate)
                {
                    Save();
                }

                Changed?.Invoke();
            }
        }

        await output.FlushAsync(cancellation);
        output.Close();

        if (total > 0 && entry.DownloadedBytes < total + existing)
        {
            throw new DroppedException();
        }

        lock (_gate)
        {
            entry.TotalBytes = entry.DownloadedBytes;
            Save();
        }

        if (File.Exists(entry.FilePath))
        {
            TryDelete(entry.FilePath);
        }

        File.Move(part, entry.FilePath, true);
    }

    private void Save()
    {
        JsonFile.Save(DataPaths.DownloadsFile, _entries);
    }

    private static string ExtensionOf(string url)
    {
        try
        {
            var path = new Uri(url).AbsolutePath;
            var extension = Path.GetExtension(path);
            return extension.Length is > 1 and <= 5 && extension[1..].All(char.IsLetterOrDigit)
                ? extension.ToLowerInvariant()
                : ".mp4";
        }
        catch (UriFormatException)
        {
            return ".mp4";
        }
    }

    private static string SafeFileName(string value)
    {
        var invalid = Path.GetInvalidFileNameChars();
        var text = new string(value.Select(character => invalid.Contains(character) ? '_' : character).ToArray());
        if (text.Length > 140)
        {
            text = text[..140];
        }

        return text.Trim();
    }

    private static void TryDelete(string path)
    {
        try
        {
            if (File.Exists(path))
            {
                File.Delete(path);
            }
        }
        catch (IOException)
        {
        }
        catch (UnauthorizedAccessException)
        {
        }
    }

    public void Dispose()
    {
        lock (_gate)
        {
            _disposed = true;
            _activeCancellation?.Cancel();
            _activeCancellation?.Dispose();
            _activeCancellation = null;
        }

        _http.Dispose();
    }
}

