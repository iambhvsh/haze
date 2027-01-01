using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>One thing watched, kept in the History list even after its resume point is gone.</summary>
public sealed class HistoryEntry
{
    public string Id { get; set; } = Guid.NewGuid().ToString("N");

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

    public DateTimeOffset WatchedAt { get; set; } = DateTimeOffset.UtcNow;

    public bool Completed { get; set; }

    [JsonIgnore]
    public double Fraction => DurationSeconds > 0
        ? Math.Clamp(PositionSeconds / DurationSeconds, 0, 1)
        : 0;

    [JsonIgnore]
    public string Label => Kind == MediaKind.Tv && Season > 0
        ? $"S{Season:00}E{Episode:00}"
        : "";

    [JsonIgnore]
    public string EpisodeLine => Kind == MediaKind.Tv && Season > 0
        ? string.IsNullOrWhiteSpace(EpisodeTitle)
            ? Label
            : $"{Label}  \u00B7  {EpisodeTitle}"
        : "Movie";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath);
}
