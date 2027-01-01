using System.IO.Compression;
using System.Net;
using System.Text;
using System.Text.Json;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// Finds subtitles on OpenSubtitles and brings any subtitle file to disk as UTF-8 text.
/// The search uses the same keyless address Android does. It still works but is no longer
/// documented, so every failure is an empty list.
/// </summary>
public sealed class SubtitleService : IDisposable
{
    private const string BaseUrl = "https://rest.opensubtitles.org/search/";
    private const string SearchAgent = "TemporaryUserAgent";
    private const int MaxBytes = 12 * 1024 * 1024;

    private readonly HttpClient _http = new(new SocketsHttpHandler
    {
        AutomaticDecompression = DecompressionMethods.All,
        PooledConnectionLifetime = TimeSpan.FromMinutes(10),
        ConnectCallback = Network.ConnectAsync,
    })
    {
        Timeout = TimeSpan.FromSeconds(15),
        MaxResponseContentBufferSize = MaxBytes,
    };

    static SubtitleService() => Encoding.RegisterProvider(CodePagesEncodingProvider.Instance);

    public async Task<IReadOnlyList<SubtitleTrack>> SearchAsync(
        MediaIdentity identity,
        string language,
        CancellationToken cancellation)
    {
        if (identity.ImdbId is not { } imdb ||
            !long.TryParse(imdb.Replace("tt", "", StringComparison.OrdinalIgnoreCase), out var number) ||
            Languages.OpenSubtitlesId(language) is not { } languageId)
        {
            return [];
        }

        // The parts have to be in alphabetical order or the service refuses the search.
        var path = identity.Kind == MediaKind.Movie
            ? $"imdbid-{number}/sublanguageid-{languageId}"
            : $"episode-{identity.Episode}/imdbid-{number}/season-{identity.Season}/sublanguageid-{languageId}";

        try
        {
            using var request = new HttpRequestMessage(HttpMethod.Get, BaseUrl + path);
            request.Headers.TryAddWithoutValidation("User-Agent", SearchAgent);
            request.Headers.TryAddWithoutValidation("X-User-Agent", SearchAgent);
            using var response = await _http.SendAsync(request, cancellation);
            if (!response.IsSuccessStatusCode)
            {
                return [];
            }

            using var document = JsonDocument.Parse(await response.Content.ReadAsStringAsync(cancellation));
            return Parse(document.RootElement, language);
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
            throw;
        }
        catch (Exception error) when (error is HttpRequestException or JsonException or OperationCanceledException)
        {
            return [];
        }
    }

    private static IReadOnlyList<SubtitleTrack> Parse(JsonElement root, string language)
    {
        if (root.ValueKind != JsonValueKind.Array)
        {
            return [];
        }

        return root.EnumerateArray()
            .Where(item => Text(item, "SubFormat")?.ToLowerInvariant() is "srt" or "vtt" or "ass" or "ssa" &&
                           Text(item, "SubDownloadLink")?.StartsWith("http", StringComparison.OrdinalIgnoreCase) == true)
            .OrderByDescending(item => int.TryParse(Text(item, "SubDownloadsCnt"), out var count) ? count : 0)
            .Take(12)
            .Select(item => new SubtitleTrack
            {
                Url = Text(item, "SubDownloadLink")!,
                Language = language,
                Label = (Text(item, "MovieReleaseName")?.Trim() is { Length: > 0 } release ? release : language) +
                        (Text(item, "SubHearingImpaired") == "1" ? " (SDH)" : ""),
            })
            .ToArray();

        static string? Text(JsonElement item, string name) =>
            item.TryGetProperty(name, out var value) && value.ValueKind == JsonValueKind.String ? value.GetString() : null;
    }

