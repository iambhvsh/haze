using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// AniKoto keeps its catalog on ordinary HTML pages and resolves playback through a short
/// AJAX chain: search -> watch page id -> episode list -> server list -> embed page ->
/// <c>stream/getSourcesNew</c>. The answer's <c>enc</c> field is AES-CBC encrypted with the
/// site's fixed key, and decrypts to an HLS master.
/// </summary>
public sealed class AnikotoProvider : IStreamProvider
{
    private const string BrowserUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    // MegaPlay encrypts the source payload with a fixed pair that ships in its own player.
    private const string EncryptedKey = "i?LMTAx0Q6,:}50U";
    private const string EncryptedIv = "W0;27ToaUpl_P%'c";

    private static readonly Regex ResolutionPattern = new(
        @"RESOLUTION=\d+x(\d+)",
        RegexOptions.Compiled | RegexOptions.CultureInvariant | RegexOptions.IgnoreCase);

    private static readonly Regex SeasonPattern = new(
        @"\bseason\s*(\d+)\b",
        RegexOptions.Compiled | RegexOptions.CultureInvariant | RegexOptions.IgnoreCase);

    private static readonly Regex OrdinalSeasonPattern = new(
        @"\b(\d+)(?:st|nd|rd|th)\s+season\b",
        RegexOptions.Compiled | RegexOptions.CultureInvariant | RegexOptions.IgnoreCase);

    private readonly HttpClient _http;
    private readonly ExtensionManifest _manifest;

    public AnikotoProvider(HttpClient http, ExtensionManifest manifest)
    {
        _http = http;
        _manifest = manifest;
    }

    public string Id => "anikoto";

    public string DisplayName => _manifest.Name;

    public int Priority => _manifest.Engine.Priority;

    public async Task<IReadOnlyList<StreamSource>> ResolveAsync(
        MediaIdentity identity,
        CancellationToken cancellation)
    {
        // AniKoto only carries anime. A title TMDB already told us is live action is not
        // worth a search, and matching one by name would hand back the wrong show.
        if (identity.IsAnime == false || string.IsNullOrWhiteSpace(identity.Title))
        {
            return [];
        }

        var baseUrl = _manifest.Engine.Endpoint.TrimEnd('/');
        var candidate = await FindAnimeAsync(baseUrl, identity, cancellation);
        if (candidate is null)
        {
            throw new StreamResolveException(
                $"{DisplayName} could not find \"{identity.Title}\".");
        }

        var episodeIds = await FindEpisodeIdsAsync(baseUrl, candidate, identity, cancellation);
        if (episodeIds is null)
        {
            throw new StreamResolveException(
                $"{DisplayName} has no {EpisodeName(identity)} for \"{candidate.Name}\".");
        }

        var servers = await FindServersAsync(baseUrl, episodeIds, cancellation);
        if (servers.Count == 0)
        {
            throw new StreamResolveException(
                $"{DisplayName} listed no playable servers for \"{candidate.Name}\".");
        }

        using var gate = new SemaphoreSlim(6);
        var tasks = servers
            .Take(6)
            .Select(server => ResolveServerAsync(baseUrl, candidate, server, gate, cancellation))
            .ToArray();
        var resolved = await Task.WhenAll(tasks);

        return resolved
            .Where(source => source is not null)
            .Select(source => source!)
            .GroupBy(source => source.Url, StringComparer.OrdinalIgnoreCase)
            .Select(group => group
                .OrderByDescending(source => source.Subtitles.Count)
                .ThenBy(source => source.Name, StringComparer.OrdinalIgnoreCase)
                .First())
            .OrderByDescending(source => source.Height)
            .ToArray();
    }

