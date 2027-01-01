using System.Net;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// Asks every turned-on provider at once and reports answers as they arrive, so one slow source
/// never holds the film up. The player never talks to a provider directly.
/// </summary>
public sealed class StreamResolver : IDisposable
{
    private static readonly TimeSpan ProviderTimeout = TimeSpan.FromSeconds(25);

    private readonly ExtensionCatalog _catalog;
    private readonly SettingsStore _settings;
    private readonly HttpClient _http = new(new SocketsHttpHandler
    {
        AutomaticDecompression = DecompressionMethods.All,
        PooledConnectionLifetime = TimeSpan.FromMinutes(10),
        ConnectTimeout = TimeSpan.FromSeconds(10),
        ConnectCallback = Network.ConnectAsync,
    })
    {
        Timeout = TimeSpan.FromSeconds(30),
    };

    public StreamResolver(ExtensionCatalog catalog, SettingsStore settings)
    {
        _catalog = catalog;
        _settings = settings;
        Probe = new StreamProbe(_http);
    }

    public StreamProbe Probe { get; }

    /// <param name="progress">Called with everything found so far each time a source answers.
    /// It runs on the caller's context when there is one.</param>
    public async Task<StreamResolution> ResolveAsync(
        MediaIdentity identity,
        CancellationToken cancellation,
        Action<StreamResolution>? progress = null)
    {
        var providers = _catalog.EnabledManifests(_settings.Current)
            .Select(CreateProvider)
            .OfType<IStreamProvider>()
            .ToArray();

        if (providers.Length == 0)
        {
            return new StreamResolution
            {
                Failures = [new StreamFailure("none", "Sources", "No sources are turned on. Enable one in Settings, under Sources.")],
            };
        }

        var pending = providers.Select(provider => ResolveProviderAsync(provider, identity, cancellation)).ToList();
        var waiting = providers.Select(provider => provider.Id).ToList();
        var sources = new List<StreamSource>();
        var failures = new List<StreamFailure>();
        var seen = new HashSet<string>(StringComparer.Ordinal);
        var resolution = new StreamResolution();

        while (pending.Count > 0)
        {
            var finished = await Task.WhenAny(pending);
            pending.Remove(finished);
            var result = await finished;
            waiting.Remove(result.Provider.Id);

            if (result.Error is not null)
            {
                failures.Add(new StreamFailure(result.Provider.Id, result.Provider.DisplayName, result.Error));
            }

            foreach (var source in result.Sources)
            {
                if (IsWebLink(source.Url) && seen.Add(source.Url))
                {
                    sources.Add(source);
                }
            }

            resolution = new StreamResolution { Sources = sources.ToArray(), Failures = failures.ToArray(), Waiting = waiting.ToArray() };
            if (pending.Count > 0)
            {
                progress?.Invoke(resolution);
            }
        }

        return resolution;
    }

    /// <summary>A source is untrusted: only web links may reach the player, never a file path.</summary>
    private static bool IsWebLink(string url) =>
        Uri.TryCreate(url, UriKind.Absolute, out var uri) &&
        (uri.Scheme == Uri.UriSchemeHttp || uri.Scheme == Uri.UriSchemeHttps);

    private IStreamProvider? CreateProvider(ExtensionManifest manifest) =>
        manifest.Engine.Type.ToLowerInvariant() switch
        {
            "stremio" => new StremioProvider(_http, manifest),
            "anikoto" => new AnikotoProvider(_http, manifest),
            _ => null,
        };

    private static async Task<ProviderResult> ResolveProviderAsync(
        IStreamProvider provider,
        MediaIdentity identity,
        CancellationToken cancellation)
    {
        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
        timeout.CancelAfter(ProviderTimeout);
        try
        {
            var sources = await provider.ResolveAsync(identity, timeout.Token);
            return new ProviderResult(provider, sources, null);
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
            throw;
        }
        catch (OperationCanceledException)
        {
            return new ProviderResult(provider, [], $"{provider.DisplayName} timed out.");
        }
        catch (Exception error)
        {
            return new ProviderResult(provider, [], error is StreamResolveException
                ? error.Message
                : $"{provider.DisplayName} failed: {error.Message}");
        }
    }

    public void Dispose() => _http.Dispose();

    private sealed record ProviderResult(IStreamProvider Provider, IReadOnlyList<StreamSource> Sources, string? Error);
}
