@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package `in`.iambhvsh.haze.data.downloads

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import `in`.iambhvsh.haze.data.streaming.ImagePrefixStrippingDataSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.Locale

private const val EXPORT_BUFFER_SIZE = 64 * 1024
private const val MAX_EXPORT_PLAYLIST_BYTES = 8 * 1024 * 1024
private val EXPORT_PLAYLIST_MAGIC = "#EXTM3U".toByteArray(Charsets.US_ASCII)

private val VIDEO_MIME_TYPES = mapOf(
    "mp4" to "video/mp4",
    "m4v" to "video/mp4",
    "mkv" to "video/x-matroska",
    "webm" to "video/webm",
    "ts" to "video/mp2t"
)

internal sealed interface ExportPlan {
    val extension: String
    val mimeType: String

    data class Progressive(override val extension: String, override val mimeType: String) : ExportPlan

    data class Segments(
        val parts: List<DataSpec>,
        override val extension: String,
        override val mimeType: String
    ) : ExportPlan
}

/** The download cache first; anything missing is fetched with the download's own headers. */
@OptIn(UnstableApi::class)
internal fun DownloadStorageExporter.exportDataSourceFor(download: DownloadEntity): DataSource {
    val headers = download.requestHeadersJson
        ?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() }
        .orEmpty()
    val userAgent = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
    val http = DefaultHttpDataSource.Factory()
        .setUserAgent(userAgent ?: BROWSER_USER_AGENT)
        .setDefaultRequestProperties(headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) })
        .setAllowCrossProtocolRedirects(true)
    val cached = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(http)
        // Read-only, as for the player: the download cache is never evicted, so bytes fetched
        // here would stay on the device under no download.
        .setCacheWriteDataSinkFactory(null)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        .createDataSource()
    return ImagePrefixStrippingDataSource(cached)
}

@OptIn(UnstableApi::class)
internal fun DownloadStorageExporter.planExport(download: DownloadEntity, dataSource: DataSource): ExportPlan {
    val playlist = readPlaylistOrNull(dataSource, download.uri)
        ?: return progressivePlan(download.uri)
    return segmentsPlan(dataSource, download.uri, playlist, followedVariant = false)
}

/** The playlist text when [url] is an HLS playlist, or null for a plain video file. */
@OptIn(UnstableApi::class)
private fun DownloadStorageExporter.readPlaylistOrNull(dataSource: DataSource, url: String): String? {
    val output = ByteArrayOutputStream()
    try {
        dataSource.open(DataSpec(Uri.parse(url)))
        val buffer = ByteArray(EXPORT_BUFFER_SIZE)
        var checked = false
        while (true) {
            val read = dataSource.read(buffer, 0, buffer.size)
            if (read == C.RESULT_END_OF_INPUT) break
            output.write(buffer, 0, read)
            // A video file is recognised from its first bytes, without reading it all.
            if (!checked && output.size() >= EXPORT_PLAYLIST_MAGIC.size) {
                if (!output.toByteArray().copyOf(EXPORT_PLAYLIST_MAGIC.size).contentEquals(EXPORT_PLAYLIST_MAGIC)) {
                    return null
                }
                checked = true
            }
            if (output.size() > MAX_EXPORT_PLAYLIST_BYTES) {
                throw ExportException(context.getString(R.string.dl_save_unsupported))
            }
        }
    } finally {
        runCatching { dataSource.close() }
    }
    return output.toString(Charsets.UTF_8.name()).takeIf { it.startsWith("#EXTM3U") }
}

