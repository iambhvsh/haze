using System.Net;
using System.Net.Sockets;
using System.Text;

namespace OpenStream.Core.Services;

/// <summary>
/// The player opens playlists and their pieces by itself and can only ask Windows for addresses.
/// It is pointed at this small proxy instead, which finds them through <see cref="AppDns"/> and
/// passes the bytes along. It listens on this PC only, and an encrypted stream stays encrypted
/// from the player to the site.
/// </summary>
public sealed class PlayerProxy : IDisposable
{
    private const int LongestHead = 64 * 1024;
    private static readonly TimeSpan ConnectPatience = TimeSpan.FromSeconds(15);

    private readonly AppDns _dns;
    private readonly TcpListener _listener = new(IPAddress.Loopback, 0);
    private readonly CancellationTokenSource _closing = new();

    public PlayerProxy(AppDns dns)
    {
        _dns = dns;
        try
        {
            _listener.Start();
            Address = $"http://127.0.0.1:{((IPEndPoint)_listener.LocalEndpoint).Port}";
            _ = Task.Run(AcceptAsync);
        }
        catch (SocketException)
        {
            // Without it the player still works, with the network's DNS.
        }
    }

    /// <summary>What to give the player, or empty when this could not start.</summary>
    public string Address { get; } = "";

    private async Task AcceptAsync()
    {
        while (!_closing.IsCancellationRequested)
        {
            try
            {
                var client = await _listener.AcceptSocketAsync(_closing.Token);
                _ = Task.Run(() => ServeAsync(client));
            }
            catch (SocketException)
            {
                // The player hung up before it was picked up.
            }
            catch (Exception error) when (error is OperationCanceledException or ObjectDisposedException)
            {
                return;
            }
        }
    }

    private async Task ServeAsync(Socket socket)
    {
        socket.NoDelay = true;
        await using var client = new NetworkStream(socket, ownsSocket: true);
        try
        {
            var reader = new HeadReader(client);
            if (await reader.NextAsync(_closing.Token) is not { } head)
            {
                return;
            }

            if (Target(head) is not { } target)
            {
                // Anything but a proxy request, such as a web page poking at local ports.
                await ReplyAsync(client, "400 Bad Request");
                return;
            }

            Socket connection;
            try
            {
                using var patience = CancellationTokenSource.CreateLinkedTokenSource(_closing.Token);
                patience.CancelAfter(ConnectPatience);
                connection = await _dns.ConnectAsync(target.IdnHost, target.Port, patience.Token);
            }
            catch (Exception error) when (error is SocketException or OperationCanceledException)
            {
                // Hanging up is what the player would see without a proxy, and it waits and tries again.
                // After an error page it would give up on this part of the film and skip ahead.
                return;
            }

            await using var site = new NetworkStream(connection, ownsSocket: true);
            using var done = CancellationTokenSource.CreateLinkedTokenSource(_closing.Token);
            Task up;
            if (head.StartsWith("CONNECT ", StringComparison.Ordinal))
            {
                await ReplyAsync(client, "200 Connection established");
                await site.WriteAsync(reader.Rest, done.Token);
                up = client.CopyToAsync(site, done.Token);
            }
            else
            {
                up = ForwardAsync(reader, head, target, site, done.Token);
            }

            // Either side hanging up ends it for both.
            var down = site.CopyToAsync(client, done.Token);
            await await Task.WhenAny(up, down);
            await done.CancelAsync();
            await Task.WhenAll(up, down).ConfigureAwait(ConfigureAwaitOptions.SuppressThrowing);
        }
        catch (Exception error) when (error is IOException or SocketException or OperationCanceledException
                                          or ObjectDisposedException or InvalidDataException)
        {
            // The player notices the closed connection and tries again by itself.
        }
    }

    /// <summary>Passes on plain requests, one after the other, while they are for the same site.</summary>
    private static async Task ForwardAsync(HeadReader reader, string head, Uri target, Stream site, CancellationToken cancellation)
    {
        for (string? next = head; next is not null; next = await reader.NextAsync(cancellation))
        {
            if (Target(next) is not { } wanted || wanted.Authority != target.Authority)
            {
                return;
            }

            await site.WriteAsync(Encoding.Latin1.GetBytes(ForSite(next)), cancellation);
        }
    }

    private static Uri? Target(string head)
    {
        var words = head[..head.IndexOf("\r\n", StringComparison.Ordinal)].Split(' ');
        if (words.Length != 3)
        {
            return null;
        }

        var address = words[0] switch
        {
            "CONNECT" => "http://" + words[1],
            "GET" or "HEAD" when words[1].StartsWith("http://", StringComparison.OrdinalIgnoreCase) => words[1],
            _ => null,
        };
        return Uri.TryCreate(address, UriKind.Absolute, out var target) ? target : null;
    }

    /// <summary>"GET http://site/film HTTP/1.1" to a proxy is "GET /film HTTP/1.1" to the site.</summary>
    private static string ForSite(string head)
    {
        var start = head.IndexOf(' ') + 1;
        var end = head.IndexOf(' ', start);
        var address = head[start..end];
        var path = address.IndexOfAny(['/', '?'], "http://".Length);
        var lines = head[end..].Split("\r\n").Where(line => !line.StartsWith("Proxy-", StringComparison.OrdinalIgnoreCase));
        return head[..start] +
               (path < 0 ? "/" : address[path] == '?' ? "/" + address[path..] : address[path..]) +
               string.Join("\r\n", lines);
    }

    private static async Task ReplyAsync(Stream client, string status) =>
        await client.WriteAsync(Encoding.ASCII.GetBytes($"HTTP/1.1 {status}\r\n\r\n"));

    public void Dispose()
    {
        _closing.Cancel();
        _listener.Dispose();
    }

    /// <summary>Reads request heads, which end at an empty line. The player only ever asks for
    /// things, so nothing follows a head but the next one.</summary>
    private sealed class HeadReader(Stream stream)
    {
        private byte[] _buffer = new byte[8 * 1024];
        private int _length;

        /// <summary>What came after the last head.</summary>
        public ReadOnlyMemory<byte> Rest => _buffer.AsMemory(0, _length);

        /// <summary>The next head with its empty line, or null when the player hung up.</summary>
        public async Task<string?> NextAsync(CancellationToken cancellation)
        {
            while (true)
            {
                var end = _buffer.AsSpan(0, _length).IndexOf("\r\n\r\n"u8);
                if (end >= 0)
                {
                    end += 4;
                    var head = Encoding.Latin1.GetString(_buffer, 0, end);
                    _buffer.AsSpan(end, _length - end).CopyTo(_buffer);
                    _length -= end;
                    return head;
                }

                if (_length == _buffer.Length)
                {
                    if (_length >= LongestHead)
                    {
                        throw new InvalidDataException("That request is too long.");
                    }

                    Array.Resize(ref _buffer, _length * 2);
                }

                var read = await stream.ReadAsync(_buffer.AsMemory(_length), cancellation);
                if (read == 0)
                {
                    return null;
                }

                _length += read;
            }
        }
    }
}
