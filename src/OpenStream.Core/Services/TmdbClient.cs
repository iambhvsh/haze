using System.Collections.Concurrent;
using System.Globalization;
using System.Net;
using System.Net.Http.Headers;
using System.Net.NetworkInformation;
using System.Text.Json;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

public enum CatalogKind
{
    PopularMovies,
    PopularSeries,
    TopRatedMovies,
    OnTheAir,
    TrendingAnime,
    AnimeMovies,
    CriticallyAcclaimed,
}

public enum SearchFilter
{
    All,
    Movies,
    Series,
}

public enum BrowseSort
{
    Popularity,
    Rating,
    Newest,
}

public sealed record SearchResultPage(IReadOnlyList<MediaItem> Items, int Page, int TotalPages);

public sealed record DiscoverResultPage(IReadOnlyList<MediaItem> Items, int Page, int TotalPages);

public sealed class TmdbException : Exception
{
    public TmdbException(string message, HttpStatusCode? status = null, Exception? inner = null)
        : base(message, inner)
    {
        Status = status;
    }

    public HttpStatusCode? Status { get; }

    /// <summary>For when no connection to TMDB could be made. With the network up, the usual
    /// cause is an internet provider that blocks it.</summary>
    public static TmdbException Unreachable(Exception? inner = null) => new(
        NetworkInterface.GetIsNetworkAvailable()
            ? "OpenStream can't reach the film catalog, themoviedb.org. Your internet provider may be blocking it. " +
              "Try another DNS in Settings, under Connection. If that doesn't help, a VPN may."
            : "Check your internet connection, then try again.",
        null,
        inner);

    public static string Describe(Exception error) => error switch
    {
        TmdbException tmdb => tmdb.Message,
        OperationCanceledException => "It took too long to answer. Try again in a moment.",
        HttpRequestException => "Check your internet connection, then try again.",
        _ => "Something went wrong. Try again in a moment.",
    };
}

/// <summary>
/// The TMDB client: one key, the listener's language and region, a small memory cache and
/// a stale answer when the network is not there. No page talks to TMDB directly.
/// </summary>
public sealed class TmdbClient
{
    private const string BaseUrl = "https://api.themoviedb.org/3/";
    private const string DemoKey = "DEMO_KEY";

    private readonly HttpClient _http;
    private readonly SettingsStore _settings;
    private readonly SemaphoreSlim _gate = new(6, 6);
    private readonly ConcurrentDictionary<string, CacheEntry> _cache = new(StringComparer.Ordinal);
    private static readonly string[] Hosts = ["api.themoviedb.org", "api.tmdb.org"];

    private int _host;
    private CancellationTokenSource _lost = new();
    private readonly DiskCache _disk = new(DataPaths.MetadataCacheFolder);
    private readonly ConcurrentDictionary<string, bool> _refreshing = new(StringComparer.Ordinal);
    private DateTimeOffset _refreshedAt = DateTimeOffset.MinValue;
    private string _apiKey = "";

    /// <param name="handler">Stands in for the network in tests.</param>
    public TmdbClient(SettingsStore settings, HttpMessageHandler? handler = null)
    {
        _settings = settings;
        _http = new HttpClient(handler ?? new SocketsHttpHandler
        {
            AutomaticDecompression = DecompressionMethods.All,
            // One good connection carries every request, so it is worth keeping.
            PooledConnectionLifetime = TimeSpan.FromHours(1),
            PooledConnectionIdleTimeout = TimeSpan.FromMinutes(20),
            KeepAlivePingDelay = TimeSpan.FromSeconds(30),
            ConnectTimeout = TimeSpan.FromSeconds(8),
            ConnectCallback = Network.ConnectAsync,
        })
        {
            BaseAddress = new Uri(BaseUrl),
            DefaultRequestVersion = HttpVersion.Version20,
            Timeout = TimeSpan.FromSeconds(30),
        };
        _http.DefaultRequestHeaders.Accept.Add(new MediaTypeWithQualityHeaderValue("application/json"));
        _http.DefaultRequestHeaders.UserAgent.ParseAdd("OpenStream/1.0 (Windows; +https://github.com/Ivorisnoob/openstream-windows)");
    }

    public string ApiKey => _apiKey;