    private async Task<AnimeCandidate?> FindAnimeAsync(
        string baseUrl,
        MediaIdentity identity,
        CancellationToken cancellation)
    {
        var queries = new List<string>();
        if (identity.Kind == MediaKind.Tv && identity.Season > 1)
        {
            queries.Add($"{identity.Title} season {identity.Season}");
        }

        queries.Add(identity.Title);
        if (identity.Kind == MediaKind.Movie)
        {
            queries.Add($"{identity.Title} movie");
        }

        var seen = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var candidates = new List<AnimeCandidate>();
        AnimeCandidate? best = null;
        foreach (var query in queries)
        {
            var url = $"{baseUrl}/filter?keyword={Uri.EscapeDataString(query)}";
            var html = await GetStringAsync(
                url,
                referer: baseUrl + "/",
                origin: null,
                accept: "text/html,application/xhtml+xml",
                xhr: false,
                cancellation);

            foreach (var candidate in ParseCandidates(html))
            {
                if (!seen.Add(candidate.Id))
                {
                    continue;
                }

                candidates.Add(candidate);
            }

            best = candidates
                .Select(candidate => (Candidate: candidate, Score: Score(candidate, identity)))
                .Where(pair => pair.Score > 0)
                .OrderByDescending(pair => pair.Score)
                .Select(pair => pair.Candidate)
                .FirstOrDefault();

            // A season-qualified hit is as good as it gets; do not spend time on more queries.
            if (best is not null && Score(best, identity) >= 200)
            {
                break;
            }
        }

        return best;
    }

    private async Task<string?> FindEpisodeIdsAsync(
        string baseUrl,
        AnimeCandidate candidate,
        MediaIdentity identity,
        CancellationToken cancellation)
    {
        var url = $"{baseUrl}/ajax/episode/list/{candidate.Id}";
        var json = await GetStringAsync(
            url,
            referer: candidate.WatchUrl,
            origin: null,
            accept: "application/json, text/javascript, */*; q=0.01",
            xhr: true,
            cancellation);

        string html;
        try
        {
            using var document = JsonDocument.Parse(json);
            html = document.RootElement.TryGetProperty("result", out var result) &&
                   result.ValueKind == JsonValueKind.String
                ? result.GetString() ?? ""
                : "";
        }
        catch (JsonException error)
        {
            throw new StreamResolveException(
                $"{DisplayName} sent an unreadable episode list.",
                error);
        }

        var episodes = new List<(int Number, string Ids)>();
        foreach (Match anchor in Regex.Matches(html, "<a\\b[^>]*>", RegexOptions.IgnoreCase))
        {
            var tag = anchor.Value;
            var number = Regex.Match(tag, "data-num=\"(\\d+)\"", RegexOptions.IgnoreCase);
            var ids = Regex.Match(tag, "data-ids=\"([^\"]+)\"", RegexOptions.IgnoreCase);
            if (!number.Success || !ids.Success)
            {
                continue;
            }

            if (int.TryParse(number.Groups[1].Value, out var parsed))
            {
                episodes.Add((parsed, ids.Groups[1].Value));
            }
        }

        var wanted = identity.Kind == MediaKind.Movie || identity.Season == 0
            ? 1
            : identity.Episode;
        var match = episodes.FirstOrDefault(episode => episode.Number == wanted);
        if (match.Ids is not null)
        {
            return match.Ids;
        }

        // Some one-shot titles number their only episode differently.
        return episodes.Count == 1 ? episodes[0].Ids : null;
    }

    private async Task<IReadOnlyList<AnikotoServer>> FindServersAsync(
        string baseUrl,
        string episodeIds,
        CancellationToken cancellation)
    {
        var url = $"{baseUrl}/ajax/server/list?servers={Uri.EscapeDataString(episodeIds)}";
        var json = await GetStringAsync(
            url,
            referer: baseUrl + "/",
            origin: null,
            accept: "application/json, text/javascript, */*; q=0.01",
            xhr: true,
            cancellation);

        string html;
        try
        {
            using var document = JsonDocument.Parse(json);
            html = document.RootElement.TryGetProperty("result", out var result) &&
                   result.ValueKind == JsonValueKind.String
                ? result.GetString() ?? ""
                : "";
        }
        catch (JsonException error)
        {
            throw new StreamResolveException(
                $"{DisplayName} sent an unreadable server list.",
                error);
        }

        var servers = new List<AnikotoServer>();
        foreach (Match group in Regex.Matches(
                     html,
                     "data-type=\"(sub|dub)\"([\\s\\S]*?)(?=data-type=\"|$)",
                     RegexOptions.IgnoreCase))
        {
            var kind = group.Groups[1].Value.ToLowerInvariant();
            foreach (Match item in Regex.Matches(
                         group.Groups[2].Value,
                         "<li\\b[^>]*data-link-id=\"([^\"]+)\"[^>]*>([^<]*)</li>",
                         RegexOptions.IgnoreCase))
            {
                var name = WebUtility.HtmlDecode(item.Groups[2].Value).Trim();
                if (string.IsNullOrWhiteSpace(name))
                {
                    name = kind == "dub" ? "Dub" : "Sub";
                }

                servers.Add(new AnikotoServer(
                    kind,
                    name,
                    item.Groups[1].Value));
            }
        }

        // Sub first: a sub line keeps the original Japanese audio and still carries the
        // caption tracks, which is what anime viewers expect when a dub is missing.
        return servers
            .OrderBy(server => server.Kind == "sub" ? 0 : 1)
            .ToArray();
    }

