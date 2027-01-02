package `in`.iambhvsh.haze.presentation.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.settings.CaptionPlacement
import `in`.iambhvsh.haze.data.settings.CaptionStyleSettings
import `in`.iambhvsh.haze.presentation.player.components.CAPTION_REST_SHARE
import `in`.iambhvsh.haze.presentation.player.components.CaptionText
import `in`.iambhvsh.haze.presentation.player.components.captionEdgePadding

/**
 * What subtitles will look like, over a stand-in for a video frame: the scene behind them is drawn
 * dark like a film still, so the size, plate and colour read as they will in the player.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CaptionPreviewRow(
    style: CaptionStyleSettings,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    val sample = stringResource(R.string.st_caption_preview)
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        modifier = modifier.fillMaxWidth()
    ) {
        // A 16:9 frame as wide as the row would fill a phone held sideways; keep it under about
        // half the window's height and centre it instead.
        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val maxPreviewWidth = (windowHeight * 0.45f) * (16f / 9f)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .widthIn(max = maxPreviewWidth)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        // A video frame is dark whatever the theme, which is what captions are read over.
                        Brush.verticalGradient(listOf(Color(0xFF2B3A4A), Color(0xFF101418))),
                        RoundedCornerShape(16.dp)
                    )
                    .clearAndSetSemantics { contentDescription = sample },
                contentAlignment = Alignment.BottomCenter
            ) {
                // The position setting moves captions by a share of the picture's height, as in the player.
                val atTop = style.placement == CaptionPlacement.TOP
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = if (atTop) Alignment.TopCenter else Alignment.BottomCenter
                ) {
                    val gap = captionEdgePadding(base = maxHeight * CAPTION_REST_SHARE, height = maxHeight, offset = style.verticalOffset)
                    CaptionText(
                        text = sample,
                        style = style,
                        fontSize = style.textSizeSp.sp,
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (atTop) gap else 0.dp,
                            bottom = if (atTop) 0.dp else gap
                        )
                    )
                }
            }
        }
    }
}

/** A row with a slider under its title and the current value at the end. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SliderRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Float = 0f
) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = rowContainerColor(highlight),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RowIcon(icon)
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            val sliderState = rememberSliderState(value, steps, range)
            LaunchedEffect(value) {
                if (sliderState.value != value) sliderState.value = value
            }
            Slider(
                state = sliderState,
                onValueChange = {
                    sliderState.value = it
                    onChange(it)
                },
                onValueChangeFinished = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = title }
            )
        }
    }
}
