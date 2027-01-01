using System.Globalization;
using OpenStream.Core.Models;

namespace OpenStream.Core.Tests;

public sealed class ModelTests
{
    [Fact]
    public void MediaKeyCarriesTheKindAndEpisode()
    {
        Assert.Equal("movie:12", MediaKey.Of(MediaKind.Movie, 12));
        Assert.Equal("tv:12:2:5", MediaKey.Of(MediaKind.Tv, 12, 2, 5));
    }

    [Fact]
    public void MediaItemFormatsItsMetaLine()
    {
        var item = new MediaItem
        {
            Id = 1,
            Kind = MediaKind.Movie,
            Title = "A Film",
            AirDate = new DateOnly(2024, 5, 1),
            VoteAverage = 7.25,
        };

        Assert.Equal("7.3", item.RatingText);
        Assert.Equal("2024", item.YearText);
        Assert.Contains("Movie", item.MetaLine);
        Assert.Contains("7.3", item.MetaLine);
    }

    [Fact]
    public void ProgressIsOnlyFinishedNearTheEndOrWhenMarked()
    {
        var progress = new WatchProgress { DurationSeconds = 100, PositionSeconds = 50 };
        Assert.False(progress.IsFinished);
        Assert.Equal(0.5, progress.Fraction);

        progress.PositionSeconds = 95;
        Assert.True(progress.IsFinished);

        progress.PositionSeconds = 10;
        progress.Completed = true;
        Assert.True(progress.IsFinished);
    }

    [Fact]
    public void DownloadSizesStayReadable()
    {
        Assert.Equal("0 B", DownloadEntry.FormatBytes(0));
        Assert.Equal("1.0 KB", DownloadEntry.FormatBytes(1024));
        Assert.Equal("1.5 MB", DownloadEntry.FormatBytes(1024L * 1024 + 524288));
    }

    [Fact]
    public void SavedTitleBridgesBackToAMediaItem()
    {
        var saved = new SavedTitle
        {
            Key = "tv:7",
            Kind = MediaKind.Tv,
            TmdbId = 7,
            Title = "A Show",
            Year = 2022,
            VoteAverage = 8,
        };

        var item = saved.ToItem();

        Assert.Equal("tv:7", item.Key);
        Assert.Equal(2022, item.Year);
        Assert.Equal("A Show", item.Title);
    }
}
