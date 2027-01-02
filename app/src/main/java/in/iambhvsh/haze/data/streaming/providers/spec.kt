package `in`.iambhvsh.haze.data.streaming.providers

import `in`.iambhvsh.haze.data.streaming.StreamProvider
import `in`.iambhvsh.haze.data.streaming.VIDKING_ORIGIN
import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.CancellationException

/**
 * Describes one embeddable web player. URL templates accept `{tmdbId}`, `{imdbId}`, `{season}`
 * and `{episode}`; a template that needs an id the title does not have is skipped.
 */
data class WebEmbedSpec(
    val id: String,
    val name: String,
    val movieUrl: String?,
    val tvUrl: String?,
    val priority: Int,
    val isFallback: Boolean,
    /** Label shown as the server's provider; defaults to [name]. */
    val providerName: String = name
) {
    fun embedUrl(identity: MediaIdentity): String? {
        val template = (if (identity.tmdbType == "movie") movieUrl else tvUrl)
            ?.takeIf { it.startsWith("https://") }
            ?: return null
        if ("{imdbId}" in template && identity.imdbId.isNullOrBlank()) return null
        return template
            .replace("{tmdbId}", identity.tmdbId.toString())
            .replace("{imdbId}", identity.imdbId.orEmpty())
            .replace("{season}", identity.season.toString())
            .replace("{episode}", identity.episode.toString())
    }

    companion object {
        /** The original Vidking embed, kept under its historic id so saved preferences still match. */
        val VIDKING_FALLBACK = WebEmbedSpec(
            id = "vidking-webview",
            name = "Web fallback",
            providerName = "Vidking",
            movieUrl = "$VIDKING_ORIGIN/movie/{tmdbId}?autoPlay=true",
            tvUrl = "$VIDKING_ORIGIN/tv/{tmdbId}/{season}/{episode}?autoPlay=true",
            priority = 100,
            isFallback = true
        )
    }
}

class WebEmbedProvider(
    private val resolver: WebEmbedResolver,
    private val spec: WebEmbedSpec
) : StreamProvider {
    override val id: String = spec.id
    override val displayName: String = spec.name
    override val priority: Int = spec.priority
    override val isEnabled: Boolean = true
    override val isFallback: Boolean = spec.isFallback

    override suspend fun resolve(identity: MediaIdentity): Result<List<VideoServer>> = try {
        Result.success(resolver.resolve(spec, identity))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