    public bool UsingDemoKey => string.IsNullOrWhiteSpace(_apiKey) || string.Equals(_apiKey, DemoKey, StringComparison.Ordinal);

    public void Configure(string? apiKey)
    {
        var normalized = string.IsNullOrWhiteSpace(apiKey) ? DemoKey : apiKey.Trim();
        if (string.Equals(normalized, _apiKey, StringComparison.Ordinal))
        {
            return;
        }

        _apiKey = normalized;
    }

    /// <summary>Counts answers that came from an old saved copy. A page that sees it move can
    /// load again to pick up what the refresh behind it brought.</summary>
    public int StaleAnswers { get; private set; }

    /// <summary>Asks TMDB again from now on. Saved copies stay as a fallback for when it does
    /// not answer, so a refresh without a connection never empties a page.</summary>
    public void Refresh() => _refreshedAt = DateTimeOffset.UtcNow;

    public void ClearCache()
    {
        _cache.Clear();
        _disk.Clear();
    }

    public void TrimDisk() => _disk.Trim(TimeSpan.FromDays(30), 80L * 1024 * 1024);

    // Catalog -------------------------------------------------------------

    public async Task<IReadOnlyList<MediaItem>> GetTrendingAsync(CancellationToken cancellation = default)
    {
        var page = await GetAsync<TmdbPage<TmdbMediaDto>>(
            "trending/all/week",
            null,
            TimeSpan.FromHours(CacheHours),
            cancellation);
        return MapPage(page, null);
    }

    public Task<IReadOnlyList<MediaItem>> GetCatalogAsync(CatalogKind kind, CancellationToken cancellation = default)
    {
        var (path, query, fallback) = kind switch
        {
            CatalogKind.PopularMovies => ("movie/popular", null, MediaKind.Movie),
            CatalogKind.PopularSeries => ("tv/popular", null, MediaKind.Tv),
            CatalogKind.TopRatedMovies => ("movie/top_rated", null, MediaKind.Movie),
            CatalogKind.OnTheAir => ("tv/on_the_air", null, MediaKind.Tv),
            CatalogKind.TrendingAnime => ("discover/tv", new Dictionary<string, string>
            {
                ["with_genres"] = "16",
                ["with_original_language"] = "ja",
                ["sort_by"] = "popularity.desc",
                ["vote_count.gte"] = "25",
            }, MediaKind.Tv),
            CatalogKind.AnimeMovies => ("discover/movie", new Dictionary<string, string>
            {
                ["with_genres"] = "16",
                ["with_original_language"] = "ja",
                ["sort_by"] = "popularity.desc",
                ["vote_count.gte"] = "10",
            }, MediaKind.Movie),
            CatalogKind.CriticallyAcclaimed => ("discover/movie", new Dictionary<string, string>
            {
                ["sort_by"] = "vote_average.desc",
                ["vote_count.gte"] = "1000",
            }, MediaKind.Movie),
            _ => ("movie/popular", null, MediaKind.Movie),
        };

        return GetCatalogPageAsync(path, query, fallback, cancellation);
    }

    private async Task<IReadOnlyList<MediaItem>> GetCatalogPageAsync(
        string path,
        Dictionary<string, string>? query,
        MediaKind fallback,
        CancellationToken cancellation)
    {
        var page = await GetAsync<TmdbPage<TmdbMediaDto>>(
            path,
            query,
            TimeSpan.FromHours(CacheHours),
            cancellation);
        return MapPage(page, fallback);
    }

    // Search --------------------------------------------------------------

    public async Task<SearchResultPage> SearchAsync(
        string query,
        SearchFilter filter,
        int page = 1,
        CancellationToken cancellation = default)
    {
        var trimmed = query.Trim();
        if (trimmed.Length == 0)
        {
            return new SearchResultPage([], 1, 0);
        }

        var path = filter switch
        {
            SearchFilter.Movies => "search/movie",
            SearchFilter.Series => "search/tv",
            _ => "search/multi",
        };

        var parameters = new Dictionary<string, string>
        {
            ["query"] = trimmed,
            ["include_adult"] = "false",
            ["page"] = Math.Max(1, page).ToString(CultureInfo.InvariantCulture),
        };

        var result = await GetAsync<TmdbPage<TmdbMediaDto>>(
            path,
            parameters,
            TimeSpan.FromHours(Math.Min(CacheHours, 1)),
            cancellation);

        var items = MapPage(result, filter switch
        {
            SearchFilter.Movies => MediaKind.Movie,
            SearchFilter.Series => MediaKind.Tv,
            _ => null,
        });

        return new SearchResultPage(items, result.Page, result.TotalPages);
    }

