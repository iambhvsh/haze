package `in`.iambhvsh.haze.data.playback

import android.media.audiofx.LoudnessEnhancer
import android.util.Log

/** Uses [LoudnessEnhancer] instead of linear PCM scaling to avoid digital clipping. */
class VolumeBooster {
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0
    private var currentBoostPercent: Int = 100

    fun attachSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || (audioSessionId == currentSessionId && loudnessEnhancer != null)) return
        currentSessionId = audioSessionId
        releaseEnhancer()
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                applyGain(currentBoostPercent)
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to initialize LoudnessEnhancer for session $audioSessionId: ${error.message}")
        }
    }

    fun setBoostPercentage(percent: Int) {
        currentBoostPercent = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        applyGain(currentBoostPercent)
    }

    private fun applyGain(percent: Int) {
        val enhancer = loudnessEnhancer ?: return
        if (percent <= MIN_PERCENT) {
            runCatching { enhancer.enabled = false }
            return
        }

        // 100..200% -> 0..600 mB (+6 dB); 200..300% -> 600..1000 mB (+10 dB).
        val targetGainMb = when {
            percent <= 200 -> (percent - 100) * 6
            else -> 600 + (percent - 200) * 4
        }

        runCatching {
            enhancer.setTargetGain(targetGainMb)
            enhancer.enabled = true
        }.onFailure { error ->
            Log.w(TAG, "Failed to set LoudnessEnhancer gain to $targetGainMb mB: ${error.message}")
        }
    }

    fun release() {
        releaseEnhancer()
        currentSessionId = 0
    }

    private fun releaseEnhancer() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    companion object {
        private const val TAG = "VolumeBooster"
        const val MIN_PERCENT = 100
        const val MAX_PERCENT = 300

        val BOOST_PRESETS = listOf(100, 125, 150, 200, 250, 300)
    }
}
