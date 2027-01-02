package `in`.iambhvsh.haze.presentation.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionRepo

@Composable
internal fun ReposList(
    repos: List<ExtensionRepo>,
    selectedRepoId: String?,
    addRepoRow: FocusRequester,
    onAddClick: () -> Unit,
    onFocusRepo: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
    ) {
        item(key = "add") {
            ListItem(
                selected = false,
                onClick = onAddClick,
                headlineContent = { Text(stringResource(R.string.st_add_repository)) },
                leadingContent = {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                modifier = Modifier.focusRequester(addRepoRow)
            )
        }
        items(repos, key = { it.id }) { repo ->
            ListItem(
                selected = repo.id == selectedRepoId,
                onClick = { },
                headlineContent = {
                    Text(repo.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                supportingContent = {
                    Text(repo.url, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                modifier = Modifier.onFocusChanged { if (it.isFocused) onFocusRepo(repo.id) }
            )
        }
    }
}

@Composable
internal fun RepoDetail(repo: ExtensionRepo, onRemove: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        androidx.compose.material3.Text(
            text = repo.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Text(
            text = repo.url,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (repo.description.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Text(
                text = repo.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        repo.error?.let { error ->
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(20.dp))
        if (repo.isBuiltIn) {
            androidx.compose.material3.Text(
                text = stringResource(R.string.st_official_cannot_remove),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            OutlinedButton(
                onClick = onRemove,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.action_remove))
            }
        }
    }
}

/** Takes a link typed on the TV's keyboard; the field gets the focus, which brings the keyboard up. */
@Composable
internal fun AddRepoPanel(onAdd: (String) -> Unit, onCancel: () -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    val field = remember { FocusRequester() }
    BackHandler(onBack = onCancel)
    LaunchedEffect(Unit) { runCatching { field.requestFocus() } }
    fun submit() {
        if (url.isNotBlank()) onAdd(url.trim())
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(Modifier.padding(32.dp)) {
                androidx.compose.material3.Text(
                    text = stringResource(R.string.st_add_repo_hint),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    placeholder = { androidx.compose.material3.Text(stringResource(R.string.st_repo_example)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(field)
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = ::submit, enabled = url.isNotBlank()) {
                        Text(stringResource(R.string.st_add_repository))
                    }
                    OutlinedButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        }
    }
}
