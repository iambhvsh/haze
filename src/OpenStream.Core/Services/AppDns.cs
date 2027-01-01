using System.Collections.Concurrent;
using System.Net;
using System.Net.Http.Headers;
using System.Net.Sockets;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// Finds the address of every site the app talks to, following the DNS setting on each lookup, so
/// a change applies to new connections at once. When the chosen server can't be reached, or knows
/// no address, the network's own DNS is asked rather than failing.
/// </summary>
public sealed class AppDns
{
    /// <summary>Short, because a connection gives up after 8 seconds and the network's DNS still
    /// has to have its turn within them.</summary>
    private static readonly TimeSpan Patience = TimeSpan.FromSeconds(4);

    /// <summary>How long a server that did not answer is left alone, so that a network which
    /// blocks it costs one wait and not one for every picture.</summary>
    private static readonly TimeSpan Pause = TimeSpan.FromSeconds(15);

    /// <summary>The head start each address gets before the next one is tried beside it.</summary>
    private static readonly TimeSpan HeadStart = TimeSpan.FromMilliseconds(300);

    private static readonly TimeSpan ShortestLife = TimeSpan.FromMinutes(1);
    private static readonly TimeSpan LongestLife = TimeSpan.FromMinutes(5);
    private const int Kept = 256;

    private readonly Func<DnsProvider, string, CancellationToken, Task<DnsAnswer>> _ask;
    private readonly Func<string, CancellationToken, Task<IPAddress[]>> _network;
    private readonly ConcurrentDictionary<(DnsProvider, string), Saved> _saved = new();
    private readonly ConcurrentDictionary<(DnsProvider, string), Lazy<Task<IReadOnlyList<IPAddress>>>> _asking = new();
    private volatile Settings _settings = new(DnsProvider.AdGuard);

    public AppDns() : this(DnsOverHttps.AskAsync, Dns.GetHostAddressesAsync)
    {
    }

    public AppDns(
        Func<DnsProvider, string, CancellationToken, Task<DnsAnswer>> ask,
        Func<string, CancellationToken, Task<IPAddress[]>> network)
    {
        _ask = ask;
        _network = network;
    }

    public DnsProvider Provider
    {
        get => _settings.Provider;
        set
        {
            if (value != _settings.Provider)
            {
                _settings = new Settings(value);
            }
        }
    }

    /// <summary>Whether the chosen server answers right now.</summary>
    public async Task<bool> CheckAsync(CancellationToken cancellation = default)
    {
        if (Provider == DnsProvider.System)
        {
            return true;
        }

        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
        timeout.CancelAfter(Patience);
        try
        {
            return (await _ask(Provider, "api.themoviedb.org", timeout.Token)).Addresses.Count > 0;
        }
        catch (Exception error) when (IsNoAnswer(error) && !cancellation.IsCancellationRequested)
        {
            return false;
        }
    }

    public async Task<IReadOnlyList<IPAddress>> ResolveAsync(string host, CancellationToken cancellation)
    {
        if (IPAddress.TryParse(host, out var address))
        {
            return [address];
        }

        var settings = _settings;
        if (settings.Provider == DnsProvider.System || IsLocalName(host))
        {
            return await _network(host, cancellation).ConfigureAwait(false);
        }

        var key = (settings.Provider, host.ToLowerInvariant());
        IReadOnlyList<IPAddress> found;
        if (_saved.TryGetValue(key, out var saved) && saved.Until > DateTimeOffset.UtcNow)
        {
            found = saved.Addresses;
        }
        else if (settings.PausedUntil > DateTimeOffset.UtcNow.Ticks)
        {
            found = [];
        }
        else
        {
            // A page asks for a dozen pictures from one site at once. They share one question, which
            // carries on for the others when one of them is cancelled.
            var asking = _asking.GetOrAdd(key, _ => new(() => AskAsync(settings, key)));
            found = await asking.Value.WaitAsync(cancellation).ConfigureAwait(false);
        }

        return found.Count > 0 ? found : await _network(host, cancellation).ConfigureAwait(false);
    }

