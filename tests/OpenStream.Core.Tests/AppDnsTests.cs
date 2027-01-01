using System.Net;
using System.Net.Sockets;
using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class AppDnsTests
{
    private static readonly IPAddress Real = IPAddress.Parse("18.0.0.1");
    private static readonly IPAddress Poisoned = IPAddress.Parse("49.0.0.1");

    private int _asked;
    private int _network;

    private AppDns Create(Func<string, Task<DnsAnswer>> answer) => new(
        (_, host, _) =>
        {
            Interlocked.Increment(ref _asked);
            return answer(host);
        },
        (_, _) =>
        {
            Interlocked.Increment(ref _network);
            return Task.FromResult(new[] { Poisoned });
        });

    private static Task<DnsAnswer> Found(string host) =>
        Task.FromResult(new DnsAnswer([Real], TimeSpan.FromSeconds(30)));

    [Fact]
    public void AdGuardIsTheDefaultAndOldSettingsGetItToo()
    {
        Assert.Equal(DnsProvider.AdGuard, new AppDns().Provider);
        Assert.Equal(DnsProvider.AdGuard, new AppSettings().Dns);
        var old = System.Text.Json.JsonSerializer.Deserialize<AppSettings>("""{ "startPage": "Browse" }""", JsonFile.Stored)!;
        Assert.Equal(DnsProvider.AdGuard, old.Dns);
        Assert.Equal(DnsProvider.Google, new AppSettings { Dns = DnsProvider.Google }.Clone().Dns);
    }

    [Fact]
    public async Task ThePrivateAnswerIsUsedAndKept()
    {
        var dns = Create(Found);

        Assert.Equal([Real], await dns.ResolveAsync("api.themoviedb.org", default));
        Assert.Equal([Real], await dns.ResolveAsync("API.themoviedb.org", default));
        Assert.Equal(1, _asked);
        Assert.Equal(0, _network);
    }

    [Fact]
    public async Task ManyConnectionsToOneSiteShareOneQuestion()
    {
        var answer = new TaskCompletionSource<DnsAnswer>();
        var dns = Create(_ => answer.Task);

        var waiting = Enumerable.Range(0, 12).Select(_ => dns.ResolveAsync("image.tmdb.org", default)).ToArray();
        answer.SetResult(new DnsAnswer([Real], TimeSpan.FromMinutes(1)));

        Assert.All(await Task.WhenAll(waiting), found => Assert.Equal([Real], found));
        Assert.Equal(1, _asked);
    }

    [Fact]
    public async Task OneThatGivesUpDoesNotSpoilTheQuestionForTheOthers()
    {
        var answer = new TaskCompletionSource<DnsAnswer>();
        var dns = Create(_ => answer.Task);
        using var impatient = new CancellationTokenSource();

        var first = dns.ResolveAsync("image.tmdb.org", impatient.Token);
        var second = dns.ResolveAsync("image.tmdb.org", default);
        impatient.Cancel();
        await Assert.ThrowsAnyAsync<OperationCanceledException>(() => first);
        answer.SetResult(new DnsAnswer([Real], TimeSpan.FromMinutes(1)));

        Assert.Equal([Real], await second);
    }

    [Fact]
    public async Task TheNetworkAnswersWhenTheServerIsOutOfReachAndItIsLeftAloneForAWhile()
    {
        var dns = Create(_ => throw new HttpRequestException("blocked"));

        Assert.Equal([Poisoned], await dns.ResolveAsync("one.test.org", default));
        Assert.Equal([Poisoned], await dns.ResolveAsync("two.test.org", default));
        Assert.Equal(1, _asked);

        // Another choice gets its chance at once.
        dns.Provider = DnsProvider.Cloudflare;
        await dns.ResolveAsync("two.test.org", default);
        Assert.Equal(2, _asked);
    }

    [Fact]
    public async Task ANameTheServerDoesNotKnowIsLeftToTheNetwork()
    {
        var dns = Create(host => host == "office.example.com" ? Task.FromResult(new DnsAnswer([], TimeSpan.Zero)) : Found(host));

        Assert.Equal([Poisoned], await dns.ResolveAsync("office.example.com", default));
        Assert.Equal([Real], await dns.ResolveAsync("api.themoviedb.org", default));
    }

    [Fact]
    public async Task ARefusedNameDoesNotStopTheOthers()
    {
        var dns = Create(host => host == "bad.example.com" ? throw new InvalidDataException() : Found(host));

        Assert.Equal([Poisoned], await dns.ResolveAsync("bad.example.com", default));
        Assert.Equal([Real], await dns.ResolveAsync("api.themoviedb.org", default));
    }

    [Theory]
    [InlineData("slow.example.com")] // Its own server is dead, so nobody finds it.
    [InlineData("-a.example.com")] // Not a name that can be asked for.
    public async Task OneBadNameDoesNotHandTheOthersToTheNetwork(string bad)
    {
        var slow = new TaskCompletionSource<DnsAnswer>();
        var dns = Create(host => host.StartsWith("slow") ? slow.Task
            : host.StartsWith('-') ? throw new ArgumentException()
            : Found(host));

        var waiting = dns.ResolveAsync(bad, default);
        await dns.ResolveAsync("image.tmdb.org", default);
        slow.TrySetException(new OperationCanceledException());

        Assert.Equal([Poisoned], await waiting);
        Assert.Equal([Real], await dns.ResolveAsync("api.themoviedb.org", default));
    }

    [Theory]
    [InlineData("localhost")]
    [InlineData("nas")]
    [InlineData("nas.local")]
    [InlineData("addon.home.arpa")]
    public async Task NamesOfTheHomeNetworkStayInIt(string host)
    {
        Assert.Equal([Poisoned], await Create(Found).ResolveAsync(host, default));
        Assert.Equal(0, _asked);
    }

    [Fact]
    public async Task AnAddressNeedsNobody()
    {
        Assert.Equal([IPAddress.Parse("192.168.1.20")], await Create(Found).ResolveAsync("192.168.1.20", default));
        Assert.Equal([IPAddress.IPv6Loopback], await Create(Found).ResolveAsync("::1", default));
        Assert.Equal(0, _asked + _network);
    }

    [Fact]
    public async Task TheNetworksOwnDnsNeverAsksAnyoneElse()
    {
        var dns = Create(Found);
        dns.Provider = DnsProvider.System;

        Assert.Equal([Poisoned], await dns.ResolveAsync("api.themoviedb.org", default));
        Assert.True(await dns.CheckAsync());
        Assert.Equal(0, _asked);
    }

    [Fact]
    public async Task ASilentAddressDoesNotHoldUpTheNextOne()
    {
        using var site = new TcpListener(IPAddress.Loopback, 0);
        site.Start();
        var port = ((IPEndPoint)site.LocalEndpoint).Port;

        // The first is reserved for documentation, so nothing ever answers there.
        using var socket = await AppDns.ConnectAsync([IPAddress.Parse("192.0.2.1"), IPAddress.Loopback], port, default)
            .WaitAsync(TimeSpan.FromSeconds(5));

        Assert.Equal(IPAddress.Loopback, ((IPEndPoint)socket.RemoteEndPoint!).Address);
    }

    /// <summary>.NET only calls it a timeout when the cancelled token is its own, and TMDB's second
    /// address is tried at once only after a timeout.</summary>
    [Fact]
    public async Task ASilentSiteIsATimeoutForDotNet()
    {
        // Windows turns people away when a queue is full, but its networks leave the address for
        // documentation silent. Linux does it the other way round.
        using var full = new TcpListener(IPAddress.Loopback, 0);
        full.Start(1);
        var port = ((IPEndPoint)full.LocalEndpoint).Port;
        using var first = new TcpClient();
        using var second = new TcpClient();
        var silent = IPAddress.Parse("192.0.2.1");
        if (!OperatingSystem.IsWindows())
        {
            silent = IPAddress.Loopback;
            await first.ConnectAsync(silent, port);
            await second.ConnectAsync(silent, port);
        }

        var dns = Create(_ => Task.FromResult(new DnsAnswer([silent], TimeSpan.FromMinutes(1))));
        using var http = new HttpClient(new SocketsHttpHandler
        {
            ConnectTimeout = TimeSpan.FromMilliseconds(400),
            UseProxy = false,
            ConnectCallback = async (context, cancellation) => new NetworkStream(
                await dns.ConnectAsync(context.DnsEndPoint.Host, context.DnsEndPoint.Port, cancellation), true),
        });

        var error = await Assert.ThrowsAnyAsync<Exception>(() => http.GetAsync($"http://blocked.example.com:{port}"));
        Assert.True(
            error is OperationCanceledException { InnerException: TimeoutException },
            error.ToString());
    }

    [Fact]
    public async Task NoAddressAtAllIsAnError() =>
        await Assert.ThrowsAsync<SocketException>(() => AppDns.ConnectAsync([], 443, default));

    /// <summary>One client made the plain way would quietly use the network's DNS again.</summary>
    [Fact]
    public void EveryClientInTheAppGoesThroughIt()
    {
        var folder = new DirectoryInfo(AppContext.BaseDirectory);
        while (!File.Exists(Path.Combine(folder.FullName, "OpenStream.slnx")))
        {
            folder = folder.Parent!;
        }

        var files = Directory.EnumerateFiles(Path.Combine(folder.FullName, "src"), "*.cs", SearchOption.AllDirectories)
            .Where(path => !path.Split(Path.DirectorySeparatorChar).Any(part => part is "obj" or "bin"))
            .Select(path => (Name: Path.GetFileName(path), Text: File.ReadAllText(path)));
        foreach (var (name, text) in files)
        {
            Assert.True(
                Count(text, "new SocketsHttpHandler") == Count(text, "ConnectCallback ="),
                $"{name} has a SocketsHttpHandler without ConnectCallback = Network.ConnectAsync");
            Assert.False(
                text.Contains("new HttpClient {") || text.Contains("new HttpClient()") ||
                text.Contains("HttpClient _http = new() ") || text.Contains("HttpClient _http = new();") ||
                text.Contains("new HttpClientHandler"),
                $"{name} has an HttpClient without Network.ConnectAsync");
        }

        static int Count(string text, string part) => text.Split(part).Length - 1;
    }
}
