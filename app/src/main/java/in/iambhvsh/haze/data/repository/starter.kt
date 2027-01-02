package `in`.iambhvsh.haze.data.repository

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.service.HlsDownloadService
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.domain.model.DownloadStatus
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.repository.SourcePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

private val RESOLUTION_TIMEOUT = 30.seconds

@OptIn(UnstableApi::class)
internal fun DownloadRepositoryImpl.resolveAndStart(target: DownloadTarget, preference: SourcePreference? = null) {
    resolutionJobs.remove(target.id)?.cancel()
    val job = scope.launch(start = CoroutineStart.LAZY) {
        resolutionSlots.withPermit {
            val server = findDownloadableServer(target, preference)
            if (server == null) {
                dao.updateProgress(target.id, DownloadStatus.FAILED, 0, 0, 0, context.getString(R.string.dl_no_source))
            } else {
                try {
                    startDownload(server, target)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    dao.updateProgress(
                        target.id,
                        DownloadStatus.FAILED,
                        0,
                        0,
                        0,
                        error.message ?: context.getString(R.string.er_could_not_start)
                    )
                }
            }
        }
    }
    resolutionJobs[target.id] = job
    // Only drop this job's entry; a retry may already have registered a newer one.
    job.invokeOnCompletion { resolutionJobs.remove(target.id, job) }
    job.start()
}

@OptIn(UnstableApi::class)
private suspend fun DownloadRepositoryImpl.findDownloadableServer(
    target: DownloadTarget,
    preference: SourcePreference?
): VideoServer? {
    var latest = emptyList<VideoServer>()
    withTimeoutOrNull(RESOLUTION_TIMEOUT) {
        streamingRepository.resolveServers(target.toIdentity())
            .onEach { latest = it.servers }
            .first { it.isComplete }
    }
    val downloadable = latest.filter { it.isDownloadable }
    // The source the user picked, at the quality closest to theirs; otherwise the ranked best.
    preference?.let { wanted ->
        downloadable.filter { it.providerId == wanted.providerId }
            .minByOrNull { abs(it.quality.rank - wanted.qualityRank) }
            ?.let { return it }
    }
    // Servers arrive ranked best-first.
    return downloadable.firstOrNull()
}

@OptIn(UnstableApi::class)
internal suspend fun DownloadRepositoryImpl.startDownload(server: VideoServer, target: DownloadTarget) {
    val streamUrl = withContext(Dispatchers.IO) { singleRenditionUrl(server) }
    headerStore.register(streamUrl, server.headers)
    headerStore.register(server.url, server.headers)

    val request = DownloadRequest.Builder(target.id, Uri.parse(streamUrl))
        .setMimeType(if (server.isHls || streamUrl.isHlsUrl()) MimeTypes.APPLICATION_M3U8 else null)
        .build()

    dao.insertDownload(
        placeholderDownload(target).copy(
            uri = streamUrl,
            status = DownloadStatus.QUEUED,
            providerId = server.providerId,
            serverId = server.id,
            serverName = server.name,
            requestHeadersJson = json.encodeToString(server.headers),
            resolvedAt = server.resolvedAt
        )
    )
    // The stream's own subtitles, so Downloads can offer them for saving later, and the ones in
    // the languages chosen in Settings saved right away.
    val streamSubtitles = SavedSubtitleRepository.streamCandidates(server.providerName, server.subtitles, server.headers)
    try {
        savedSubtitles.rememberStreamSubtitles(target.mediaType, target.tmdbId, target.season, target.episode, streamSubtitles)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(DownloadRepositoryImpl.TAG, "Could not record stream subtitles for ${target.id}", error)
    }
    subtitleSaver.saveFor(target, streamSubtitles)
    withContext(Dispatchers.Main) {
        // Replace any older copy so segments from two different links never mix.
        if (media3.downloadIndex.getDownload(target.id) != null) media3.removeDownload(target.id)
        val started = runCatching {
            DownloadService.sendAddDownload(context, HlsDownloadService::class.java, request, true)
        }.isSuccess
        // Starting a foreground service from the background is blocked on Android 12+;
        // the manager still downloads while the app process is alive.
        if (!started) media3.addDownload(request)
    }
}

/** Picks the best HLS variant up to downloadMaxHeight unless audio is in a separate rendition. */
@OptIn(UnstableApi::class)
private fun DownloadRepositoryImpl.singleRenditionUrl(server: VideoServer): String {
    if (!server.isHls && !server.url.isHlsUrl()) return server.url
    val body = runCatching {
        client.newCall(
            Request.Builder()
                .url(server.url)
                .apply { server.headers.forEach { (name, value) -> header(name, value) } }
                .build()
        ).execute().use { response -> if (response.isSuccessful) response.body.string() else null }
    }.getOrNull() ?: return server.url

    if ("#EXT-X-STREAM-INF" !in body) return server.url
    if (Regex("#EXT-X-MEDIA:[^\\n]*TYPE=AUDIO[^\\n]*URI=").containsMatchIn(body)) return server.url

    val lines = body.lines().map(String::trim)
    val variants = lines.mapIndexedNotNull { index, line ->
        if (!line.startsWith("#EXT-X-STREAM-INF")) return@mapIndexedNotNull null
        val uri = lines.drop(index + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            ?: return@mapIndexedNotNull null
        val height = Regex("RESOLUTION=\\d+x(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val bandwidth = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        Triple(uri, height, bandwidth)
    }
    val maxHeight = appSettings.current.downloadMaxHeight
    val chosen = variants.filter { it.second in 1..maxHeight }.maxByOrNull { it.second * 10_000_000L + it.third }
        // Nothing that small: take the smallest listed size rather than the largest.
        ?: variants.filter { it.second > 0 }.minByOrNull { it.second }
        ?: variants.maxByOrNull { it.third }
        ?: return server.url
    return server.url.toHttpUrlOrNull()?.resolve(chosen.first)?.toString() ?: server.url
}

internal fun placeholderDownload(target: DownloadTarget) = DownloadEntity(
    downloadId = target.id,
    tmdbId = target.tmdbId,
    title = target.showTitle,
    posterPath = target.posterPath,
    mediaType = target.mediaType,
    season = target.season,
    episode = target.episode,
    uri = "",
    status = DownloadStatus.RESOLVING,
    progress = 0,
    showTitle = target.showTitle,
    episodeTitle = target.episodeTitle,
    stillPath = target.stillPath,
    year = target.year,
    isSmart = target.isSmart
)

internal fun DownloadEntity.toDownloadTarget() = DownloadTarget(
    tmdbId = tmdbId,
    mediaType = mediaType,
    season = season,
    episode = episode,
    showTitle = displayTitle,
    episodeTitle = episodeTitle,
    posterPath = posterPath,
    stillPath = stillPath,
    year = year,
    isSmart = isSmart
)

internal fun isMedia3Download(downloadId: String) = downloadId.startsWith("dl_") || downloadId.startsWith("hls_")

internal fun String.isHlsUrl(): Boolean = ".m3u8" in lowercase() || "/manifest" in lowercase()
