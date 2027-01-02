package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.CacheSize
import `in`.iambhvsh.haze.data.settings.DnsProvider
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.presentation.profiles.ProfilesViewModel
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

@Composable
internal fun settingRows(
    category: SettingsCategory,
    viewModel: SettingsViewModel,
    profilesViewModel: ProfilesViewModel,
    onOpenExtensions: () -> Unit
): List<SettingRow> {
    val s by viewModel.appSettings.collectAsState()
    return when (category) {
        SettingsCategory.PLAYBACK -> listOf(
            intChoice(
                key = "stream-quality",
                title = stringResource(R.string.st_stream_cap),
                subtitle = stringResource(R.string.st_stream_cap_hint),
                options = AppSettings.STREAM_CAPS,
                selected = s.streamMaxHeight,
                label = { height ->
                    when (height) {
                        0 -> stringResource(R.string.st_stream_cap_none)
                        2160 -> stringResource(R.string.q_2160p)
                        else -> "${height}p"
                    }
                },
                onSelect = viewModel::setStreamMaxHeight
            ),
            SettingRow.Toggle(
                "autoplay", stringResource(R.string.sheet_autoplay_next), stringResource(R.string.player_countdown_next),
                s.autoPlayNext, viewModel::setAutoPlayNext
            ),
            SettingRow.Toggle(
                "skip", stringResource(R.string.sheet_skip_button), stringResource(R.string.player_offer_skip),
                s.showSkipButton, viewModel::setShowSkipButton
            ),
            SettingRow.Choice(
                key = "speed",
                title = stringResource(R.string.sheet_default_speed),
                subtitle = null,
                value = speedLabel(s.defaultSpeed),
                options = AppSettings.DEFAULT_SPEEDS.map { speed ->
                    ChoiceOption(speedLabel(speed), speed == s.defaultSpeed) { viewModel.setDefaultSpeed(speed) }
                }
            ),
            intChoice(
                key = "seek",
                title = stringResource(R.string.sheet_seek_step),
                subtitle = null,
                options = AppSettings.SEEK_STEPS,
                selected = s.seekStepSeconds,
                label = { "$it s" },
                onSelect = viewModel::setSeekStep
            ),
            SettingRow.Toggle(
                "background-playback", stringResource(R.string.st_background_playback),
                stringResource(R.string.st_background_playback_hint),
                s.keepPlayingInBackground, viewModel::setKeepPlayingInBackground
            ),
            SettingRow.Toggle(
                "reduce-animations", stringResource(R.string.tv_st_reduce_animations),
                stringResource(R.string.tv_st_reduce_animations_hint),
                s.tvReduceAnimations, viewModel::setTvReduceAnimations
            )
        )

        SettingsCategory.MOBILE_DATA -> listOf(
            intChoice(
                key = "metered-cap",
                title = stringResource(R.string.st_data_mobile_cap),
                subtitle = stringResource(R.string.st_data_mobile_cap_hint),
                options = AppSettings.METERED_CAPS,
                selected = s.meteredMaxHeight,
                label = { height -> if (height == 0) stringResource(R.string.st_data_mobile_remember_none) else "${height}p" },
                onSelect = viewModel::setMeteredMaxHeight
            ),
            SettingRow.Toggle(
                "metered-warn", stringResource(R.string.st_data_mobile_warn),
                stringResource(R.string.st_data_mobile_warn_hint),
                s.warnBeforeMeteredStream, viewModel::setWarnBeforeMeteredStream
            )
        )

        SettingsCategory.DOWNLOADS -> listOfNotNull(
            SettingRow.Toggle(
                "wifi-only", stringResource(R.string.dl_wifi_only), null,
                s.wifiOnlyDownloads, viewModel::setWifiOnlyDownloads
            ),
            intChoice(
                key = "download-quality",
                title = stringResource(R.string.dl_highest_quality),
                subtitle = null,
                options = AppSettings.DOWNLOAD_HEIGHTS,
                selected = s.downloadMaxHeight,
                label = { height -> if (height == 2160) stringResource(R.string.q_2160p) else "${height}p" },
                onSelect = viewModel::setDownloadMaxHeight
            ),
            SettingRow.Toggle(
                "smart-downloads", stringResource(R.string.st_smart_downloads), stringResource(R.string.st_smart_hint),
                s.smartDownloads, viewModel::setSmartDownloads
            ),
            if (s.smartDownloads) {
                intChoice(
                    key = "smart-ahead",
                    title = stringResource(R.string.st_smart_ahead),
                    subtitle = null,
                    options = listOf(1, 2, 3, 5),
                    selected = s.smartKeepAhead,
                    label = { "$it" },
                    onSelect = viewModel::setSmartKeepAhead
                )
            } else null
        )

        SettingsCategory.SUBTITLES -> {
            val languages = remember { SavedSubtitleRepository.COMMON_LANGUAGES }
            val chosen = s.subtitleDownloadLanguages
            listOf(
                SettingRow.Choice(
                    key = "subtitle-langs",
                    title = stringResource(R.string.st_languages),
                    subtitle = null,
                    value = if (chosen.isEmpty()) stringResource(R.string.st_data_mobile_remember_none)
                    else chosen.joinToString(", ") { SavedSubtitleRepository.languageName(it) },
                    options = languages.map { code ->
                        ChoiceOption(SavedSubtitleRepository.languageName(code), code in chosen) {
                            val current = viewModel.appSettings.value.subtitleDownloadLanguages
                            viewModel.setSubtitleDownloadLanguages(if (code in current) current - code else current + code)
                        }
                    },
                    multi = true
                ),
                SettingRow.Toggle(
                    "subtitle-sites", stringResource(R.string.dl_also_from_sites), null,
                    s.subtitleDownloadFromSites, viewModel::setSubtitleDownloadFromSites
                )
            )
        }

        SettingsCategory.NETWORK -> listOf(
            SettingRow.Choice(
                key = "dns",
                title = stringResource(R.string.st_dns),
                subtitle = stringResource(R.string.st_dns_private_hint),
                value = dnsLabel(s.dnsProvider),
                options = DnsProvider.entries.map { provider ->
                    ChoiceOption(dnsLabel(provider), provider == s.dnsProvider) { viewModel.setDnsProvider(provider) }
                }
            )
        )

        SettingsCategory.STORAGE -> {
            val cacheBytes by viewModel.cacheBytes.collectAsState()
            listOf(
                SettingRow.Choice(
                    key = "cache-size",
                    title = stringResource(R.string.st_cache_limit),
                    subtitle = stringResource(R.string.st_cache_limit_hint),
                    value = cacheLabel(s.cacheSize),
                    options = CacheSize.entries.map { size ->
                        ChoiceOption(cacheLabel(size), size == s.cacheSize) { viewModel.setCacheSize(size) }
                    }
                ),
                SettingRow.Toggle(
                    "preload", stringResource(R.string.st_preload_artwork), stringResource(R.string.st_preload_artwork_hint),
                    s.preloadArtwork, viewModel::setPreloadArtwork
                ),
                SettingRow.Action(
                    key = "clear-cache",
                    title = stringResource(R.string.st_clear_all_cache),
                    subtitle = cacheBytes?.let { stringResource(R.string.st_cache_used, "${it / (1024L * 1024L)} MB") },
                    onClick = viewModel::clearCache
                )
            )
        }

        SettingsCategory.NOTIFICATIONS -> listOf(
            SettingRow.Toggle(
                "episode-notify", stringResource(R.string.st_episode_notify), stringResource(R.string.st_episode_notify_hint),
                s.episodeNotifications, viewModel::setEpisodeNotifications
            )
        )

        SettingsCategory.PROFILES -> {
            val profiles by profilesViewModel.profiles.collectAsState()
            val active by profilesViewModel.activeProfile.collectAsState()
            profiles.map { profile ->
                SettingRow.Action(
                    key = "profile:${profile.id}",
                    title = profile.name,
                    subtitle = listOfNotNull(
                        if (profile.isKids) stringResource(R.string.pf_kids) else null,
                        if (profile.hasPin) stringResource(R.string.pin_on) else null
                    ).joinToString(" · ").takeIf { it.isNotBlank() },
                    trailing = if (profile.id == active?.id) stringResource(R.string.st_enabled) else null,
                    onClick = { profilesViewModel.select(profile.id) }
                )
            }
        }

        SettingsCategory.SOURCES -> {
            val counts by viewModel.state.collectAsState()
            listOf(
                SettingRow.Action(
                    key = "extensions",
                    title = stringResource(R.string.mk_title),
                    subtitle = stringResource(
                        R.string.st_source_summary,
                        counts.enabledCount, counts.installedCount, counts.availableCount
                    ),
                    opensPage = true,
                    onClick = onOpenExtensions
                )
            )
        }
    }
}