    private async Task<StreamSource?> ResolveServerAsync(
        string baseUrl,
        AnimeCandidate candidate,
        AnikotoServer server,
        SemaphoreSlim gate,
        CancellationToken cancellation)
    {
        await gate.WaitAsync(cancellation);
        try
        {
            var linkUrl =
                $"{baseUrl}/ajax/server?get={Uri.EscapeDataString(server.LinkId)}";
            var linkJson = await GetStringAsync(
                linkUrl,
                referer: candidate.WatchUrl,
                origin: null,
                accept: "application/json, text/javascript, */*; q=0.01",
                xhr: true,
                cancellation);

            string? embedUrl;
            try
            {
                using var document = JsonDocument.Parse(linkJson);
                embedUrl = document.RootElement.TryGetProperty("result", out var result) &&
                           result.ValueKind == JsonValueKind.Object &&
                           result.TryGetProperty("url", out var url) &&
                           url.ValueKind == JsonValueKind.String
                    ? url.GetString()
                    : null;
            }
            catch (JsonException error)
            {
                throw new StreamResolveException(
                    $"{DisplayName} sent an unreadable server answer.",
                    error);
            }

            if (string.IsNullOrWhiteSpace(embedUrl) ||
                !Uri.TryCreate(embedUrl, UriKind.Absolute, out var embedUri))
            {
                return null;
            }

            var embedBase = embedUri.GetLeftPart(UriPartial.Authority);
            var embedHtml = await GetStringAsync(
                embedUrl,
                referer: baseUrl + "/",
                origin: baseUrl,
                accept: "text/html,application/xhtml+xml",
                xhr: false,
                cancellation);

            var dataId = Regex.Match(embedHtml, "data-id=\"(\\d+)\"", RegexOptions.IgnoreCase);
            if (!dataId.Success)
            {
                return null;
            }

            var sourceJson = await FetchSourcesAsync(
                embedBase,
                embedUri,
                dataId.Groups[1].Value,
                cancellation);
            if (sourceJson is null)
            {
                return null;
            }

            using var sourceDocument = JsonDocument.Parse(sourceJson.Json);
            var root = sourceDocument.RootElement;
            var file = sourceJson.File;
            if (string.IsNullOrWhiteSpace(file))
            {
                return null;
            }

            var headers = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
            {
                ["User-Agent"] = BrowserUserAgent,
                ["Referer"] = embedBase + "/",
                ["Origin"] = embedBase,
            };

            var height = await ProbeHeightAsync(file, headers, cancellation);
            var subtitles = ReadSubtitles(root, headers);
            var label = server.Kind == "dub" ? "DUB" : "SUB";
            var language = server.Kind == "dub" ? "English" : "Japanese";

            return new StreamSource
            {
                Id = $"anikoto-{candidate.Id}-{server.Kind}-{Stable(file)}",
                ProviderId = Id,
                ProviderName = DisplayName,
                Name = $"{label} \u00B7 {server.Name}",
                Url = file,
                Height = height,
                QualityLabel = height > 0 ? StreamQuality.Label(height) : "Auto",
                AudioLanguage = language,
                AudioLanguages = [language],
                IsHls = file.Contains(".m3u8", StringComparison.OrdinalIgnoreCase),
                IsDownloadable = false,
                Headers = headers,
                Subtitles = subtitles,
            };
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
            throw;
        }
        catch (Exception)
        {
            // One dead mirror must not take the other servers down with it.
            return null;
        }
        finally
        {
            gate.Release();
        }
    }

