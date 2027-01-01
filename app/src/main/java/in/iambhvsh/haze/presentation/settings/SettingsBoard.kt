@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.ThemeMode
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.components.AppMark
import `in`.iambhvsh.haze.presentation.components.ExpressiveMotion
import `in`.iambhvsh.haze.presentation.components.SeedTheme
import `in`.iambhvsh.haze.presentation.components.ThemeLooks
import `in`.iambhvsh.haze.presentation.components.rememberRowCarry
import `in`.iambhvsh.haze.presentation.components.squish
import `in`.iambhvsh.haze.presentation.player.components.ChoiceCard
import `in`.iambhvsh.haze.presentation.profiles.PinAnswer
import `in`.iambhvsh.haze.presentation.profiles.PinPad
import `in`.iambhvsh.haze.presentation.profiles.ProfileAvatarBadge
import `in`.iambhvsh.haze.presentation.profiles.profileSeed

// What Settings is made of besides plain rows: the first page's cards, and rows that show rather than tell.

// region First page

/** Whose settings these are, in their own colour. Opens the profiles. */
@Composable
internal fun ProfileCard(profile: Profile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SeedTheme(profileSeed(profile.avatar)) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            interactionSource = interaction,
            modifier = modifier.fillMaxWidth().squish(interaction, 0.98f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 18.dp, top = 12.dp, bottom = 12.dp)) {
                ProfileAvatarBadge(profile.avatar, size = 84.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(profile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.set_profile_card), style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

/**
 * A category as a tile: what it is, and how it stands right now, so most questions are answered
 * without opening it.
 *
 * @param flat alone in its row: laid out sideways, to stay short.
 */
@Composable
internal fun CategoryTile(category: SettingsCategory, flat: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val words: @Composable (Modifier) -> Unit = { place ->
        Column(place) {
            Text(category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(category.status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = interaction,
        modifier = modifier.squish(interaction, 0.97f)
    ) {
        if (flat) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            CategoryIcon(category)
            words(Modifier.weight(1f).padding(start = 14.dp))
        } else Column(Modifier.fillMaxWidth().padding(14.dp)) {
            CategoryIcon(category)
            words(Modifier.padding(start = 2.dp, top = 12.dp, bottom = 2.dp))
        }
    }
}

// endregion

// region Rows that show

@Composable
private fun CardRow(index: Int, count: Int, highlight: Float, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun RowTitle(icon: ImageVector, title: String, detail: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Shelf-style Appearance Theme card: bare icon + segmented System/Light/Dark/OLED buttons with spring corners. */
@Composable
internal fun ThemeRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    selected: ThemeMode,
    amoled: Boolean,
    onSelect: (ThemeMode, Boolean) -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    val activeLabel = if (selected == ThemeMode.DARK && amoled) "OLED" else selected.label
    val options = listOf(
        Triple("System", ThemeMode.SYSTEM, false),
        Triple("Light", ThemeMode.LIGHT, false),
        Triple("Dark", ThemeMode.DARK, false),
        Triple("OLED", ThemeMode.DARK, true)
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(16.dp).fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RowIcon(icon)
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    activeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val cornerSpec = ExpressiveMotion.spatialSpec<androidx.compose.ui.unit.Dp>()
            options.forEachIndexed { optIndex, (label, mode, isOled) ->
                val active = selected == mode && (mode != ThemeMode.DARK || amoled == isOled)
                val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val first = optIndex == 0
                val last = optIndex == options.lastIndex
                val targetOuter = if (active || pressed) 21.dp else 21.dp
                val targetInner = if (active) 21.dp else if (pressed) 16.dp else 6.dp
                val startCorner by animateDpAsState(if (first) targetOuter else targetInner, cornerSpec, label = "segStart")
                val endCorner by animateDpAsState(if (last) targetOuter else targetInner, cornerSpec, label = "segEnd")
                val shape = RoundedCornerShape(
                    topStart = startCorner.coerceAtLeast(0.dp),
                    bottomStart = startCorner.coerceAtLeast(0.dp),
                    topEnd = endCorner.coerceAtLeast(0.dp),
                    bottomEnd = endCorner.coerceAtLeast(0.dp)
                )
                Surface(
                    onClick = { onSelect(mode, isOled) },
                    interactionSource = interaction,
                    shape = shape,
                    color = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Shelf-style Accent color row with bare icon and live swatch circle. */
@Composable
internal fun AccentColorRow(
    index: Int,
    count: Int,
    accentColor: `in`.iambhvsh.haze.data.settings.AccentColor,
    onClick: () -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        RowIcon(androidx.compose.material.icons.Icons.Default.Palette)
        Column(Modifier.weight(1f)) {
            Text(
                "Accent color",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                accentColor.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(Color(accentColor.argb), CircleShape)
        )
    }
}

/** One part of a [SpaceRow]'s bar. [share] is out of 1. */
internal class SpacePart(val share: Float, val color: Color, val label: String)

/** Shares out of 1, side by side. Something small still shows as a sliver. */
@Composable
internal fun SpaceBar(parts: List<Pair<Float, Color>>, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = modifier.fillMaxWidth().height(20.dp).clip(CircleShape)) {
        parts.forEach { (part, color) ->
            val share by animateFloatAsState(if (part <= 0f) 0f else part.coerceAtLeast(0.02f), ExpressiveMotion.effectsSpec(), label = "Space")
            if (share > 0.001f) Box(Modifier.weight(share).height(20.dp).background(color, RoundedCornerShape(6.dp)))
        }
    }
}

/** How full something is, as a bar of parts with what each one is under it. */
@Composable
internal fun SpaceRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    detail: String?,
    parts: List<SpacePart>,
    action: String,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier,
    highlight: Float
) = CardRow(index, count, highlight, modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp)) {
        RowTitle(icon, title, detail)
        SpaceBar(parts.map { it.share to it.color })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            parts.forEach { part ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).background(part.color, CircleShape))
                    Text(part.label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        FilledTonalButton(onClick = onAction, enabled = enabled, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(action, fontWeight = FontWeight.Bold)
        }
    }
}

/** The app itself: its mark, its version, and whether there is a newer one. */
@Composable
internal fun AppRow(index: Int, count: Int, version: String, action: String, onAction: () -> Unit, modifier: Modifier, highlight: Float) =
    CardRow(index, count, highlight, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(18.dp)) {
            AppMark(96.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Text(version, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Button(onClick = onAction, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) { Text(action, fontWeight = FontWeight.Bold) }
            }
        }
    }

// endregion

// region Home rows

/**
 * One Home row: tapping it shows or hides it, and its handle carries it up and down. A screen
 * reader gets the moves as actions, with the row's name in them.
 */
@Composable
internal fun HomeRowItem(
    entryKey: String,
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    shown: Boolean,
    onShownChange: (Boolean) -> Unit,
    onMove: (delta: Int) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    val carry = rememberRowCarry(entryKey, index, count, ListItemDefaults.SegmentedGap, onMove)
    val up = stringResource(R.string.st_move_up, title)
    val down = stringResource(R.string.st_move_down, title)
    Surface(
        shape = if (carry.held) RoundedCornerShape(24.dp) else ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = if (carry.held) MaterialTheme.colorScheme.primaryContainer else rowContainerColor(highlight),
        modifier = Modifier.fillMaxWidth().then(carry.row)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .toggleable(value = shown, role = Role.Switch, onValueChange = onShownChange)
                    .semantics {
                        customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction(up) { onMove(-1); true })
                            if (index < count - 1) add(CustomAccessibilityAction(down) { onMove(1); true })
                        }
                    }
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
            ) {
                RowIcon(icon, active = shown)
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = shown, onCheckedChange = null)
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp, 68.dp).then(carry.handle)) { Icon(Icons.Default.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// endregion

// region Sheets

/** One answer from a long list, such as a language. Opens at the one in use. */
@Composable
internal fun <T> PickerSheet(title: String, options: List<Pair<T, String>>, current: T, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeading(title)
        val start = (options.indexOfFirst { it.first == current } - 2).coerceAtLeast(0)
        LazyColumn(
            state = rememberLazyListState(start),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            modifier = Modifier.navigationBarsPadding().selectableGroup()
        ) {
            itemsIndexed(options) { index, (value, label) ->
                ChoiceCard(
                    title = label,
                    selected = value == current,
                    first = index == 0,
                    last = index == options.lastIndex,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetHeading(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp).semantics { heading() }
    )
}

private enum class LockPage { ON, NEW_PIN, SAME_PIN }

/**
 * Sets the parental PIN, typed twice, or changes or removes the one there is. It is asked for
 * before a kids profile can switch to one without its own PIN, or manage profiles.
 */
@Composable
internal fun KidsLockSheet(hasLock: Boolean, avatar: String?, onSet: (String) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    var page by remember { mutableStateOf(if (hasLock) LockPage.ON else LockPage.NEW_PIN) }
    var first by remember { mutableStateOf("") }
    val mismatch = stringResource(R.string.pin_mismatch)
    val fade = ExpressiveMotion.finiteEffectsSpec()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        AnimatedContent(page, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "Kids lock") { shown ->
            if (shown == LockPage.ON) Column(Modifier.navigationBarsPadding().padding(bottom = 24.dp)) {
                SheetHeading(stringResource(R.string.st_kids_lock))
                Text(stringResource(R.string.st_kids_lock_on_body), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                    FilledTonalButton(onClick = onRemove, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.st_kids_lock_turn_off), fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { page = LockPage.NEW_PIN }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.st_kids_lock_change), fontWeight = FontWeight.Bold)
                    }
                }
            } else Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                PinPad(
                    title = stringResource(if (shown == LockPage.NEW_PIN) R.string.pin_enter_new else R.string.pin_confirm),
                    avatar = avatar,
                    onColor = false,
                    check = { pin ->
                        when {
                            shown == LockPage.NEW_PIN -> {
                                first = pin
                                PinAnswer.Accepted
                            }
                            pin == first -> PinAnswer.Accepted
                            else -> PinAnswer.Refused(mismatch)
                        }
                    },
                    onAccepted = { if (shown == LockPage.NEW_PIN) page = LockPage.SAME_PIN else onSet(first) },
                    onCancel = { if (hasLock) page = LockPage.ON else onDismiss() }
                )
            }
        }
    }
}

// endregion
