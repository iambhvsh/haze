package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.data.extensions.BundledExtensionCatalog
import `in`.iambhvsh.haze.data.streaming.anime.AnikotoProvider
import `in`.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper
import `in`.iambhvsh.haze.data.streaming.anime.AnimePaheProvider
import `in`.iambhvsh.haze.data.streaming.anime.AnipmBetaProvider
import `in`.iambhvsh.haze.data.streaming.anime.AnipmDefaultProvider
import `in`.iambhvsh.haze.data.streaming.hosters.HosterExtractors
import `in`.iambhvsh.haze.data.streaming.anime.AnimeGGProvider
import `in`.iambhvsh.haze.data.streaming.anime.FourAnimoProvider
import `in`.iambhvsh.haze.data.streaming.anime.AnimeSaltProvider
import `in`.iambhvsh.haze.data.streaming.anime.AnimeSiteSpec
import `in`.iambhvsh.haze.data.streaming.anime.CloudflareClearance
import `in`.iambhvsh.haze.data.streaming.anime.MegaplayExtractor
import `in`.iambhvsh.haze.data.streaming.anime.MiruroProvider
import `in`.iambhvsh.haze.data.streaming.anime.ReAnimeProvider
import `in`.iambhvsh.haze.data.streaming.providers.VidkingDirectApi
import `in`.iambhvsh.haze.data.streaming.providers.StremioAddonProvider
import `in`.iambhvsh.haze.data.streaming.providers.VidkingDirectProvider
import `in`.iambhvsh.haze.data.streaming.providers.VidkingServerSpec
import `in`.iambhvsh.haze.data.streaming.providers.WebEmbedProvider
import `in`.iambhvsh.haze.data.streaming.providers.WebEmbedResolver
import `in`.iambhvsh.haze.data.streaming.providers.WebEmbedSpec
import `in`.iambhvsh.haze.domain.model.ExtensionEngineType
import `in`.iambhvsh.haze.domain.model.ExtensionManifest
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.SourceOrigin
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.ExtensionRepository
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** A provider that knows which marketplace extension it came from. */
class ExtensionStreamProvider(
    val extensionKey: String,
    private val delegate: StreamProvider,
    override val priority: Int,
    /** The extension's manifest version; a different one may find different streams. */
    val versionCode: Int = 0,
    /** Stamped on every server this provider finds, so the player can say where it came from. */
    val origin: SourceOrigin? = null
) : StreamProvider {
    override val id: String = delegate.id
    override val displayName: String = delegate.displayName
    override val isEnabled: Boolean = delegate.isEnabled
    override val isFallback: Boolean = delegate.isFallback

    override suspend fun resolve(identity: MediaIdentity): Result<List<VideoServer>> {
        // Every installed source passes through here, so this is where a stream URL with a
        // local scheme is refused (see isRemoteMediaUrl).
        val result = delegate.resolve(identity).map { it.withRemoteUrlsOnly() }
        val stamp = origin ?: return result
        return result.map { servers -> servers.map { it.copy(origin = stamp) } }
    }
}

/**
 * Builds runtime stream providers from installed extension manifests.
 *
 * This is the seam that makes the marketplace real: adding a source is a data change in a
 * repository index, not a new `@Provides` in a Dagger module.
 */