    private async Task<SourcePayload?> FetchSourcesAsync(
        string embedBase,
        Uri embedUri,
        string dataId,
        CancellationToken cancellation)
    {
        // MegaPlay serves an ad-only image playlist on its default "tcdn" lane. The backup
        // "bcdn" lane returns ordinary MPEG-TS segments (renamed to .jpg/.js), which is what
        // the site's own player ends up playing.
        var variants = embedBase.Contains("megaplay", StringComparison.OrdinalIgnoreCase)
            ? new[] { "bcdn", "" }
            : new[] { "" };

        foreach (var variant in variants)
        {
            foreach (var path in new[] { "stream/getSourcesNew", "stream/getSources" })
            {
                var suffix = variant.Length == 0 ? "" : $"&s={variant}";
                var url = $"{embedBase}/{path}?id={Uri.EscapeDataString(dataId)}{suffix}";
                string json;
                try
                {
                    json = await GetStringAsync(
                        url,
                        referer: embedUri.ToString(),
                        origin: embedBase,
                        accept: "application/json",
                        xhr: true,
                        cancellation);
                }
                catch (Exception)
                {
                    continue;
                }

                try
                {
                    using var document = JsonDocument.Parse(json);
                    var root = document.RootElement;
                    if (root.TryGetProperty("enc", out var enc) &&
                        enc.ValueKind == JsonValueKind.String)
                    {
                        var decrypted = Decrypt(enc.GetString() ?? "");
                        if (!string.IsNullOrWhiteSpace(decrypted))
                        {
                            using var payload = JsonDocument.Parse(decrypted);
                            var file = ReadFile(payload.RootElement);
                            if (!string.IsNullOrWhiteSpace(file))
                            {
                                // Caption tracks live beside the encrypted field, not
                                // inside it, so hand both halves back to the caller.
                                return new SourcePayload(file, json);
                            }
                        }
                    }

                    var direct = ReadFile(root);
                    if (!string.IsNullOrWhiteSpace(direct))
                    {
                        return new SourcePayload(direct, json);
                    }
                }
                catch (Exception)
                {
                    // Try the next path/query combination.
                }
            }
        }

        return null;
    }

    private static string? ReadFile(JsonElement root)
    {
        foreach (var name in new[] { "file", "source", "url" })
        {
            if (root.TryGetProperty(name, out var value) &&
                value.ValueKind == JsonValueKind.String)
            {
                var text = value.GetString();
                if (!string.IsNullOrWhiteSpace(text) &&
                    text.StartsWith("http", StringComparison.OrdinalIgnoreCase))
                {
                    return text;
                }
            }
        }

        return null;
    }

    private async Task<int> ProbeHeightAsync(
        string url,
        IReadOnlyDictionary<string, string> headers,
        CancellationToken cancellation)
    {
        if (!url.Contains(".m3u8", StringComparison.OrdinalIgnoreCase))
        {
            return 0;
        }

        try
        {
            using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
            timeout.CancelAfter(TimeSpan.FromSeconds(8));
            var playlist = await GetStringAsync(
                url,
                referer: headers["Referer"],
                origin: headers["Origin"],
                accept: "application/vnd.apple.mpegurl",
                xhr: false,
                timeout.Token);

            var height = 0;
            foreach (Match match in ResolutionPattern.Matches(playlist))
            {
                if (int.TryParse(match.Groups[1].Value, out var parsed) && parsed > height)
                {
                    height = parsed;
                }
            }

            return height;
        }
        catch (Exception)
        {
            return 0;
        }
    }

    private static IReadOnlyList<SubtitleTrack> ReadSubtitles(
        JsonElement root,
        IReadOnlyDictionary<string, string> headers)
    {
        if (!root.TryGetProperty("tracks", out var tracks) ||
            tracks.ValueKind != JsonValueKind.Array)
        {
            return [];
        }

        var result = new List<SubtitleTrack>();
        foreach (var track in tracks.EnumerateArray())
        {
            if (track.ValueKind != JsonValueKind.Object)
            {
                continue;
            }

            var kind = track.TryGetProperty("kind", out var kindValue) &&
                       kindValue.ValueKind == JsonValueKind.String
                ? kindValue.GetString() ?? ""
                : "captions";
            if (!kind.Equals("captions", StringComparison.OrdinalIgnoreCase) &&
                !kind.Equals("subtitles", StringComparison.OrdinalIgnoreCase))
            {
                continue;
            }

            var file = track.TryGetProperty("file", out var fileValue) &&
                       fileValue.ValueKind == JsonValueKind.String
                ? fileValue.GetString()
                : null;
            if (string.IsNullOrWhiteSpace(file) ||
                !file.StartsWith("http", StringComparison.OrdinalIgnoreCase))
            {
                continue;
            }

            var label = track.TryGetProperty("label", out var labelValue) &&
                        labelValue.ValueKind == JsonValueKind.String
                ? labelValue.GetString()
                : null;

            result.Add(new SubtitleTrack
            {
                Url = file,
                Label = string.IsNullOrWhiteSpace(label) ? "Subtitle" : label.Trim(),
                Language = label?.Trim(),
                Headers = headers,
            });
        }

        return result;
    }

