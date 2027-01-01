namespace OpenStream.Core.Models;

/// <summary>The Home page as one value: the hero carousel and the shelves under it.</summary>
public sealed record HomeFeed
{
    public IReadOnlyList<MediaItem> Hero { get; init; } = [];

    public IReadOnlyList<HomeShelf> Shelves { get; init; } = [];

    public IReadOnlyList<string> Warnings { get; init; } = [];

    public DateTimeOffset LoadedAt { get; init; } = DateTimeOffset.UtcNow;

    public bool IsEmpty => Hero.Count == 0 && Shelves.Count == 0;
}

public sealed record HomeShelf
{
    public string Key { get; init; } = "";

    public string Title { get; init; } = "";

    public string? Strapline { get; init; }

    public ShelfStyle Style { get; init; } = ShelfStyle.Poster;

    public IReadOnlyList<MediaItem> Items { get; init; } = [];
}

public enum ShelfStyle
{
    Poster,
    Ranked,
    Landscape,
    Round,
}
