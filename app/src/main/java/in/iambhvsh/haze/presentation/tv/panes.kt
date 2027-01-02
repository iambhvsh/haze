package `in`.iambhvsh.haze.presentation.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CacheSize
import `in`.iambhvsh.haze.data.settings.DnsProvider

@Composable
internal fun SettingListItem(row: SettingRow, modifier: Modifier, onOpenChoice: () -> Unit) {
    ListItem(
        selected = false,
        onClick = {
            when (row) {
                is SettingRow.Toggle -> row.onChange(!row.checked)
                is SettingRow.Choice -> onOpenChoice()
                is SettingRow.Action -> row.onClick()
            }
        },
        headlineContent = { Text(row.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = row.subtitle?.let { { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        trailingContent = {
            when (row) {
                // Display only: the row is the focus stop and OK on it flips the switch.
                is SettingRow.Toggle -> Switch(checked = row.checked, onCheckedChange = null)
                is SettingRow.Choice -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.value, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                is SettingRow.Action -> Row(verticalAlignment = Alignment.CenterVertically) {
                    row.trailing?.let { Text(it, maxLines = 1) }
                    if (row.opensPage) Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        },
        modifier = modifier
    )
}

/** A choice's options in place of the rows. A single choice closes as soon as one is picked. */
@Composable
internal fun ChoicePane(choice: SettingRow.Choice, firstRequester: FocusRequester, onPicked: () -> Unit) {
    val focusIndex = choice.options.indexOfFirst { it.selected }.coerceAtLeast(0)
    Column {
        androidx.compose.material3.Text(
            text = choice.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        if (choice.subtitle != null) {
            Spacer(Modifier.height(4.dp))
            androidx.compose.material3.Text(
                text = choice.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            items(choice.options.size) { index ->
                val option = choice.options[index]
                ListItem(
                    selected = option.selected,
                    onClick = {
                        option.onSelect()
                        if (!choice.multi) onPicked()
                    },
                    headlineContent = { Text(option.label) },
                    trailingContent = if (option.selected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    } else null,
                    modifier = if (index == focusIndex) Modifier.focusRequester(firstRequester) else Modifier
                )
            }
        }
    }
}

@Composable
internal fun intChoice(
    key: String,
    title: String,
    subtitle: String?,
    options: List<Int>,
    selected: Int,
    label: @Composable (Int) -> String,
    onSelect: (Int) -> Unit
) = SettingRow.Choice(
    key = key,
    title = title,
    subtitle = subtitle,
    value = label(selected),
    options = options.map { option -> ChoiceOption(label(option), option == selected) { onSelect(option) } }
)

internal fun speedLabel(speed: Float) = if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"

@Composable
internal fun dnsLabel(provider: DnsProvider) = stringResource(
    when (provider) {
        DnsProvider.SYSTEM -> R.string.st_dns_system
        DnsProvider.ADGUARD -> R.string.dns_name_adguard
        DnsProvider.CLOUDFLARE -> R.string.dns_name_cloudflare
        DnsProvider.GOOGLE -> R.string.dns_name_google
    }
)

internal fun cacheLabel(size: CacheSize) = when (size) {
    CacheSize.SMALL -> "125 MB"
    CacheSize.STANDARD -> "300 MB"
    CacheSize.LARGE -> "700 MB"
}