@Singleton
class ExtensionProviderRegistry @Inject constructor(
    private val extensionRepository: ExtensionRepository,
    private val vidkingApi: VidkingDirectApi,
    private val webEmbedResolver: WebEmbedResolver,
    private val animeEpisodeMapper: AnimeEpisodeMapper,
    private val megaplayExtractor: MegaplayExtractor,
    private val cloudflareClearance: CloudflareClearance,
    private val hosterExtractors: HosterExtractors,
    @Named("StreamingClient") private val streamingClient: OkHttpClient,
    private val json: Json
) {
    private val cache = ConcurrentHashMap<String, StreamProvider>()

    /**
     * In source order. A provider's priority is its position in that order (the user's ranking
     * first, then the catalog's), which is what ranking and "search in my order" go by.
     */
    fun activeProviders(): List<ExtensionStreamProvider> {
        val repos = extensionRepository.catalog.value.repos.associateBy { it.id }
        return extensionRepository.activeExtensions()
            // Subtitle add-ons have nothing to play; AddonSubtitleRepository asks them.
            .filter { it.manifest.engine.servesStreams }
            .mapNotNull { extension ->
                val delegate = delegateFor(extension) ?: return@mapNotNull null
                extension to delegate
            }
            .distinctBy { (_, delegate) -> delegate.id }
            .mapIndexed { position, (extension, delegate) ->
                val repoId = extension.manifest.repoId
                val repo = repos[repoId]
                ExtensionStreamProvider(
                    extensionKey = extension.key,
                    delegate = delegate,
                    priority = position,
                    versionCode = extension.manifest.versionCode,
                    origin = SourceOrigin(
                        extensionName = extension.manifest.name,
                        repoName = repo?.name.orEmpty(),
                        isOfficial = repo?.isBuiltIn ?: (repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID)
                    )
                )
            }
    }

    fun recordOutcome(provider: ExtensionStreamProvider, success: Boolean) {
        extensionRepository.recordOutcome(provider.extensionKey, success)
    }

    private fun delegateFor(extension: MarketplaceExtension): StreamProvider? {
        val manifest = extension.manifest
        val engine = manifest.engine
        if (!engine.isRunnable) return null

        val cacheKey = "${manifest.key}@${manifest.versionCode}@${engine.type.key}@${engine.endpoint}" +
            "@${engine.movieUrl}@${engine.tvUrl}"
        cache[cacheKey]?.let { return it }

        val delegate: StreamProvider = when (engine.type) {
            ExtensionEngineType.VIDKING_DIRECT -> VidkingDirectProvider(
                api = vidkingApi,
                spec = VidkingServerSpec(
                    id = manifest.id,
                    name = manifest.name,
                    endpoint = engine.endpoint,
                    priority = engine.priority,
                    language = engine.language,
                    qualityFilter = engine.qualityFilter
                )
            )
            ExtensionEngineType.VIDKING_WEBVIEW -> WebEmbedProvider(
                resolver = webEmbedResolver,
                spec = WebEmbedSpec.VIDKING_FALLBACK
            )
            ExtensionEngineType.WEB_EMBED -> WebEmbedProvider(
                resolver = webEmbedResolver,
                spec = WebEmbedSpec(
                    id = "web-${manifest.id}",
                    name = manifest.name,
                    movieUrl = engine.movieUrl,
                    tvUrl = engine.tvUrl,
                    priority = engine.priority,
                    isFallback = manifest.isFallback
                )
            )
            ExtensionEngineType.ANIKOTO -> AnikotoProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                megaplay = megaplayExtractor,
                hosters = hosterExtractors
            )
            ExtensionEngineType.REANIME -> ReAnimeProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                megaplay = megaplayExtractor
            )
            ExtensionEngineType.ANIMEPAHE -> AnimePaheProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                clearance = cloudflareClearance
            )
            ExtensionEngineType.FOURANIMO -> FourAnimoProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.ANIMEGG -> AnimeGGProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient
            )
            ExtensionEngineType.ANIPM -> AnipmBetaProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.ANIPM_DEFAULT -> AnipmDefaultProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                webEmbed = webEmbedResolver
            )
            ExtensionEngineType.MIRURO -> MiruroProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                megaplay = megaplayExtractor
            )
            ExtensionEngineType.ANIMESALT -> AnimeSaltProvider(
                spec = animeSiteSpec(manifest),
                episodeMapper = animeEpisodeMapper,
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.STREMIO -> StremioAddonProvider(
                id = "stremio-${manifest.id}",
                displayName = manifest.name,
                priority = engine.priority,
                isFallback = manifest.isFallback,
                baseUrl = engine.endpoint.removeSuffix("/manifest.json").trimEnd('/'),
                client = streamingClient,
                json = json,
                checksOwnLinks = manifest.repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID,
                episodeInOwnSeason = { animeEpisodeMapper.map(it)?.episode }
            )
            ExtensionEngineType.UNSUPPORTED -> return null
        }

        cache[cacheKey] = delegate
        return delegate
    }

    private fun animeSiteSpec(manifest: ExtensionManifest) = AnimeSiteSpec(
        id = manifest.id,
        name = manifest.name,
        baseUrl = manifest.engine.endpoint,
        priority = manifest.engine.priority
    )
}
