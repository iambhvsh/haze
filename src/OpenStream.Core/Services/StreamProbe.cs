using System.Collections.Concurrent;
using System.Net;
using System.Net.Http.Headers;
using System.Text;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

public enum StreamHealth
{
    /// <summary>The first bytes look like video or a playlist.</summary>
    Playable,

    /// <summary>An error status, an empty answer, or a web page where a video should be.</summary>
    Dead,

    /// <summary>No clear answer in time. Worth trying after everything that is playable.</summary>
    Unknown,
}

/// <summary>
/// Reads the first bytes of a link to learn whether it is a video. Add-ons often return links
/// that now lead to a web page or an error, and the player should never be handed one.
/// </summary>
public sealed class StreamProbe
{
    private static readonly TimeSpan Timeout = TimeSpan.FromSeconds(7);
    private static readonly TimeSpan DeadFor = TimeSpan.FromMinutes(10);

    private readonly HttpClient _http;
    private readonly ConcurrentDictionary<string, DateTimeOffset> _dead = new(StringComparer.Ordinal);

    public StreamProbe(HttpClient http)
    {
        _http = http;
    }

    public void MarkDead(StreamSource source) => _dead[source.Url] = DateTimeOffset.UtcNow;

    public bool IsKnownDead(StreamSource source) =>
        _dead.TryGetValue(source.Url, out var since) && DateTimeOffset.UtcNow - since < DeadFor;

    public void Forget() => _dead.Clear();

    public async Task<StreamHealth> CheckAsync(StreamSource source, CancellationToken cancellation)
    {
        if (IsKnownDead(source))
        {
            return StreamHealth.Dead;
        }

        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
        timeout.CancelAfter(Timeout);
        try
        {
            using var request = new HttpRequestMessage(HttpMethod.Get, source.Url);
            foreach (var header in source.Headers)
            {
                request.Headers.TryAddWithoutValidation(header.Key, header.Value);
            }

            request.Headers.Range = new RangeHeaderValue(0, 1023);
            using var response = await _http.SendAsync(request, HttpCompletionOption.ResponseHeadersRead, timeout.Token);
            if (!response.IsSuccessStatusCode)
            {
                // Busy is not the same as gone.
                if (response.StatusCode is HttpStatusCode.TooManyRequests or HttpStatusCode.ServiceUnavailable)
                {
                    return StreamHealth.Unknown;
                }

                MarkDead(source);
                return StreamHealth.Dead;
            }

            await using var body = await response.Content.ReadAsStreamAsync(timeout.Token);
            var buffer = new byte[1024];
            var length = await body.ReadAtLeastAsync(buffer, buffer.Length, throwOnEndOfStream: false, timeout.Token);
            var health = Classify(buffer.AsSpan(0, length), response.Content.Headers.ContentType?.MediaType);
            if (health == StreamHealth.Dead)
            {
                MarkDead(source);
            }

            return health;
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
            throw;
        }
        catch (Exception error) when (error is OperationCanceledException or HttpRequestException or IOException
                                          or InvalidOperationException or UriFormatException or NotSupportedException)
        {
            return StreamHealth.Unknown;
        }
    }

    public static StreamHealth Classify(ReadOnlySpan<byte> head, string? mediaType)
    {
        if (head.IsEmpty)
        {
            return StreamHealth.Dead;
        }

        var text = Encoding.UTF8.GetString(head).TrimStart('\uFEFF', ' ', '\t', '\r', '\n');
        if (text.StartsWith("#EXTM3U", StringComparison.Ordinal))
        {
            return StreamHealth.Playable;
        }

        // A DASH manifest is XML, so it has to be told apart from a page.
        if (text.StartsWith('<'))
        {
            return text.Contains("<MPD", StringComparison.Ordinal) ? StreamHealth.Playable : StreamHealth.Dead;
        }

        if (text.StartsWith('{') ||
            (mediaType is not null && mediaType.StartsWith("text/html", StringComparison.OrdinalIgnoreCase)))
        {
            return StreamHealth.Dead;
        }

        return StreamHealth.Playable;
    }
}
