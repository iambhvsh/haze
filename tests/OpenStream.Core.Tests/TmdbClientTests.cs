using System.Collections.Concurrent;
using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class TmdbClientTests
{
    static TmdbClientTests() => Environment.SetEnvironmentVariable(
        "OPENSTREAM_DATA", Path.Combine(Path.GetTempPath(), "openstream-tests-" + Guid.NewGuid().ToString("N")));

    [Fact]
    public async Task ABlockedCatalogIsNamedAfterBothOfItsAddressesWereTried()
    {
        var network = new Silent();
        var tmdb = new TmdbClient(new SettingsStore(), network);

        // As many as Home asks for at once.
        var errors = await Task.WhenAll(Enumerable.Range(1, 20).Select(id =>
            Assert.ThrowsAsync<TmdbException>(() => tmdb.GetDetailsAsync(MediaKind.Movie, id))));

        Assert.All(errors, error => Assert.DoesNotContain("cancelled", error.Message));
        Assert.Contains("api.themoviedb.org", network.Silences);
        Assert.Contains("api.tmdb.org", network.Silences);
        // The first to know told the rest, instead of each waiting for its own turn.
        Assert.InRange(network.Silences.Count, 2, 4);

        // Trying again really tries again.
        network.Silences.Clear();
        await Assert.ThrowsAsync<TmdbException>(() => tmdb.GetDetailsAsync(MediaKind.Movie, 1));
        Assert.Equal(2, network.Silences.Count);
    }

    [Fact]
    public async Task ASecondAddressThatDropsNowAndThenStillLoadsEverything()
    {
        var network = new HalfBlocked();
        var tmdb = new TmdbClient(new SettingsStore(), network);

        await Task.WhenAll(Enumerable.Range(100, 20).Select(id => tmdb.GetDetailsAsync(MediaKind.Movie, id)));
    }

    /// <summary>The first address is silent. The second one drops everything once.</summary>
    private sealed class HalfBlocked : HttpMessageHandler
    {
        private readonly ConcurrentDictionary<string, bool> _dropped = new();

        protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellation)
        {
            if (request.RequestUri!.Host == "api.themoviedb.org")
            {
                await Task.Delay(100, cancellation);
                throw new TaskCanceledException("The operation was canceled.", new TimeoutException());
            }

            await Task.Delay(5, cancellation);
            return _dropped.TryAdd(request.RequestUri.AbsolutePath, true)
                ? throw new HttpRequestException("reset")
                : new HttpResponseMessage { Content = new StringContent("""{ "id": 1, "title": "Film" }""") };
        }
    }

    [Fact]
    public async Task LeavingAPageIsNotAnError()
    {
        var tmdb = new TmdbClient(new SettingsStore(), new Silent());
        using var left = new CancellationTokenSource();
        left.Cancel();
        await Assert.ThrowsAnyAsync<OperationCanceledException>(() => tmdb.GetDetailsAsync(MediaKind.Movie, 1, left.Token));
    }

    /// <summary>Blocked addresses that never answer. As in .NET, each looks like a cancelled request,
    /// and the requests for one address notice one after the other.</summary>
    private sealed class Silent : HttpMessageHandler
    {
        private readonly ConcurrentDictionary<string, SemaphoreSlim> _turns = new();

        public ConcurrentQueue<string> Silences { get; } = new();

        protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellation)
        {
            var host = request.RequestUri!.Host;
            var turn = _turns.GetOrAdd(host, _ => new SemaphoreSlim(1));
            await turn.WaitAsync(cancellation);
            try
            {
                await Task.Delay(200, cancellation);
                Silences.Enqueue(host);
            }
            finally
            {
                turn.Release();
            }

            throw new TaskCanceledException("The operation was canceled.", new TimeoutException());
        }
    }
}