    private async Task<IReadOnlyList<IPAddress>> AskAsync(Settings settings, (DnsProvider Provider, string Host) key)
    {
        var started = Environment.TickCount64;
        try
        {
            using var timeout = new CancellationTokenSource(Patience);
            var answer = await _ask(key.Provider, key.Host, timeout.Token).ConfigureAwait(false);
            settings.AnsweredAt = Environment.TickCount64;
            if (_saved.Count >= Kept)
            {
                foreach (var old in _saved.Where(pair => pair.Value.Until <= DateTimeOffset.UtcNow).ToArray())
                {
                    _saved.TryRemove(old);
                }

                if (_saved.Count >= Kept)
                {
                    _saved.Clear();
                }
            }

            var life = answer.Lifetime < ShortestLife ? ShortestLife
                : answer.Lifetime > LongestLife ? LongestLife
                : answer.Lifetime;
            _saved[key] = new Saved(answer.Addresses, DateTimeOffset.UtcNow + life);
            return answer.Addresses;
        }
        catch (Exception error) when (IsNoAnswer(error))
        {
            // A server that refuses one name, or can't find a dead site's own server, still works for
            // the others. Pausing it would hand them to the network's DNS.
            if (error is not (InvalidDataException or ArgumentException) && settings.AnsweredAt < started)
            {
                settings.PausedUntil = (DateTimeOffset.UtcNow + Pause).Ticks;
            }

            return [];
        }
        finally
        {
            _asking.TryRemove(key, out _);
        }
    }

    /// <summary>Opens a connection to a site.</summary>
    public async Task<Socket> ConnectAsync(string host, int port, CancellationToken cancellation) =>
        await ConnectAsync(await ResolveAsync(host, cancellation).ConfigureAwait(false), port, cancellation)
            .ConfigureAwait(false);

    /// <summary>Connects to whichever address answers. IPv4 goes first and a silent address does not
    /// hold up the next one: a network whose IPv6 leads nowhere would otherwise use up all the
    /// time.</summary>
    public static async Task<Socket> ConnectAsync(
        IReadOnlyList<IPAddress> found,
        int port,
        CancellationToken cancellation)
    {
        var addresses = found.OrderBy(address => address.AddressFamily == AddressFamily.InterNetwork ? 0 : 1).ToArray();
        using var others = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
        var running = new List<Task<Socket>>();
        Exception failure = new SocketException((int)SocketError.HostNotFound);
        try
        {
            for (var next = 0; next < addresses.Length || running.Count > 0;)
            {
                if (next < addresses.Length)
                {
                    running.Add(OpenAsync(addresses[next++], port, others.Token));
                }

                var first = Task.WhenAny(running);
                if (next < addresses.Length &&
                    await Task.WhenAny(first, Task.Delay(HeadStart, others.Token)).ConfigureAwait(false) != first)
                {
                    continue;
                }

                var finished = await first.ConfigureAwait(false);
                running.Remove(finished);
                try
                {
                    return await finished.ConfigureAwait(false);
                }
                catch (SocketException error)
                {
                    failure = error;
                }
                catch (OperationCanceledException)
                {
                    // .NET knows its own timeout only by its own token.
                    cancellation.ThrowIfCancellationRequested();
                    throw;
                }
            }

            throw failure;
        }
        finally
        {
            await others.CancelAsync().ConfigureAwait(false);
            foreach (var late in running)
            {
                _ = late.ContinueWith(
                    task =>
                    {
                        if (task.IsCompletedSuccessfully)
                        {
                            task.Result.Dispose();
                        }
                        else
                        {
                            _ = task.Exception;
                        }
                    },
                    TaskScheduler.Default);
            }
        }
    }

