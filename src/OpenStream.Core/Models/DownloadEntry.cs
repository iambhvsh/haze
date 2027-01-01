using System.ComponentModel;
using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

public enum DownloadState
{
    Queued,
    Downloading,
    Paused,
    Completed,
    Failed,
}

/// <summary>One file kept on this PC. Downloads are device-wide, as on Android.</summary>
public sealed class DownloadEntry : INotifyPropertyChanged
{
    public event PropertyChangedEventHandler? PropertyChanged;

    /// <summary>Progress changes many times a second; the list redraws from here instead of rebuilding rows.</summary>
    public void NotifyAll() => PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(null));

    public string Id { get; set; } = Guid.NewGuid().ToString("N");

    public string Key { get; set; } = "";

    public MediaKind Kind { get; set; }

    public int TmdbId { get; set; }

    public int Season { get; set; }

    public int Episode { get; set; }

    public string Title { get; set; } = "";

    public string? EpisodeTitle { get; set; }

    public string? PosterPath { get; set; }

    public string? BackdropPath { get; set; }

    public string? ImdbId { get; set; }

    public int? Year { get; set; }

    public bool? IsAnime { get; set; }

    public string Url { get; set; } = "";

    public Dictionary<string, string> Headers { get; set; } = [];

    public string FilePath { get; set; } = "";

    public string? Error { get; set; }

    public long TotalBytes { get; set; }

    public long DownloadedBytes { get; set; }

    public DownloadState State { get; set; } = DownloadState.Queued;

    public DateTimeOffset CreatedAt { get; set; } = DateTimeOffset.UtcNow;

    public DateTimeOffset UpdatedAt { get; set; } = DateTimeOffset.UtcNow;

    [JsonIgnore]
    public bool IsActive => State is DownloadState.Queued or DownloadState.Downloading or DownloadState.Paused;

    [JsonIgnore]
    public double Fraction => TotalBytes > 0
        ? Math.Clamp((double)DownloadedBytes / TotalBytes, 0, 1)
        : 0;

    [JsonIgnore]
    public string SizeText => TotalBytes > 0
        ? $"{FormatBytes(DownloadedBytes)} of {FormatBytes(TotalBytes)}"
        : DownloadedBytes > 0 ? FormatBytes(DownloadedBytes) : "";

    [JsonIgnore]
    public string EpisodeLine => Kind == MediaKind.Tv && Season > 0
        ? string.IsNullOrWhiteSpace(EpisodeTitle)
            ? $"S{Season:00}E{Episode:00}"
            : $"S{Season:00}E{Episode:00}  \u00B7  {EpisodeTitle}"
        : "Movie";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath);

    [JsonIgnore]
    public bool ShowProgress => State is DownloadState.Downloading or DownloadState.Paused or DownloadState.Failed;

    [JsonIgnore]
    public string StateText => State switch
    {
        DownloadState.Queued => "Waiting to start",
        DownloadState.Downloading => TotalBytes > 0 ? SizeText : "Starting",
        DownloadState.Paused => "Paused  \u00B7  " + SizeText,
        DownloadState.Completed => "Ready offline  \u00B7  " + SizeText,
        DownloadState.Failed => string.IsNullOrWhiteSpace(Error) ? "Download failed" : Error,
        _ => "",
    };

    [JsonIgnore]
    public string ActionGlyph => State switch
    {
        DownloadState.Completed => "\uE768",
        DownloadState.Downloading => "\uE769",
        _ => "\uE72C",
    };

    [JsonIgnore]
    public string ActionLabel => State switch
    {
        DownloadState.Completed => "Play from this PC",
        DownloadState.Downloading => "Pause download",
        DownloadState.Queued => "Waiting to start",
        _ => "Resume download",
    };

    public static string FormatBytes(long bytes)
    {
        string[] units = ["B", "KB", "MB", "GB", "TB"];
        var value = (double)Math.Max(0, bytes);
        var unit = 0;
        while (value >= 1024 && unit < units.Length - 1)
        {
            value /= 1024;
            unit++;
        }

        return unit == 0
            ? $"{value:0} {units[unit]}"
            : $"{value:0.0} {units[unit]}";
    }
}
