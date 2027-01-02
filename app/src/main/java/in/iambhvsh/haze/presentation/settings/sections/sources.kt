package `in`.iambhvsh.haze.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Update
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.DnsProvider
import `in`.iambhvsh.haze.data.settings.SourceSearchMode
import `in`.iambhvsh.haze.presentation.marketplace.SourcesPage
import `in`.iambhvsh.haze.presentation.settings.EntryFactory
import `in`.iambhvsh.haze.presentation.settings.SettingsCategory
import `in`.iambhvsh.haze.presentation.settings.SettingsGroupSpec
import `in`.iambhvsh.haze.presentation.settings.SettingsUiState
import `in`.iambhvsh.haze.presentation.settings.SettingsViewModel

@Composable
internal fun sourcesCategory(
    state: SettingsUiState,
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel,
    onOpenSources: (SourcesPage) -> Unit
): SettingsCategory = SettingsCategory(
    key = "sources",
    title = stringResource(R.string.st_group_sources),
    icon = Icons.Default.Storefront,
    cluster = 2,
    status = stringResource(R.string.set_stat_in_use, state.enabledCount),
    groups = listOf(
        SettingsGroupSpec(
            key = "sources",
            footer = stringResource(R.string.st_extensions_data_only),
            entries = listOfNotNull(
                entry.navigation(
                    key = "marketplace",
                    icon = Icons.Default.Storefront,
                    title = stringResource(R.string.store_your_sources),
                    summary = stringResource(R.string.set_sources_summary, state.enabledCount, state.installedCount, state.availableCount),
                    onClick = { onOpenSources(SourcesPage.MINE) }
                ),
                entry.navigation(
                    key = "repositories",
                    icon = Icons.Default.Public,
                    title = stringResource(R.string.st_repositories),
                    summary = stringResource(R.string.mk_repo_connected, state.repoCount),
                    onClick = { onOpenSources(SourcesPage.COLLECTIONS) }
                ),
                if (state.updateCount > 0) {
                    entry.navigation(
                        key = "extension-updates",
                        icon = Icons.Default.Update,
                        title = stringResource(R.string.st_extension_updates),
                        summary = stringResource(R.string.st_ready_install),
                        badge = state.updateCount.toString(),
                        onClick = { onOpenSources(SourcesPage.MINE) }
                    )
                } else {
                    null
                }
            )
        ),
        SettingsGroupSpec(
            key = "search-order",
            title = stringResource(R.string.sheet_search_order),
            entries = listOf(
                entry.choice(
                    key = "search-order",
                    icon = Icons.AutoMirrored.Filled.Sort,
                    title = stringResource(R.string.sheet_search_order),
                    summary = stringResource(
                        when (appSettings.sourceSearchMode) {
                            SourceSearchMode.ALL_AT_ONCE -> R.string.player_search_all_at_once
                            SourceSearchMode.IN_ORDER -> R.string.player_search_in_order
                        }
                    ),
                    options = SourceSearchMode.entries.map { it to stringResource(it.labelRes) },
                    selected = appSettings.sourceSearchMode,
                    onSelect = viewModel::setSourceSearchMode
                )
            )
        )
    )
)

@Composable
internal fun networkCategory(
    appSettings: AppSettings,
    entry: EntryFactory,
    viewModel: SettingsViewModel
): SettingsCategory = SettingsCategory(
    key = "network",
    title = stringResource(R.string.st_section_network),
    icon = Icons.Default.Dns,
    cluster = 2,
    status = if (appSettings.dnsProvider == DnsProvider.SYSTEM) stringResource(R.string.set_stat_normal) else stringResource(appSettings.dnsProvider.labelRes),
    groups = listOf(
        SettingsGroupSpec(
            key = "dns",
            title = stringResource(R.string.set_connection),
            footer = stringResource(R.string.set_connection_hint),
            entries = DnsProvider.entries.map { provider ->
                entry.radio(
                    key = "dns-${provider.name.lowercase()}",
                    icon = if (provider == DnsProvider.SYSTEM) Icons.Default.Dns else Icons.Default.Shield,
                    title = stringResource(provider.labelRes),
                    summary = dnsSupportingText(provider),
                    selected = appSettings.dnsProvider == provider,
                    onClick = { viewModel.setDnsProvider(provider) }
                )
            }
        )
    )
)

@Composable
private fun dnsSupportingText(provider: DnsProvider): String = when (provider) {
    DnsProvider.SYSTEM -> stringResource(R.string.st_dns_system)
    DnsProvider.ADGUARD -> stringResource(R.string.st_dns_unfiltered)
    DnsProvider.CLOUDFLARE -> "1.1.1.1"
    DnsProvider.GOOGLE -> "8.8.8.8"
}
