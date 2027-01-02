package `in`.iambhvsh.haze.data.streaming

import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.extractor.ChunkIndex
import java.io.IOException
import java.util.Locale

@UnstableApi
internal object MatroskaLanguageFix {
    private val BCP47_REGEX = Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$")

    fun fix(format: Format, trackNumber: Int, capture: CaptureBuffer): Format {
        if (trackNumber <= 0 || capture.length == 0) return format
        val head = MatroskaEbml.parseHead(capture.buffer, capture.length) ?: return format
        val track = head.tracks.firstOrNull { it.number == trackNumber } ?: return format
        val rawLanguage = track.language
        val rawUnset = rawLanguage.isNullOrBlank() ||
            rawLanguage.equals("und", ignoreCase = true) ||
            rawLanguage.equals("unknown", ignoreCase = true)
        if (!rawUnset) return format
        val bcp47 = normalizeBcp47(track.languageBcp47) ?: return format
        if (format.language == bcp47) return format
        return runCatching { format.buildUpon().setLanguage(bcp47).build() }.getOrDefault(format)
    }

    private fun normalizeBcp47(value: String?): String? {
        val cleaned = value?.trim()?.replace('_', '-') ?: return null
        if (cleaned.isEmpty() || cleaned.equals("und", ignoreCase = true)) return null
        if (!BCP47_REGEX.matches(cleaned)) return null
        val tag = runCatching { Locale.forLanguageTag(cleaned).toLanguageTag() }.getOrNull() ?: return null
        if (tag.isEmpty() || tag.equals("und", ignoreCase = true)) return null
        if (!BCP47_REGEX.matches(tag)) return null
        return tag
    }
}

@UnstableApi
internal object MatroskaSeekRecovery {
    private const val TAG = "MatroskaSeekRecovery"
    private const val HEADER_BYTES = 16
    private const val SEEK_HEAD_READ_BYTES = 4096
    private const val MAX_SEEK_HEAD_BYTES = 64 * 1024
    private const val MAX_CUES_BYTES = 4 * 1024 * 1024
    private const val MAX_SEEK_HOPS = 8

    fun recover(
        data: ByteArray,
        length: Int,
        uri: Uri,
        dataSourceFactory: DataSource.Factory,
        durationUs: Long
    ): ChunkIndex? {
        if (durationUs == C.TIME_UNSET || durationUs <= 0L) return null
        return try {
            recoverInternal(data, length, uri, dataSourceFactory, durationUs)
        } catch (e: Exception) {
            Log.d(TAG, "Could not read Matroska cues: ${e.message}")
            null
        }
    }

    private fun recoverInternal(
        data: ByteArray,
        length: Int,
        uri: Uri,
        dataSourceFactory: DataSource.Factory,
        durationUs: Long
    ): ChunkIndex? {
        val head = MatroskaEbml.parseHead(data, length) ?: return null
        if (head.segmentSize < 0L) return null
        val segmentStart = head.segmentStart
        val segmentEnd = segmentStart + head.segmentSize
        if (segmentEnd <= segmentStart) return null

        var cuesPosition: Long? = null
        head.seekEntries[MatroskaEbml.ID_CUES]?.let { offset ->
            val absolute = segmentStart + offset
            if (absolute in segmentStart until segmentEnd) cuesPosition = absolute
        }
        var nextSeekHead: Long? = head.seekEntries[MatroskaEbml.ID_SEEK_HEAD]?.let {
            segmentStart + it
        }
        val visited = HashSet<Long>()
        var hops = 0
        while (cuesPosition == null && nextSeekHead != null && hops < MAX_SEEK_HOPS) {
            val position = nextSeekHead
            nextSeekHead = null
            hops++
            if (position !in segmentStart until segmentEnd) break
            if (!visited.add(position)) break
            val entries = readSeekHeadEntries(uri, position, dataSourceFactory) ?: break
            val cuesOffset = entries[MatroskaEbml.ID_CUES]
            if (cuesOffset != null) {
                val absolute = segmentStart + cuesOffset
                if (absolute in segmentStart until segmentEnd) cuesPosition = absolute
                if (cuesPosition != null) break
            }
            val next = entries[MatroskaEbml.ID_SEEK_HEAD]?.let { segmentStart + it }
            if (next != null) nextSeekHead = next
        }
        val cuesAbsolute = cuesPosition ?: return null

        val headerBytes = readAt(uri, cuesAbsolute, HEADER_BYTES, dataSourceFactory) ?: return null
        val cuesHeader = MatroskaEbml.readHeader(headerBytes, 0, headerBytes.size) ?: return null
        if (cuesHeader.id != MatroskaEbml.ID_CUES) return null
        val cuesSize = cuesHeader.contentSize
        if (cuesSize !in 1L..MAX_CUES_BYTES.toLong()) return null
        val payloadPosition = cuesAbsolute + cuesHeader.contentStart
        if (payloadPosition + cuesSize > segmentEnd) return null
        val payload = readAt(uri, payloadPosition, cuesSize.toInt(), dataSourceFactory) ?: return null
        if (payload.size != cuesSize.toInt()) return null
        val videoTrack = head.tracks.firstOrNull { it.type == MatroskaEbml.TRACK_TYPE_VIDEO }?.number
        val cues = MatroskaEbml.parseCues(payload, head.timecodeScale, videoTrack) ?: return null
        return buildSeekMap(cues, segmentStart, segmentEnd, durationUs)
    }

