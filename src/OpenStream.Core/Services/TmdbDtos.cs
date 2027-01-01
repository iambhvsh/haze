namespace OpenStream.Core.Services;

internal sealed class TmdbPage<T>
{
    public int Page { get; set; }

    public List<T> Results { get; set; } = [];

    public int TotalPages { get; set; }

    public int TotalResults { get; set; }
}

internal class TmdbMediaDto
{
    public int Id { get; set; }

    public string? MediaType { get; set; }

    public string? Title { get; set; }

    public string? Name { get; set; }

    public string? OriginalTitle { get; set; }

    public string? OriginalName { get; set; }

    public string? Overview { get; set; }

    public string? PosterPath { get; set; }

    public string? BackdropPath { get; set; }

    public string? ReleaseDate { get; set; }

    public string? FirstAirDate { get; set; }

    public double VoteAverage { get; set; }

    public int VoteCount { get; set; }

    public List<int>? GenreIds { get; set; }

    public string? OriginalLanguage { get; set; }

    public double Popularity { get; set; }
}

internal sealed class TmdbDetailsDto : TmdbMediaDto
{
    public string? Tagline { get; set; }

    public string? Status { get; set; }

    public string? Homepage { get; set; }

    public int? Runtime { get; set; }

    public int? NumberOfSeasons { get; set; }

    public int? NumberOfEpisodes { get; set; }

    public List<int>? EpisodeRunTime { get; set; }

    public List<TmdbGenreDto>? Genres { get; set; }

    public List<TmdbSeasonDto>? Seasons { get; set; }

    public TmdbEpisodeDto? NextEpisodeToAir { get; set; }

    public TmdbEpisodeDto? LastEpisodeToAir { get; set; }

    public TmdbCreditsDto? Credits { get; set; }

    public TmdbCreditsDto? AggregateCredits { get; set; }

    public TmdbVideosDto? Videos { get; set; }

    public TmdbPage<TmdbMediaDto>? Recommendations { get; set; }

    public TmdbExternalIdsDto? ExternalIds { get; set; }
}

internal sealed class TmdbGenreDto
{
    public int Id { get; set; }

    public string Name { get; set; } = "";
}

internal sealed class TmdbGenreListDto
{
    public List<TmdbGenreDto> Genres { get; set; } = [];
}

internal sealed class TmdbCreditsDto
{
    public List<TmdbCastDto> Cast { get; set; } = [];
}

internal sealed class TmdbCastDto
{
    public int Id { get; set; }

    public string Name { get; set; } = "";

    public string? Character { get; set; }

    public List<TmdbRoleDto>? Roles { get; set; }

    public string? ProfilePath { get; set; }

    public int Order { get; set; }
}

internal sealed class TmdbRoleDto
{
    public string? Character { get; set; }
}

internal sealed class TmdbSeasonDto
{
    public int Id { get; set; }

    public string Name { get; set; } = "";

    public string? Overview { get; set; }

    public string? PosterPath { get; set; }

    public int SeasonNumber { get; set; }

    public int EpisodeCount { get; set; }

    public string? AirDate { get; set; }

    public List<TmdbEpisodeDto>? Episodes { get; set; }
}

internal sealed class TmdbEpisodeDto
{
    public int Id { get; set; }

    public string? Name { get; set; }

    public string? Overview { get; set; }

    public string? StillPath { get; set; }

    public int EpisodeNumber { get; set; }

    public int SeasonNumber { get; set; }

    public string? AirDate { get; set; }

    public int? Runtime { get; set; }

    public double VoteAverage { get; set; }
}

internal sealed class TmdbVideosDto
{
    public List<TmdbVideoDto> Results { get; set; } = [];
}

internal sealed class TmdbVideoDto
{
    public string Key { get; set; } = "";

    public string Name { get; set; } = "";

    public string Site { get; set; } = "";

    public string Type { get; set; } = "";

    public bool Official { get; set; }
}

internal sealed class TmdbExternalIdsDto
{
    public string? ImdbId { get; set; }
}

internal sealed class TmdbPersonDto
{
    public int Id { get; set; }

    public string Name { get; set; } = "";

    public string? Biography { get; set; }

    public string? Birthday { get; set; }

    public string? Deathday { get; set; }

    public string? PlaceOfBirth { get; set; }

    public string? KnownForDepartment { get; set; }

    public string? ProfilePath { get; set; }

    public TmdbCombinedCreditsDto? CombinedCredits { get; set; }
}

internal sealed class TmdbCombinedCreditsDto
{
    public List<TmdbPersonCreditDto> Cast { get; set; } = [];
}

internal sealed class TmdbPersonCreditDto : TmdbMediaDto
{
    public string? Character { get; set; }
}

internal sealed class TmdbErrorDto
{
    public int StatusCode { get; set; }

    public string? StatusMessage { get; set; }

    public bool Success { get; set; }
}
