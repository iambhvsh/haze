using System.Globalization;
using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>One title as it appears on a shelf, in a search result or in a list.</summary>
public sealed record MediaItem
{
    /// <summary>What a screen reader says for a card.</summary>
    public override string ToString() => Title;

    public int Id { get; init; }

    public MediaKind Kind { get; init; } = MediaKind.Tv;

    public string Title { get; init; } = "";

    public string? OriginalTitle { get; init; }

    public string? Overview { get; init; }

    public string? PosterPath { get; init; }

    public string? BackdropPath { get; init; }

    public DateOnly? AirDate { get; init; }

    public double VoteAverage { get; init; }

    public int VoteCount { get; init; }

    public IReadOnlyList<int> GenreIds { get; init; } = [];

    public string? OriginalLanguage { get; init; }

    public double Popularity { get; init; }

    [JsonIgnore]
    public string Key => MediaKey.Of(Kind, Id);

    [JsonIgnore]
    public int? Year => AirDate?.Year;

    [JsonIgnore]
    public bool IsMovie => Kind == MediaKind.Movie;

    [JsonIgnore]
    public string TypeLabel => Kind.Label();

    [JsonIgnore]
    public string RatingText => VoteAverage > 0
        ? VoteAverage.ToString("0.0", CultureInfo.InvariantCulture)
        : "";

    [JsonIgnore]
    public string YearText => Year?.ToString(CultureInfo.InvariantCulture) ?? "";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath, 500);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath, 1280);

    [JsonIgnore]
    public string MetaLine
    {
        get
        {
            var parts = new List<string>(3);
            if (VoteAverage > 0)
            {
                parts.Add(RatingText);
            }

            if (Year is { } year)
            {
                parts.Add(year.ToString(CultureInfo.InvariantCulture));
            }

            parts.Add(TypeLabel);
            return string.Join("  \u00B7  ", parts);
        }
    }
}
