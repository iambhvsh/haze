using System.Globalization;
using System.Text.Json.Serialization;
using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>A title page: everything TMDB says about one film or series.</summary>
public sealed record MediaDetails
{
    public int Id { get; init; }

    public MediaKind Kind { get; init; } = MediaKind.Tv;

    public string Title { get; init; } = "";

    public string? OriginalTitle { get; init; }

    public string? Tagline { get; init; }

    public string? Overview { get; init; }

    public string? PosterPath { get; init; }

    public string? BackdropPath { get; init; }

    public DateOnly? AirDate { get; init; }

    public double VoteAverage { get; init; }

    public int VoteCount { get; init; }

    public int? RuntimeMinutes { get; init; }

    public int? NumberOfSeasons { get; init; }

    public int? NumberOfEpisodes { get; init; }

    public string? Status { get; init; }

    public string? Homepage { get; init; }

    public string? ImdbId { get; init; }

    public string? Certification { get; init; }

    public string? OriginalLanguage { get; init; }

    public Episode? NextEpisode { get; init; }

    public Episode? LastEpisode { get; init; }

    public IReadOnlyList<Genre> Genres { get; init; } = [];

    public IReadOnlyList<Season> Seasons { get; init; } = [];

    public IReadOnlyList<CastMember> Cast { get; init; } = [];

    public IReadOnlyList<VideoClip> Videos { get; init; } = [];

    public IReadOnlyList<MediaItem> Recommendations { get; init; } = [];

    [JsonIgnore]
    public string Key => MediaKey.Of(Kind, Id);

    [JsonIgnore]
    public int? Year => AirDate?.Year;

    [JsonIgnore]
    public string RatingText => VoteAverage > 0
        ? VoteAverage.ToString("0.0", CultureInfo.InvariantCulture)
        : "";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath);

    [JsonIgnore]
    public string? BackdropUrl => TmdbImage.Backdrop(BackdropPath, 1280);

    [JsonIgnore]
    public string RuntimeText
    {
        get
        {
            if (Kind == MediaKind.Movie)
            {
                return RuntimeMinutes is > 0 ? FormatMinutes(RuntimeMinutes.Value) : "";
            }

            if (NumberOfSeasons is > 0)
            {
                return NumberOfSeasons == 1 ? "1 season" : $"{NumberOfSeasons} seasons";
            }

            return "";
        }
    }

    [JsonIgnore]
    public string EpisodeCountText => NumberOfEpisodes is > 0
        ? NumberOfEpisodes == 1 ? "1 episode" : $"{NumberOfEpisodes} episodes"
        : "";

    [JsonIgnore]
    public string? TrailerKey => Videos
        .Where(video => string.Equals(video.Site, "YouTube", StringComparison.OrdinalIgnoreCase))
        .OrderByDescending(video => string.Equals(video.Type, "Trailer", StringComparison.OrdinalIgnoreCase))
        .ThenByDescending(video => video.Official)
        .Select(video => video.Key)
        .FirstOrDefault(key => !string.IsNullOrWhiteSpace(key));

    public MediaItem ToItem() => new()
    {
        Id = Id,
        Kind = Kind,
        Title = Title,
        OriginalTitle = OriginalTitle,
        Overview = Overview,
        PosterPath = PosterPath,
        BackdropPath = BackdropPath,
        AirDate = AirDate,
        VoteAverage = VoteAverage,
        VoteCount = VoteCount,
        GenreIds = Genres.Select(genre => genre.Id).ToArray(),
    };

    public static string FormatMinutes(int minutes)
    {
        var hours = minutes / 60;
        var rest = minutes % 60;
        if (hours <= 0)
        {
            return $"{rest}m";
        }

        return rest == 0 ? $"{hours}h" : $"{hours}h {rest}m";
    }
}

public sealed record Genre(int Id, string Name);

public sealed record Season
{
    public int Id { get; init; }

    public string Name { get; init; } = "";

    public string? Overview { get; init; }

    public string? PosterPath { get; init; }

    public int SeasonNumber { get; init; }

    public int EpisodeCount { get; init; }

    public DateOnly? AirDate { get; init; }

    public IReadOnlyList<Episode> Episodes { get; init; } = [];

    [JsonIgnore]
    public string DisplayName => SeasonNumber == 0 ? "Specials" : Name;

    [JsonIgnore]
    public string EpisodeCountText => EpisodeCount == 1 ? "1 episode" : $"{EpisodeCount} episodes";

    [JsonIgnore]
    public string? PosterUrl => TmdbImage.Poster(PosterPath);
}

public sealed record Episode
{
    public int Id { get; init; }

    public string Name { get; init; } = "";

    public string? Overview { get; init; }

    public string? StillPath { get; init; }

    public int EpisodeNumber { get; init; }

    public int SeasonNumber { get; init; }

    public DateOnly? AirDate { get; init; }

    public int? RuntimeMinutes { get; init; }

    public double VoteAverage { get; init; }

    [JsonIgnore]
    public string NumberText => $"E{EpisodeNumber:00}";

    [JsonIgnore]
    public string RuntimeText => RuntimeMinutes is > 0
        ? MediaDetails.FormatMinutes(RuntimeMinutes.Value)
        : "";

    [JsonIgnore]
    public string? StillUrl => TmdbImage.Still(StillPath, 300);

    [JsonIgnore]
    public string AirDateText => AirDate?.ToString("d MMM yyyy", CultureInfo.CurrentCulture) ?? "";
}

public sealed record CastMember
{
    public int Id { get; init; }

    public string Name { get; init; } = "";

    public string? Character { get; init; }

    public string? ProfilePath { get; init; }

    public int Order { get; init; }

    [JsonIgnore]
    public string? ProfileUrl => TmdbImage.Profile(ProfilePath, 185);
}

public sealed record VideoClip
{
    public string Key { get; init; } = "";

    public string Name { get; init; } = "";

    public string Site { get; init; } = "";

    public string Type { get; init; } = "";

    public bool Official { get; init; }
}
