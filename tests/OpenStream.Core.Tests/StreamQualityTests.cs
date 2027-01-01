using OpenStream.Core.Models;

namespace OpenStream.Core.Tests;

public sealed class StreamQualityTests
{
    [Theory]
    [InlineData("4K", 2160)]
    [InlineData("2160p", 2160)]
    [InlineData("1440p", 1440)]
    [InlineData("1080p", 1080)]
    [InlineData("FHD", 1080)]
    [InlineData("720p", 720)]
    [InlineData("HD", 720)]
    [InlineData("480p", 480)]
    [InlineData("CAM", 480)]
    [InlineData("English", 0)]
    [InlineData("", 0)]
    [InlineData(null, 0)]
    public void ParsesTheLabelsTheCatalogUses(string? label, int expected) =>
        Assert.Equal(expected, StreamQuality.ParseHeight(label));

    [Fact]
    public void BestStaysUnderTheCap()
    {
        var resolution = new StreamResolution
        {
            Sources =
            [
                Source(2160, "4K"),
                Source(1080, "1080p"),
                Source(720, "720p"),
            ],
        };

        Assert.Equal(1080, resolution.Ranked(1080)[0].Height);
        Assert.Equal(720, resolution.Ranked(900)[0].Height);
        Assert.Equal(2160, resolution.Ranked(0)[0].Height);
    }

    [Fact]
    public void BestFallsBackToWhatExistsWhenEverythingIsAboveTheCap()
    {
        var resolution = new StreamResolution
        {
            Sources = [Source(2160, "4K")],
        };

        Assert.Equal(2160, resolution.Ranked(1080)[0].Height);
    }

    [Fact]
    public void RankedKeepsEverySourceAndPutsTallerThanTheCapLast()
    {
        var resolution = new StreamResolution { Sources = [Source(2160, "4K"), Source(720, "720p"), Source(1440, "1440p"), Source(1080, "1080p")] };

        Assert.Equal([1080, 720, 1440, 2160], resolution.Ranked(1080).Select(source => source.Height));
    }

    private static StreamSource Source(int height, string label, bool isHls = false) => new()
    {
        Id = label,
        Url = "https://example.test/" + label,
        Height = height,
        QualityLabel = label,
        IsHls = isHls,
    };
}
