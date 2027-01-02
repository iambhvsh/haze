package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CallToAction
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Recommend
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AccentColor
import `in`.iambhvsh.haze.data.settings.AppLocale
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.HomeRows
import `in`.iambhvsh.haze.data.settings.NavBarStyle
import `in`.iambhvsh.haze.data.settings.StartScreen
import `in`.iambhvsh.haze.data.settings.ThemeMode
import `in`.iambhvsh.haze.domain.model.StreamingService
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingEntry
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel
import `in`.iambhvsh.haze.presentation.settings.components.AccentColorRow
import `in`.iambhvsh.haze.presentation.settings.components.HomeRowItem
import `in`.iambhvsh.haze.presentation.settings.components.ThemeRow

@Composable
internal fun personalizationCategory(
    appSettings: AppSettings,
    dynamicAvailable: Boolean,
    navBarAvailable: Boolean,
    entry: EntryFactory,
    viewModel: SettingsViewModel,
    onPickAccentColor: () -> Unit,
    onPickAppLanguage: () -> Unit
): SettingsCategory = SettingsCategory(
    key = "personalization",
    title = stringResource(R.string.st_cat_personalization),
    icon = Icons.Default.Palette,
    cluster = 0,
    status = if (dynamicAvailable && appSettings.dynamicColor) {
        stringResource(R.string.set_stat_wallpaper, themeName(appSettings.themeMode))
    } else {
        themeName(appSettings.themeMode)
    },
    groups = listOf(
        SettingsGroupSpec(
            key = "look",
            entries = listOfNotNull(
                stringResource(R.string.st_theme).let { title ->
                    SettingEntry(
                        key = "theme",
                        icon = Icons.Default.DarkMode,
                        title = title,
                        summary = null,
                        value = if (appSettings.themeMode == ThemeMode.DARK && appSettings.amoledBlack) "OLED" else themeName(appSettings.themeMode),
                        terms = ThemeMode.entries.map { stringResource(it.labelRes) } + "OLED"
                    ) { index, count, modifier, highlight ->
                        ThemeRow(
                            index = index, count = count, icon = Icons.Default.DarkMode, title = title,
                            selected = appSettings.themeMode, amoled = appSettings.amoledBlack,
                            onSelect = { mode, isOled -> viewModel.setTheme(mode, isOled) },
                            modifier = modifier, highlight = highlight
                        )
                    }
                },
                if (dynamicAvailable) {
                    entry.switch(
                        key = "dynamic-color",
                        icon = Icons.Default.Wallpaper,
                        title = stringResource(R.string.st_dynamic_color),
                        summary = if (appSettings.dynamicColor) "Match wallpaper colors" else "Use custom accent color",
                        checked = appSettings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor
                    )
                } else {
                    null
                },
                if (!dynamicAvailable || !appSettings.dynamicColor) {
                    SettingEntry(
                        key = "accent-color",
                        icon = Icons.Default.Palette,
                        title = "Accent color",
                        summary = appSettings.accentColor.label,
                        value = appSettings.accentColor.label,
                        terms = AccentColor.entries.map { it.label }
                    ) { index, count, modifier, highlight ->
                        AccentColorRow(
                            index = index, count = count, accentColor = appSettings.accentColor,
                            onClick = onPickAccentColor, modifier = modifier, highlight = highlight
                        )
                    }
                } else {
                    null
                }
            )
        ),
        SettingsGroupSpec(
            key = "app",
            entries = listOfNotNull(
                entry.navigation(
                    key = "language",
                    icon = Icons.Default.Translate,
                    title = stringResource(R.string.st_language),
                    summary = appSettings.appLanguage?.let { AppLocale.autonym(it) } ?: stringResource(R.string.st_language_system),
                    terms = AppLocale.supportedTags.map { AppLocale.autonym(it) },
                    onClick = onPickAppLanguage
                ),
                entry.switch(
                    key = "haptics",
                    icon = Icons.Default.Vibration,
                    title = stringResource(R.string.st_haptics),
                    summary = stringResource(R.string.st_haptics_hint),
                    checked = appSettings.hapticsEnabled,
                    onCheckedChange = viewModel::setHaptics
                ),
                if (navBarAvailable) {
                    entry.switch(
                        key = "floating-nav-bar",
                        icon = Icons.Default.CallToAction,
                        title = stringResource(R.string.st_floating_nav_bar),
                        summary = stringResource(R.string.st_floating_nav_bar_hint),
                        checked = appSettings.navBarStyle == NavBarStyle.FLOATING,
                        onCheckedChange = viewModel::setFloatingNavBar
                    )
                } else {
                    null
                }
            )
        )
    )
)

