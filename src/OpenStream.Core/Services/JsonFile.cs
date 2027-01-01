using System.Text.Json;
using System.Text.Json.Serialization;

namespace OpenStream.Core.Services;

/// <summary>JSON that survives a half-written file and never takes the app down with it.</summary>
public static class JsonFile
{
    public static JsonSerializerOptions Api { get; } = new(JsonSerializerDefaults.Web)
    {
        PropertyNamingPolicy = JsonNamingPolicy.SnakeCaseLower,
        PropertyNameCaseInsensitive = true,
        NumberHandling = JsonNumberHandling.AllowReadingFromString,
        Converters = { new JsonStringEnumConverter() },
    };

    /// <summary>The source catalog uses camelCase, unlike TMDB's snake_case.</summary>
    public static JsonSerializerOptions Catalog { get; } = new(JsonSerializerDefaults.Web)
    {
        PropertyNameCaseInsensitive = true,
        AllowTrailingCommas = true,
        ReadCommentHandling = JsonCommentHandling.Skip,
        Converters = { new JsonStringEnumConverter() },
    };

    public static JsonSerializerOptions Stored { get; } = new(JsonSerializerDefaults.Web)
    {
        PropertyNamingPolicy = JsonNamingPolicy.CamelCase,
        PropertyNameCaseInsensitive = true,
        WriteIndented = true,
        AllowTrailingCommas = true,
        ReadCommentHandling = JsonCommentHandling.Skip,
        Converters = { new JsonStringEnumConverter() },
    };

    public static T Load<T>(string path, Func<T> fallback)
    {
        try
        {
            if (!File.Exists(path))
            {
                return fallback();
            }

            var text = File.ReadAllText(path);
            if (string.IsNullOrWhiteSpace(text))
            {
                return fallback();
            }

            return JsonSerializer.Deserialize<T>(text, Stored) ?? fallback();
        }
        catch (JsonException)
        {
            Quarantine(path);
            return fallback();
        }
        catch (IOException)
        {
            return fallback();
        }
        catch (UnauthorizedAccessException)
        {
            return fallback();
        }
    }

    public static void Save<T>(string path, T value)
    {
        try
        {
            var folder = Path.GetDirectoryName(path);
            if (!string.IsNullOrEmpty(folder))
            {
                Directory.CreateDirectory(folder);
            }

            var temporary = path + ".tmp";
            File.WriteAllText(temporary, JsonSerializer.Serialize(value, Stored));
            File.Move(temporary, path, true);
        }
        catch (IOException)
        {
            // Local state is best effort; a failed write must not stop playback.
        }
        catch (UnauthorizedAccessException)
        {
        }
    }

    public static T? LoadApi<T>(string text) =>
        JsonSerializer.Deserialize<T>(text, Api);

    private static void Quarantine(string path)
    {
        try
        {
            var target = path + ".corrupt-" + DateTime.Now.ToString("yyyyMMdd-HHmmss");
            File.Move(path, target, true);
        }
        catch (Exception)
        {
        }
    }
}
