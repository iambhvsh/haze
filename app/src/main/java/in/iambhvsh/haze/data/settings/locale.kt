package `in`.iambhvsh.haze.data.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Per-app locale selection (null follows system).
 * Uses [android.app.LocaleManager] on API 33+, mirrored to prefs so API 26-32 and Settings UI share state.
 */
object AppLocale {

    const val PREFS_NAME = "open_stream_prefs"
    const val KEY_APP_LANGUAGE = "app_language"

    val supportedTags: List<String> = listOf(
        "es", "fr", "de", "it", "pt", "ru", "uk", "zh-CN", "ja", "ko", "hi", "ar"
    )

    /** Autonyms are intentionally never translated. */
    fun autonym(tag: String): String = when (tag) {
        "es" -> "Español"
        "fr" -> "Français"
        "de" -> "Deutsch"
        "it" -> "Italiano"
        "pt" -> "Português"
        "ru" -> "Русский"
        "uk" -> "Українська"
        "zh-CN" -> "中文（简体）"
        "ja" -> "日本語"
        "ko" -> "한국어"
        "hi" -> "हिन्दी"
        "ar" -> "العربية"
        "en" -> "English"
        else -> tag
    }

    fun savedTag(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APP_LANGUAGE, null)

    fun localeFor(tag: String): Locale = Locale.forLanguageTag(tag)

    fun wrap(context: Context, tag: String?): Context {
        if (tag.isNullOrBlank()) return context
        val locale = localeFor(tag)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun setLanguage(activity: Activity, tag: String?) {
        val app = activity.applicationContext
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_APP_LANGUAGE, tag).apply()

        if (Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val manager = app.getSystemService(android.app.LocaleManager::class.java)
                manager?.applicationLocales =
                    if (tag.isNullOrBlank()) LocaleList.getEmptyLocaleList()
                    else LocaleList(localeFor(tag))
            }
        }
        // Push into application resources so @ApplicationContext getString() matches wrapped activities.
        if (!tag.isNullOrBlank()) {
            val locale = localeFor(tag)
            Locale.setDefault(locale)
            val config = Configuration(app.resources.configuration).apply { setLocale(locale) }
            @Suppress("DEPRECATION")
            app.resources.updateConfiguration(config, app.resources.displayMetrics)
        } else {
            @Suppress("DEPRECATION")
            app.resources.updateConfiguration(
                Configuration(app.resources.configuration).apply {
                    setLocale(Locale.getDefault())
                },
                app.resources.displayMetrics
            )
        }

        val intent = activity.packageManager
            .getLaunchIntentForPackage(activity.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) {
            activity.startActivity(intent)
            activity.finish()
        } else {
            activity.recreate()
        }
    }
}