    private static string Decrypt(string payload)
    {
        var cipher = payload.Replace('-', '+').Replace('_', '/');
        cipher = cipher.PadRight(cipher.Length + (4 - (cipher.Length % 4)) % 4, '=');
        var data = Convert.FromBase64String(cipher);

        using var aes = Aes.Create();
        aes.Mode = CipherMode.CBC;
        aes.Padding = PaddingMode.PKCS7;
        aes.Key = Pad(Encoding.UTF8.GetBytes(EncryptedKey), 32);
        aes.IV = Pad(Encoding.UTF8.GetBytes(EncryptedIv), 16);

        using var decryptor = aes.CreateDecryptor();
        var plain = decryptor.TransformFinalBlock(data, 0, data.Length);
        return Encoding.UTF8.GetString(plain);
    }

    private static byte[] Pad(byte[] value, int length)
    {
        var result = new byte[length];
        Array.Copy(value, result, Math.Min(value.Length, length));
        return result;
    }

    private async Task<string> GetStringAsync(
        string url,
        string referer,
        string? origin,
        string accept,
        bool xhr,
        CancellationToken cancellation)
    {
        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
        timeout.CancelAfter(TimeSpan.FromSeconds(12));

        using var request = new HttpRequestMessage(HttpMethod.Get, url);
        request.Headers.TryAddWithoutValidation("User-Agent", BrowserUserAgent);
        request.Headers.TryAddWithoutValidation("Accept", accept);
        request.Headers.TryAddWithoutValidation("Referer", referer);
        if (!string.IsNullOrWhiteSpace(origin))
        {
            request.Headers.TryAddWithoutValidation("Origin", origin);
        }

        if (xhr)
        {
            request.Headers.TryAddWithoutValidation("X-Requested-With", "XMLHttpRequest");
        }

        using var response = await _http.SendAsync(
            request,
            HttpCompletionOption.ResponseContentRead,
            timeout.Token);
        if (!response.IsSuccessStatusCode)
        {
            throw new StreamResolveException(
                $"{DisplayName} returned HTTP {(int)response.StatusCode}.");
        }

        return await response.Content.ReadAsStringAsync(timeout.Token);
    }

    private static IEnumerable<AnimeCandidate> ParseCandidates(string html)
    {
        var starts = Regex.Matches(
            html,
            "<div class=\"ani poster tip\" data-tip=\"(\\d+)\">",
            RegexOptions.IgnoreCase);
        for (var index = 0; index < starts.Count; index++)
        {
            var start = starts[index];
            var length = index + 1 < starts.Count
                ? starts[index + 1].Index - start.Index
                : Math.Min(4000, html.Length - start.Index);
            if (length <= 0)
            {
                continue;
            }

            var body = html.Substring(start.Index, Math.Min(length, html.Length - start.Index));
            var anchor = Regex.Match(
                body,
                "<a[^>]*class=\"name d-title\"[^>]*>[^<]*</a>",
                RegexOptions.IgnoreCase);
            if (!anchor.Success)
            {
                continue;
            }

            var href = Regex.Match(anchor.Value, "href=\"([^\"]+)\"", RegexOptions.IgnoreCase);
            var japanese = Regex.Match(anchor.Value, "data-jp=\"([^\"]*)\"", RegexOptions.IgnoreCase);
            var name = Regex.Match(anchor.Value, ">([^<]*)</a>", RegexOptions.IgnoreCase);
            var type = Regex.Match(body, "<div class=\"right\">([^<]*)</div>", RegexOptions.IgnoreCase);

            var title = WebUtility.HtmlDecode(name.Groups[1].Value).Trim();
            if (string.IsNullOrWhiteSpace(title))
            {
                var alt = Regex.Match(body, "alt=\"([^\"]+)\"", RegexOptions.IgnoreCase);
                title = WebUtility.HtmlDecode(alt.Groups[1].Value).Trim();
            }

            if (string.IsNullOrWhiteSpace(title))
            {
                continue;
            }

            yield return new AnimeCandidate(
                start.Groups[1].Value,
                title,
                WebUtility.HtmlDecode(japanese.Groups[1].Value).Trim(),
                href.Success ? WebUtility.HtmlDecode(href.Groups[1].Value) : "",
                type.Success ? type.Groups[1].Value.Trim() : "");
        }
    }

