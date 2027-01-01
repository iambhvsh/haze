using System.Collections.Concurrent;
using System.Net;
using System.Net.Sockets;
using System.Runtime.InteropServices;
using System.Text;
using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class PlayerProxyTests : IDisposable
{
    private readonly Site _site = new();

    /// <summary>Only this DNS knows film.example.com, so reaching it proves that it was asked.</summary>
    private readonly PlayerProxy _proxy = new(new AppDns(
        (_, host, _) => Task.FromResult(new DnsAnswer(
            host.EndsWith("film.example.com") ? [IPAddress.Loopback] : [], TimeSpan.FromMinutes(1))),
        (_, _) => throw new SocketException((int)SocketError.HostNotFound)));

    private HttpClient Client() => new(new SocketsHttpHandler { Proxy = new WebProxy(_proxy.Address), UseProxy = true });

    [Fact]
    public async Task PassesPlainRequestsToTheSiteAsIfTheyWereDirect()
    {
        using var http = Client();
        var address = $"http://film.example.com:{_site.Port}";

        Assert.Equal("you asked for /list.m3u8?key=1", await http.GetStringAsync(address + "/list.m3u8?key=1"));
        // On the same connection, as a playlist's pieces are.
        Assert.Equal("you asked for /1.ts", await http.GetStringAsync(address + "/1.ts"));
        Assert.Equal("you asked for /", await http.GetStringAsync(address));
        Assert.Contains($"Host: film.example.com:{_site.Port}", _site.Heads.First());
    }

    [Fact]
    public async Task OpensATunnelForEncryptedStreams()
    {
        using var client = await ConnectAsync();
        await client.WriteAsync(Encoding.ASCII.GetBytes($"CONNECT film.example.com:{_site.Port} HTTP/1.1\r\n\r\n"));
        Assert.StartsWith("HTTP/1.1 200 ", await Site.HeadAsync(client));

        // From here on the bytes are the player's and the site's own.
        await client.WriteAsync("GET /inside HTTP/1.1\r\n\r\n"u8.ToArray());
        await Site.HeadAsync(client);
        Assert.Equal("GET /inside HTTP/1.1\r\n\r\n", _site.Heads.Single());
    }

    [Fact]
    public async Task ASiteNobodyKnowsIsAnErrorAndNotSilence()
    {
        using var http = Client();
        // A closed connection, which the player rides out. An error page would make it skip ahead.
        await Assert.ThrowsAsync<HttpRequestException>(
            () => http.GetAsync("http://gone.example.com/film.m3u8").WaitAsync(TimeSpan.FromSeconds(10)));
    }

    [Theory]
    [InlineData("GET / HTTP/1.1")]
    [InlineData("POST http://film.example.com/ HTTP/1.1")]
    [InlineData("hello")]
    public async Task AnswersNothingButThePlayersRequests(string request)
    {
        using var client = await ConnectAsync();
        await client.WriteAsync(Encoding.ASCII.GetBytes(request + "\r\n\r\n"));
        Assert.StartsWith("HTTP/1.1 400 ", await Site.HeadAsync(client));
    }

    /// <summary>The real player, where scripts/get-libmpv.ps1 has put it: its own requests have to
    /// arrive through the proxy, or a blocked site plays for everyone but the player.</summary>
    [Theory]
    [InlineData("http")]
    [InlineData("https")]
    public async Task ThePlayerGoesThroughIt(string scheme)
    {
        if (!Mpv.Load())
        {
            Assert.Null(Environment.GetEnvironmentVariable("CI")); // There it has to be.
            return;
        }

        var player = Mpv.mpv_create();
        try
        {
            Mpv.mpv_set_option_string(player, "vo", "null");
            Mpv.mpv_set_option_string(player, "ao", "null");
            Assert.Equal(0, Mpv.mpv_initialize(player));
            Assert.Equal(0, Mpv.mpv_set_property_string(player, "http-proxy", _proxy.Address));
            Mpv.mpv_command(player, ["loadfile", $"{scheme}://film.example.com:{_site.Port}/list.m3u8", null]);

            var arrived = await _site.Arrived.WaitAsync(TimeSpan.FromSeconds(20));
            if (scheme == "http")
            {
                Assert.StartsWith("GET /list.m3u8 HTTP/1.1\r\n", arrived);
                // The playlist's pieces have to follow the same way.
                var piece = await _site.PieceArrived.WaitAsync(TimeSpan.FromSeconds(20));
                Assert.Contains("piece.film.example.com", piece);
            }
            else
            {
                // The start of an encrypted connection, which this site does not go on with.
                Assert.Equal('\x16', arrived[0]);
            }
        }
        finally
        {
            Mpv.mpv_terminate_destroy(player);
        }
    }

    private async Task<NetworkStream> ConnectAsync()
    {
        var socket = new Socket(SocketType.Stream, ProtocolType.Tcp);
        await socket.ConnectAsync(IPAddress.Loopback, new Uri(_proxy.Address).Port);
        return new NetworkStream(socket, ownsSocket: true);
    }

    public void Dispose()
    {
        _proxy.Dispose();
        _site.Dispose();
    }

    private sealed class Site : IDisposable
    {
        private readonly TcpListener _listener = new(IPAddress.Loopback, 0);
        private readonly TaskCompletionSource<string> _arrived = new();
        private readonly TaskCompletionSource<string> _piece = new();

        public Site()
        {
            _listener.Start();
            _ = Task.Run(async () =>
            {
                while (true)
                {
                    var client = await _listener.AcceptTcpClientAsync();
                    _ = Task.Run(() => ServeAsync(client));
                }
            });
        }

        public int Port => ((IPEndPoint)_listener.LocalEndpoint).Port;

        public ConcurrentQueue<string> Heads { get; } = new();

        public Task<string> Arrived => _arrived.Task;

        public Task<string> PieceArrived => _piece.Task;

        private async Task ServeAsync(TcpClient client)
        {
            using var _ = client;
            var stream = client.GetStream();
            while (await HeadAsync(stream) is { Length: > 0 } head)
            {
                Heads.Enqueue(head);
                _arrived.TrySetResult(head);
                if (head[0] == '\x16')
                {
                    return;
                }

                var path = head.Split(' ')[1];
                if (path.Contains("piece"))
                {
                    _piece.TrySetResult(head);
                }

                var body = path == "/list.m3u8"
                    ? "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4,\n" +
                      $"http://piece.film.example.com:{Port}/piece.ts\n#EXT-X-ENDLIST\n"
                    : "you asked for " + path;
                await stream.WriteAsync(Encoding.ASCII.GetBytes(
                    "HTTP/1.1 200 OK\r\nContent-Type: application/vnd.apple.mpegurl\r\n" +
                    $"Content-Length: {body.Length}\r\n\r\n{body}"));
            }
        }

        public static async Task<string> HeadAsync(Stream stream)
        {
            var head = new StringBuilder();
            var one = new byte[1];
            while (!head.ToString().EndsWith("\r\n\r\n") && await stream.ReadAsync(one) > 0)
            {
                head.Append((char)one[0]);
                if (head[0] == '\x16')
                {
                    break;
                }
            }

            return head.ToString();
        }

        public void Dispose() => _listener.Dispose();
    }

    private static class Mpv
    {
        private const string Library = "libmpv-2.dll";
        private static nint _library;

        static Mpv() => NativeLibrary.SetDllImportResolver(
            typeof(Mpv).Assembly, (name, _, _) => name == Library ? _library : 0);

        public static bool Load()
        {
            if (_library != 0)
            {
                return true;
            }

            for (var folder = new DirectoryInfo(AppContext.BaseDirectory); folder is not null; folder = folder.Parent)
            {
                var file = Path.Combine(folder.FullName, "native", Library);
                if (File.Exists(file))
                {
                    return NativeLibrary.TryLoad(file, out _library);
                }
            }

            return NativeLibrary.TryLoad("libmpv.so.2", out _library);
        }

        [DllImport(Library)] public static extern nint mpv_create();
        [DllImport(Library)] public static extern int mpv_initialize(nint handle);
        [DllImport(Library)] public static extern void mpv_terminate_destroy(nint handle);
        [DllImport(Library)] public static extern int mpv_set_option_string(nint handle, [MarshalAs(UnmanagedType.LPUTF8Str)] string name, [MarshalAs(UnmanagedType.LPUTF8Str)] string value);
        [DllImport(Library)] public static extern int mpv_set_property_string(nint handle, [MarshalAs(UnmanagedType.LPUTF8Str)] string name, [MarshalAs(UnmanagedType.LPUTF8Str)] string value);
        [DllImport(Library)] public static extern int mpv_command(nint handle, [MarshalAs(UnmanagedType.LPArray, ArraySubType = UnmanagedType.LPStr)] string?[] args);
    }
}
