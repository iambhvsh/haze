package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.presentation.components.LibraryEmptyState
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun InfoList(details: AnimeDetailsDto, isMovie: Boolean) {
    val uriHandler = LocalUriHandler.current
    val statusLabel = stringResource(R.string.st_status)
    val firstAiredLabel = stringResource(R.string.details_first_aired)
    val originalTitleLabel = stringResource(R.string.details_original_title)
    val languageLabel = stringResource(R.string.details_language)
    val displayLocale = LocalLocale.current.platformLocale
    val rows = buildList {
        // A film that is out needs no status; the date says it.
        if (!isMovie) details.friendlyStatus()?.let { add(statusLabel to it) }
        details.date.takeIf { it.isNotBlank() }?.let {
            add((if (isMovie) stringResource(R.string.info_released) else firstAiredLabel) to formatDate(it, "d MMMM yyyy"))
        }
        details.nativeTitle?.let { add(originalTitleLabel to it) }
        details.originalLanguage?.let { code ->
            val name = Locale.forLanguageTag(code).getDisplayLanguage(displayLocale).ifBlank { code }
            add(languageLabel to name)
        }
        details.networks?.takeIf { it.isNotEmpty() }?.let { add(stringResource(R.string.info_network) to it.joinToString { n -> n.name }) }
        details.productionCompanies?.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.info_studios) to it.take(3).joinToString { c -> c.name })
        }
    }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        rows.forEachIndexed { index, (label, value) ->
            // Read-only rows: the non-clickable item. A disabled clickable one renders its text greyed out.
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size + if (details.homepage.isNullOrBlank()) 0 else 1),
                colors = ListItemDefaults.segmentedColors(),
                supportingContent = { Text(value) }
            ) {
                Text(label, fontWeight = FontWeight.SemiBold)
            }
        }
        details.homepage?.takeIf { it.isNotBlank() }?.let { homepage ->
            SegmentedListItem(
                onClick = { uriHandler.openUri(homepage) },
                shapes = ListItemDefaults.segmentedShapes(index = rows.size, count = rows.size + 1),
                colors = ListItemDefaults.segmentedColors(),
                trailingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
            ) {
                Text(stringResource(R.string.details_official_website), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DetailsError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    LibraryEmptyState(
        icon = Icons.Default.CloudOff,
        title = stringResource(R.string.details_error_title),
        body = stringResource(R.string.details_error_body),
        modifier = modifier,
        action = {
            Button(onClick = onRetry, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 56.dp)) {
                Text(stringResource(R.string.action_try_again), style = MaterialTheme.typography.titleMedium)
            }
        }
    )
}