    /// <summary>Downloads one subtitle, unpacks it, and returns the path of a UTF-8 copy.</summary>
    public async Task<string?> FetchAsync(SubtitleTrack track, CancellationToken cancellation)
    {
        if (!Uri.TryCreate(track.Url, UriKind.Absolute, out var uri) ||
            (uri.Scheme != Uri.UriSchemeHttp && uri.Scheme != Uri.UriSchemeHttps))
        {
            return null;
        }

        try
        {
            using var request = new HttpRequestMessage(HttpMethod.Get, uri);
            foreach (var header in track.Headers)
            {
                request.Headers.TryAddWithoutValidation(header.Key, header.Value);
            }

            using var response = await _http.SendAsync(request, cancellation);
            if (!response.IsSuccessStatusCode)
            {
                return null;
            }

            var text = Decode(Unpack(await response.Content.ReadAsByteArrayAsync(cancellation)), track.Language);
            var trimmed = text.TrimStart('\uFEFF', ' ', '\t', '\r', '\n');
            if (trimmed.Length == 0 || trimmed.StartsWith('<'))
            {
                return null;
            }

            var extension = trimmed.StartsWith("WEBVTT", StringComparison.Ordinal) ? ".vtt"
                : trimmed.StartsWith("[Script Info]", StringComparison.OrdinalIgnoreCase) ? ".ass"
                : ".srt";
            Directory.CreateDirectory(DataPaths.SubtitlesFolder);
            var path = Path.Combine(DataPaths.SubtitlesFolder, Guid.NewGuid().ToString("N") + extension);
            await File.WriteAllTextAsync(path, trimmed, new UTF8Encoding(false), cancellation);
            return path;
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
            throw;
        }
        catch (Exception error) when (error is HttpRequestException or IOException or InvalidDataException
                                          or OperationCanceledException or UnauthorizedAccessException)
        {
            return null;
        }
    }

    /// <summary>Subtitle copies are only needed while the film plays.</summary>
    public static void ClearTemporaryFiles()
    {
        try
        {
            if (Directory.Exists(DataPaths.SubtitlesFolder))
            {
                foreach (var file in Directory.EnumerateFiles(DataPaths.SubtitlesFolder))
                {
                    File.Delete(file);
                }
            }
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
        }
    }

    public static byte[] Unpack(byte[] bytes)
    {
        if (bytes.Length > 2 && bytes[0] == 0x1F && bytes[1] == 0x8B)
        {
            using var gzip = new GZipStream(new MemoryStream(bytes), CompressionMode.Decompress);
            return ReadLimited(gzip);
        }

        if (bytes.Length > 4 && bytes[0] == 'P' && bytes[1] == 'K')
        {
            using var zip = new ZipArchive(new MemoryStream(bytes));
            var entry = zip.Entries.FirstOrDefault(item =>
                Path.GetExtension(item.FullName).ToLowerInvariant() is ".srt" or ".vtt" or ".ass" or ".ssa");
            if (entry is null)
            {
                return [];
            }

            using var content = entry.Open();
            return ReadLimited(content);
        }

        return bytes;
    }

    /// <summary>A small archive can unpack to gigabytes, so the size is checked while reading.</summary>
    private static byte[] ReadLimited(Stream stream)
    {
        using var output = new MemoryStream();
        var buffer = new byte[64 * 1024];
        int read;
        while ((read = stream.Read(buffer)) > 0)
        {
            output.Write(buffer, 0, read);
            if (output.Length > MaxBytes)
            {
                throw new InvalidDataException("The subtitle file is too large.");
            }
        }

        return output.ToArray();
    }

    /// <summary>A byte order mark, else valid UTF-8, else the usual Windows code page for the language.</summary>
    public static string Decode(byte[] bytes, string? language)
    {
        if (bytes.Length >= 2 && ((bytes[0] == 0xFF && bytes[1] == 0xFE) || (bytes[0] == 0xFE && bytes[1] == 0xFF)))
        {
            return (bytes[0] == 0xFF ? Encoding.Unicode : Encoding.BigEndianUnicode).GetString(bytes);
        }

        try
        {
            return new UTF8Encoding(false, throwOnInvalidBytes: true).GetString(bytes);
        }
        catch (DecoderFallbackException)
        {
            var page = Languages.Name(language) switch
            {
                "Turkish" => 1254,
                "Russian" or "Ukrainian" => 1251,
                "Greek" => 1253,
                "Hebrew" => 1255,
                "Arabic" => 1256,
                "Vietnamese" => 1258,
                "Polish" or "Czech" or "Hungarian" or "Romanian" => 1250,
                "Thai" => 874,
                "Japanese" => 932,
                "Chinese" => 936,
                "Korean" => 949,
                _ => 1252,
            };
            return Encoding.GetEncoding(page).GetString(bytes);
        }
    }

    public void Dispose() => _http.Dispose();
}
