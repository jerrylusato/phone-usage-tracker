package com.jeremiah.phoneusage.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeremiah.phoneusage.BuildConfig
import com.jeremiah.phoneusage.updates.Updates
import com.jeremiah.phoneusage.util.Format

@Composable
internal fun UpdateSettings(updates: Updates) {
    val state by updates.state.collectAsStateWithLifecycle()
    SectionCard(
        title = "Software updates",
        subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SwitchRow(
                "Automatic update checks",
                "Check daily while open. Only updates use the internet. You choose when to download.",
                state.automatic, updates::automatic,
            )
            val status = when {
                state.checking -> "Checking…"
                state.error != null -> state.error.orEmpty()
                state.release != null -> "Version ${state.release?.version} available"
                state.checked > 0 -> "You're up to date"
                else -> "No checks yet"
            }
            Text(status)
            Text("Last checked ${Format.relative(state.checked)}", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { updates.check(manual = true) }, enabled = !state.busy) {
                Text("Check for updates")
            }
            UpdateButton(updates)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateButton(updates: Updates) {
    val state by updates.state.collectAsStateWithLifecycle()
    val release = state.release ?: return
    var showing by rememberSaveable { mutableStateOf(false) }
    FilledTonalButton(onClick = { showing = true }, contentPadding = PaddingValues(horizontal = 14.dp)) {
        Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(state.label)
    }
    if (!showing) return
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = { showing = false }) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Phone Usage ${release.version}", style = MaterialTheme.typography.headlineSmall)
            Text("${Format.bytes(release.size)} · Your history stays on this phone.")
            if (release.notes.isNotBlank()) Text(release.notes)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val percent = state.progress
            when {
                percent != null -> {
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { updates.cancel() }) { Text("Cancel download") }
                }
                state.ready -> {
                    Text("If Android asks, allow installs from Phone Usage, then return and tap Install update again.")
                    Button(onClick = { updates.install(context) }, enabled = !state.busy) { Text("Install update") }
                }
                else -> Button(onClick = updates::download, enabled = !state.busy) { Text("Download update") }
            }
            TextButton(onClick = { showing = false }) { Text("Later") }
        }
    }
}
