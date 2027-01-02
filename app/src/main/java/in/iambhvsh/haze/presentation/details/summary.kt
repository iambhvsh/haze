package `in`.iambhvsh.haze.presentation.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import `in`.iambhvsh.haze.domain.model.BrowseGenre
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes

/** What it is about. A tap anywhere on the text opens the rest. */
@Composable
internal fun Overview(text: String, modifier: Modifier = Modifier, collapsedLines: Int = 4) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var cut by remember { mutableStateOf(false) }
    val label = stringResource(if (expanded) R.string.action_show_less else R.string.action_read_more)
    Column(
        modifier = modifier
            .clickable(
                enabled = cut || expanded,
                interactionSource = null,
                indication = null,
                onClickLabel = label
            ) { expanded = !expanded }
            .animateContentSize(ExpressiveMotion.finiteSizeSpec())
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) cut = it.hasVisualOverflow }
        )
        if (cut || expanded) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
            )
        }
    }
}

/** Genres and the people behind it, each leading somewhere. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TitleLinks(
    details: AnimeDetailsDto,
    onOpenGenre: (BrowseGenre) -> Unit,
    onOpenPerson: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val genres = details.genres.orEmpty()
        .mapNotNull { dto -> BrowseGenre.entries.firstOrNull { !it.isAnime && (it.movieGenreId == dto.id || it.tvGenreId == dto.id) }?.let { it to dto.name } }
        .distinctBy { it.first }
    val makers = details.makers
    if (genres.isEmpty() && makers.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        genres.forEach { (genre, name) ->
            AssistChip(onClick = { onOpenGenre(genre) }, label = { Text(name) }, shape = ExpressiveShapes.large)
        }
        makers.take(2).forEach { person ->
            AssistChip(
                onClick = { onOpenPerson(person.id) },
                label = { Text(stringResource(R.string.details_by, person.name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = ExpressiveShapes.large
            )
        }
    }
}

/** Back and share, floating over the artwork; a solid bar with the name once it has scrolled away. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DetailsTopBar(title: String, shown: () -> Float, onBack: () -> Unit, onShare: (() -> Unit)?, modifier: Modifier = Modifier) {
    val bar = MaterialTheme.colorScheme.surfaceContainer
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(bar, alpha = shown()) }
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        BarButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    alpha = shown()
                    translationY = (1f - shown()) * 16.dp.toPx()
                }
        )
        if (onShare != null) BarButton(Icons.Default.Share, stringResource(R.string.cd_share), onShare)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = label)
    }
}
