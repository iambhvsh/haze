package `in`.iambhvsh.haze.presentation.downloads

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import androidx.core.net.toUri
import `in`.iambhvsh.haze.data.local.entity.LocalMediaEntity
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** A frame of the video, read once and kept while the app runs; a play mark until then, or if it has none. */
@Composable
internal fun VideoPicture(media: LocalMediaEntity, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var picture by remember(media.uri) { mutableStateOf(VideoPictures.known(media.uri)) }
    LaunchedEffect(media.uri) { if (picture == null) picture = VideoPictures.read(context, media.uri, media.durationMs) }
    val shown = picture
    if (shown != null) Image(shown, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    else Box(modifier, contentAlignment = Alignment.Center) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
    }
}

private const val PICTURE_WIDTH = 480
private const val PICTURE_HEIGHT = 270

private object VideoPictures {
    private val kept = LruCache<String, ImageBitmap>(30)

    // Decoding video is heavy: two at a time leave the list free to scroll.
    private val turns = Semaphore(2)

    fun known(uri: String): ImageBitmap? = kept.get(uri)

    suspend fun read(context: Context, uri: String, durationMs: Long): ImageBitmap? = turns.withPermit {
        withContext(Dispatchers.IO) { (thumbnail(context, uri.toUri()) ?: frame(context, uri.toUri(), durationMs))?.asImageBitmap() }
    }?.also { kept.put(uri, it) }

    private fun thumbnail(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || uri.scheme != "content") return null
        return runCatching { context.contentResolver.loadThumbnail(uri, Size(PICTURE_WIDTH, PICTURE_HEIGHT), null) }.getOrNull()
    }

    /** From a little way in: the first frame is often black. */
    private fun frame(context: Context, uri: Uri, durationMs: Long): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.frameAt(durationMs * 1000 / 10) ?: retriever.frameAt(0)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

private fun MediaMetadataRetriever.frameAt(timeUs: Long): Bitmap? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, PICTURE_WIDTH, PICTURE_HEIGHT)
    } else {
        getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { full ->
            val width = PICTURE_WIDTH.coerceAtMost(full.width)
            full.scale(width, (full.height * width / full.width).coerceAtLeast(1))
        }
    }

internal fun formatDuration(durationMs: Long): String {
    val seconds = durationMs / 1000
    return if (seconds >= 3600) String.format(Locale.US, "%d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60)
    else String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}