    // Details -------------------------------------------------------------

    public async Task<MediaDetails> GetDetailsAsync(
        MediaKind kind,
        int id,
        CancellationToken cancellation = default)
    {
        var details = await GetAsync<TmdbDetailsDto>(
            $"{kind.Slug()}/{id}",
            new Dictionary<string, string>
            {
                ["append_to_response"] = "videos,credits,aggregate_credits,recommendations,external_ids",
                ["include_image_language"] = "en,null",
            },
            TimeSpan.FromHours(CacheHours),
            cancellation);

        return MapDetails(details, kind);
    }

    public async Task<Season> GetSeasonAsync(
        int tvId,
        int seasonNumber,
        CancellationToken cancellation = default)
    {
        var season = await GetAsync<TmdbSeasonDto>(
            $"tv/{tvId}/season/{seasonNumber}",
            null,
            TimeSpan.FromHours(CacheHours),
            cancellation);

        return MapSeason(season);
    }

    public async Task<PersonDetails> GetPersonAsync(int id, CancellationToken cancellation = default)
    {
        var person = await GetAsync<TmdbPersonDto>(
            $"person/{id}",
            new Dictionary<string, string> { ["append_to_response"] = "combined_credits" },
            TimeSpan.FromHours(CacheHours),
            cancellation);

        return MapPerson(person);
    }

    public async Task<IReadOnlyList<Genre>> GetGenresAsync(MediaKind kind, CancellationToken cancellation = default)
    {
        var response = await GetAsync<TmdbGenreListDto>(
            $"genre/{kind.Slug()}/list",
            null,
            TimeSpan.FromDays(1),
            cancellation);
        return response.Genres
            .Select(genre => new Genre(genre.Id, genre.Name))
            .OrderBy(genre => genre.Name, StringComparer.CurrentCulture)
            .ToArray();
    }

    public async Task<DiscoverResultPage> DiscoverAsync(
        MediaKind kind,
        int? genreId,
        BrowseSort sort,
        int page = 1,
        CancellationToken cancellation = default)
    {
        var query = new Dictionary<string, string>
        {
            ["include_adult"] = "false",
            ["page"] = Math.Max(1, page).ToString(CultureInfo.InvariantCulture),
            ["sort_by"] = sort switch
            {
                BrowseSort.Rating => "vote_average.desc",
                BrowseSort.Newest => kind == MediaKind.Movie ? "primary_release_date.desc" : "first_air_date.desc",
                _ => "popularity.desc",
            },
        };

        if (genreId is > 0)
        {
            query["with_genres"] = genreId.Value.ToString(CultureInfo.InvariantCulture);
        }

        if (sort == BrowseSort.Rating)
        {
            query["vote_count.gte"] = "300";
        }

        var response = await GetAsync<TmdbPage<TmdbMediaDto>>(
            $"discover/{kind.Slug()}",
            query,
            TimeSpan.FromHours(CacheHours),
            cancellation);

        return new DiscoverResultPage(MapPage(response, kind), response.Page, response.TotalPages);
    }

    // Transport -----------------------------------------------------------

    private int CacheHours => Math.Max(1, _settings.Current.MetadataCacheHours);

