using System.Text.RegularExpressions;

namespace OpenStream.Core.Models;

/// <summary>What a provider needs to find one playable thing.</summary>
public sealed record MediaIdentity
{
    public int TmdbId { get; init; }

    public MediaKind Kind { get; init; } = MediaKind.Tv;

    public string Title { get; init; } = "";

    public string? OriginalTitle { get; init; }

    public int? Year { get; init; }

    public int Season { get; init; } = 1;

    public int Episode { get; init; } = 1;

    public string? ImdbId { get; init; }

    /// <summary>True when TMDB lists the title as animation. Null when the caller did not
    /// say (a resume from history, for example), in which case anime engines may try.</summary>
    public bool? IsAnime { get; init; }

    public string TmdbType => Kind.Slug();

    public string Key => MediaKey.Of(Kind, TmdbId, Season, Episode);
}

public sealed record SubtitleTrack
{
    public string Url { get; init; } = "";

    public string Label { get; init; } = "Subtitle";

    public string? Language { get; init; }

    public IReadOnlyDictionary<string, string> Headers { get; init; } = new Dictionary<string, string>();
}

/// <summary>One playable URL and everything needed to label it in the player.</summary>
public sealed record StreamSource
{
    public string Id { get; init; } = "";

    public string ProviderId { get; init; } = "";

    public string ProviderName { get; init; } = "";

    public string Name { get; init; } = "";

    public string Url { get; init; } = "";

    public int Height { get; init; }

    public string QualityLabel { get; init; } = "";

    /// <summary>The language the source itself advertises (usually only known for one lane).</summary>
    public string? AudioLanguage { get; init; }

    /// <summary>Every language the source says it has sound in. Empty when it does not say.</summary>
    public IReadOnlyList<string> AudioLanguages { get; init; } = [];

    public bool Speaks(string? language) => AudioLanguages.Any(item => Services.Languages.Same(item, language));

    public bool IsHls { get; init; }

    public bool IsDownloadable { get; init; }

    public IReadOnlyDictionary<string, string> Headers { get; init; } = new Dictionary<string, string>();

    public IReadOnlyList<SubtitleTrack> Subtitles { get; init; } = [];
}

public sealed record StreamFailure(string ProviderId, string ProviderName, string Message);

public sealed record StreamResolution
{
    public IReadOnlyList<StreamSource> Sources { get; init; } = [];

    public IReadOnlyList<StreamFailure> Failures { get; init; } = [];

    /// <summary>The sources that have not answered yet.</summary>
    public IReadOnlyList<string> Waiting { get; init; } = [];

    /// <summary>The source to use first. HdHub's files hold every language in one file, so the
    /// sound can be switched without loading anything. For anime, Anikoto starts much sooner and
    /// has the original and the dub.</summary>
    public static string FirstFor(bool? isAnime) => isAnime == true ? "anikoto" : "hdhub";

    public bool HasSources => Sources.Count > 0;

    /// <summary>Every source in the order the player should try them. Sources at or under the
    /// quality cap come first; among those, one in the wrong language goes last, then the source
    /// named by <paramref name="first"/> wins, then the preferred language, then the taller picture. Sources over the cap stay at the end, shortest first, as a last resort.</summary>
    public IReadOnlyList<StreamSource> Ranked(int capHeight, string? preferredAudioLanguage = null, string? first = null)
    {
        var preferred = preferredAudioLanguage?.Trim() ?? "";
        bool Fits(StreamSource source) => capHeight <= 0 || source.Height <= capHeight;

        return Sources
            .OrderByDescending(Fits)
            .ThenByDescending(source => AudioRank(source, preferred) > 0)
            .ThenByDescending(source => first is not null && source.ProviderId.Equals(first, StringComparison.OrdinalIgnoreCase))
            .ThenByDescending(source => AudioRank(source, preferred))
            .ThenByDescending(source => Fits(source) ? source.Height : -source.Height)
            .ToArray();
    }

    /// <summary>The wanted language, then a source that does not say, then one known to be in
    /// another language.</summary>
    private static int AudioRank(StreamSource source, string preferred) =>
        preferred.Length == 0 || source.AudioLanguages.Count == 0 ? 1 : source.Speaks(preferred) ? 2 : 0;
}

public static partial class StreamQuality
{
    [GeneratedRegex(@"(\d{3,4})\s*[pP]?", RegexOptions.CultureInvariant)]
    private static partial Regex ResolutionPattern();

    public static int ParseHeight(string? quality)
    {
        if (string.IsNullOrWhiteSpace(quality))
        {
            return 0;
        }

        var value = quality.Trim();
        if (value.Contains("4k", StringComparison.OrdinalIgnoreCase) ||
            value.Contains("2160", StringComparison.OrdinalIgnoreCase))
        {
            return 2160;
        }

        if (value.Contains("1440", StringComparison.OrdinalIgnoreCase) ||
            value.Contains("2k", StringComparison.OrdinalIgnoreCase))
        {
            return 1440;
        }

        if (value.Contains("fhd", StringComparison.OrdinalIgnoreCase))
        {
            return 1080;
        }

        var match = ResolutionPattern().Match(value);
        if (match.Success && int.TryParse(match.Groups[1].Value, out var height) && height >= 240)
        {
            return height switch
            {
                >= 2000 => 2160,
                >= 1400 => 1440,
                >= 1000 => 1080,
                >= 700 => 720,
                >= 480 => 480,
                _ => 360,
            };
        }

        if (value.Contains("hd", StringComparison.OrdinalIgnoreCase))
        {
            return 720;
        }

        if (value.Contains("sd", StringComparison.OrdinalIgnoreCase) ||
            value.Contains("cam", StringComparison.OrdinalIgnoreCase))
        {
            return 480;
        }

        return 0;
    }

    public static string Label(int height) => height switch
    {
        >= 2160 => "4K",
        >= 1440 => "1440p",
        >= 1080 => "1080p",
        >= 720 => "720p",
        >= 480 => "480p",
        >= 360 => "360p",
        _ => "Auto",
    };
}
