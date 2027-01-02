package `in`.iambhvsh.haze.presentation.stats

import android.content.ClipData
import android.content.Context
import android.util.Log
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import `in`.iambhvsh.haze.R
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RecapPage { TIME, FAVOURITE, GENRE, COUNTS }

/** The viewer's watching as a small set of posters to swipe through, each of which can be shared. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecapCards(state: StatsUiState, modifier: Modifier = Modifier) {
    val pages = buildList {
        add(RecapPage.TIME)
        if (state.topTitles.isNotEmpty()) add(RecapPage.FAVOURITE)
        if (state.genres.isNotEmpty()) add(RecapPage.GENRE)
        add(RecapPage.COUNTS)
    }
    val pager = rememberPagerState { pages.size }
    val layers = RecapPage.entries.associateWith { rememberGraphicsLayer() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var sharing by remember { mutableStateOf(false) }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { index ->
            val page = pages.getOrNull(index) ?: return@HorizontalPager
            val layer = layers.getValue(page)
            Box(
                Modifier
                    .graphicsLayer {
                        val away = abs(pager.currentPage - index + pager.currentPageOffsetFraction).coerceAtMost(1f)
                        scaleX = 1f - 0.06f * away
                        scaleY = 1f - 0.06f * away
                    }
                    .fillMaxWidth()
                    .height(420.dp)
                    // Recorded as it is drawn, so sharing sends exactly what is on screen.
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
            ) {
                when (page) {
                    RecapPage.TIME -> TimeCard(state)
                    RecapPage.FAVOURITE -> FavouriteCard(state.topTitles.first())
                    RecapPage.GENRE -> GenreCard(state.genres)
                    RecapPage.COUNTS -> CountsCard(state)
                }
            }
        }
        val chooser = stringResource(R.string.recap_share)
        FilledTonalButton(
            onClick = {
                val page = pages.getOrNull(pager.currentPage) ?: return@FilledTonalButton
                sharing = true
                scope.launch {
                    try {
                        val picture = layers.getValue(page).toImageBitmap().asAndroidBitmap()
                        sharePicture(context, picture, chooser)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("StatsRecap", "Failed to share recap image: ${error.message}")
                    } finally {
                        sharing = false
                    }
                }
            },
            enabled = !sharing,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.padding(top = 16.dp).heightIn(min = 52.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(chooser, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

private suspend fun sharePicture(context: Context, picture: Bitmap, chooser: String) {
    val uri = withContext(Dispatchers.IO) {
        val file = File(File(context.cacheDir, "shared").apply { mkdirs() }, "haze-stats.png")
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The chooser reads its preview from the clip data.
    send.clipData = ClipData.newUri(context.contentResolver, chooser, uri)
    context.startActivity(Intent.createChooser(send, chooser))
}

/** "12 h 5 min" in full words where there is room for them. */
@Composable
internal fun watchedFor(ms: Long): String {
    val minutes = ms / 60_000L
    return if (minutes >= 60) stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60) else stringResource(R.string.duration_minutes, minutes)
}
