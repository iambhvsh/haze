using System.Text;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class StreamProbeTests
{
    [Theory]
    [InlineData("<html><head>", "text/html", StreamHealth.Dead)]
    [InlineData("\n<!DOCTYPE html>", "application/octet-stream", StreamHealth.Dead)]
    [InlineData("{\"error\":\"expired\"}", "application/json", StreamHealth.Dead)]
    [InlineData("", null, StreamHealth.Dead)]
    [InlineData("#EXTM3U\n#EXT-X-VERSION:3", "text/html", StreamHealth.Playable)]
    [InlineData("<?xml version=\"1.0\"?><MPD>", "application/dash+xml", StreamHealth.Playable)]
    [InlineData("\u001aE matroska", "application/octet-stream", StreamHealth.Playable)]
    public void TellsAVideoFromAPage(string head, string? type, StreamHealth expected) =>
        Assert.Equal(expected, StreamProbe.Classify(Encoding.UTF8.GetBytes(head), type));

    [Fact]
    public void ChaptersBecomeSkipSegments()
    {
        var segments = SkipTimes.FromChapters([("Prologue", 0), ("Opening", 60), ("Part A", 150), ("Ending", 1300)], 1390);

        Assert.Equal([new SkipSegment("Skip intro", 60, 150), new SkipSegment("Skip credits", 1300, 1390)], segments);
    }

    [Fact]
    public void SubtitlesInAnOldCodePageAreReadByLanguage()
    {
        Assert.Equal("ğış", SubtitleService.Decode([0xF0, 0xFD, 0xFE], "Turkish"));
        Assert.Equal("é", SubtitleService.Decode([0xC3, 0xA9], "Turkish"));
    }
}
