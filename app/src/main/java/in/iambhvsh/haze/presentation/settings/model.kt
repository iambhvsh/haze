package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import `in`.iambhvsh.haze.presentation.settings.components.ChoiceRow
import `in`.iambhvsh.haze.presentation.settings.components.NavigationRow
import `in`.iambhvsh.haze.presentation.settings.components.RadioRow
import `in`.iambhvsh.haze.presentation.settings.components.SwitchRow

data class SettingsUiState(
    val installedCount: Int = 0,
    val enabledCount: Int = 0,
    val availableCount: Int = 0,
    val updateCount: Int = 0,
    val repoCount: Int = 0,
    val isSyncing: Boolean = false
)

internal class SettingEntry(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val summary: String?,
    val value: String? = null,
    val terms: List<String> = emptyList(),
    val row: @Composable (index: Int, count: Int, modifier: Modifier, highlight: Float) -> Unit
)

internal class SettingsGroupSpec(
    val key: String,
    val title: String? = null,
    val footer: String? = null,
    val entries: List<SettingEntry>
)

internal class SettingsCategory(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val cluster: Int,
    val groups: List<SettingsGroupSpec>,
    val status: String,
    val busy: Boolean = false
) {
    val entries: List<SettingEntry> get() = groups.flatMap { it.entries }
}

internal sealed interface CategoryItem {
    val key: String

    class GroupLabel(val title: String, groupKey: String) : CategoryItem {
        override val key = "group:$groupKey"
    }

    class Row(val entry: SettingEntry, val index: Int, val count: Int) : CategoryItem {
        override val key = "row:${entry.key}"
    }

    class Footer(val text: String, groupKey: String) : CategoryItem {
        override val key = "footer:$groupKey"
    }
}

internal fun SettingsCategory.items(): List<CategoryItem> = buildList {
    groups.filter { it.entries.isNotEmpty() }.forEach { group ->
        group.title?.let { add(CategoryItem.GroupLabel(it, group.key)) }
        group.entries.forEachIndexed { index, entry -> add(CategoryItem.Row(entry, index, group.entries.size)) }
        group.footer?.let { add(CategoryItem.Footer(it, group.key)) }
    }
}

internal class EntryFactory(private val on: String, private val off: String) {

    fun navigation(
        key: String,
        icon: ImageVector,
        title: String,
        summary: String,
        onClick: () -> Unit,
        enabled: Boolean = true,
        badge: String? = null,
        terms: List<String> = emptyList()
    ) = SettingEntry(key, icon, title, summary, terms = terms) { index, count, modifier, highlight ->
        NavigationRow(
            index = index, count = count, icon = icon, title = title, supporting = summary,
            onClick = onClick, modifier = modifier, enabled = enabled, badge = badge, highlight = highlight
        )
    }

    fun switch(
        key: String,
        icon: ImageVector,
        title: String,
        summary: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit
    ) = SettingEntry(key, icon, title, summary, value = if (checked) on else off) { index, count, modifier, highlight ->
        SwitchRow(
            index = index, count = count, icon = icon, title = title, supporting = summary,
            checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, highlight = highlight
        )
    }

    fun radio(
        key: String,
        icon: ImageVector,
        title: String,
        summary: String,
        selected: Boolean,
        onClick: () -> Unit
    ) = SettingEntry(key, icon, title, summary, value = if (selected) on else null) { index, count, modifier, highlight ->
        RadioRow(
            index = index, count = count, icon = icon, title = title, supporting = summary,
            selected = selected, onClick = onClick, modifier = modifier, highlight = highlight
        )
    }

    fun <T> choice(
        key: String,
        icon: ImageVector,
        title: String,
        options: List<Pair<T, String>>,
        selected: T,
        onSelect: (T) -> Unit,
        summary: String? = null
    ): SettingEntry {
        val labels = options.toMap()
        return SettingEntry(
            key = key,
            icon = icon,
            title = title,
            summary = summary,
            value = labels[selected],
            terms = options.map { it.second }
        ) { index, count, modifier, highlight ->
            ChoiceRow(
                index = index, count = count, icon = icon, title = title,
                options = options.map { it.first }, selected = selected,
                label = { labels[it].orEmpty() }, onSelect = onSelect,
                modifier = modifier, supporting = summary, highlight = highlight
            )
        }
    }
}
