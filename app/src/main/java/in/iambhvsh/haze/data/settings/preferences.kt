package `in`.iambhvsh.haze.data.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayerPreferences @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _captionStyle = MutableStateFlow(loadCaptionStyle())
    val captionStyle: StateFlow<CaptionStyleSettings> = _captionStyle.asStateFlow()

    private val _audioLanguage = MutableStateFlow(prefs.getString(KEY_AUDIO, null))
    val audioLanguage: StateFlow<String?> = _audioLanguage.asStateFlow()

    private val _subtitleLanguage = MutableStateFlow(prefs.getString(KEY_SUBTITLE, null))
    val subtitleLanguage: StateFlow<String?> = _subtitleLanguage.asStateFlow()

    fun setCaptionStyle(style: CaptionStyleSettings) {
        _captionStyle.value = style
        prefs.edit().putString(KEY_CAPTION_STYLE, json.encodeToString(CaptionStyleSettings.serializer(), style)).apply()
    }

    fun setAudioLanguage(language: String?) {
        _audioLanguage.value = language
        prefs.edit().putString(KEY_AUDIO, language).apply()
    }

    fun setSubtitleLanguage(language: String?) {
        _subtitleLanguage.value = language
        prefs.edit().putString(KEY_SUBTITLE, language).apply()
    }

    private fun loadCaptionStyle(): CaptionStyleSettings = try {
        prefs.getString(KEY_CAPTION_STYLE, null)
            ?.let { json.decodeFromString(CaptionStyleSettings.serializer(), it) }
            ?: CaptionStyleSettings()
    } catch (_: Exception) {
        CaptionStyleSettings()
    }

    companion object {
        /** Stored when the user turned subtitles off; the player's SUBTITLES_OFF has the same value. */
        const val SUBTITLES_OFF = "off"

        private const val KEY_CAPTION_STYLE = "caption_style"
        private const val KEY_AUDIO = "preferred_audio_language"
        private const val KEY_SUBTITLE = "preferred_subtitle_language"
    }
}
