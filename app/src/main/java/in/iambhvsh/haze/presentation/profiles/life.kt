package `in`.iambhvsh.haze.presentation.profiles

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class FaceMood { Own, Startled, Dizzy, EyesShut }

/** Blinks, glances, and reacts to pokes; read in draw scope so animations don't recompose. */
@Stable
class FaceLife internal constructor() {
    internal val lids = Animatable(1f)
    internal val gazeX = Animatable(0f)
    internal val gazeY = Animatable(0f)
    internal val squash = Animatable(0f)
    internal val spell = Animatable(0f)
    internal var mood by mutableStateOf(FaceMood.Own)
        private set

    private var pokes = 0
    private var lastPoke = 0L
    private var recovering: Job? = null

    internal val roll: Float
        get() = if (mood == FaceMood.Dizzy) sin(spell.value * 6f * PI.toFloat()) * 14f * (1f - spell.value) else 0f

    internal fun poke(scope: CoroutineScope, still: Boolean) {
        if (!still) scope.launch {
            squash.snapTo(1f)
            squash.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessMediumLow))
        }
        if (mood == FaceMood.Dizzy) return
        val now = SystemClock.uptimeMillis()
        pokes = if (now - lastPoke < 900) pokes + 1 else 1
        lastPoke = now
        val dizzy = pokes >= 5
        if (dizzy) pokes = 0
        recovering?.cancel()
        recovering = scope.launch {
            mood = if (dizzy) FaceMood.Dizzy else FaceMood.Startled
            if (dizzy && !still) {
                spell.snapTo(0f)
                spell.animateTo(1f, tween(2_800, easing = LinearEasing))
            } else delay((if (dizzy) 2_800 else 750).milliseconds)
            mood = FaceMood.Own
        }
    }

    internal suspend fun live() {
        while (true) {
            // Random, so a row of faces never blinks in step.
            delay(Random.nextLong(1_800, 5_200).milliseconds)
            if (Random.nextInt(3) == 0) glance() else blink()
            if (Random.nextInt(5) == 0) blink()
        }
    }

    private suspend fun blink() {
        lids.animateTo(0f, tween(70))
        lids.animateTo(1f, tween(130))
    }

    private suspend fun glance() {
        val look = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        suspend fun towards(x: Float, y: Float) = coroutineScope {
            launch { gazeX.animateTo(x, look) }
            launch { gazeY.animateTo(y, look) }
        }
        towards(if (Random.nextBoolean()) 1f else -1f, Random.nextInt(-1, 2) * 0.6f)
        delay(Random.nextLong(500, 1_300).milliseconds)
        towards(0f, 0f)
    }
}

@Composable
fun rememberFaceLife(): FaceLife {
    val life = remember { FaceLife() }
    val still = ExpressiveMotion.reducedMotion()
    LaunchedEffect(life, still) { if (!still) life.live() }
    return life
}
