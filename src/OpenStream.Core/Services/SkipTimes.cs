using System.Collections.Concurrent;
using System.Net.Http.Json;
using System.Text.Json;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

public sealed record SkipSegment(string Label, double Start, double End);

/// <summary>
/// Intro, recap and credits times. A file's own chapters are used when they are named. For anime
/// the times come from AniSkip, matched the way Android does it: ani.zip and AniList turn the TMDB
/// episode into a MyAnimeList entry and episode. All three are keyless public services with no
/// promise of stability, so any failure only means no Skip button.
/// </summary>
public sealed class SkipTimes : IDisposable
{
    private const string AniZip = "https://api.ani.zip/mappings";
    private const string MediaQuery =
        "query($id:Int){Media(id:$id,type:ANIME){idMal episodes relations{edges{relationType node{id type format}}}}}";

    private readonly TmdbClient _tmdb;
    private readonly HttpClient _http = new(new SocketsHttpHandler { ConnectCallback = Network.ConnectAsync })
    {
        Timeout = TimeSpan.FromSeconds(12),
    };
    private readonly ConcurrentDictionary<int, Entry> _entries = new();

    public SkipTimes(TmdbClient tmdb)
    {
        _tmdb = tmdb;
        _http.DefaultRequestHeaders.UserAgent.ParseAdd("OpenStream-Windows/1.0");
    }

    /// <summary>Chapters named "Opening", "Recap" and so on, in the order they play.</summary>
    public static IReadOnlyList<SkipSegment> FromChapters(IReadOnlyList<(string? Title, double Start)> chapters, double duration)
    {
        var segments = new List<SkipSegment>();
        for (var index = 0; index < chapters.Count; index++)
        {
            var label = chapters[index].Title?.Trim().ToLowerInvariant() switch
            {
                "op" or "opening" or "intro" or "opening credits" or "title sequence" => "Skip intro",
                "recap" or "previously" or "previously on" => "Skip recap",
                "ed" or "ending" or "outro" or "credits" or "end credits" or "closing credits" => "Skip credits",
                _ => null,
            };
            var end = index + 1 < chapters.Count ? chapters[index + 1].Start : duration;
            if (label is not null && end - chapters[index].Start is > 5 and < 600)
            {
                segments.Add(new SkipSegment(label, chapters[index].Start, end));
            }
        }

        return segments;
    }

    public async Task<IReadOnlyList<SkipSegment>> FindAsync(
        MediaIdentity identity,
        double duration,
        CancellationToken cancellation)
    {
        try
        {
            if (await MapAsync(identity, cancellation) is not { } mapped)
            {
                return [];
            }

            var length = duration.ToString("0.###", System.Globalization.CultureInfo.InvariantCulture);
            var url = $"https://api.aniskip.com/v2/skip-times/{mapped.MalId}/{mapped.Episode}" +
                      $"?types=op&types=ed&types=recap&types=mixed-op&types=mixed-ed&episodeLength={length}";
            using var document = await GetAsync(url, cancellation);
            return document is null ? [] : Parse(document.RootElement, duration);
        }
        catch (Exception error) when (error is HttpRequestException or JsonException or TmdbException
                                          or InvalidOperationException
                                          || (error is OperationCanceledException && !cancellation.IsCancellationRequested))
        {
            return [];
        }
    }

    public static IReadOnlyList<SkipSegment> Parse(JsonElement root, double duration)
    {
        if (!root.TryGetProperty("results", out var results) || results.ValueKind != JsonValueKind.Array)
        {
            return [];
        }

        var segments = new List<SkipSegment>();
        foreach (var result in results.EnumerateArray())
        {
            var label = result.GetProperty("skipType").GetString() switch
            {
                "op" or "mixed-op" => "Skip intro",
                "recap" => "Skip recap",
                "ed" or "mixed-ed" => "Skip credits",
                _ => null,
            };
            var interval = result.GetProperty("interval");
            var start = interval.GetProperty("startTime").GetDouble();
            var end = Math.Min(interval.GetProperty("endTime").GetDouble(), duration);
            if (label is not null && end > start && !segments.Any(item => item.Label == label))
            {
                segments.Add(new SkipSegment(label, start, end));
            }
        }

        return segments.OrderBy(item => item.Start).ToArray();
    }

