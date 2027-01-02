@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package `in`.iambhvsh.haze.presentation.player.components.exo

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.ui.theme.ExpressiveShapes
import `in`.iambhvsh.haze.presentation.player.components.controls.formatTime
import `in`.iambhvsh.haze.presentation.player.components.touch.scrubDelta

/** Draw-only pill; avoids Material [Surface] intercepting touches over controls beneath it. */
@Composable
internal fun FeedbackPill(shape: Shape, color: Color, content: @Composable () -> Unit) {
    Box(modifier = Modifier.clip(shape).background(color), propagateMinConstraints = true) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

@Composable
internal fun ScrubPreview(targetMs: Long, deltaMs: Long, durationMs: Long, large: Boolean) {
    FeedbackPill(shape = ExpressiveShapes.extraLarge, color = Color.Black.copy(alpha = 0.7f)) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .width(if (large) 280.dp else 200.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (large) formatTime(targetMs) else "${formatTime(targetMs)} / ${formatTime(durationMs)}",
                style = (if (large) MaterialTheme.typography.displayMedium else MaterialTheme.typography.titleLarge)
                    .copy(fontFeatureSettings = "tnum"),
                fontWeight = if (large) FontWeight.Black else FontWeight.Bold
            )
            Text(
                text = scrubDelta(deltaMs),
                style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (durationMs > 0) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (targetMs.toFloat() / durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }
    }
}
