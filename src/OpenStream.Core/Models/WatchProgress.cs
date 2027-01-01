using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>Where one episode or film stopped, and enough metadata to draw it without the API.</summary>
public sealed class WatchProgress
{
    public string Key { get; set; } = "";

    public MediaKind Kind { get; set; }

    public int TmdbId { get; set; }

    public int Season { get; set; }

    public int Episode { get; set; }

    public string Title { get; set; } = "";

    public string? EpisodeTitle { get; set; }

    public string? PosterPath { get; set; }

    public string? BackdropPath { get; set; }

    public double PositionSeconds { get; set; }

    public double DurationSeconds { get; set; }

    public DateTimeOffset UpdatedAt { get; set; } = DateTimeOffset.UtcNow;

    public bool Completed { get; set; }

    /// <summary>Not started yet: the episode after one that was just finished.</summary>
    public bool IsUpNext { get; set; }

    [JsonIgnore]
    public double Fraction => DurationSeconds > 0
        ? Math.Clamp(PositionSeconds / DurationSeconds, 0, 1)
        : 0;

    [JsonIgnore]
    public bool IsFinished => Completed || (DurationSeconds > 0 && PositionSeconds >= DurationSeconds * 0.92);

    [JsonIgnore]
    public double RemainingSeconds => Math.Max(0, DurationSeconds - PositionSeconds);

    [JsonIgnore]
    public string Label => Kind == MediaKind.Tv && Season > 0
        ? $"S{Season:00}E{Episode:00}"
        : "";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath, 500);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath, 1280);

    [JsonIgnore]
    public string EpisodeLine => Kind == MediaKind.Tv && Season > 0
        ? string.IsNullOrWhiteSpace(EpisodeTitle)
            ? Label
            : $"{Label}  \u00B7  {EpisodeTitle}"
        : "Movie";

    public WatchProgress Clone() => (WatchProgress)MemberwiseClone();
}
