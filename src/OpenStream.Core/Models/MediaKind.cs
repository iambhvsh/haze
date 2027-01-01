namespace OpenStream.Core.Models;

/// <summary>The two things TMDB knows how to describe. A series is "tv" in the API.</summary>
public enum MediaKind
{
    Movie,
    Tv,
}

public static class MediaKindExtensions
{
    public static string Slug(this MediaKind kind) => kind == MediaKind.Movie ? "movie" : "tv";

    public static string Label(this MediaKind kind) => kind == MediaKind.Movie ? "Movie" : "Series";

    public static MediaKind Parse(string? value) =>
        string.Equals(value, "movie", StringComparison.OrdinalIgnoreCase)
            ? MediaKind.Movie
            : MediaKind.Tv;

    public static bool TryParse(string? value, out MediaKind kind)
    {
        if (string.Equals(value, "movie", StringComparison.OrdinalIgnoreCase))
        {
            kind = MediaKind.Movie;
            return true;
        }

        if (string.Equals(value, "tv", StringComparison.OrdinalIgnoreCase))
        {
            kind = MediaKind.Tv;
            return true;
        }

        kind = MediaKind.Tv;
        return false;
    }
}

/// <summary>Stable keys for local state: a title, or one episode of it.</summary>
public static class MediaKey
{
    public static string Of(MediaKind kind, int tmdbId) => $"{kind.Slug()}:{tmdbId}";

    public static string Of(MediaKind kind, int tmdbId, int season, int episode) =>
        $"{kind.Slug()}:{tmdbId}:{season}:{episode}";
}
