package `in`.iambhvsh.haze.data.streaming

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.ExtractorInput
import java.io.EOFException

@UnstableApi
internal class CapturingExtractorInput(
    private val input: ExtractorInput,
    private val capture: CaptureBuffer
) : ExtractorInput {

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val position = input.position
        val read = input.read(buffer, offset, length)
        if (read > 0) capture.append(position, buffer, offset, read)
        return read
    }

    override fun readFully(
        target: ByteArray,
        offset: Int,
        length: Int,
        allowEndOfInput: Boolean
    ): Boolean {
        val position = input.position
        val complete = input.readFully(target, offset, length, allowEndOfInput)
        val read = (input.position - position).toInt()
        if (read > 0) capture.append(position, target, offset, read)
        return complete
    }

    override fun readFully(target: ByteArray, offset: Int, length: Int) {
        val position = input.position
        input.readFully(target, offset, length)
        capture.append(position, target, offset, length)
    }

    override fun skip(length: Int): Int {
        val position = input.position
        if (length > 0 && !capture.sealed && capture.free > 0 &&
            position == capture.length.toLong()
        ) {
            val want = minOf(length, capture.free)
            var read = 0
            while (read < want) {
                val n = input.read(capture.buffer, capture.length, want - read)
                if (n <= 0) break
                read += n
            }
            capture.advance(read)
            if (read < want) return if (read > 0) read else C.RESULT_END_OF_INPUT
            if (read == length) return read
            capture.seal()
            val rest = input.skip(length - read)
            return if (rest == C.RESULT_END_OF_INPUT) read else read + rest
        }
        if (length > 0) capture.seal()
        return input.skip(length)
    }

    override fun skipFully(length: Int, allowEndOfInput: Boolean): Boolean {
        val position = input.position
        if (length > 0 && !capture.sealed && capture.free > 0 &&
            position == capture.length.toLong()
        ) {
            val want = minOf(length, capture.free)
            var read = 0
            while (read < want) {
                val n = input.read(capture.buffer, capture.length, want - read)
                if (n <= 0) {
                    if (read == 0 && allowEndOfInput) return false
                    throw EOFException()
                }
                read += n
            }
            capture.advance(read)
            if (read == length) return true
            capture.seal()
            return input.skipFully(length - read, allowEndOfInput)
        }
        if (length > 0) capture.seal()
        return input.skipFully(length, allowEndOfInput)
    }

    override fun skipFully(length: Int) {
        skipFully(length, false)
    }

    override fun peek(target: ByteArray, offset: Int, length: Int): Int =
        input.peek(target, offset, length)

    override fun peekFully(
        target: ByteArray,
        offset: Int,
        length: Int,
        allowEndOfInput: Boolean
    ): Boolean = input.peekFully(target, offset, length, allowEndOfInput)

    override fun peekFully(target: ByteArray, offset: Int, length: Int) {
        input.peekFully(target, offset, length)
    }

    override fun advancePeekPosition(length: Int, allowEndOfInput: Boolean): Boolean =
        input.advancePeekPosition(length, allowEndOfInput)

    override fun advancePeekPosition(length: Int) {
        input.advancePeekPosition(length)
    }

    override fun resetPeekPosition() {
        input.resetPeekPosition()
    }

    override fun getPeekPosition(): Long = input.peekPosition

    override fun getPosition(): Long = input.position

    override fun getLength(): Long = input.length

    override fun <E : Throwable> setRetryPosition(position: Long, e: E) {
        input.setRetryPosition(position, e)
    }
}

@UnstableApi
internal class CaptureBuffer {
    val buffer = ByteArray(CAPTURE_CAPACITY)
    var length = 0
        private set
    var sealed = false
        private set

    val free: Int get() = if (sealed) 0 else buffer.size - length

    fun append(position: Long, source: ByteArray, offset: Int, count: Int) {
        if (sealed || count <= 0) return
        if (position < 0L || position > length.toLong()) {
            sealed = true
            return
        }
        if (position + count <= length.toLong()) return
        val skip = (length - position).toInt()
        val dest = length
        val copy = minOf(count - skip, buffer.size - dest)
        if (copy <= 0) {
            sealed = true
            return
        }
        System.arraycopy(source, offset + skip, buffer, dest, copy)
        length += copy
        if (copy < count - skip || length == buffer.size) sealed = true
    }

    fun advance(count: Int) {
        if (count <= 0) return
        length = (length + count).coerceAtMost(buffer.size)
        if (length == buffer.size) sealed = true
    }

    fun seal() {
        sealed = true
    }

    private companion object {
        const val CAPTURE_CAPACITY = 512 * 1024
    }
}
