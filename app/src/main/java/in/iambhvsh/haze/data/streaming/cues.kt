package `in`.iambhvsh.haze.data.streaming

/**
 * The places a seek can start from, one per cluster. Many files index their subtitles as well,
 * so several entries share a cluster, and a subtitle's cluster need not hold a video keyframe.
 * Only [videoTrack]'s entries are used, or every entry when it is unknown or has none.
 */
internal fun MatroskaEbml.parseCues(
    data: ByteArray,
    timecodeScale: Long,
    videoTrack: Int?
): MatroskaEbml.Cues? =
    videoTrack?.let { readCues(data, timecodeScale, it) } ?: readCues(data, timecodeScale, null)

private fun MatroskaEbml.readCues(
    data: ByteArray,
    timecodeScale: Long,
    track: Int?
): MatroskaEbml.Cues? {
    val limit = data.size
    val times = LongList()
    val positions = LongList()
    var lastCluster = -1L
    var position = 0
    while (position < limit) {
        val header = readHeader(data, position, limit) ?: return null
        if (!isComplete(header, limit)) return null
        val childEnd = (header.contentStart + header.contentSize).toInt()
        if (header.id == MatroskaEbml.ID_CUE_POINT) {
            val point = parseCuePoint(data, header.contentStart, childEnd, timecodeScale, track)
            if (point != null && point.second != lastCluster) {
                times.add(point.first)
                positions.add(point.second)
                lastCluster = point.second
            }
        }
        position = childEnd
    }
    if (times.size == 0) return null
    return MatroskaEbml.Cues(times.toArray(), positions.toArray())
}

internal fun MatroskaEbml.parseInfo(
    data: ByteArray,
    start: Int,
    end: Int,
    onTimecodeScale: (Long) -> Unit
) {
    var position = start
    while (position < end) {
        val header = readHeader(data, position, end) ?: return
        if (!isComplete(header, end)) return
        val childEnd = (header.contentStart + header.contentSize).toInt()
        if (header.id == MatroskaEbml.ID_TIMECODE_SCALE) {
            val scale = readUnsigned(data, header.contentStart, childEnd)
            if (scale != null && scale > 0L) onTimecodeScale(scale)
        }
        position = childEnd
    }
}

internal fun MatroskaEbml.parseTracks(
    data: ByteArray,
    start: Int,
    end: Int,
    out: MutableList<MatroskaEbml.Track>
) {
    var position = start
    while (position < end) {
        val header = readHeader(data, position, end) ?: return
        if (!isComplete(header, end)) return
        val childEnd = (header.contentStart + header.contentSize).toInt()
        if (header.id == MatroskaEbml.ID_TRACK_ENTRY) {
            parseTrackEntry(data, header.contentStart, childEnd, out)
        }
        position = childEnd
    }
}

private fun MatroskaEbml.parseTrackEntry(
    data: ByteArray,
    start: Int,
    end: Int,
    out: MutableList<MatroskaEbml.Track>
) {
    var number: Long? = null
    var type: Long? = null
    var language: String? = null
    var languageBcp47: String? = null
    var position = start
    while (position < end) {
        val header = readHeader(data, position, end) ?: return
        if (!isComplete(header, end)) return
        val childEnd = (header.contentStart + header.contentSize).toInt()
        when (header.id) {
            MatroskaEbml.ID_TRACK_NUMBER -> number = readUnsigned(data, header.contentStart, childEnd)
            MatroskaEbml.ID_TRACK_TYPE -> type = readUnsigned(data, header.contentStart, childEnd)
            MatroskaEbml.ID_LANGUAGE -> language = readString(data, header.contentStart, childEnd)
            MatroskaEbml.ID_LANGUAGE_BCP47 -> languageBcp47 = readString(data, header.contentStart, childEnd)
        }
        position = childEnd
    }
    val trackNumber = number
    if (trackNumber != null && trackNumber in 1..Int.MAX_VALUE.toLong()) {
        out += MatroskaEbml.Track(trackNumber.toInt(), type, language, languageBcp47)
    }
}

private fun MatroskaEbml.parseCuePoint(
    data: ByteArray,
    start: Int,
    end: Int,
    timecodeScale: Long,
    track: Int?
): Pair<Long, Long>? {
    var timeUs: Long? = null
    var clusterPosition: Long? = null
    var position = start
    while (position < end) {
        val header = readHeader(data, position, end) ?: return null
        if (!isComplete(header, end)) return null
        val childEnd = (header.contentStart + header.contentSize).toInt()
        when (header.id) {
            MatroskaEbml.ID_CUE_TIME -> {
                if (timeUs == null) {
                    val raw = readUnsigned(data, header.contentStart, childEnd) ?: return null
                    timeUs = scaleTimecode(raw, timecodeScale)
                }
            }
            MatroskaEbml.ID_CUE_TRACK_POSITIONS -> {
                if (clusterPosition == null) {
                    clusterPosition = clusterPositionFor(track, data, header.contentStart, childEnd)
                }
            }
        }
        position = childEnd
    }
    val time = timeUs
    val cluster = clusterPosition
    return if (time != null && cluster != null) time to cluster else null
}

/** The cluster this entry points at, or null when it is about a track other than [track]. */
private fun MatroskaEbml.clusterPositionFor(
    track: Int?,
    data: ByteArray,
    start: Int,
    end: Int
): Long? {
    var position = start
    var cluster: Long? = null
    var cueTrack: Long? = null
    while (position < end) {
        val header = readHeader(data, position, end) ?: break
        if (!isComplete(header, end)) break
        val childEnd = (header.contentStart + header.contentSize).toInt()
        when (header.id) {
            MatroskaEbml.ID_CUE_TRACK -> cueTrack = readUnsigned(data, header.contentStart, childEnd)
            MatroskaEbml.ID_CUE_CLUSTER_POSITION ->
                if (cluster == null) cluster = readUnsigned(data, header.contentStart, childEnd)
        }
        position = childEnd
    }
    return cluster.takeIf { track == null || cueTrack == track.toLong() }
}

private class LongList {
    private var values = LongArray(64)
    var size = 0
        private set

    fun add(value: Long) {
        if (size == values.size) values = values.copyOf(values.size * 2)
        values[size++] = value
    }

    fun toArray(): LongArray = values.copyOf(size)
}
