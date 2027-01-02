@file:androidx.annotation.OptIn(
    androidx.media3.common.util.ExperimentalApi::class,
    androidx.media3.common.util.UnstableApi::class
)

package `in`.iambhvsh.haze.data.streaming

import android.net.Uri
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.text.SubtitleParser

@UnstableApi
class MatroskaSeekExtractorsFactory(
    private val dataSourceFactory: DataSource.Factory,
    private val upstream: ExtractorsFactory = DefaultExtractorsFactory()
) : ExtractorsFactory {

    override fun createExtractors(): Array<Extractor> =
        wrap(upstream.createExtractors(), null)

    override fun createExtractors(
        uri: Uri,
        responseHeaders: Map<String, List<String>>
    ): Array<Extractor> = wrap(upstream.createExtractors(uri, responseHeaders), uri)

    @Deprecated("Deprecated in Media3 ExtractorsFactory")
    @Suppress("DEPRECATION")
    override fun experimentalSetTextTrackTranscodingEnabled(
        textTrackTranscodingEnabled: Boolean
    ): ExtractorsFactory {
        upstream.experimentalSetTextTrackTranscodingEnabled(textTrackTranscodingEnabled)
        return this
    }

    override fun setSubtitleParserFactory(
        subtitleParserFactory: SubtitleParser.Factory
    ): ExtractorsFactory {
        upstream.setSubtitleParserFactory(subtitleParserFactory)
        return this
    }

    private fun wrap(extractors: Array<Extractor>, uri: Uri?): Array<Extractor> =
        Array(extractors.size) { index ->
            val extractor = extractors[index]
            if (extractor is MatroskaExtractor) {
                MatroskaSeekRecoveringExtractor(extractor, uri, dataSourceFactory)
            } else {
                extractor
            }
        }
}

@UnstableApi
private class MatroskaSeekRecoveringExtractor(
    private val delegate: MatroskaExtractor,
    private val uri: Uri?,
    private val dataSourceFactory: DataSource.Factory
) : Extractor {

    private val capture = CaptureBuffer()

    override fun sniff(input: ExtractorInput): Boolean = delegate.sniff(input)

    override fun init(output: ExtractorOutput) {
        delegate.init(RecoveringExtractorOutput(output, capture, uri, dataSourceFactory))
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int =
        delegate.read(CapturingExtractorInput(input, capture), seekPosition)

    override fun seek(position: Long, timeUs: Long) {
        delegate.seek(position, timeUs)
    }

    override fun release() {
        delegate.release()
    }

    override fun getUnderlyingImplementation(): Extractor = delegate
}

@UnstableApi
private class RecoveringExtractorOutput(
    private val delegate: ExtractorOutput,
    private val capture: CaptureBuffer,
    private val uri: Uri?,
    private val dataSourceFactory: DataSource.Factory
) : ExtractorOutput {

    override fun track(id: Int, type: Int): TrackOutput =
        RecoveringTrackOutput(delegate.track(id, type), id, capture)

    override fun endTracks() {
        delegate.endTracks()
    }

    override fun seekMap(seekMap: SeekMap) {
        val recovered = if (uri != null && seekMap is SeekMap.Unseekable) {
            MatroskaSeekRecovery.recover(
                capture.buffer,
                capture.length,
                uri,
                dataSourceFactory,
                seekMap.durationUs
            )
        } else {
            null
        }
        delegate.seekMap(recovered ?: seekMap)
    }
}

@UnstableApi
private class RecoveringTrackOutput(
    private val delegate: TrackOutput,
    private val trackNumber: Int,
    private val capture: CaptureBuffer
) : TrackOutput {

    override fun format(format: Format) {
        delegate.format(MatroskaLanguageFix.fix(format, trackNumber, capture))
    }

    override fun sampleData(
        input: DataReader,
        length: Int,
        allowEndOfInput: Boolean,
        sampleDataPart: Int
    ): Int = delegate.sampleData(input, length, allowEndOfInput, sampleDataPart)

    override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean): Int =
        delegate.sampleData(input, length, allowEndOfInput)

    override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
        delegate.sampleData(data, length, sampleDataPart)
    }

    override fun sampleData(data: ParsableByteArray, length: Int) {
        delegate.sampleData(data, length)
    }

    override fun sampleMetadata(
        timeUs: Long,
        flags: Int,
        size: Int,
        offset: Int,
        cryptoData: TrackOutput.CryptoData?
    ) {
        delegate.sampleMetadata(timeUs, flags, size, offset, cryptoData)
    }
}
