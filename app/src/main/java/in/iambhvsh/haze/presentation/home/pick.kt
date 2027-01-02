package `in`.iambhvsh.haze.presentation.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.TmdbImages
import `in`.iambhvsh.haze.data.remote.model.AnimeDto
import `in`.iambhvsh.haze.presentation.components.ArtworkTheme
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.ShareTint
import `in`.iambhvsh.haze.presentation.components.rememberBackPeek
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun PickForMe(
    pool: List<AnimeDto>,
    favourites: List<AnimeDto>,
    clearance: Dp,
    onPlay: (AnimeDto) -> Unit,
    onOpen: (AnimeDto) -> Unit,
    onClose: () -> Unit
) {
    val peek = rememberBackPeek(onBack = onClose)
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val still = ExpressiveMotion.reducedMotion()
    var kind by rememberSaveable { mutableStateOf(PickKind.ANYTHING) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    var pickedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val seen = remember { mutableSetOf<String>() }
    val deck = remember(pool, favourites, kind) {
        buildList {
            addAll(pool)
            addAll(favourites)
            addAll(favourites)
        }.filter {
            it.posterPath != null && it.isOut() && when (kind) {
                PickKind.ANYTHING -> true
                PickKind.MOVIE -> it.isMovie
                PickKind.SERIES -> !it.isMovie
            }
        }
    }
    var pile by remember { mutableStateOf<List<DeckCard>>(emptyList()) }
    var picked by remember { mutableStateOf<AnimeDto?>(null) }
    var mood by remember { mutableStateOf<String?>(null) }
    val deal = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }

    LaunchedEffect(round, kind) {
        if (deck.isEmpty()) return@LaunchedEffect
        val before = deck.firstOrNull { it.titleKey == pickedKey }
        picked = null
        deal.snapTo(0f)
        val fresh = deck.filter { it.titleKey !in seen }.ifEmpty { seen.clear(); deck }
        val choice = before ?: fresh.random()
        val others = deck.distinctBy { it.titleKey }.filter { it.titleKey != choice.titleKey }.shuffled().take(FACES)
        var id = pile.lastOrNull()?.id ?: 0
        fun under(count: Int) = List(count) { others.getOrNull(it) }.filterNotNull()
        if (still || before != null) {
            pile = buildList { add(choice); addAll(under(2)) }.map { DeckCard(++id, it) }
        } else {
            val loader = SingletonImageLoader.get(context)
            val ready = coroutineScope {
                (others + choice).map { item ->
                    async {
                        val request = ImageRequest.Builder(context).data(TmdbImages.url("w500", item.posterPath)).build()
                        item.takeIf { withTimeoutOrNull(LOAD_LIMIT_MS.milliseconds) { loader.execute(request) } is SuccessResult }
                    }
                }.awaitAll().filterNotNull().filter { it.titleKey != choice.titleKey }
            }
            val run = if (ready.size < 2) emptyList() else List(DEALS) { ready[it % ready.size] }
            val order = buildList {
                addAll(run)
                add(choice)
                addAll(if (ready.size < 2) under(2) else List(2) { ready[(DEALS + it) % ready.size] })
            }
            val cards = order.map { DeckCard(++id, it) }
            pile = cards.take(PILE)
            repeat(run.size) { step ->
                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                deal.animateTo(1f, tween(110 + step * step * 5, easing = FastOutSlowInEasing))
                pile = cards.drop(step + 1).take(PILE)
                deal.snapTo(0f)
            }
        }
        picked = choice
        pickedKey = choice.titleKey
        mood = choice.posterPath
        seen += choice.titleKey
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (!still && before == null) {
            pop.snapTo(0.9f)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
        }
    }

    fun again() {
        pickedKey = null
        round++
    }

    ArtworkTheme(mood) {
        val top = MaterialTheme.colorScheme.primaryContainer
        val foot = MaterialTheme.colorScheme.background
        val paint: DrawScope.() -> Unit = {
            drawRect(foot)
            drawRect(Brush.verticalGradient(0f to lerp(foot, top, 0.7f), 0.75f to foot))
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
            val wide = maxWidth >= 600.dp
            Column(Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Text(
                        stringResource(R.string.pick_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CloseButton(onClose)
                }
                val choose: @Composable (Modifier) -> Unit = { modifier ->
                    KindChoice(kind, onSelect = { if (it != kind) { pickedKey = null; kind = it } }, modifier = modifier)
                }
                if (deck.isEmpty()) {
                    choose(Modifier.padding(horizontal = 16.dp).widthIn(max = 480.dp))
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.pick_empty), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
                    }
                } else if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Deck(pile, picked != null, { deal.value }, { pop.value }, Modifier.weight(1f).fillMaxHeight().padding(24.dp))
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp).widthIn(max = 460.dp)) {
                            choose(Modifier.padding(bottom = 28.dp))
                            PickWords(picked, centered = false)
                            PickButtons(picked, onPlay, onOpen, ::again, Modifier.padding(top = 24.dp))
                        }
                    }
                } else {
                    choose(Modifier.padding(horizontal = 16.dp))
                    Deck(pile, picked != null, { deal.value }, { pop.value }, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 40.dp, vertical = 28.dp))
                    PickWords(picked, centered = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
                    PickButtons(picked, onPlay, onOpen, ::again, Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp))
                }
            }
        }
    }
}