    private static int Score(AnimeCandidate candidate, MediaIdentity identity)
    {
        var title = Normalize(identity.Title);
        if (title.Length == 0)
        {
            return 0;
        }

        var name = Normalize(candidate.Name);
        var japanese = Normalize(candidate.Japanese);
        if (!name.Contains(title, StringComparison.Ordinal) &&
            !(japanese.Length > 0 && japanese.Contains(title, StringComparison.Ordinal)))
        {
            return 0;
        }

        var type = candidate.Type;
        var extra = type.Equals("OVA", StringComparison.OrdinalIgnoreCase) ||
                    type.Equals("ONA", StringComparison.OrdinalIgnoreCase) ||
                    type.Equals("Special", StringComparison.OrdinalIgnoreCase) ||
                    type.Equals("Music", StringComparison.OrdinalIgnoreCase);
        if (extra &&
            !title.Contains("ova", StringComparison.Ordinal) &&
            !title.Contains("special", StringComparison.Ordinal))
        {
            return 0;
        }

        var season = DetectSeason(candidate.Name);
        if (identity.Kind == MediaKind.Tv)
        {
            if (identity.Season > 1)
            {
                if (season != identity.Season)
                {
                    return 0;
                }
            }
            else if (season > 1)
            {
                return 0;
            }
        }

        var score = 100;
        if (name.Equals(title, StringComparison.Ordinal))
        {
            score += 80;
        }
        else if (name.StartsWith(title, StringComparison.Ordinal))
        {
            score += 60;
        }

        if (identity.Kind == MediaKind.Tv)
        {
            if (season == identity.Season)
            {
                score += 40;
            }

            if (type.Equals("TV", StringComparison.OrdinalIgnoreCase))
            {
                score += 20;
            }
        }
        else
        {
            if (type.Equals("Movie", StringComparison.OrdinalIgnoreCase))
            {
                score += 50;
            }
            else if (type.Equals("TV", StringComparison.OrdinalIgnoreCase))
            {
                score += 10;
            }
        }

        if (japanese.Length > 0 &&
            (japanese.Equals(title, StringComparison.Ordinal) ||
             japanese.Contains(title, StringComparison.Ordinal)))
        {
            score += 10;
        }

        return score;
    }

    private static int DetectSeason(string name)
    {
        var match = SeasonPattern.Match(name);
        if (match.Success && int.TryParse(match.Groups[1].Value, out var season))
        {
            return season;
        }

        match = OrdinalSeasonPattern.Match(name);
        if (match.Success && int.TryParse(match.Groups[1].Value, out season))
        {
            return season;
        }

        // "Final Season" is how several long-running shows label their fourth run.
        if (name.Contains("final season", StringComparison.OrdinalIgnoreCase))
        {
            return 4;
        }

        return 0;
    }

    private static string Normalize(string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return "";
        }

        var builder = new StringBuilder(value.Length);
        var previousSpace = true;
        foreach (var character in value.ToLowerInvariant())
        {
            if (char.IsLetterOrDigit(character))
            {
                builder.Append(character);
                previousSpace = false;
            }
            else if (!previousSpace)
            {
                builder.Append(' ');
                previousSpace = true;
            }
        }

        return builder.ToString().Trim();
    }

    private static string EpisodeName(MediaIdentity identity) =>
        identity.Kind == MediaKind.Movie
            ? "a playable stream"
            : $"episode {identity.Episode}";

    private static int Stable(string value)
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

    private sealed record AnimeCandidate(
        string Id,
        string Name,
        string Japanese,
        string WatchUrl,
        string Type);

    private sealed record AnikotoServer(string Kind, string Name, string LinkId);

    private sealed record SourcePayload(string File, string Json);
}