    private static async Task<Socket> OpenAsync(IPAddress address, int port, CancellationToken cancellation)
    {
        var socket = new Socket(address.AddressFamily, SocketType.Stream, ProtocolType.Tcp) { NoDelay = true };
        try
        {
            await socket.ConnectAsync(new IPEndPoint(address, port), cancellation).ConfigureAwait(false);
            return socket;
        }
        catch
        {
            socket.Dispose();
            throw;
        }
    }

    /// <summary>Names that only this PC or the home network knows, such as an add-on on a NAS.</summary>
    private static bool IsLocalName(string host) =>
        !host.TrimEnd('.').Contains('.') ||
        new[] { ".local", ".localhost", ".lan", ".internal", ".home.arpa" }
            .Any(ending => host.TrimEnd('.').EndsWith(ending, StringComparison.OrdinalIgnoreCase));

    private static bool IsNoAnswer(Exception error) =>
        error is HttpRequestException or OperationCanceledException or IOException or InvalidDataException or ArgumentException;

    private sealed record Saved(IReadOnlyList<IPAddress> Addresses, DateTimeOffset Until);

    /// <summary>A choice and how its server is doing. A new choice starts afresh.</summary>
    private sealed class Settings(DnsProvider provider)
    {
        private long _pausedUntil;
        private long _answeredAt = -1;

        public DnsProvider Provider { get; } = provider;

        public long PausedUntil
        {
            get => Interlocked.Read(ref _pausedUntil);
            set => Interlocked.Exchange(ref _pausedUntil, value);
        }

        public long AnsweredAt
        {
            get => Interlocked.Read(ref _answeredAt);
            set => Interlocked.Exchange(ref _answeredAt, value);
        }
    }
}

/// <summary>Asks a DNS server over HTTPS (RFC 8484), so the network can neither read nor change
/// the answer.</summary>
public static class DnsOverHttps
{
    private static readonly MediaTypeHeaderValue Message = new("application/dns-message");

    private static IReadOnlyDictionary<DnsProvider, Server> Servers { get; } = new Dictionary<DnsProvider, Server>
    {
        [DnsProvider.AdGuard] = new("https://unfiltered.adguard-dns.com/dns-query", "94.140.14.140", "94.140.14.141"),
        [DnsProvider.Cloudflare] = new("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1"),
        [DnsProvider.Google] = new("https://dns.google/dns-query", "8.8.8.8", "8.8.4.4"),
    };

    private static readonly HttpClient Http = new(new SocketsHttpHandler
    {
        PooledConnectionLifetime = TimeSpan.FromMinutes(10),
        UseProxy = false,
        // Reached by address, so finding the server never depends on the network's DNS. Its
        // certificate is still checked against its name.
        ConnectCallback = async (context, cancellation) =>
        {
            var server = Servers.Values.First(item => item.Url.Host == context.DnsEndPoint.Host);
            return new NetworkStream(
                await AppDns.ConnectAsync(server.Addresses, context.DnsEndPoint.Port, cancellation).ConfigureAwait(false),
                ownsSocket: true);
        },
    })
    {
        DefaultRequestVersion = HttpVersion.Version20,
        MaxResponseContentBufferSize = 64 * 1024,
    };

    public static async Task<DnsAnswer> AskAsync(DnsProvider provider, string host, CancellationToken cancellation)
    {
        using var request = new HttpRequestMessage(HttpMethod.Post, Servers[provider].Url)
        {
            Content = new ByteArrayContent(DnsMessage.Question(host)) { Headers = { ContentType = Message } },
        };
        request.Headers.Accept.ParseAdd("application/dns-message");
        using var response = await Http.SendAsync(request, cancellation).ConfigureAwait(false);
        response.EnsureSuccessStatusCode();
        return DnsMessage.Read(await response.Content.ReadAsByteArrayAsync(cancellation).ConfigureAwait(false));
    }

    private sealed class Server(string url, params string[] addresses)
    {
        public Uri Url { get; } = new(url);

        public IPAddress[] Addresses { get; } = [.. addresses.Select(IPAddress.Parse)];
    }
}