@Composable
internal fun homeCategory(
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory = SettingsCategory(
    key = "home",
    title = stringResource(R.string.st_cat_home),
    icon = Icons.Default.Dashboard,
    cluster = 0,
    status = stringResource(R.string.set_stat_opens, stringResource(startScreenLabel(appSettings.startScreen))),
    groups = listOf(
        SettingsGroupSpec(
            key = "start",
            entries = listOf(
                entry.choice(
                    key = "start-screen",
                    icon = Icons.AutoMirrored.Filled.Launch,
                    title = stringResource(R.string.st_start_screen),
                    summary = stringResource(R.string.st_start_screen_hint),
                    options = StartScreen.entries.map { it to stringResource(startScreenLabel(it)) },
                    selected = appSettings.startScreen,
                    onSelect = viewModel::setStartScreen
                )
            )
        ),
        SettingsGroupSpec(
            key = "home-rows",
            title = stringResource(R.string.st_home_rows),
            footer = stringResource(R.string.set_rows_footer),
            entries = homeRowEntries(
                order = HomeRows.ordered(appSettings.homeRowOrder),
                hidden = appSettings.hiddenHomeRows,
                onShownChange = viewModel::setHomeRowShown,
                onMove = viewModel::moveHomeRow
            )
        ),
        SettingsGroupSpec(
            key = "home-reset",
            entries = listOf(
                entry.navigation(
                    key = "home-reset",
                    icon = Icons.Default.RestartAlt,
                    title = stringResource(R.string.st_home_reset),
                    summary = stringResource(R.string.st_home_reset_hint),
                    onClick = viewModel::resetHomeRows
                )
            )
        )
    )
)

private fun startScreenLabel(screen: StartScreen): Int = when (screen) {
    StartScreen.HOME -> R.string.nav_home
    StartScreen.SEARCH -> R.string.nav_search
    StartScreen.SAVED -> R.string.nav_saved
    StartScreen.DOWNLOADS -> R.string.nav_downloads
    StartScreen.HISTORY -> R.string.nav_history
}

@Composable
private fun themeName(mode: ThemeMode): String =
    stringResource(if (mode == ThemeMode.SYSTEM) R.string.welcome_like_phone else mode.labelRes)

/** One entry per Home row, in [order], each with its switch and a handle to move it. */
@Composable
private fun homeRowEntries(
    order: List<String>,
    hidden: Set<String>,
    onShownChange: (String, Boolean) -> Unit,
    onMove: (String, Int) -> Unit
): List<SettingEntry> {
    val on = stringResource(R.string.misc_on)
    val off = stringResource(R.string.misc_off)
    return order.map { key ->
        val (icon, title) = homeRowLabel(key)
        val shown = key !in hidden
        SettingEntry(key = "home-row:$key", icon = icon, title = title, summary = null, value = if (shown) on else off) { index, count, modifier, highlight ->
            HomeRowItem(
                entryKey = "home-row:$key", index = index, count = count, icon = icon, title = title,
                shown = shown, onShownChange = { onShownChange(key, it) }, onMove = { delta -> onMove(key, delta) },
                modifier = modifier, highlight = highlight
            )
        }
    }
}

@Composable
private fun homeRowLabel(key: String): Pair<ImageVector, String> = when (key) {
    HomeRows.CONTINUE_WATCHING -> Icons.Default.History to stringResource(R.string.home_continue_watching)
    HomeRows.TOP_MATCHES -> Icons.Default.Recommend to stringResource(R.string.match_rail)
    HomeRows.TOP10 -> Icons.Default.EmojiEvents to stringResource(R.string.home_top10_week)
    HomeRows.NEW_EPISODES -> Icons.Default.NewReleases to stringResource(R.string.home_new_episodes_week)
    HomeRows.POPULAR_MOVIES -> Icons.Default.Movie to stringResource(R.string.home_popular_movies)
    HomeRows.POPULAR_SERIES -> Icons.Default.Tv to stringResource(R.string.home_popular_series)
    HomeRows.ANIME -> Icons.Default.Animation to stringResource(R.string.home_trending_anime)
    HomeRows.RECENT_ANIME_EPISODES -> Icons.Default.NewReleases to stringResource(R.string.home_recent_anime_episodes)
    HomeRows.TOP_RATED -> Icons.Default.Star to stringResource(R.string.home_critically_acclaimed)
    HomeRows.ANIME_MOVIES -> Icons.Default.Theaters to stringResource(R.string.home_anime_movies)
    else -> {
        val service = StreamingService.entries.firstOrNull { HomeRows.serviceKey(it) == key }
        Icons.Default.Subscriptions to (
            service?.let { stringResource(R.string.home_popular_on_service, it.displayName) } ?: key
        )
    }
}