    private async Task<T> GetAsync<T>(
        string path,
        Dictionary<string, string>? query,
        TimeSpan ttl,
        CancellationToken cancellation)
    {
        var language = _settings.Current.Language;
        var region = _settings.EffectiveRegion;
        var parameters = new Dictionary<string, string>(query ?? []);
        parameters.TryAdd("language", language);
        if (path.StartsWith("discover/", StringComparison.OrdinalIgnoreCase))
        {
            parameters.TryAdd("region", region);
        }

        var cacheKey = BuildCacheKey(path, parameters);
        var saved = await FindSavedAsync<T>(cacheKey, cancellation);
        if (saved is { } known && known.Fetched >= _refreshedAt)
        {
            var age = DateTimeOffset.UtcNow - known.Fetched;
            if (age < ttl)
            {
                return known.Value;
            }

            // Old but recent enough to show: draw it now and fetch the new one behind it.
            if (age < TimeSpan.FromDays(7))
            {
                StaleAnswers++;
                RefreshInBackground<T>(path, parameters, cacheKey);
                return known.Value;
            }
        }

        try
        {
            return await FetchAndSaveAsync<T>(path, parameters, cacheKey, cancellation);
        }
        catch (Exception error) when (error is TmdbException or HttpRequestException or JsonException
                                          || (error is OperationCanceledException && !cancellation.IsCancellationRequested))
        {
            if (saved is { } fallback)
            {
                return fallback.Value;
            }

            throw error switch
            {
                TmdbException => error,
                HttpRequestException or OperationCanceledException => TmdbException.Unreachable(error),
                _ => new TmdbException(TmdbException.Describe(error), null, error),
            };
        }
    }

    private async Task<(T Value, DateTimeOffset Fetched)?> FindSavedAsync<T>(string cacheKey, CancellationToken cancellation)
    {
        if (_cache.TryGetValue(cacheKey, out var entry) && entry.Value is T value)
        {
            return (value, entry.Fetched);
        }

        // Reading and parsing stay off the window's thread, so a page never stutters.
        return await Task.Run<(T, DateTimeOffset)?>(async () =>
        {
            if (await _disk.ReadTextAsync(cacheKey, cancellation) is not { } file)
            {
                return null;
            }

            try
            {
                if (JsonSerializer.Deserialize<T>(file.Text, JsonFile.Api) is not { } parsed)
                {
                    return null;
                }

                _cache[cacheKey] = new CacheEntry(parsed!, file.Fetched);
                return (parsed, file.Fetched);
            }
            catch (JsonException)
            {
                return null;
            }
        }, cancellation);
    }

    private void RefreshInBackground<T>(string path, Dictionary<string, string> parameters, string cacheKey)
    {
        if (!_refreshing.TryAdd(cacheKey, true))
        {
            return;
        }

        _ = Task.Run(async () =>
        {
            try
            {
                await FetchAndSaveAsync<T>(path, parameters, cacheKey, CancellationToken.None);
            }
            catch (Exception)
            {
                // The saved copy is already on screen. The next visit tries again.
            }
            finally
            {
                _refreshing.TryRemove(cacheKey, out _);
            }
        });
    }

    private async Task<T> FetchAndSaveAsync<T>(
        string path,
        Dictionary<string, string> parameters,
        string cacheKey,
        CancellationToken cancellation)
    {
        var json = await FetchAsync(path, parameters, cancellation).ConfigureAwait(false);
        var value = JsonSerializer.Deserialize<T>(json, JsonFile.Api)
            ?? throw new TmdbException("TMDB returned an empty answer.");
        _cache[cacheKey] = new CacheEntry(value, DateTimeOffset.UtcNow);
        TrimCache();
        await _disk.WriteAsync(cacheKey, System.Text.Encoding.UTF8.GetBytes(json));
        return value;
    }

    private async Task<string> FetchAsync(
        string path,
        Dictionary<string, string> parameters,
        CancellationToken cancellation)
    {
        // Requests share a connection, and .NET lets each of them wait for its own turn at finding
        // out that there is none. Once one knows, all that were under way stop, or a blocked Home
        // would stay empty for a minute.
        var lost = Volatile.Read(ref _lost);
        using var either = CancellationTokenSource.CreateLinkedTokenSource(cancellation, lost.Token);
        try
        {
            return await FetchAsync(path, parameters, lost, either.Token).ConfigureAwait(false);
        }
        catch (OperationCanceledException error) when (lost.IsCancellationRequested && !cancellation.IsCancellationRequested)
        {
            throw TmdbException.Unreachable(error);
        }
    }