    private fun readSeekHeadEntries(
        uri: Uri,
        position: Long,
        dataSourceFactory: DataSource.Factory
    ): Map<Long, Long>? {
        val prefix = readAt(uri, position, SEEK_HEAD_READ_BYTES, dataSourceFactory) ?: return null
        val header = MatroskaEbml.readHeader(prefix, 0, prefix.size) ?: return null
        if (header.id != MatroskaEbml.ID_SEEK_HEAD) return null
        if (header.contentSize !in 0L..MAX_SEEK_HEAD_BYTES.toLong()) return null
        val total = header.contentStart + header.contentSize.toInt()
        if (total < header.contentStart) return null
        val whole: ByteArray
        if (prefix.size >= total) {
            whole = prefix
        } else {
            val rest = readAt(
                uri,
                position + prefix.size,
                total - prefix.size,
                dataSourceFactory
            ) ?: return null
            if (rest.size != total - prefix.size) return null
            whole = prefix.copyOf(total)
            System.arraycopy(rest, 0, whole, prefix.size, rest.size)
        }
        val entries = LinkedHashMap<Long, Long>()
        MatroskaEbml.parseSeekHeadEntries(whole, header.contentStart, total, entries)
        return entries
    }

    private fun buildSeekMap(
        cues: MatroskaEbml.Cues,
        segmentStart: Long,
        segmentEnd: Long,
        durationUs: Long
    ): ChunkIndex? {
        val count = cues.timesUs.size
        if (count == 0 || cues.clusterPositions.size != count) return null
        var times = cues.timesUs.copyOf()
        var offsets = LongArray(count)
        for (i in 0 until count) {
            val position = cues.clusterPositions[i]
            if (position < 0L) return null
            val offset = segmentStart + position
            if (offset !in segmentStart until segmentEnd) return null
            offsets[i] = offset
        }
        for (i in 0 until count) {
            if (times[i] < 0L) return null
            if (i > 0) {
                if (times[i] < times[i - 1]) return null
                if (offsets[i] <= offsets[i - 1]) return null
            }
        }
        var sizes = IntArray(count)
        var durations = LongArray(count)
        for (i in 0 until count - 1) {
            val delta = offsets[i + 1] - offsets[i]
            if (delta <= 0L) return null
            sizes[i] = if (delta > Int.MAX_VALUE.toLong()) Int.MAX_VALUE else delta.toInt()
            durations[i] = times[i + 1] - times[i]
        }
        val lastSize = segmentEnd - offsets[count - 1]
        if (lastSize <= 0L) return null
        sizes[count - 1] = if (lastSize > Int.MAX_VALUE.toLong()) Int.MAX_VALUE else lastSize.toInt()
        durations[count - 1] = durationUs - times[count - 1]
        if (durations[count - 1] <= 0L) {
            if (count == 1) return null
            sizes = sizes.copyOf(count - 1)
            offsets = offsets.copyOf(count - 1)
            durations = durations.copyOf(count - 1)
            times = times.copyOf(count - 1)
        }
        if (sizes.isEmpty()) return null
        if (times[times.size - 1] >= durationUs) return null
        return ChunkIndex(sizes, offsets, durations, times)
    }

    private fun readAt(
        uri: Uri,
        position: Long,
        length: Int,
        dataSourceFactory: DataSource.Factory
    ): ByteArray? {
        if (position < 0L || length <= 0) return null
        val spec = DataSpec.Builder()
            .setUri(uri)
            .setPosition(position)
            .setLength(length.toLong())
            .build()
        val source = dataSourceFactory.createDataSource()
        try {
            source.open(spec)
            val output = ByteArray(length)
            var total = 0
            while (total < length) {
                val read = source.read(output, total, length - total)
                if (read == C.RESULT_END_OF_INPUT || read <= 0) break
                total += read
            }
            return if (total == length) output else output.copyOf(total)
        } catch (e: IOException) {
            return null
        } finally {
            try {
                source.close()
            } catch (e: IOException) {
                Log.d(TAG, "Failed to close Matroska data source: ${e.message}")
            }
        }
    }
}
