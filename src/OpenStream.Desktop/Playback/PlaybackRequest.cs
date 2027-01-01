using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Playback;

/// <summary>What the player needs: one film, or one episode of a series and the run around it.</summary>
public sealed class PlaybackRequest
{
    public MediaKind Kind { get; init; }

    public int TmdbId { get; init; }

    public string Title { get; init; } = "";

    public string? EpisodeTitle { get; init; }

    public int Season { get; init; }

    public int Episode { get; init; }

    public string? PosterPath { get; init; }

    public string? BackdropPath { get; init; }

    public string? Overview { get; init; }

    public string? ImdbId { get; init; }

    /// <summary>True when TMDB lists the title as animation. Null means "unknown", which
    /// lets anime engines try instead of skipping a resumed title.</summary>
    public bool? IsAnime { get; init; }

    public int? Year { get; init; }

    public int? RuntimeMinutes { get; init; }

    public double StartSeconds { get; init; }

    /// <summary>Set for a downloaded file; the resolver is then skipped.</summary>
    public string? LocalFilePath { get; init; }

    public IReadOnlyList<PlayableEpisode> Episodes { get; init; } = [];

    /// <summary>The viewer's own video, unknown to the catalog.</summary>
    public bool IsOwnFile => TmdbId <= 0;

    public string Key => TmdbId > 0 ? MediaKey.Of(Kind, TmdbId, Season, Episode) : "file:" + LocalFilePath;

    public string EpisodeLine => Kind == MediaKind.Tv && Season > 0
        ? string.IsNullOrWhiteSpace(EpisodeTitle)
            ? $"S{Season:00}E{Episode:00}"
            : $"S{Season:00}E{Episode:00}  \u00B7  {EpisodeTitle}"
        : "";

    public string DisplayTitle => Kind == MediaKind.Tv && !string.IsNullOrWhiteSpace(EpisodeTitle)
        ? $"{Title}  \u00B7  S{Season:00}E{Episode:00}"
        : Title;

    public MediaIdentity Identity => new()
    {
        TmdbId = TmdbId,
        Kind = Kind,
        Title = Title,
        Year = Year,
        ImdbId = ImdbId,
        IsAnime = IsAnime,
        Season = Season,
        Episode = Episode,
    };

    /// <summary>This request with what the catalog knows filled in. The key never changes.</summary>
    public PlaybackRequest Completed(MediaDetails details, Season? season) => new()
    {
        Kind = Kind,
        TmdbId = TmdbId,
        Title = Title.Length > 0 ? Title : details.Title,
        EpisodeTitle = EpisodeTitle ?? season?.Episodes.FirstOrDefault(item => item.EpisodeNumber == Episode)?.Name,
        Season = Season,
        Episode = Episode,
        PosterPath = PosterPath ?? details.PosterPath,
        BackdropPath = BackdropPath ?? details.BackdropPath,
        Overview = Overview ?? season?.Episodes.FirstOrDefault(item => item.EpisodeNumber == Episode)?.Overview ?? details.Overview,
        ImdbId = ImdbId ?? details.ImdbId,
        IsAnime = IsAnime ?? IsAnimeTitle(details),
        Year = Year ?? details.Year,
        RuntimeMinutes = RuntimeMinutes ?? details.RuntimeMinutes,
        StartSeconds = StartSeconds,
        LocalFilePath = LocalFilePath,
        Episodes = Episodes.Count > 0 ? Episodes : Run(season),
    };

    /// <summary>The same title, from a file on this PC.</summary>
    public PlaybackRequest FromDisk(string path) => new()
    {
        Kind = Kind,
        TmdbId = TmdbId,
        Title = Title,
        EpisodeTitle = EpisodeTitle,
        Season = Season,
        Episode = Episode,
        PosterPath = PosterPath,
        BackdropPath = BackdropPath,
        Overview = Overview,
        ImdbId = ImdbId,
        IsAnime = IsAnime,
        Year = Year,
        RuntimeMinutes = RuntimeMinutes,
        StartSeconds = StartSeconds,
        LocalFilePath = path,
        Episodes = Episodes,
    };

    /// <summary>The episodes of a season that have aired, in order.</summary>
    public static IReadOnlyList<PlayableEpisode> Run(Season? season) => season?.Episodes
        .Where(episode => episode.AirDate is null || episode.AirDate <= DateOnly.FromDateTime(DateTime.Today))
        .Select(episode => new PlayableEpisode(
            season.SeasonNumber, episode.EpisodeNumber, episode.Name, episode.StillPath, episode.RuntimeMinutes))
        .ToArray() ?? [];

    public WatchProgress ToProgress() => new()
    {
        Key = Key,
        Kind = Kind,
        TmdbId = TmdbId,
        Season = Season,
        Episode = Episode,
        Title = Title,
        EpisodeTitle = EpisodeTitle,
        PosterPath = PosterPath,
        BackdropPath = BackdropPath,
    };

