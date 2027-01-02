package `in`.iambhvsh.haze.presentation.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.dao.CustomListSummary
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes

/** Up to four posters in a grid; a list icon when the list is empty. */
@Composable
fun ListCover(list: CustomListSummary, modifier: Modifier = Modifier) {
    val posters = list.posters?.split('|')?.filter { it.isNotBlank() }.orEmpty()
    Surface(
        shape = ExpressiveShapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.aspectRatio(1f)
    ) {
        when {
            posters.isEmpty() -> Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            posters.size < 4 -> AsyncImage(
                model = "https://image.tmdb.org/t/p/w185${posters.first()}",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Column(Modifier.fillMaxSize()) {
                posters.chunked(2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        row.forEach { path ->
                            AsyncImage(
                                model = "https://image.tmdb.org/t/p/w154$path",
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A list tile for the Saved tab's row of lists. */
@Composable
fun ListCard(list: CustomListSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .width(128.dp)
            .clip(ExpressiveShapes.medium)
            .clickable(onClickLabel = stringResource(R.string.misc_open_title, list.name), onClick = onClick)
            // Keeps the text clear of the rounded bottom corners the clip above cuts.
            .padding(bottom = 10.dp)
    ) {
        ListCover(list, Modifier.fillMaxWidth())
        Text(
            text = list.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp)
        )
        Text(
            text = itemCountLabel(list.itemCount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

/** The "New list" tile at the end of the Saved tab's row of lists. */
@Composable
fun NewListCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .width(128.dp)
            .clip(ExpressiveShapes.medium)
            .clickable(onClickLabel = stringResource(R.string.li_create_list), onClick = onClick)
            .padding(bottom = 10.dp)
    ) {
        Surface(
            shape = ExpressiveShapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(32.dp))
            }
        }
        Text(
            text = stringResource(R.string.li_new_list),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp)
        )
    }
}

@Composable
fun itemCountLabel(count: Int): String =
    if (count == 1) stringResource(R.string.count_title_one) else stringResource(R.string.count_titles, count)
