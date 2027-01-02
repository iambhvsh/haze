package `in`.iambhvsh.haze.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.VideoDto
import `in`.iambhvsh.haze.ui.theme.onScrim
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private enum class TrailerState { LOADING, READY, FAILED }

/**
 * Plays a YouTube trailer over the app with YouTube's own embedded player. Some owners don't allow
 * their videos to be embedded; those say so and offer YouTube instead, as does no answer in time.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TrailerPlayerDialog(video: VideoDto, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var state by remember(video.key) {
        mutableStateOf(if (YOUTUBE_KEY.matches(video.key)) TrailerState.LOADING else TrailerState.FAILED)
    }
    LaunchedEffect(video.key) {
        delay(LOAD_TIMEOUT_MS.milliseconds)
        if (state == TrailerState.LOADING) state = TrailerState.FAILED
    }
    val openOnYouTube = {
        onDismiss()
        uriHandler.openUri(watchUrl(video.key))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.scrim,
            contentColor = MaterialTheme.colorScheme.onScrim,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(Modifier.safeDrawingPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                    Text(
                        text = video.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = openOnYouTube) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.trailer_open_youtube)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (state != TrailerState.FAILED) {
                        TrailerWebView(
                            videoKey = video.key,
                            onReady = { if (state == TrailerState.LOADING) state = TrailerState.READY },
                            onFailed = { state = TrailerState.FAILED },
                            onOpenLink = uriHandler::openUri
                        )
                    }
                    when (state) {
                        TrailerState.LOADING -> LoadingIndicator()
                        TrailerState.FAILED -> Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.trailer_failed),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = openOnYouTube) { Text(stringResource(R.string.trailer_open_youtube)) }
                        }
                        TrailerState.READY -> Unit
                    }
                }
            }
        }
    }
}
