using System.Text.Json;
using System.Text.RegularExpressions;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// A Stremio add-on speaks one small, documented protocol: ask
/// <c>/stream/{movie|series}/{id}.json</c> with an IMDb id and it answers with a list of
/// playable URLs. That is enough to turn every add-on in the catalog into a normal source,
/// with no WebView or browser automation involved.
/// </summary>
public sealed class StremioProvider : IStreamProvider
{
    private const string BrowserUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static readonly Regex QualityPattern = new(
        @"(?<!\d)(2160|1440|1080|720|576|480|360)\s*[pP](?!\w)",
        RegexOptions.Compiled | RegexOptions.CultureInvariant);

    private readonly HttpClient _http;
    private readonly ExtensionManifest _manifest;

    public StremioProvider(HttpClient http, ExtensionManifest manifest)
    {
        _http = http;
        _manifest = manifest;
    }

    public string Id => $"stremio-{_manifest.Id}";

    public string DisplayName => _manifest.Name;

    public int Priority => _manifest.Engine.Priority;

    public async Task<IReadOnlyList<StreamSource>> ResolveAsync(
        MediaIdentity identity,
        CancellationToken cancellation)
    {
        var addonId = BuildAddonId(identity);
        if (addonId is null)
        {
            throw new StreamResolveException($"{DisplayName} needs an IMDb id for this title.");
        }

        var kind = identity.Kind == MediaKind.Movie ? "movie" : "series";
        var baseUrl = _manifest.Engine.Endpoint.TrimEnd('/');
        var url = $"{baseUrl}/stream/{kind}/{Uri.EscapeDataString(addonId)}.json";

        using var request = new HttpRequestMessage(HttpMethod.Get, url);
        request.Headers.TryAddWithoutValidation("User-Agent", BrowserUserAgent);
        request.Headers.TryAddWithoutValidation("Accept", "application/json");

        using var response = await _http.SendAsync(
            request,
            HttpCompletionOption.ResponseContentRead,
            cancellation);
        if (!response.IsSuccessStatusCode)
        {
            throw new StreamResolveException(
                $"{DisplayName} returned HTTP {(int)response.StatusCode}.");
        }

        await using var stream = await response.Content.ReadAsStreamAsync(cancellation);
        JsonDocument document;
        try
        {
            document = await JsonDocument.ParseAsync(stream, cancellationToken: cancellation);
        }
        catch (JsonException error)
        {
            throw new StreamResolveException($"{DisplayName} sent an unreadable answer.", error);
        }

        using (document)
        {
            if (!document.RootElement.TryGetProperty("streams", out var streams) ||
                streams.ValueKind != JsonValueKind.Array)
            {
                return [];
            }

            var headers = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
            {
                ["User-Agent"] = BrowserUserAgent,
            };

            var sources = new List<StreamSource>();
            foreach (var entry in streams.EnumerateArray())
            {
                if (entry.ValueKind != JsonValueKind.Object)
                {
                    continue;
                }

                var direct = String(entry, "url");
                if (string.IsNullOrWhiteSpace(direct) ||
                    !direct.StartsWith("http", StringComparison.OrdinalIgnoreCase))
                {
                    // infoHash torrents, YouTube ids and plain external links are not
                    // playable by the player; the catalog still has other routes.
                    continue;
                }

                var name = FirstNonEmpty(String(entry, "name"), String(entry, "title"));
                var description = String(entry, "description") ?? String(entry, "title") ?? "";
                var streamHeaders = ReadHeaders(entry, headers);
                var hint = $"{name} {description}";
                var height = DetectHeight(hint);
                var isHls = direct.Contains(".m3u8", StringComparison.OrdinalIgnoreCase);

                sources.Add(new StreamSource
                {
                    Id = $"stremio-{_manifest.Id}-{stable(direct)}",
                    ProviderId = Id,
                    ProviderName = DisplayName,
                    Name = string.IsNullOrWhiteSpace(name) ? DisplayName : name!,
                    Url = direct,
                    Height = height,
                    QualityLabel = height > 0 ? StreamQuality.Label(height) : "Auto",
                    AudioLanguages = Languages.Mentioned(hint, identity.Title),
                    IsHls = isHls,
                    IsDownloadable = !isHls,
                    Headers = streamHeaders,
                    Subtitles = ReadSubtitles(entry, streamHeaders),
                });
            }

            return sources
                .OrderByDescending(source => source.Height)
                .ThenByDescending(source => source.IsHls)
                .ToArray();
        }

        static int stable(string value)
        {
            unchecked
            {
                var hash = 17;
                foreach (var character in value)
                {
                    hash = (hash * 31) + character;
                }

                return hash;
            }
        }
    }

