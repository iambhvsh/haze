@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.update

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.GithubReleaseDto
import `in`.iambhvsh.haze.presentation.components.AppMark
import `in`.iambhvsh.haze.presentation.components.EmptyStateBadge
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun UpdateCard(state: UpdateUiState, viewModel: UpdateViewModel) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when (state) {
            is UpdateUiState.Available, is UpdateUiState.ReadyToInstall -> colors.primaryContainer
            is UpdateUiState.Failed -> colors.errorContainer
            else -> colors.surfaceContainerHigh
        },
        ExpressiveMotion.effectsSpec(),
        label = "Update card"
    )
    val filled by animateFloatAsState((state as? UpdateUiState.Downloading)?.progress ?: 0f, ExpressiveMotion.effectsSpec(), label = "Filled")
    val fade = ExpressiveMotion.finiteEffectsSpec()
    Surface(
        shape = RoundedCornerShape(40.dp),
        color = container,
        contentColor = when (state) {
            is UpdateUiState.Available, is UpdateUiState.ReadyToInstall -> colors.onPrimaryContainer
            is UpdateUiState.Failed -> colors.onErrorContainer
            else -> colors.onSurface
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { (fadeIn(fade) + scaleIn(fade, initialScale = 0.92f)) togetherWith fadeOut(fade) },
            label = "Update",
            modifier = Modifier
                .drawBehind { if (filled > 0f) drawRect(colors.primaryContainer, topLeft = Offset(0f, size.height * (1f - filled))) }
                .animateContentSize(ExpressiveMotion.finiteSizeSpec())
        ) { current ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth().padding(24.dp)
            ) {
                when (current) {
                    UpdateUiState.Checking -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(128.dp)) { LoadingIndicator(Modifier.size(112.dp)) }
                        Words(stringResource(R.string.up_checking), stringResource(R.string.st_looking_github))
                    }
                    is UpdateUiState.UpToDate -> {
                        Box {
                            AppMark(128.dp)
                            Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(40.dp)) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.padding(8.dp))
                            }
                        }
                        Words(stringResource(R.string.st_up_to_date), stringResource(R.string.up_latest_version, viewModel.currentVersion.numbers()))
                    }
                    is UpdateUiState.Available -> {
                        AppMark(128.dp)
                        Words(
                            stringResource(R.string.up_is_here, current.release.tagName.numbers()),
                            listOfNotNull(
                                current.release.publishedDate()?.let { stringResource(R.string.up_released_on, it) },
                                current.asset?.let { formatSize(it.size) }
                            ).joinToString(" · ")
                        )
                        VersionStep(viewModel.currentVersion.numbers(), current.release.tagName.numbers())
                        if (current.asset != null) BigButton(stringResource(R.string.action_download_update)) { viewModel.download(current.release, current.asset) }
                        else {
                            val links = LocalUriHandler.current
                            BigButton(stringResource(R.string.action_open_github_release)) { links.openUri(current.release.htmlUrl) }
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        if (current.totalBytes > 0) Text(
                            stringResource(R.string.down_percent, (current.progress * 100).toInt()),
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Black
                        ) else LoadingIndicator(Modifier.size(96.dp))
                        Words(
                            stringResource(R.string.up_downloading, current.release.tagName.numbers()),
                            if (current.totalBytes > 0) stringResource(R.string.down_size_of, formatSize(current.downloadedBytes), formatSize(current.totalBytes))
                            else stringResource(R.string.up_starting_download)
                        )
                        Text(stringResource(R.string.up_carrier), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        TextButton(onClick = viewModel::cancelDownload, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.action_cancel), fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        var allowed by remember { mutableStateOf(viewModel.canInstall()) }
                        LifecycleResumeEffect(Unit) {
                            allowed = viewModel.canInstall()
                            onPauseOrDispose {}
                        }
                        val context = LocalContext.current
                        AppMark(128.dp)
                        Words(stringResource(R.string.st_ready_install), stringResource(if (allowed) R.string.st_android_confirm_update else R.string.st_allow_install_note))
                        BigButton(stringResource(if (allowed) R.string.action_install else R.string.action_allow_installs)) {
                            if (allowed) viewModel.install(current.apk) else context.startActivity(viewModel.installPermissionIntent())
                        }
                    }
                    is UpdateUiState.Failed -> {
                        EmptyStateBadge(Icons.Default.CloudOff)
                        Words(stringResource(R.string.er_something_wrong), current.message)
                        BigButton(stringResource(R.string.action_try_again), viewModel::checkForUpdate)
                    }
                }
            }
        }
    }
}

@Composable
private fun Words(title: String, body: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun VersionStep(from: String, to: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Surface(shape = CircleShape, color = colors.surface, contentColor = colors.onSurface) {
            Text(stringResource(R.string.up_you_have, from), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
            Text(to, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun BigButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Links(release: GithubReleaseDto?) {
    val links = LocalUriHandler.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
        listOfNotNull(
            release?.let { stringResource(R.string.st_this_release) to it.htmlUrl },
            stringResource(R.string.up_all_versions) to "$REPO_URL/releases",
            stringResource(R.string.up_source_code) to REPO_URL
        ).forEach { (label, url) ->
            FilledTonalButton(onClick = { runCatching { links.openUri(url) } }, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
        }
    }
}

private fun GithubReleaseDto.publishedDate(): String? = runCatching {
    OffsetDateTime.parse(publishedAt).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
}.getOrNull()

private fun formatSize(bytes: Long): String =
    if (bytes >= 1_048_576) String.format(Locale.getDefault(), "%.1f MB", bytes / 1_048_576f) else "${bytes / 1024} KB"
