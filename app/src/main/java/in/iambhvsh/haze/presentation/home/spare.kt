package `in`.iambhvsh.haze.presentation.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ShareTint
import `in`.iambhvsh.haze.presentation.components.byWidth
import `in`.iambhvsh.haze.presentation.components.rememberBackPeek
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val LENGTHS_WAIT_MS = 1_200L

@Composable
internal fun TimeToSpare(
    started: List<WatchProgress>,
    left: Map<String, LeftToWatch>,
    clearance: Dp,
    onResume: (WatchProgress) -> Unit,
    onOpen: (AnimeDto) -> Unit,
    onClose: () -> Unit,
    viewModel: TimeToSpareViewModel = hiltViewModel()
) {
    val peek = rememberBackPeek(onBack = onClose)
    var time by rememberSaveable { mutableIntStateOf(START_MINUTES) }
    var anime by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(time, anime) { viewModel.look(time, anime) }
    val answer by viewModel.picks.collectAsState()
    val startedAnime by viewModel.startedAnime.collectAsState()
    var startedKnown by remember { mutableStateOf(false) }
    LaunchedEffect(started, anime) {
        if (anime) {
            viewModel.findStartedAnime(started)
            startedKnown = true
        }
    }
    val fitting = started.filter { item ->
        left[item.key]?.minutes?.let { it <= time } == true && (!anime || item.key in startedAnime)
    }
    var showing by rememberSaveable { mutableStateOf(anime) }
    val answered = answer.anime == anime && !answer.loading
    val complete = answered && answer.settled && (!anime || startedKnown)
    LaunchedEffect(anime, answered, complete) {
        if (showing == anime || !answered) return@LaunchedEffect
        if (!complete) delay(LENGTHS_WAIT_MS.milliseconds)
        showing = anime
    }
    val held = remember { arrayOfNulls<TimeShelves>(1) }
    if (showing == anime && answer.anime == anime) held[0] = TimeShelves(anime, time, fitting, answer)
    val shelves = held[0] ?: TimeShelves(showing, time, emptyList(), TimedPicks(time, showing))
    val lead = shelves.fitting.firstOrNull()?.posterPath ?: shelves.found.picks.firstOrNull()?.item?.posterPath
    var mood by rememberSaveable { mutableStateOf(lead) }
    LaunchedEffect(lead, shelves.found.loading) { if (lead != null && !shelves.found.loading) mood = lead }

    ArtworkTheme(mood) {
        val top = MaterialTheme.colorScheme.secondaryContainer
        val foot = MaterialTheme.colorScheme.background
        val paint: DrawScope.() -> Unit = {
            drawRect(foot)
            drawRect(Brush.verticalGradient(0f to lerp(foot, top, 0.8f), 0.7f to foot))
        }
        ShareTint(paint)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .then(peek)
                .drawBehind(paint)
                .pointerInput(Unit) { detectTapGestures { } }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = clearance)
        ) {
            val sideBySide = maxWidth >= 600.dp && maxWidth > maxHeight
            val height = maxHeight
            val dialWidth = (maxWidth * 0.4f).coerceIn(280.dp, 440.dp)
            Column(Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                ) {
                    Text(
                        stringResource(R.string.time_question),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CloseButton(onClose)
                }
                if (sideBySide) {
                    Row(Modifier.weight(1f)) {
                        Box(Modifier.width(dialWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            TimeDial(time, { time = it }, badge = (height - 184.dp).coerceIn(132.dp, dialWidth - 48.dp))
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(bottom = 28.dp)) {
                            item(key = "kind") { AnimeChoice(anime, { anime = it }) }
                            item(key = "shelves") { ShelvesInTurn(shelves, anime, left, viewModel::retry, onResume, onOpen) }
                        }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 28.dp)) {
                        item(key = "dial") {
                            TimeDial(time, { time = it }, badge = byWidth(compact = 232.dp, medium = 288.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                        }
                        item(key = "kind") { AnimeChoice(anime, { anime = it }, Modifier.padding(top = 16.dp)) }
                        item(key = "shelves") { ShelvesInTurn(shelves, anime, left, viewModel::retry, onResume, onOpen) }
                    }
                }
            }
        }
    }
}