    private async Task<string> FetchAsync(
        string path,
        Dictionary<string, string> parameters,
        CancellationTokenSource lost,
        CancellationToken cancellation)
    {
        var key = string.IsNullOrWhiteSpace(_apiKey) ? DemoKey : _apiKey;
        var query = new Dictionary<string, string>(parameters);
        if (!key.StartsWith("eyJ", StringComparison.Ordinal))
        {
            query["api_key"] = key;
        }

        var requestUri = new Uri(_http.BaseAddress!, BuildUri(path, query));
        HttpResponseMessage response;
        await _gate.WaitAsync(cancellation);
        try
        {
            response = await SendWithRetryAsync(requestUri, key, lost, cancellation);
            if (!response.IsSuccessStatusCode)
            {
                var body = await response.Content.ReadAsStringAsync(cancellation);
                var status = response.StatusCode;
                // Authentication and rate limiting get our explanation, not TMDB's terse one.
                var message = status is HttpStatusCode.Unauthorized or HttpStatusCode.TooManyRequests
                    ? DescribeStatus(status)
                    : ReadError(body) ?? DescribeStatus(status);
                response.Dispose();
                throw new TmdbException(message, status);
            }

            var json = await response.Content.ReadAsStringAsync(cancellation);
            response.Dispose();
            return json;
        }
        finally
        {
            _gate.Release();
        }
    }

    /// <summary>Some networks reset about half of the connections to TMDB's usual address, so a
    /// dropped connection is tried again at once at its other official one, and whichever
    /// answers is kept. A blocked address often stays silent instead, which takes long to notice,
    /// so each address gets only one chance to do that.</summary>
    private async Task<HttpResponseMessage> SendWithRetryAsync(
        Uri requestUri,
        string key,
        CancellationTokenSource lost,
        CancellationToken cancellation)
    {
        var busy = 0;
        var silent = new HashSet<int>();
        for (var attempt = 1; ; attempt++)
        {
            var host = _host;
            while (silent.Contains(host))
            {
                host = (host + 1) % Hosts.Length;
            }

            using var request = new HttpRequestMessage(HttpMethod.Get, new UriBuilder(requestUri) { Host = Hosts[host] }.Uri);
            if (key.StartsWith("eyJ", StringComparison.Ordinal))
            {
                request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", key);
            }

            HttpResponseMessage response;
            try
            {
                response = await _http.SendAsync(request, HttpCompletionOption.ResponseContentRead, cancellation);
            }
            catch (Exception error) when (error is HttpRequestException ||
                                          (error is OperationCanceledException && !cancellation.IsCancellationRequested))
            {
                Interlocked.CompareExchange(ref _host, (host + 1) % Hosts.Length, host);
                if (error is OperationCanceledException && silent.Add(host) && silent.Count == Hosts.Length)
                {
                    if (Interlocked.CompareExchange(ref _lost, new CancellationTokenSource(), lost) == lost)
                    {
                        await lost.CancelAsync();
                    }

                    throw;
                }

                if (attempt >= 6)
                {
                    throw;
                }

                await Task.Delay(attempt < 4 ? 50 : 1000, cancellation);
                continue;
            }

            if ((response.StatusCode != HttpStatusCode.TooManyRequests && (int)response.StatusCode < 500) || ++busy > 2)
            {
                return response;
            }

            var wait = response.Headers.RetryAfter?.Delta ?? TimeSpan.FromSeconds(busy);
            response.Dispose();
            await Task.Delay(wait > TimeSpan.FromSeconds(10) ? TimeSpan.FromSeconds(10) : wait, cancellation);
        }
    }

    private static string BuildUri(string path, Dictionary<string, string> parameters)
    {
        var query = string.Join("&", parameters.Select(pair =>
            $"{Uri.EscapeDataString(pair.Key)}={Uri.EscapeDataString(pair.Value)}"));
        return path.TrimStart('/') + (query.Length > 0 ? "?" + query : "");
    }

    private static string BuildCacheKey(string path, Dictionary<string, string> parameters) =>
        path + "?" + string.Join("&", parameters
            .OrderBy(pair => pair.Key, StringComparer.Ordinal)
            .Select(pair => $"{pair.Key}={pair.Value}"));

    private void TrimCache()
    {
        if (_cache.Count <= 600)
        {
            return;
        }

        foreach (var entry in _cache.OrderBy(pair => pair.Value.Fetched).Take(_cache.Count - 500))
        {
            _cache.TryRemove(entry.Key, out _);
        }
    }

