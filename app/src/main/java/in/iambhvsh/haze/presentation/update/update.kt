@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.GithubReleaseDto
import `in`.iambhvsh.haze.presentation.components.ExpressiveBackButton

internal const val REPO_URL = "https://github.com/Ivorisnoob/Haze"
private val PAGE_MAX_WIDTH = 640.dp
private val TWO_PANE_WIDTH = 840.dp

@Composable
fun UpdateScreen(
    onBackClick: () -> Unit,
    viewModel: UpdateViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val release = state.release()
    val notes = remember(release?.body) { parseReleaseNotes(release?.body.orEmpty()) }
    val newer = state !is UpdateUiState.UpToDate
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints {
            if (maxWidth >= TWO_PANE_WIDTH) Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(horizontal = 24.dp)) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(top = top, bottom = 32.dp), modifier = Modifier.weight(0.8f)) {
                    item(key = "header") { Header(state, viewModel, onBackClick) }
                    item(key = "stage") { UpdateCard(state, viewModel) }
                    item(key = "links") { Links(release) }
                }
                LazyColumn(contentPadding = PaddingValues(top = top, bottom = 32.dp), modifier = Modifier.weight(1f)) { notes(notes, release, newer) }
            } else {
                val gutter = ((maxWidth - PAGE_MAX_WIDTH) / 2).coerceAtLeast(16.dp)
                LazyColumn(contentPadding = PaddingValues(start = gutter, end = gutter, top = top, bottom = 48.dp)) {
                    item(key = "header") { Header(state, viewModel, onBackClick) }
                    item(key = "stage") { Box(Modifier.padding(top = 16.dp)) { UpdateCard(state, viewModel) } }
                    notes(notes, release, newer)
                    item(key = "links") { Box(Modifier.padding(top = 24.dp)) { Links(release) } }
                }
            }
        }
    }
}

@Composable
private fun Header(state: UpdateUiState, viewModel: UpdateViewModel, onBack: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExpressiveBackButton(onClick = onBack)
            Box(Modifier.weight(1f))
            if (state is UpdateUiState.UpToDate || state is UpdateUiState.Available) FilledTonalIconButton(
                onClick = viewModel::checkForUpdate,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(48.dp)
            ) { Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_check_again)) }
        }
        Text(
            stringResource(R.string.st_updates),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }
        )
    }
}

internal fun UpdateUiState.release(): GithubReleaseDto? = when (this) {
    is UpdateUiState.UpToDate -> latest
    is UpdateUiState.Available -> release
    is UpdateUiState.Downloading -> release
    is UpdateUiState.ReadyToInstall -> release
    is UpdateUiState.Failed -> release
    UpdateUiState.Checking -> null
}

internal fun String.numbers(): String = Regex("""\d+(\.\d+)*""").find(this)?.value ?: this
