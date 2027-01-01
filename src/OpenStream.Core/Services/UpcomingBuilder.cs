using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

public sealed record UpcomingItem(MediaItem Media, int? Season, int? Episode, string? EpisodeName, DateOnly Date);

public sealed record UpcomingSchedule(IReadOnlyList<UpcomingItem> Items, int Followed, int Failed);

/// <summary>What is coming from Watch Later and the series being watched. TMDB gives a day and no
/// time, so the schedule stops at the day.</summary>
public sealed class UpcomingBuilder
{
    private readonly TmdbClient _tmdb;
    private readonly LibraryStore _library;

    public UpcomingBuilder(TmdbClient tmdb, LibraryStore library)
    {
        _tmdb = tmdb;
        _library = library;
    }

    public async Task<UpcomingSchedule> LoadAsync(DateOnly today, CancellationToken cancellation = default)
    {
        var followed = _library.Followed.Take(60).ToArray();
        using var gate = new SemaphoreSlim(6);
        var answers = await Task.WhenAll(followed.Select(async title =>
        {
            await gate.WaitAsync(cancellation);
            try
            {
                var details = await _tmdb.GetDetailsAsync(title.Kind, title.TmdbId, cancellation);
                return title.Kind == MediaKind.Movie ? Film(details, today) : await SeriesAsync(details, today, cancellation);
            }
            catch (Exception) when (!cancellation.IsCancellationRequested)
            {
                return null;
            }
            finally
            {
                gate.Release();
            }
        }));

        var failed = answers.Count(items => items is null);
        if (failed > 0 && failed == followed.Length)
        {
            throw new TmdbException("TMDB did not answer for any of your titles.");
        }

        return new UpcomingSchedule(
            answers.OfType<IReadOnlyList<UpcomingItem>>().SelectMany(items => items)
                .OrderBy(item => item.Date)
                .ThenBy(item => item.Media.Title, StringComparer.CurrentCulture)
                .ThenBy(item => item.Episode)
                .ToArray(),
            followed.Length,
            failed);
    }

    private static IReadOnlyList<UpcomingItem> Film(MediaDetails details, DateOnly today) =>
        details.AirDate is { } date && date >= today.AddDays(-7) && date <= today.AddDays(365)
            ? [new UpcomingItem(details.ToItem(), null, null, null, date)]
            : [];

    private async Task<IReadOnlyList<UpcomingItem>> SeriesAsync(
        MediaDetails details,
        DateOnly today,
        CancellationToken cancellation)
    {
        var first = today.AddDays(-7);
        var last = today.AddDays(60);
        var known = new[] { details.LastEpisode, details.NextEpisode }
            .OfType<Episode>()
            .Where(episode => episode.AirDate >= first && episode.AirDate <= last)
            .ToArray();
        var episodes = new List<Episode>(known);
        foreach (var season in known.Select(episode => episode.SeasonNumber).Distinct())
        {
            // The season list adds whatever comes after the next episode.
            episodes.AddRange((await _tmdb.GetSeasonAsync(details.Id, season, cancellation)).Episodes);
        }

        return episodes
            .Where(episode => episode.AirDate >= first && episode.AirDate <= last)
            .DistinctBy(episode => (episode.SeasonNumber, episode.EpisodeNumber))
            .Where(episode => !_library.IsWatched(MediaKind.Tv, details.Id, episode.SeasonNumber, episode.EpisodeNumber))
            .Select(episode => new UpcomingItem(
                details.ToItem(), episode.SeasonNumber, episode.EpisodeNumber, episode.Name, episode.AirDate!.Value))
            .ToArray();
    }
}