    private static string? ReadError(string body)
    {
        try
        {
            var error = JsonSerializer.Deserialize<TmdbErrorDto>(body, JsonFile.Api);
            return string.IsNullOrWhiteSpace(error?.StatusMessage) ? null : error.StatusMessage;
        }
        catch (JsonException)
        {
            return null;
        }
    }

    private static string DescribeStatus(HttpStatusCode status) => status switch
    {
        HttpStatusCode.Unauthorized => "The film catalog refused the key. Add your own in Settings, under Advanced.",
        HttpStatusCode.NotFound => "That title is not in the catalog any more.",
        HttpStatusCode.TooManyRequests => "The film catalog is busy. Try again in a moment.",
        _ => "The film catalog is not answering. Try again in a moment.",
    };

    // Mapping -------------------------------------------------------------

    private static IReadOnlyList<MediaItem> MapPage(TmdbPage<TmdbMediaDto> page, MediaKind? fallback) =>
        page.Results
            .Select(item => MapMedia(item, fallback))
            .Where(item => item is not null)
            .Select(item => item!)
            .ToArray();

    private static MediaItem? MapMedia(TmdbMediaDto dto, MediaKind? fallback)
    {
        if (string.Equals(dto.MediaType, "person", StringComparison.OrdinalIgnoreCase))
        {
            return null;
        }

        var kind = MediaKindExtensions.TryParse(dto.MediaType, out var parsed)
            ? parsed
            : fallback ?? MediaKind.Movie;

        var title = FirstNonEmpty(dto.Title, dto.Name);
        if (string.IsNullOrWhiteSpace(title))
        {
            return null;
        }

        return new MediaItem
        {
            Id = dto.Id,
            Kind = kind,
            Title = title,
            OriginalTitle = FirstNonEmpty(dto.OriginalTitle, dto.OriginalName),
            Overview = dto.Overview,
            PosterPath = dto.PosterPath,
            BackdropPath = dto.BackdropPath,
            AirDate = ParseDate(FirstNonEmpty(dto.ReleaseDate, dto.FirstAirDate)),
            VoteAverage = dto.VoteAverage,
            VoteCount = dto.VoteCount,
            GenreIds = dto.GenreIds?.ToArray() ?? [],
            OriginalLanguage = dto.OriginalLanguage,
            Popularity = dto.Popularity,
        };
    }

    private static MediaDetails MapDetails(TmdbDetailsDto dto, MediaKind kind)
    {
        var title = FirstNonEmpty(dto.Title, dto.Name) ?? "";
        var credits = dto.AggregateCredits?.Cast.Count > 0 ? dto.AggregateCredits : dto.Credits;

        return new MediaDetails
        {
            Id = dto.Id,
            Kind = kind,
            Title = title,
            OriginalTitle = FirstNonEmpty(dto.OriginalTitle, dto.OriginalName),
            Tagline = dto.Tagline,
            Overview = dto.Overview,
            PosterPath = dto.PosterPath,
            BackdropPath = dto.BackdropPath,
            AirDate = ParseDate(FirstNonEmpty(dto.ReleaseDate, dto.FirstAirDate)),
            VoteAverage = dto.VoteAverage,
            VoteCount = dto.VoteCount,
            RuntimeMinutes = dto.Runtime ?? dto.EpisodeRunTime?.FirstOrDefault(),
            NumberOfSeasons = dto.NumberOfSeasons,
            NumberOfEpisodes = dto.NumberOfEpisodes,
            Status = dto.Status,
            Homepage = dto.Homepage,
            ImdbId = dto.ExternalIds?.ImdbId,
            OriginalLanguage = dto.OriginalLanguage,
            NextEpisode = MapAiring(dto.NextEpisodeToAir),
            LastEpisode = MapAiring(dto.LastEpisodeToAir),
            Genres = dto.Genres?.Select(genre => new Genre(genre.Id, genre.Name)).ToArray() ?? [],
            Seasons = dto.Seasons?
                .Where(season => season.SeasonNumber >= 0)
                .Select(MapSeasonSummary)
                .ToArray() ?? [],
            Cast = credits?.Cast
                .Where(cast => !string.IsNullOrWhiteSpace(cast.Name))
                .Select(cast => new CastMember
                {
                    Id = cast.Id,
                    Name = cast.Name,
                    Character = FirstNonEmpty(cast.Character, cast.Roles?.FirstOrDefault()?.Character),
                    ProfilePath = cast.ProfilePath,
                    Order = cast.Order,
                })
                .ToArray() ?? [],
            Videos = dto.Videos?.Results
                .Where(video => !string.IsNullOrWhiteSpace(video.Key))
                .Select(video => new VideoClip
                {
                    Key = video.Key,
                    Name = video.Name,
                    Site = video.Site,
                    Type = video.Type,
                    Official = video.Official,
                })
                .ToArray() ?? [],
            Recommendations = dto.Recommendations is null
                ? []
                : MapPage(dto.Recommendations, kind).Take(20).ToArray(),
        };
    }

