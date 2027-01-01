using OpenStream.Core.Models;

namespace OpenStream.Pages;

/// <summary>An episode row with the listener's own progress laid over it.</summary>
public sealed class EpisodeCard
{
    public override string ToString() => $"Episode {Episode.EpisodeNumber}, {Episode.Name}";

    public EpisodeCard(Episode episode, WatchProgress? progress)
    {
        Episode = episode;
        Watched = progress?.IsFinished == true;
        HasProgress = progress is { IsFinished: false } && progress.PositionSeconds > 15;
        Progress = progress?.Fraction ?? 0;
    }

    public Episode Episode { get; }

    public bool Watched { get; }

    public bool HasProgress { get; }

    public double Progress { get; }

    public string NumberText => Episode.NumberText;

    public string Name => Episode.Name;

    public string Overview => Episode.Overview ?? "";

    public string? StillUrl => Episode.StillUrl;

    public bool IsUpcoming => Episode.AirDate is { } date && date > DateOnly.FromDateTime(DateTime.Today);

    public string RuntimeText => Episode.RuntimeText;

    public string AirDateText => Episode.AirDateText;
}
