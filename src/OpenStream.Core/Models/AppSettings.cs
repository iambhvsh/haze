namespace OpenStream.Core.Models;

public enum AppTheme
{
    System,
    Light,
    Dark,
}

/// <summary>Everything the listener can change, in one JSON file.</summary>
public sealed class AppSettings
{
    public AppTheme Theme { get; set; } = AppTheme.System;

    /// <summary>TMDB language, for example en-US. Changing it refreshes the visible pages.</summary>
    public string Language { get; set; } = "en-US";

    /// <summary>TMDB watch region, for example US. Empty means the system's region.</summary>
    public string Region { get; set; } = "";

    /// <summary>Home, Browse, Search, Watch Later, History or Downloads.</summary>
    public string StartPage { get; set; } = "Home";

    public bool AutoplayNext { get; set; } = true;

    public bool SaveHistory { get; set; } = true;

    public bool ShowContinueWatching { get; set; } = true;

    /// <summary>0 means no cap. 1080 is the default, as on Android.</summary>
    public int StreamQualityCap { get; set; } = 1080;

    public string PreferredSubtitleLanguage { get; set; } = "English";

    /// <summary>The audio language the player picks when a stream offers more than one. Empty
    /// means keep whatever the stream selects.</summary>
    public string PreferredAudioLanguage { get; set; } = "English";

    /// <summary>The same for anime, where many people want the original even though they watch
    /// everything else in their own language. Empty follows the choice above.</summary>
    public string AnimeAudioLanguage { get; set; } = "";

    public string AudioFor(bool? isAnime) =>
        isAnime == true && AnimeAudioLanguage.Length > 0 ? AnimeAudioLanguage : PreferredAudioLanguage;

    public double Volume { get; set; } = 100;

    /// <summary>Extra loudness for quiet films, 100 to 300 percent.</summary>
    public int VolumeBoost { get; set; } = 100;

    public bool Muted { get; set; }

    /// <summary>How long TMDB answers stay fresh in memory, in hours.</summary>
    public int MetadataCacheHours { get; set; } = 6;

    /// <summary>Sources turned off in Settings. The catalog still lists them.</summary>
    public List<string> DisabledSources { get; set; } = [];

    /// <summary>Optional sources the user turned on.</summary>
    public List<string> EnabledSources { get; set; } = [];

    /// <summary>Stremio add-ons added by address.</summary>
    public List<CustomAddon> CustomAddons { get; set; } = [];

    /// <summary>Show subtitles in the preferred language as soon as a film starts. They also
    /// come on by themselves when the sound is in another language.</summary>
    public bool SubtitlesOn { get; set; }

    public double SubtitleScale { get; set; } = 1;

    /// <summary>Show a Skip button over intros, recaps and credits.</summary>
    public bool ShowSkipButton { get; set; } = true;

    /// <summary>Decode on the graphics card. Off is for a driver that shows a broken picture.</summary>
    public bool HardwareDecoding { get; set; } = true;

    /// <summary>Who finds the address of each site.</summary>
    public DnsProvider Dns { get; set; } = DnsProvider.AdGuard;

    public AppSettings Clone() => new()
    {
        Theme = Theme,
        Language = Language,
        Region = Region,
        StartPage = StartPage,
        AutoplayNext = AutoplayNext,
        SaveHistory = SaveHistory,
        ShowContinueWatching = ShowContinueWatching,
        StreamQualityCap = StreamQualityCap,
        PreferredSubtitleLanguage = PreferredSubtitleLanguage,
        PreferredAudioLanguage = PreferredAudioLanguage,
        AnimeAudioLanguage = AnimeAudioLanguage,
        Volume = Volume,
        VolumeBoost = VolumeBoost,
        Muted = Muted,
        MetadataCacheHours = MetadataCacheHours,
        DisabledSources = [.. DisabledSources],
        EnabledSources = [.. EnabledSources],
        CustomAddons = [.. CustomAddons],
        SubtitlesOn = SubtitlesOn,
        SubtitleScale = SubtitleScale,
        ShowSkipButton = ShowSkipButton,
        HardwareDecoding = HardwareDecoding,
        Dns = Dns,
    };
}

public sealed record CustomAddon(string Id, string Name, string Url);
