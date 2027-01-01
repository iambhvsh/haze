using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// Builds Home once, from TMDB's catalogs, in the same order the Android build uses.
/// A row that fails is left out and named in a warning; only a Home with nothing at all
/// becomes an error.
/// </summary>
public sealed class HomeFeedBuilder(TmdbClient tmdb)
{
    private static readonly (CatalogKind Kind, string Key, string Title, string Strapline, ShelfStyle Style)[] CatalogRows =
    [
        (CatalogKind.PopularMovies, "popular-movies", "Popular movies", "What everyone is watching", ShelfStyle.Poster),
        (CatalogKind.PopularSeries, "popular-series", "Popular series", "Episodes worth starting", ShelfStyle.Poster),
        (CatalogKind.TrendingAnime, "anime", "Trending anime", "Subtitled and dubbed", ShelfStyle.Poster),
        (CatalogKind.CriticallyAcclaimed, "top-rated", "Critically acclaimed", "The highest rated films", ShelfStyle.Poster),
        (CatalogKind.AnimeMovies, "anime-movies", "Anime films", "Feature length", ShelfStyle.Poster),
    ];

    public async Task<HomeFeed> LoadAsync(bool forceRefresh = false, CancellationToken cancellation = default)
    {
        if (forceRefresh)
        {
            tmdb.Refresh();
        }

        var warnings = new System.Collections.Concurrent.ConcurrentBag<(string Row, Exception Error)>();
        var trendingTask = LoadRowAsync("Trending", () => tmdb.GetTrendingAsync(cancellation), warnings);
        var onAirTask = LoadRowAsync("New episodes", () => tmdb.GetCatalogAsync(CatalogKind.OnTheAir, cancellation), warnings);
        var catalogTasks = CatalogRows
            .Select(row => LoadRowAsync(row.Title, () => tmdb.GetCatalogAsync(row.Kind, cancellation), warnings))
            .ToArray();

        await Task.WhenAll(catalogTasks.Append(trendingTask).Append(onAirTask));

        var trending = await trendingTask;
        var onAir = await onAirTask;
        var shelves = new List<HomeShelf>();

        var ranked = trending
            .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
            .Take(10)
            .ToArray();
        if (ranked.Length > 0)
        {
            shelves.Add(new HomeShelf
            {
                Key = "top10",
                Title = "Top 10 this week",
                Strapline = "The most watched right now",
                Style = ShelfStyle.Ranked,
                Items = ranked,
            });
        }

        var newEpisodes = onAir
            .Where(item => !string.IsNullOrWhiteSpace(item.BackdropPath))
            .Take(18)
            .ToArray();
        if (newEpisodes.Length > 0)
        {
            shelves.Add(new HomeShelf
            {
                Key = "new-episodes",
                Title = "New episodes this week",
                Strapline = "On the air right now",
                Style = ShelfStyle.Landscape,
                Items = newEpisodes,
            });
        }

        for (var index = 0; index < CatalogRows.Length; index++)
        {
            var row = CatalogRows[index];
            var items = await catalogTasks[index];
            var visible = items
                .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
                .Take(20)
                .ToArray();
            if (visible.Length == 0)
            {
                continue;
            }

            shelves.Add(new HomeShelf
            {
                Key = row.Key,
                Title = row.Title,
                Strapline = row.Strapline,
                Style = row.Style,
                Items = visible,
            });
        }

        var hero = trending
            .Where(item => !string.IsNullOrWhiteSpace(item.BackdropPath))
            .Take(8)
            .ToArray();
        if (hero.Length == 0)
        {
            hero = shelves.SelectMany(shelf => shelf.Items)
                .Where(item => !string.IsNullOrWhiteSpace(item.BackdropPath))
                .Take(8)
                .ToArray();
        }

        if (hero.Length == 0 && shelves.Count == 0)
        {
            throw warnings.Select(warning => warning.Error).FirstOrDefault() switch
            {
                TmdbException error => error,
                { } error => new TmdbException(TmdbException.Describe(error), null, error),
                null => new TmdbException("Home could not be loaded."),
            };
        }

        return new HomeFeed
        {
            Hero = hero,
            Shelves = shelves,
            Warnings = warnings
                .Select(warning => $"{warning.Row}: {TmdbException.Describe(warning.Error)}")
                .Distinct(StringComparer.Ordinal)
                .ToArray(),
            LoadedAt = DateTimeOffset.UtcNow,
        };
    }

    private static async Task<IReadOnlyList<MediaItem>> LoadRowAsync(
        string label,
        Func<Task<IReadOnlyList<MediaItem>>> load,
        System.Collections.Concurrent.ConcurrentBag<(string Row, Exception Error)> warnings)
    {
        try
        {
            return await load();
        }
        catch (OperationCanceledException)
        {
            throw;
        }
        catch (Exception error)
        {
            // One row failing is a note, not a broken Home.
            warnings.Add((label, error));
            return [];
        }
    }
}
