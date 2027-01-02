@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package `in`.iambhvsh.haze.presentation.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.SeedTheme
import `in`.iambhvsh.haze.presentation.components.ThemeLooks
import `in`.iambhvsh.haze.presentation.profiles.FaceMaker
import `in`.iambhvsh.haze.presentation.profiles.LivePicture
import `in`.iambhvsh.haze.presentation.profiles.PhotoButtons
import `in`.iambhvsh.haze.presentation.profiles.ProfileAvatarBadge
import `in`.iambhvsh.haze.presentation.profiles.colors
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private enum class Step { HELLO, YOU, LOOK, HEY }

/**
 * Seen once by everyone, whether the app is new or was updated: hello, then who they are, then how
 * the app should look and what to expect of it. All of it can be skipped, and changed in Settings.
 */
@Composable
fun WelcomeScreen(waiting: Boolean, viewModel: WelcomeViewModel = hiltViewModel()) {
    val show by viewModel.show.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val fade = ExpressiveMotion.finiteEffectsSpec()
    AnimatedVisibility(show && !waiting, enter = fadeIn(fade), exit = fadeOut(fade) + scaleOut(fade, targetScale = 1.08f)) {
        val start = profile
        if (start == null) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        else key(start.id) { WelcomePages(start, viewModel) }
    }
}

@Composable
private fun WelcomePages(start: Profile, viewModel: WelcomeViewModel) {
    var step by rememberSaveable { mutableStateOf(Step.HELLO) }
    var name by rememberSaveable { mutableStateOf(start.name.takeUnless { it == ProfileRepository.DEFAULT_NAME }.orEmpty()) }
    var avatar by rememberSaveable { mutableStateOf(start.avatar) }
    val picture = remember(avatar) { ProfilePicture.decode(avatar) }
    val settings by viewModel.appSettings.collectAsState()
    val hasKidsLock by viewModel.hasKidsLock.collectAsState()
    val steps = if (hasKidsLock && start.isKids) Step.entries - Step.YOU else Step.entries
    val at = steps.indexOf(step)
    val still = ExpressiveMotion.reducedMotion()
    val haptics = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val fade = ExpressiveMotion.finiteEffectsSpec()

    fun go(to: Step) {
        focus.clearFocus()
        haptics.performHapticFeedback(if (to == Step.HEY) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick)
        step = to
    }
    BackHandler(enabled = step == Step.YOU || step == Step.LOOK) { go(steps[at - 1]) }
    LaunchedEffect(step) {
        if (step != Step.HEY) return@LaunchedEffect
        viewModel.save(name, avatar)
        if (!still) delay(1_100.milliseconds)
        viewModel.dismiss()
    }

    SeedTheme(picture.face.colors.accent) {
        val colors = MaterialTheme.colorScheme
        val filled = step == Step.HELLO || step == Step.HEY
        val page by animateColorAsState(if (filled) colors.primaryContainer else colors.background, ExpressiveMotion.effectsSpec(), label = "Page")
        Surface(
            color = page,
            contentColor = if (filled) colors.onPrimaryContainer else colors.onBackground,
            modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { focus.clearFocus() } }
        ) {
            BoxWithConstraints {
                val wide = maxWidth > maxHeight
                val short = maxHeight < 480.dp
                val cramped = short && WindowInsets.isImeVisible
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    if (step != Step.HEY && !cramped) TopRow(at, steps.size - 1, short, onSkip = viewModel::dismiss)
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { (fadeIn(fade) + scaleIn(fade, initialScale = 0.92f)) togetherWith fadeOut(fade) },
                        contentAlignment = Alignment.Center,
                        label = "Welcome page",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { shown ->
                        when (shown) {
                            Step.HELLO -> Spread(wide, art = { Cast() }) {
                                Title(stringResource(R.string.welcome_title), big = true)
                                Line(stringResource(R.string.home_onboarding_title))
                            }
                            Step.YOU -> Spread(wide, art = { LivePicture(picture) }, titleFirst = { Title(stringResource(R.string.welcome_who)) }) {
                                PhotoButtons(picture, viewModel::addPhoto, onChange = { avatar = it.encode() })
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it.take(24) },
                                    label = { Text(stringResource(R.string.welcome_name)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(24.dp),
                                    textStyle = MaterialTheme.typography.titleLarge,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FaceMaker(picture, onChange = { avatar = it.encode() }, Modifier.padding(top = 16.dp))
                            }
                            Step.LOOK -> Spread(
                                wide,
                                art = { ThemeLooks(settings.themeMode, picture.face.colors.accent, if (short) 340.dp else 480.dp, viewModel::setTheme) },
                                titleFirst = { Title(stringResource(R.string.welcome_look)) }
                            ) { GoodToKnow() }
                            Step.HEY -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(24.dp)
                            ) {
                                ProfileAvatarBadge(avatar, size = 200.dp)
                                Title(if (name.isBlank()) stringResource(R.string.welcome_title) else stringResource(R.string.pf_hey, name.trim()), big = true)
                                Line(stringResource(R.string.pf_thanks))
                            }
                        }
                    }
                    if (step != Step.HEY && !cramped) BottomRow(
                        label = stringResource(
                            when (step) {
                                Step.HELLO -> R.string.welcome_start
                                Step.YOU -> R.string.welcome_thats_me
                                else -> R.string.welcome_watch
                            }
                        ),
                        short = short,
                        onBack = if (step == Step.HELLO) null else ({ go(steps[at - 1]) }),
                        onNext = { go(steps[at + 1]) }
                    )
                }
            }
        }
    }
}