@OptIn(UnstableApi::class)
private fun DownloadStorageExporter.segmentsPlan(
    dataSource: DataSource,
    playlistUrl: String,
    text: String,
    followedVariant: Boolean
): ExportPlan {
    val base = playlistUrl.toHttpUrlOrNull()
    fun resolve(reference: String) = base?.resolve(reference)?.toString() ?: reference
    val lines = text.lines().map(String::trim).filter { it.isNotEmpty() }

    if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
        // A master playlist: one rendition plays on its own only if audio isn't separate.
        val separateAudio = lines.any { it.startsWith("#EXT-X-MEDIA") && "TYPE=AUDIO" in it && "URI=" in it }
        if (separateAudio || followedVariant) throw ExportException(context.getString(R.string.dl_save_unsupported))
        val variant = lines.withIndex()
            .filter { it.value.startsWith("#EXT-X-STREAM-INF") }
            .mapNotNull { (index, info) ->
                val uri = lines.getOrNull(index + 1)?.takeUnless { it.startsWith("#") } ?: return@mapNotNull null
                val bandwidth = Regex("BANDWIDTH=(\\d+)").find(info)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                bandwidth to resolve(uri)
            }
            .maxByOrNull { it.first }
            ?.second
            ?: throw ExportException(context.getString(R.string.dl_save_unsupported))
        val variantText = readPlaylistOrNull(dataSource, variant)
            ?: throw ExportException(context.getString(R.string.dl_save_unsupported))
        return segmentsPlan(dataSource, variant, variantText, followedVariant = true)
    }

    val encrypted = lines.any { line ->
        line.startsWith("#EXT-X-KEY") && !line.contains("METHOD=NONE")
    }
    if (encrypted) throw ExportException(context.getString(R.string.dl_save_protected))

    val parts = mutableListOf<DataSpec>()
    var fragmented = false
    var pendingRange: Pair<Long, Long?>? = null
    val nextOffset = mutableMapOf<String, Long>()
    for (line in lines) {
        when {
            line.startsWith("#EXT-X-MAP") -> {
                fragmented = true
                val uri = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.get(1) ?: continue
                val range = Regex("BYTERANGE=\"(\\d+)(?:@(\\d+))?\"").find(line)
                val spec = if (range != null) {
                    DataSpec.Builder().setUri(resolve(uri))
                        .setPosition(range.groupValues[2].toLongOrNull() ?: 0L)
                        .setLength(range.groupValues[1].toLong())
                        .build()
                } else {
                    DataSpec(Uri.parse(resolve(uri)))
                }
                parts += spec
            }
            line.startsWith("#EXT-X-BYTERANGE:") -> {
                val value = line.substringAfter(':')
                pendingRange = value.substringBefore('@').toLong() to value.substringAfter('@', "").toLongOrNull()
            }
            !line.startsWith("#") -> {
                val url = resolve(line)
                val range = pendingRange
                pendingRange = null
                parts += if (range == null) {
                    DataSpec(Uri.parse(url))
                } else {
                    val position = range.second ?: nextOffset[url] ?: 0L
                    nextOffset[url] = position + range.first
                    DataSpec.Builder().setUri(url).setPosition(position).setLength(range.first).build()
                }
            }
        }
    }
    if (parts.isEmpty()) throw ExportException(context.getString(R.string.dl_save_unsupported))
    return if (fragmented) {
        ExportPlan.Segments(parts, "mp4", "video/mp4")
    } else {
        ExportPlan.Segments(parts, "ts", "video/mp2t")
    }
}

private fun progressivePlan(url: String): ExportPlan.Progressive {
    val extension = Uri.parse(url).lastPathSegment
        ?.substringAfterLast('.', "")
        ?.lowercase(Locale.US)
        ?.takeIf { it in VIDEO_MIME_TYPES }
        ?: "mp4"
    return ExportPlan.Progressive(extension, VIDEO_MIME_TYPES.getValue(extension))
}

@OptIn(UnstableApi::class)
internal suspend fun copyProgressive(
    download: DownloadEntity,
    dataSource: DataSource,
    output: OutputStream,
    onProgress: (Int) -> Unit
) {
    val expected = download.totalBytes.takeIf { it > 0 }
    var copied = 0L
    copyData(dataSource, DataSpec(Uri.parse(download.uri)), output) { read ->
        copied += read
        if (expected != null) onProgress(((copied * 100) / expected).toInt().coerceIn(0, 99))
    }
    onProgress(100)
}

@OptIn(UnstableApi::class)
internal suspend fun copySegments(
    plan: ExportPlan.Segments,
    dataSource: DataSource,
    output: OutputStream,
    onProgress: (Int) -> Unit
) {
    plan.parts.forEachIndexed { index, spec ->
        // A missing segment would leave a gap; the whole export fails instead.
        copyData(dataSource, spec, output) {}
        onProgress(((index + 1) * 100) / plan.parts.size)
    }
}

@OptIn(UnstableApi::class)
private suspend fun copyData(dataSource: DataSource, spec: DataSpec, output: OutputStream, onRead: (Int) -> Unit) {
    val buffer = ByteArray(EXPORT_BUFFER_SIZE)
    try {
        dataSource.open(spec)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = dataSource.read(buffer, 0, buffer.size)
            if (read == C.RESULT_END_OF_INPUT) break
            output.write(buffer, 0, read)
            onRead(read)
        }
    } finally {
        runCatching { dataSource.close() }
    }
}
