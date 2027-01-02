package `in`.iambhvsh.haze.presentation.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.presentation.tv.TvButton
import `in`.iambhvsh.haze.presentation.tv.TvOutlinedButton

@Composable
internal fun MeteredStreamWarning(
    tvControls: Boolean,
    message: String,
    onContinue: () -> Unit,
    onPlaySmall: () -> Unit,
    onDismiss: () -> Unit
) {
    if (tvControls) {
        // TV: the same question as an in-place overlay with a focus ring on each
        // answer, instead of an AlertDialog — a remote cannot dismiss a dialog
        // window, and focus would be trapped behind the video surface.
        val dataWarningTitle = stringResource(R.string.st_data_mobile_now)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.DataUsage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(dataWarningTitle, style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvButton(onClick = onContinue) {
                            Text(stringResource(R.string.action_continue_anyway))
                        }
                        TvOutlinedButton(onClick = onPlaySmall) {
                            Text(stringResource(R.string.action_play_small, 480))
                        }
                    }
                }
            }
        }
    } else {
        // Phone only (guarded above by the tvControls branch): an AlertDialog
        // window works under touch, and a TV never reaches this branch.
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.DataUsage, contentDescription = null) },
            title = { Text(stringResource(R.string.st_data_mobile_now)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = onContinue) { Text(stringResource(R.string.action_continue_anyway)) }
            },
            dismissButton = {
                TextButton(onClick = onPlaySmall) { Text(stringResource(R.string.action_play_small, 480)) }
            }
        )
    }
}
