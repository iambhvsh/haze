using OpenStream.Core.Models;

namespace OpenStream.Controls;

/// <summary>One card on a shelf, with the rank a Top 10 row needs.</summary>
public sealed class ShelfCard
{
    public override string ToString() => Media.Title;

    public ShelfCard(MediaItem media, ShelfStyle style, int rank = 0)
    {
        Media = media;
        Style = style;
        Rank = rank;
    }

    public MediaItem Media { get; }

    public ShelfStyle Style { get; }

    public int Rank { get; }

    public string RankText => Rank.ToString("00");

    public string Title => Media.Title;

    public string? PosterUrl => Media.PosterUrl;

    public string? BackdropUrl => Media.BackdropUrl;

    public string MetaLine => Media.MetaLine;

    public string RatingText => Media.RatingText;

    public string TypeLabel => Media.TypeLabel;

    public string YearText => Media.YearText;
}

/// <summary>One shelf: its heading and the cards in it.</summary>
public sealed class ShelfView
{
    public string Title { get; init; } = "";

    public string? Strapline { get; init; }

    public ShelfStyle Style { get; init; }

    public IReadOnlyList<ShelfCard> Cards { get; init; } = [];

    public bool HasStrapline => !string.IsNullOrWhiteSpace(Strapline);
}