    /// <summary>The protocol keys series by <c>tt1234567:season:episode</c>; add-ons that
    /// accept TMDB prefixes also take <c>tmdb:123</c> when IMDb is missing.</summary>
    private static string? BuildAddonId(MediaIdentity identity)
    {
        var imdb = identity.ImdbId?.Trim();
        var baseId = !string.IsNullOrWhiteSpace(imdb) &&
                     imdb.StartsWith("tt", StringComparison.OrdinalIgnoreCase)
            ? imdb
            : identity.TmdbId > 0
                ? $"tmdb:{identity.TmdbId}"
                : null;

        if (baseId is null)
        {
            return null;
        }

        return identity.Kind == MediaKind.Tv
            ? $"{baseId}:{identity.Season}:{identity.Episode}"
            : baseId;
    }

    /// <summary>Some add-ons name the headers their links need, in
    /// <c>behaviorHints.proxyHeaders.request</c>. Without them the link answers 403.</summary>
    private static IReadOnlyDictionary<string, string> ReadHeaders(
        JsonElement entry,
        IReadOnlyDictionary<string, string> defaults)
    {
        if (!entry.TryGetProperty("behaviorHints", out var hints) || hints.ValueKind != JsonValueKind.Object ||
            !hints.TryGetProperty("proxyHeaders", out var proxy) || proxy.ValueKind != JsonValueKind.Object ||
            !proxy.TryGetProperty("request", out var wanted) || wanted.ValueKind != JsonValueKind.Object)
        {
            return defaults;
        }

        var headers = new Dictionary<string, string>(defaults, StringComparer.OrdinalIgnoreCase);
        foreach (var header in wanted.EnumerateObject())
        {
            if (header.Value.ValueKind == JsonValueKind.String &&
                header.Value.GetString() is { Length: > 0 } value &&
                value.IndexOfAny(['\r', '\n']) < 0)
            {
                headers[header.Name] = value;
            }
        }

        return headers;
    }

    private static IReadOnlyList<SubtitleTrack> ReadSubtitles(
        JsonElement entry,
        IReadOnlyDictionary<string, string> headers)
    {
        if (!entry.TryGetProperty("subtitles", out var subtitles) ||
            subtitles.ValueKind != JsonValueKind.Array)
        {
            return [];
        }

        var tracks = new List<SubtitleTrack>();
        foreach (var subtitle in subtitles.EnumerateArray())
        {
            if (subtitle.ValueKind != JsonValueKind.Object)
            {
                continue;
            }

            var url = String(subtitle, "url");
            if (string.IsNullOrWhiteSpace(url) ||
                !url.StartsWith("http", StringComparison.OrdinalIgnoreCase))
            {
                continue;
            }

            var language = String(subtitle, "lang");
            tracks.Add(new SubtitleTrack
            {
                Url = url,
                Language = language,
                Label = FirstNonEmpty(String(subtitle, "label"), language, "Subtitle")!,
                Headers = headers,
            });
        }

        return tracks;
    }

    private static int DetectHeight(string text)
    {
        if (string.IsNullOrWhiteSpace(text))
        {
            return 0;
        }

        if (text.Contains("2160", StringComparison.OrdinalIgnoreCase) &&
            !QualityPattern.IsMatch(text))
        {
            return 2160;
        }

        var match = QualityPattern.Match(text);
        if (match.Success && int.TryParse(match.Groups[1].Value, out var height))
        {
            return height;
        }

        if (text.Contains("4k", StringComparison.OrdinalIgnoreCase) ||
            text.Contains("uhd", StringComparison.OrdinalIgnoreCase))
        {
            return 2160;
        }

        return 0;
    }

    private static string? String(JsonElement element, string name) =>
        element.TryGetProperty(name, out var value) && value.ValueKind == JsonValueKind.String
            ? value.GetString()
            : null;

    private static string? FirstNonEmpty(params string?[] values) =>
        values.FirstOrDefault(value => !string.IsNullOrWhiteSpace(value))?.Trim();
}