    /// <summary>A video on this PC that has nothing to do with the catalog.</summary>
    public static PlaybackRequest FromFile(string path) => new()
    {
        Kind = MediaKind.Movie,
        Title = Path.GetFileNameWithoutExtension(path),
        LocalFilePath = path,
    };

    public PlaybackRequest ForEpisode(PlayableEpisode episode, double startSeconds = 0) => new()
    {
        Kind = Kind,
        TmdbId = TmdbId,
        Title = Title,
        EpisodeTitle = episode.Name,
        Season = episode.Season,
        Episode = episode.Episode,
        PosterPath = PosterPath,
        BackdropPath = episode.StillPath ?? BackdropPath,
        Overview = Overview,
        ImdbId = ImdbId,
        IsAnime = IsAnime,
        Year = Year,
        RuntimeMinutes = episode.RuntimeMinutes ?? RuntimeMinutes,
        StartSeconds = startSeconds,
        Episodes = Episodes,
    };

    public PlayableEpisode? NextEpisode
    {
        get
        {
            if (Kind != MediaKind.Tv || Episodes.Count == 0)
            {
                return null;
            }

            var index = -1;
            for (var position = 0; position < Episodes.Count; position++)
            {
                if (Episodes[position].Season == Season && Episodes[position].Episode == Episode)
                {
                    index = position;
                    break;
                }
            }

            return index >= 0 && index + 1 < Episodes.Count ? Episodes[index + 1] : null;
        }
    }

    public static PlaybackRequest ForMovie(MediaDetails details, double startSeconds = 0) => new()
    {
        Kind = MediaKind.Movie,
        TmdbId = details.Id,
        Title = details.Title,
        Season = 0,
        Episode = 0,
        PosterPath = details.PosterPath,
        BackdropPath = details.BackdropPath,
        Overview = details.Overview,
        ImdbId = details.ImdbId,
        IsAnime = IsAnimeTitle(details),
        Year = details.Year,
        RuntimeMinutes = details.RuntimeMinutes,
        StartSeconds = startSeconds,
    };

    public static PlaybackRequest ForEpisode(
        MediaDetails details,
        Season season,
        Episode episode,
        IReadOnlyList<PlayableEpisode> run,
        double startSeconds = 0) => new()
    {
        Kind = MediaKind.Tv,
        TmdbId = details.Id,
        Title = details.Title,
        EpisodeTitle = episode.Name,
        Season = season.SeasonNumber,
        Episode = episode.EpisodeNumber,
        PosterPath = details.PosterPath,
        BackdropPath = episode.StillPath ?? details.BackdropPath,
        Overview = episode.Overview ?? details.Overview,
        ImdbId = details.ImdbId,
        IsAnime = IsAnimeTitle(details),
        Year = details.Year,
        RuntimeMinutes = episode.RuntimeMinutes ?? details.RuntimeMinutes,
        StartSeconds = startSeconds,
        Episodes = run,
    };

    /// <summary>Animation from Japan, China or Korea. A cartoon from anywhere else is an ordinary
    /// film to the sources.</summary>
    private static bool IsAnimeTitle(MediaDetails details) =>
        (details.OriginalLanguage is null or "ja" or "zh" or "cn" or "ko") &&
        details.Genres.Any(genre => genre.Id == 16 ||
                                    genre.Name.Contains("animation", StringComparison.OrdinalIgnoreCase));

    public static PlaybackRequest FromProgress(WatchProgress progress) => new()
    {
        Kind = progress.Kind,
        TmdbId = progress.TmdbId,
        Title = progress.Title,
        EpisodeTitle = progress.EpisodeTitle,
        Season = progress.Season,
        Episode = progress.Episode,
        PosterPath = progress.PosterPath,
        BackdropPath = progress.BackdropPath,
        StartSeconds = progress.PositionSeconds,
    };

    public static PlaybackRequest FromDownload(DownloadEntry entry) => new()
    {
        Kind = entry.Kind,
        TmdbId = entry.TmdbId,
        Title = entry.Title,
        EpisodeTitle = entry.EpisodeTitle,
        Season = entry.Season,
        Episode = entry.Episode,
        PosterPath = entry.PosterPath,
        BackdropPath = entry.BackdropPath,
        LocalFilePath = entry.FilePath,
    };
}

public sealed record PlayableEpisode(
    int Season,
    int Episode,
    string? Name,
    string? StillPath,
    int? RuntimeMinutes)
{
    public string Label => $"S{Season:00}E{Episode:00}";

    public string DisplayTitle => string.IsNullOrWhiteSpace(Name) ? Label : $"{Label}  \u00B7  {Name}";

    public string? StillUrl => TmdbImage.Still(StillPath, 300);
}
