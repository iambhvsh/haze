package `in`.iambhvsh.haze.data.streaming

import java.math.BigInteger

internal class EbmlHeader(
    val id: Long,
    val contentStart: Int,
    val contentSize: Long
)

internal object MatroskaEbml {
    const val ID_EBML = 0x1A45DFA3L
    const val ID_SEGMENT = 0x18538067L
    const val ID_SEEK_HEAD = 0x114D9B74L
    const val ID_SEEK = 0x4DBBL
    const val ID_SEEK_ID = 0x53ABL
    const val ID_SEEK_POSITION = 0x53ACL
    const val ID_INFO = 0x1549A966L
    const val ID_TIMECODE_SCALE = 0x2AD7B1L
    const val ID_TRACKS = 0x1654AE6BL
    const val ID_TRACK_ENTRY = 0xAEL
    const val ID_TRACK_NUMBER = 0xD7L
    const val ID_TRACK_TYPE = 0x83L
    const val ID_LANGUAGE = 0x22B59CL
    const val ID_LANGUAGE_BCP47 = 0x22B59DL
    const val ID_CLUSTER = 0x1F43B675L
    const val ID_CUES = 0x1C53BB6BL
    const val ID_CUE_POINT = 0xBBL
    const val ID_CUE_TIME = 0xB3L
    const val ID_CUE_TRACK_POSITIONS = 0xB7L
    const val ID_CUE_TRACK = 0xF7L
    const val ID_CUE_CLUSTER_POSITION = 0xF1L
    const val TRACK_TYPE_VIDEO = 1L

    internal class Track(
        val number: Int,
        val type: Long?,
        val language: String?,
        val languageBcp47: String?
    )

    internal class Head(
        val segmentStart: Long,
        val segmentSize: Long,
        val seekEntries: Map<Long, Long>,
        val timecodeScale: Long,
        val tracks: List<Track>
    )

    internal class Cues(
        val timesUs: LongArray,
        val clusterPositions: LongArray
    )

    fun readHeader(data: ByteArray, position: Int, limit: Int): EbmlHeader? {
        if (position !in 0 until limit) return null
        val (id, afterId) = readElementId(data, position, limit) ?: return null
        val (size, afterSize) = readVintSize(data, afterId, limit) ?: return null
        return EbmlHeader(id, afterSize, size)
    }

    fun isComplete(header: EbmlHeader, limit: Int): Boolean =
        header.contentSize >= 0L &&
            header.contentSize <= (limit - header.contentStart).toLong()

    fun parseHead(data: ByteArray, length: Int): Head? {
        if (length <= 0) return null
        val limit = minOf(length, data.size)
        val ebml = readHeader(data, 0, limit) ?: return null
        if (ebml.id != ID_EBML || !isComplete(ebml, limit)) return null
        val segmentOffset = ebml.contentStart + ebml.contentSize.toInt()
        if (segmentOffset >= limit) return null
        val segment = readHeader(data, segmentOffset, limit) ?: return null
        if (segment.id != ID_SEGMENT) return null
        val segmentStart = segment.contentStart.toLong()
        val segmentSize = segment.contentSize
        val declaredEnd = if (segmentSize >= 0L && segmentSize <= Long.MAX_VALUE - segmentStart) {
            segmentStart + segmentSize
        } else {
            Long.MAX_VALUE
        }
        val scanEnd = minOf(limit.toLong(), declaredEnd).toInt()
        val seekEntries = LinkedHashMap<Long, Long>()
        var timecodeScale = 1_000_000L
        val tracks = ArrayList<Track>()
        var position = segment.contentStart
        while (position < scanEnd) {
            val header = readHeader(data, position, scanEnd) ?: break
            if (header.id == ID_CLUSTER) break
            val declared = if (header.contentSize >= 0L) {
                header.contentStart.toLong() + header.contentSize
            } else {
                Long.MAX_VALUE
            }
            val fullyCaptured = header.contentSize >= 0L && declared <= scanEnd.toLong()
            val childEnd = minOf(scanEnd.toLong(), declared).toInt()
            when (header.id) {
                ID_SEEK_HEAD -> parseSeekHeadEntries(data, header.contentStart, childEnd, seekEntries)
                ID_INFO -> parseInfo(data, header.contentStart, childEnd) { timecodeScale = it }
                ID_TRACKS -> parseTracks(data, header.contentStart, childEnd, tracks)
            }
            if (!fullyCaptured) break
            position = childEnd
        }
        return Head(segmentStart, segmentSize, seekEntries, timecodeScale, tracks)
    }