    private static Episode? MapAiring(TmdbEpisodeDto? dto) => dto is null ? null : new Episode
    {
        Id = dto.Id,
        Name = dto.Name ?? "",
        StillPath = dto.StillPath,
        EpisodeNumber = dto.EpisodeNumber,
        SeasonNumber = dto.SeasonNumber,
        AirDate = ParseDate(dto.AirDate),
    };

    private static Season MapSeasonSummary(TmdbSeasonDto season) => new()
    {
        Id = season.Id,
        Name = string.IsNullOrWhiteSpace(season.Name) ? $"Season {season.SeasonNumber}" : season.Name,
        Overview = season.Overview,
        PosterPath = season.PosterPath,
        SeasonNumber = season.SeasonNumber,
        EpisodeCount = season.EpisodeCount,
        AirDate = ParseDate(season.AirDate),
    };

    private static Season MapSeason(TmdbSeasonDto season) => new()
    {
        Id = season.Id,
        Name = string.IsNullOrWhiteSpace(season.Name) ? $"Season {season.SeasonNumber}" : season.Name,
        Overview = season.Overview,
        PosterPath = season.PosterPath,
        SeasonNumber = season.SeasonNumber,
        EpisodeCount = season.EpisodeCount > 0 ? season.EpisodeCount : season.Episodes?.Count ?? 0,
        AirDate = ParseDate(season.AirDate),
        Episodes = season.Episodes?
            .Where(episode => episode.EpisodeNumber > 0)
            .Select(episode => new Episode
            {
                Id = episode.Id,
                Name = string.IsNullOrWhiteSpace(episode.Name) ? $"Episode {episode.EpisodeNumber}" : episode.Name,
                Overview = episode.Overview,
                StillPath = episode.StillPath,
                EpisodeNumber = episode.EpisodeNumber,
                SeasonNumber = episode.SeasonNumber,
                AirDate = ParseDate(episode.AirDate),
                RuntimeMinutes = episode.Runtime,
                VoteAverage = episode.VoteAverage,
            })
            .ToArray() ?? [],
    };

    private static PersonDetails MapPerson(TmdbPersonDto person)
    {
        var credits = person.CombinedCredits?.Cast ?? [];
        var seen = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var mapped = new List<PersonCredit>();

        foreach (var credit in credits)
        {
            var media = MapMedia(credit, null);
            if (media is null || !seen.Add(media.Key))
            {
                continue;
            }

            mapped.Add(new PersonCredit(media, credit.Character));
        }

        return new PersonDetails
        {
            Id = person.Id,
            Name = person.Name,
            Biography = person.Biography,
            Birthday = person.Birthday,
            Deathday = person.Deathday,
            PlaceOfBirth = person.PlaceOfBirth,
            KnownForDepartment = person.KnownForDepartment,
            ProfilePath = person.ProfilePath,
            Credits = mapped
                .OrderByDescending(credit => credit.Media.Popularity)
                .ThenByDescending(credit => credit.Media.VoteAverage)
                .Take(30)
                .ToArray(),
        };
    }

    private static DateOnly? ParseDate(string? value) =>
        DateOnly.TryParseExact(value, "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out var date)
            ? date
            : null;

    private static string? FirstNonEmpty(params string?[] values) =>
        values.FirstOrDefault(value => !string.IsNullOrWhiteSpace(value))?.Trim();

    private sealed record CacheEntry(object Value, DateTimeOffset Fetched);
}
