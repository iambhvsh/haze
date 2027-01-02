package `in`.iambhvsh.haze.data.settings

import androidx.annotation.StringRes
import `in`.iambhvsh.haze.R

enum class ThemeMode(val label: String, @StringRes val labelRes: Int) {
    SYSTEM("System", R.string.st_theme_system),
    LIGHT("Light", R.string.st_theme_light),
    DARK("Dark", R.string.st_theme_dark)
}

enum class AccentColor(val label: String, val argb: Long) {
    PERIWINKLE("Periwinkle", 0xFF6E69FD),
    RED("Red", 0xFFF44336),
    ORANGE("Orange", 0xFFFF9800),
    YELLOW("Yellow", 0xFFFFEB3B),
    GREEN("Green", 0xFF4CAF50),
    TEAL("Teal", 0xFF009688),
    BLUE("Blue", 0xFF2196F3),
    PURPLE("Purple", 0xFF9C27B0),
    PINK("Pink", 0xFFE91E63)
}

enum class DnsProvider(
    val label: String,
    @StringRes val labelRes: Int,
    val url: String?,
    val bootstrapHosts: List<String>
) {
    SYSTEM("System", R.string.st_dns_system, null, emptyList()),
    ADGUARD("AdGuard", R.string.dns_name_adguard, "https://unfiltered.adguard-dns.com/dns-query", listOf("94.140.14.140", "94.140.14.141")),
    CLOUDFLARE("Cloudflare", R.string.dns_name_cloudflare, "https://cloudflare-dns.com/dns-query", listOf("1.1.1.1", "1.0.0.1")),
    GOOGLE("Google", R.string.dns_name_google, "https://dns.google/dns-query", listOf("8.8.8.8", "8.8.4.4"))
}

enum class StartScreen { HOME, SEARCH, SAVED, DOWNLOADS, HISTORY }

enum class AutoDeleteWatched(val delayMs: Long) {
    OFF(-1L),
    AFTER_WATCHING(30L * 60 * 1000),
    AFTER_DAY(24L * 60 * 60 * 1000),
    AFTER_WEEK(7L * 24 * 60 * 60 * 1000)
}

enum class NavBarStyle {
    FLOATING,
    DOCKED
}

enum class PipAction(val label: String, @StringRes val labelRes: Int) {
    REWIND("Back", R.string.pip_back),
    FORWARD("Forward", R.string.pip_forward),
    NEXT_EPISODE("Next", R.string.pip_next),
    SKIP_INTRO("Skip intro", R.string.player_skip_intro)
}

enum class SourceSearchMode(val label: String, @StringRes val labelRes: Int) {
    ALL_AT_ONCE("All at once", R.string.sheet_search_all),
    IN_ORDER("In my order", R.string.sheet_search_in_order)
}

private const val MB = 1024L * 1024L

enum class CacheSize(val imageBytes: Long, val metadataBytes: Long, val streamBytes: Long) {
    SMALL(imageBytes = 100L * MB, metadataBytes = 25L * MB, streamBytes = 256L * MB),
    STANDARD(imageBytes = 250L * MB, metadataBytes = 50L * MB, streamBytes = 1024L * MB),
    LARGE(imageBytes = 600L * MB, metadataBytes = 100L * MB, streamBytes = 3072L * MB);

    val totalBytes: Long get() = imageBytes + metadataBytes + streamBytes
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accentColor: AccentColor = AccentColor.PERIWINKLE,
    val amoledBlack: Boolean = false,
    val ignoreSafeAreas: Boolean = false,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING,
    val dnsProvider: DnsProvider = DnsProvider.ADGUARD,
    val wifiOnlyDownloads: Boolean = false,
    val seekStepSeconds: Int = 10,
    val defaultSpeed: Float = 1f,
    val autoPlayNext: Boolean = true,
    val showSkipButton: Boolean = true,
    val downloadMaxHeight: Int = 1080,
    val streamMaxHeight: Int = 1080,
    val pipLeftAction: PipAction = PipAction.REWIND,
    val pipRightAction: PipAction = PipAction.FORWARD,
    val subtitleDownloadLanguages: List<String> = listOf("en"),
    val subtitleDownloadFromSites: Boolean = true,
    val sourceSearchMode: SourceSearchMode = SourceSearchMode.ALL_AT_ONCE,
    val appLanguage: String? = null,
    val episodeNotifications: Boolean = true,
    val smartDownloads: Boolean = false,
    val smartKeepAhead: Int = 2,
    val keepPlayingInBackground: Boolean = true,
    val warnBeforeMeteredStream: Boolean = true,
    val meteredMaxHeight: Int = 720,
    val smoothMotionEnabled: Boolean = false,
    val smoothMotionMaxFps: Int = 120,
    val tvReduceAnimations: Boolean = false,
    val volumeBoostPercent: Int = 100,
    val cacheSize: CacheSize = CacheSize.STANDARD,
    val preloadArtwork: Boolean = true,
    val videoGestures: VideoGestureCustomization = VideoGestureCustomization(),
    val hapticsEnabled: Boolean = true,
    val pauseWatchHistory: Boolean = false,
    val startScreen: StartScreen = StartScreen.HOME,
    val homeRowOrder: List<String> = emptyList(),
    val hiddenHomeRows: Set<String> = emptySet(),
    val chargingOnlyDownloads: Boolean = false,
    val autoDeleteWatched: AutoDeleteWatched = AutoDeleteWatched.OFF
) {
    companion object {
        val SEEK_STEPS = listOf(5, 10, 15, 30)
        val DEFAULT_SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        val DOWNLOAD_HEIGHTS = listOf(480, 720, 1080)
        val SMART_AHEAD_OPTIONS = listOf(1, 2, 3)
        val METERED_CAPS = listOf(720, 480, 0)
        val STREAM_CAPS = listOf(1080, 720, 2160, 0)
        val SMOOTH_MOTION_FPS_OPTIONS = listOf(60, 120)
    }
}