    fun parseSeekHeadEntries(
        data: ByteArray,
        start: Int,
        end: Int,
        out: MutableMap<Long, Long>
    ) {
        var position = start
        while (position < end) {
            val seek = readHeader(data, position, end) ?: return
            if (!isComplete(seek, end)) return
            val seekEnd = (seek.contentStart + seek.contentSize).toInt()
            if (seek.id == ID_SEEK) {
                var seekId: Long? = null
                var seekPosition: Long? = null
                var valid = true
                var childPosition = seek.contentStart
                while (childPosition < seekEnd) {
                    val child = readHeader(data, childPosition, seekEnd)
                    if (child == null || !isComplete(child, seekEnd)) {
                        valid = false
                        break
                    }
                    val childEnd = (child.contentStart + child.contentSize).toInt()
                    when (child.id) {
                        ID_SEEK_ID -> seekId = readElementIdValue(data, child.contentStart, childEnd)
                        ID_SEEK_POSITION -> seekPosition = readUnsigned(data, child.contentStart, childEnd)
                    }
                    childPosition = childEnd
                }
                if (valid && seekId != null && seekPosition != null && seekPosition >= 0L) {
                    out.putIfAbsent(seekId, seekPosition)
                }
            }
            position = seekEnd
        }
    }

    internal fun readElementId(data: ByteArray, start: Int, limit: Int): Pair<Long, Int>? {
        if (start >= limit) return null
        val first = data[start].toInt() and 0xFF
        if (first == 0) return null
        var length = 1
        var mask = 0x80
        while (length <= 4 && (first and mask) == 0) {
            length++
            mask = mask shr 1
        }
        if (length > 4 || start + length > limit) return null
        var value = 0L
        for (index in 0 until length) {
            value = (value shl 8) or (data[start + index].toLong() and 0xFF)
        }
        return value to (start + length)
    }

    internal fun readVintSize(data: ByteArray, start: Int, limit: Int): Pair<Long, Int>? {
        if (start >= limit) return null
        val first = data[start].toInt() and 0xFF
        if (first == 0) return null
        var length = 1
        var mask = 0x80
        while (length <= 8 && (first and mask) == 0) {
            length++
            mask = mask shr 1
        }
        if (length > 8 || start + length > limit) return null
        var value = (first and (mask - 1)).toLong()
        for (index in 1 until length) {
            value = (value shl 8) or (data[start + index].toLong() and 0xFF)
        }
        val maxValue = (1L shl (7 * length)) - 1L
        return (if (value == maxValue) -1L else value) to (start + length)
    }

    internal fun readUnsigned(data: ByteArray, start: Int, end: Int): Long? {
        val size = end - start
        if (size !in 1..8) return null
        var value = 0L
        for (index in start until end) {
            value = (value shl 8) or (data[index].toLong() and 0xFF)
        }
        return if (value < 0L) null else value
    }

    internal fun readElementIdValue(data: ByteArray, start: Int, end: Int): Long? {
        val size = end - start
        if (size !in 1..4) return null
        var value = 0L
        for (index in start until end) {
            value = (value shl 8) or (data[index].toLong() and 0xFF)
        }
        return value
    }

    internal fun readString(data: ByteArray, start: Int, end: Int): String? {
        val size = end - start
        if (size !in 1..128) return null
        val text = String(data, start, size, Charsets.UTF_8)
            .trim { it == '\u0000' || it.isWhitespace() }
        return text.ifEmpty { null }
    }

    internal fun scaleTimecode(timecode: Long, timecodeScale: Long): Long {
        if (timecode <= 0L || timecodeScale <= 0L) return 0L
        return if (timecode <= Long.MAX_VALUE / timecodeScale) {
            timecode * timecodeScale / 1000L
        } else {
            BigInteger.valueOf(timecode)
                .multiply(BigInteger.valueOf(timecodeScale))
                .divide(BigInteger.valueOf(1000L))
                .toLong()
        }
    }
}
