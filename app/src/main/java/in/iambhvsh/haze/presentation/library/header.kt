package `in`.iambhvsh.haze.presentation.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R

@Composable
internal fun LibraryTitleHeader(watchedThisWeekMs: Long, edge: Dp) {
    Column(Modifier.statusBarsPadding().padding(start = edge + 4.dp, end = edge, top = 24.dp, bottom = 20.dp)) {
        Text(
            text = stringResource(R.string.nav_your_stuff),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.semantics { heading() }
        )
        val minutes = watchedThisWeekMs / 60_000L
        Text(
            text = when {
                minutes >= 60 -> stringResource(R.string.library_week_hours, minutes / 60, minutes % 60)
                minutes > 0 -> stringResource(R.string.library_week_minutes, minutes)
                else -> stringResource(R.string.library_subtitle)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
internal fun LibraryPlacesRow(
    savedCount: Int,
    downloadsCount: Int,
    hasActiveDownload: Boolean,
    historyCount: Int,
    onOpenSaved: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        PlaceTile(
            icon = Icons.Default.Bookmark,
            name = stringResource(R.string.nav_saved),
            count = savedCount,
            shape = RoundedCornerShape(topStart = 36.dp, bottomStart = 36.dp, topEnd = 14.dp, bottomEnd = 14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenSaved,
            modifier = Modifier.weight(1f)
        )
        PlaceTile(
            icon = Icons.Default.Download,
            name = stringResource(R.string.nav_downloads),
            count = downloadsCount,
            busy = hasActiveDownload,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onOpenDownloads,
            modifier = Modifier.weight(1f)
        )
        PlaceTile(
            icon = Icons.Default.History,
            name = stringResource(R.string.nav_history),
            count = historyCount,
            shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 36.dp, bottomEnd = 36.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onOpenHistory,
            modifier = Modifier.weight(1f)
        )
    }
}