    private async Task<(int MalId, int Episode)?> MapAsync(MediaIdentity identity, CancellationToken cancellation)
    {
        var isMovie = identity.Kind == MediaKind.Movie;
        using var mapping = await GetAsync($"{AniZip}?themoviedb_id={identity.TmdbId}", cancellation);
        if (mapping is null || !mapping.RootElement.TryGetProperty("mappings", out var ids) ||
            ids.ValueKind != JsonValueKind.Object ||
            // Film and series ids share numbers; the type says which one this is.
            (Text(ids, "type") == "MOVIE") != isMovie ||
            Number(ids, "anilist_id") is not { } rootId)
        {
            return null;
        }

        var chain = new List<Entry>();
        for (int? id = rootId; id is { } current && chain.Count < 12 && chain.All(item => item.Id != current);)
        {
            var entry = await EntryAsync(current, cancellation);
            if (entry is null)
            {
                break;
            }

            chain.Add(entry);
            if (isMovie || entry.Find(identity.Season, identity.Episode) is not null)
            {
                break;
            }

            id = entry.Sequel;
        }

        if (chain.Count == 0)
        {
            return null;
        }

        if (isMovie)
        {
            return chain[0].Mal is { } movie ? (movie, 1) : null;
        }

        foreach (var entry in chain)
        {
            if (entry.Find(identity.Season, identity.Episode) is { } episode && entry.Mal is { } mal)
            {
                return (mal, episode);
            }
        }

        var season = await _tmdb.GetSeasonAsync(identity.TmdbId, identity.Season, cancellation);
        var airDate = season.Episodes.FirstOrDefault(item => item.EpisodeNumber == identity.Episode)?.AirDate?.ToString("yyyy-MM-dd");
        foreach (var entry in chain)
        {
            if (airDate is not null && entry.Episodes.FirstOrDefault(item => item.AirDate == airDate) is { } match &&
                entry.Mal is { } mal)
            {
                return (mal, match.Number);
            }
        }

        return identity.Season == 1 && chain[0].Mal is { } first &&
               (chain[0].Count is null || identity.Episode <= chain[0].Count)
            ? (first, identity.Episode)
            : null;
    }

    private async Task<Entry?> EntryAsync(int id, CancellationToken cancellation)
    {
        if (_entries.TryGetValue(id, out var known))
        {
            return known;
        }

        using var response = await _http.PostAsJsonAsync(
            "https://graphql.anilist.co", new { query = MediaQuery, variables = new { id } }, cancellation);
        if (!response.IsSuccessStatusCode)
        {
            return null;
        }

        using var document = JsonDocument.Parse(await response.Content.ReadAsStringAsync(cancellation));
        if (!document.RootElement.TryGetProperty("data", out var data) ||
            !data.TryGetProperty("Media", out var media) || media.ValueKind != JsonValueKind.Object)
        {
            return null;
        }

        int? sequel = null;
        foreach (var edge in media.GetProperty("relations").GetProperty("edges").EnumerateArray())
        {
            var node = edge.GetProperty("node");
            if (sequel is null && Text(edge, "relationType") == "SEQUEL" && Text(node, "type") == "ANIME" &&
                Text(node, "format") is "TV" or "TV_SHORT" or "ONA")
            {
                sequel = Number(node, "id");
            }
        }

        var episodes = new List<Mapped>();
        using (var mapping = await GetAsync($"{AniZip}?anilist_id={id}", cancellation))
        {
            if (mapping is not null && mapping.RootElement.TryGetProperty("episodes", out var list) &&
                list.ValueKind == JsonValueKind.Object)
            {
                foreach (var item in list.EnumerateObject())
                {
                    if (int.TryParse(item.Name, out var number) && item.Value.ValueKind == JsonValueKind.Object)
                    {
                        episodes.Add(new Mapped(
                            number,
                            Number(item.Value, "seasonNumber"),
                            Number(item.Value, "episodeNumber"),
                            (Text(item.Value, "airDate") ?? Text(item.Value, "airdate"))?.Split('T')[0]));
                    }
                }
            }
        }

        return _entries[id] = new Entry(id, Number(media, "idMal"), Number(media, "episodes"), sequel, episodes);
    }

    private async Task<JsonDocument?> GetAsync(string url, CancellationToken cancellation)
    {
        using var response = await _http.GetAsync(url, cancellation);
        return response.IsSuccessStatusCode
            ? JsonDocument.Parse(await response.Content.ReadAsStringAsync(cancellation))
            : null;
    }

    private static string? Text(JsonElement item, string name) =>
        item.TryGetProperty(name, out var value) && value.ValueKind == JsonValueKind.String ? value.GetString() : null;

    private static int? Number(JsonElement item, string name) =>
        item.TryGetProperty(name, out var value) && value.ValueKind == JsonValueKind.Number &&
        value.TryGetInt32(out var number) ? number : null;

    public void Dispose() => _http.Dispose();

    private sealed record Mapped(int Number, int? Season, int? Episode, string? AirDate);

    private sealed record Entry(int Id, int? Mal, int? Count, int? Sequel, IReadOnlyList<Mapped> Episodes)
    {
        public int? Find(int season, int episode) =>
            Episodes.FirstOrDefault(item => item.Season == season && item.Episode == episode)?.Number;
    }
}
