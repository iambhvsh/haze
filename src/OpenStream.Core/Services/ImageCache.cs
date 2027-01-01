using System.Collections.Concurrent;

namespace OpenStream.Core.Services;

/// <summary>Artwork kept on disk, so a page seen once draws at once, offline too.</summary>
public sealed class ImageCache : IDisposable
{
    private readonly DiskCache _disk = new(DataPaths.ImageCacheFolder);
    private readonly ConcurrentDictionary<string, Task<string?>> _running = new(StringComparer.Ordinal);
    private readonly SemaphoreSlim _gate = new(12);
    private readonly HttpClient _http = new(new SocketsHttpHandler
    {
        PooledConnectionLifetime = TimeSpan.FromMinutes(10),
        ConnectCallback = Network.ConnectAsync,
    })
    {
        Timeout = TimeSpan.FromSeconds(20),
    };

    /// <summary>The saved file, when there is one already.</summary>
    public string? Find(string url)
    {
        var path = _disk.PathOf(url);
        var saved = File.GetLastWriteTimeUtc(path);
        if (saved.Year < 1700)
        {
            return null; // How Windows says the file is not there.
        }

        // A picture still in use stays young, so trimming takes the forgotten ones.
        if (DateTime.UtcNow - saved > TimeSpan.FromDays(3))
        {
            _ = Task.Run(() => DiskCache.Touch(path));
        }

        return path;
    }

    /// <summary>Saves pictures that are likely to be looked at soon, a few at a time so the ones
    /// on screen come first.</summary>
    public async Task WarmAsync(IEnumerable<string?> urls)
    {
        var missing = urls.OfType<string>().Distinct().ToArray();
        await Parallel.ForEachAsync(missing, new ParallelOptions { MaxDegreeOfParallelism = 4 }, async (url, _) => await GetAsync(url));
    }

    public Task<string?> GetAsync(string url) =>
        Find(url) is { } path
            ? Task.FromResult<string?>(path)
            : _running.GetOrAdd(url, address => Task.Run(() => DownloadAsync(address)));

    private async Task<string?> DownloadAsync(string url)
    {
        await _gate.WaitAsync();
        try
        {
            for (var attempt = 0; attempt < 3; attempt++)
            {
                if (attempt > 0)
                {
                    await Task.Delay(TimeSpan.FromSeconds(attempt));
                }

                try
                {
                    using var response = await _http.GetAsync(url);
                    if (response.IsSuccessStatusCode)
                    {
                        await _disk.WriteAsync(url, await response.Content.ReadAsByteArrayAsync());
                        return Find(url);
                    }

                    if ((int)response.StatusCode is >= 400 and < 500 and not 429)
                    {
                        return null;
                    }
                }
                catch (Exception error) when (error is HttpRequestException or OperationCanceledException or IOException)
                {
                }
            }

            return null;
        }
        finally
        {
            _gate.Release();
            _running.TryRemove(url, out _);
        }
    }

    public void Clear() => _disk.Clear();

    public void Trim() => _disk.Trim(TimeSpan.FromDays(60), 600L * 1024 * 1024);

    public void Dispose() => _http.Dispose();
}
