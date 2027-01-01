using System.Text.RegularExpressions;

namespace OpenStream.Core.Services;

/// <summary>Language names as Settings shows them, and the codes files and services use.</summary>
public static partial class Languages
{
    // Name, ISO 639-1, ISO 639-2 codes with the one OpenSubtitles uses first.
    private static readonly (string Name, string Two, string[] Three)[] Known =
    [
        ("English", "en", ["eng"]), ("Arabic", "ar", ["ara"]), ("Chinese", "zh", ["chi", "zho"]),
        ("Czech", "cs", ["cze", "ces"]), ("Danish", "da", ["dan"]), ("Dutch", "nl", ["dut", "nld"]),
        ("Finnish", "fi", ["fin"]), ("French", "fr", ["fre", "fra"]), ("German", "de", ["ger", "deu"]),
        ("Greek", "el", ["gre", "ell"]), ("Hebrew", "he", ["heb"]), ("Hindi", "hi", ["hin"]),
        ("Hungarian", "hu", ["hun"]), ("Indonesian", "id", ["ind"]), ("Italian", "it", ["ita"]),
        ("Japanese", "ja", ["jpn"]), ("Korean", "ko", ["kor"]), ("Malay", "ms", ["may", "msa"]),
        ("Norwegian", "no", ["nor", "nob"]), ("Polish", "pl", ["pol"]), ("Portuguese", "pt", ["por", "pob"]),
        ("Romanian", "ro", ["rum", "ron"]), ("Russian", "ru", ["rus"]), ("Spanish", "es", ["spa"]),
        ("Swedish", "sv", ["swe"]), ("Tamil", "ta", ["tam"]), ("Telugu", "te", ["tel"]),
        ("Thai", "th", ["tha"]), ("Turkish", "tr", ["tur"]), ("Ukrainian", "uk", ["ukr"]),
        ("Vietnamese", "vi", ["vie"]),
    ];

    /// <summary>"eng", "en-US" and "English" all become "English". Anything unknown comes back as it was.</summary>
    public static string? Name(string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return null;
        }

        var text = value.Trim();
        var code = text.Split('-', '_')[0];
        foreach (var (name, two, three) in Known)
        {
            if (text.StartsWith(name, StringComparison.OrdinalIgnoreCase) ||
                code.Equals(two, StringComparison.OrdinalIgnoreCase) ||
                three.Contains(code, StringComparer.OrdinalIgnoreCase))
            {
                return name;
            }
        }

        return text;
    }

    [GeneratedRegex(@"(?<![\p{L}])(\p{L}{4,})(?![\p{L}])(?!\s*-?\s*e?sub)", RegexOptions.IgnoreCase | RegexOptions.CultureInvariant)]
    private static partial Regex Word();

    /// <summary>The languages a file name says it has sound in, as in "[Hindi DDP 2.0 + English 5.1]".
    /// The film's own title is left out, or The Italian Job would always be in Italian.</summary>
    public static IReadOnlyList<string> Mentioned(string text, string title)
    {
        if (!string.IsNullOrWhiteSpace(title))
        {
            text = text.Replace(title, " ", StringComparison.OrdinalIgnoreCase)
                .Replace(title.Replace(' ', '.'), " ", StringComparison.OrdinalIgnoreCase);
        }

        return Word().Matches(text)
            .Select(match => Known.FirstOrDefault(item => item.Name.Equals(match.Value, StringComparison.OrdinalIgnoreCase)).Name)
            .OfType<string>()
            .Distinct()
            .ToArray();
    }

    public static bool Same(string? left, string? right) =>
        Name(left) is { } a && Name(right) is { } b && a.Equals(b, StringComparison.OrdinalIgnoreCase);

    /// <summary>The list mpv takes for a preferred track, for example "en,eng".</summary>
    public static string MpvList(string? name)
    {
        var match = Known.FirstOrDefault(item => item.Name.Equals(Name(name), StringComparison.OrdinalIgnoreCase));
        return match.Two is null ? "" : string.Join(',', match.Three.Prepend(match.Two));
    }

    public static string? OpenSubtitlesId(string? name) =>
        Known.FirstOrDefault(item => item.Name.Equals(Name(name), StringComparison.OrdinalIgnoreCase)).Three?[0];
}
