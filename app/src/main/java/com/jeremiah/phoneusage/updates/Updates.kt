package com.jeremiah.phoneusage.updates

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal data class UpdateState(
    val automatic: Boolean,
    val checked: Long,
    val release: PhoneRelease?,
    val checking: Boolean = false,
    val progress: Int? = null,
    val ready: Boolean = false,
    val error: String? = null,
) {
    val busy get() = checking || progress != null
    val label get() = when {
        ready -> "Install update"
        progress != null -> "$progress%"
        else -> "Update"
    }
}

internal class Updates(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val apk = File(app.cacheDir, "updates/phone.apk")
    private val stateFlow = MutableStateFlow(UpdateState(
        prefs.getBoolean("automatic", true),
        prefs.getLong("checked", 0),
        runCatching { parseRelease(prefs.getString("metadata", "").orEmpty()) }.getOrNull(),
    ))
    val state = stateFlow.asStateFlow()
    private var download: Job? = null

    private val restore = viewModelScope.launch {
        val release = state.value.release
        val restored = withContext(Dispatchers.IO) { restoreApk(app, apk, release) }
        if (restored && state.value.release == release) stateFlow.update { it.copy(ready = true) }
    }

    fun automatic(enabled: Boolean) {
        prefs.edit { putBoolean("automatic", enabled) }
        stateFlow.update { it.copy(automatic = enabled) }
        if (enabled) check(manual = false)
    }

    fun check(manual: Boolean) {
        val current = state.value
        val now = System.currentTimeMillis()
        if (current.busy) return
        if (!manual && (!current.automatic || !checkDue(prefs.getLong("attempt", 0), now))) return
        prefs.edit { putLong("attempt", now) }
        stateFlow.update { it.copy(checking = true, error = null) }
        viewModelScope.launch {
            try {
                val metadata = withContext(Dispatchers.IO) { fetchMetadata() }
                val release = parseRelease(metadata)
                prefs.edit {
                    putLong("checked", now)
                    putString("metadata", metadata)
                }
                stateFlow.update {
                    it.copy(checked = now, release = release, ready = it.ready && it.release == release)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                stateFlow.update { it.copy(error = "Couldn't check for updates. Try again later.") }
            } finally {
                stateFlow.update { it.copy(checking = false) }
            }
        }
    }

    fun download() {
        val release = state.value.release ?: return
        if (state.value.busy || state.value.ready) return
        stateFlow.update { it.copy(progress = 0, error = null) }
        download = viewModelScope.launch {
            try {
                restore.join()
                if (state.value.ready) return@launch
                withContext(Dispatchers.IO) {
                    val job = currentCoroutineContext()
                    downloadApk(app, apk, release) { percent ->
                        job.ensureActive()
                        stateFlow.update { it.copy(progress = percent) }
                    }
                }
                stateFlow.update { it.copy(ready = true) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                stateFlow.update { it.copy(error = "Download or verification failed. Try again.") }
            } finally {
                stateFlow.update { it.copy(progress = null) }
            }
        }
    }

    fun cancel() = download?.cancel()

    fun install(context: Context) {
        if (!state.value.ready || state.value.busy) return
        if (!apk.isFile) {
            stateFlow.update { it.copy(ready = false, error = "Download expired. Download again.") }
            return
        }
        try {
            if (!app.packageManager.canRequestPackageInstalls()) {
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.fromParts("package", app.packageName, null)))
                return
            }
            val uri = FileProvider.getUriForFile(app, app.packageName + ".updates", apk)
            context.startActivity(Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (_: RuntimeException) {
            stateFlow.update { it.copy(error = "Android couldn't open the installer. Check device restrictions.") }
        }
    }
}
