using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>A title kept in Watch Later. It carries its own art so the list opens offline.</summary>
public sealed class SavedTitle
{
    public string Key { get; set; } = "";

    public MediaKind Kind { get; set; }

    public int TmdbId { get; set; }

    public string Title { get; set; } = "";

    public string? PosterPath { get; set; }

    public string? BackdropPath { get; set; }

    public int? Year { get; set; }

    public double VoteAverage { get; set; }

    public DateTimeOffset AddedAt { get; set; } = DateTimeOffset.UtcNow;

    [JsonIgnore]
    public string TypeLabel => Kind.Label();

    [JsonIgnore]
    public string RatingText => VoteAverage > 0 ? VoteAverage.ToString("0.0") : "";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath, 500);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath, 1280);

    [JsonIgnore]
    public string MetaLine => Year is { } year
        ? $"{year}  \u00B7  {TypeLabel}"
        : TypeLabel;

    public MediaItem ToItem() => new()
    {
        Id = TmdbId,
        Kind = Kind,
        Title = Title,
        PosterPath = PosterPath,
        BackdropPath = BackdropPath,
        AirDate = Year is { } year ? new DateOnly(year, 1, 1) : null,
        VoteAverage = VoteAverage,
    };

    public static SavedTitle From(MediaItem item) => new()
    {
        Key = item.Key,
        Kind = item.Kind,
        TmdbId = item.Id,
        Title = item.Title,
        PosterPath = item.PosterPath,
        BackdropPath = item.BackdropPath,
        Year = item.Year,
        VoteAverage = item.VoteAverage,
        AddedAt = DateTimeOffset.UtcNow,
    };

    public static SavedTitle From(MediaDetails details) => new()
    {
        Key = details.Key,
        Kind = details.Kind,
        TmdbId = details.Id,
        Title = details.Title,
        PosterPath = details.PosterPath,
        BackdropPath = details.BackdropPath,
        Year = details.Year,
        VoteAverage = details.VoteAverage,
        AddedAt = DateTimeOffset.UtcNow,
    };
}
