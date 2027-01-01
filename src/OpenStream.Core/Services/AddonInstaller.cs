using System.Text.Json;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>Turns a pasted Stremio add-on address into a source, after checking that it is one.</summary>
public static class AddonInstaller
{
    public static async Task<CustomAddon> ReadAsync(string address, CancellationToken cancellation = default)
    {
        var baseUrl = Normalize(address) ?? throw new InvalidOperationException("That is not a web address.");
        using var http = new HttpClient(new SocketsHttpHandler { ConnectCallback = Network.ConnectAsync })
        {
            Timeout = TimeSpan.FromSeconds(15),
            MaxResponseContentBufferSize = 2 * 1024 * 1024,
        };
        try
        {
            using var document = JsonDocument.Parse(await http.GetStringAsync(baseUrl + "/manifest.json", cancellation));
            var root = document.RootElement;
            var name = root.TryGetProperty("name", out var value) ? value.GetString() : null;
            if (!HasStreams(root))
            {
                throw new InvalidOperationException("That add-on doesn't have anything to watch.");
            }

            return new CustomAddon(
                "custom-" + Guid.NewGuid().ToString("N")[..8],
                string.IsNullOrWhiteSpace(name) ? new Uri(baseUrl).Host : name.Trim(),
                baseUrl);
        }
        catch (Exception error) when (error is HttpRequestException or JsonException or OperationCanceledException)
        {
            throw new InvalidOperationException("No add-on answered at that address.", error);
        }
    }

    public static string? Normalize(string address)
    {
        var text = address.Trim();
        if (text.StartsWith("stremio://", StringComparison.OrdinalIgnoreCase))
        {
            text = "https://" + text["stremio://".Length..];
        }

        if (!Uri.TryCreate(text, UriKind.Absolute, out var uri) || uri.Scheme is not ("http" or "https"))
        {
            return null;
        }

        var end = text.IndexOf("/manifest.json", StringComparison.OrdinalIgnoreCase);
        return (end >= 0 ? text[..end] : text).TrimEnd('/');
    }

    private static bool HasStreams(JsonElement root) =>
        root.TryGetProperty("resources", out var resources) && resources.ValueKind == JsonValueKind.Array &&
        resources.EnumerateArray().Any(item =>
            (item.ValueKind == JsonValueKind.String && item.GetString() == "stream") ||
            (item.ValueKind == JsonValueKind.Object && item.TryGetProperty("name", out var name) && name.GetString() == "stream"));
}
