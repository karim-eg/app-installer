package com.karim_eg.apkInstaller

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import com.karim_eg.apkInstaller.BuildConfig
import com.karim_eg.installer.ui.BatchItem
import com.karim_eg.installer.ui.BatchState
import com.karim_eg.installer.ui.FailReason
import com.karim_eg.installer.ui.HistoryItem
import com.karim_eg.installer.ui.Lang
import com.karim_eg.installer.ui.Phase
import com.karim_eg.installer.ui.ThemeMode
import com.karim_eg.installer.ui.UiState
import com.karim_eg.installer.ui.UninstallError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

object AppModel {
    private lateinit var app: Application
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var current: Analyzed? = null
    /** The files of a batch, in the order they were picked, keyed by their row id. */
    private var batchQueue: List<Pair<String, Analyzed>> = emptyList()
    /** Set while one install of a batch is waiting for its result from [InstallReceiver]. */
    private var pendingResult: CompletableDeferred<Pair<Int, String>>? = null
    /** The package the user asked Android to remove before installing the current file again. */
    private var uninstallTarget: String? = null

    private val prefs get() = app.getSharedPreferences("installer", Context.MODE_PRIVATE)

    fun init(application: Application) {
        app = application
        val theme = ThemeMode.entries.getOrElse(prefs.getInt("theme", ThemeMode.Dark.ordinal)) { ThemeMode.Dark }
        val lang = Lang.entries.getOrElse(prefs.getInt("lang", 0)) { Lang.System }
        _state.value = UiState(
            theme = theme, lang = lang, arabic = isArabic(lang),
            history = loadHistory(), canInstall = canInstall(),
            appVersion = BuildConfig.VERSION_NAME,
        )
    }

    private fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) app.packageManager.canRequestPackageInstalls() else true

    private fun isArabic(lang: Lang) = when (lang) {
        Lang.Arabic -> true
        Lang.English -> false
        Lang.System -> java.util.Locale.getDefault().language == "ar"
    }

    fun refreshPermission() {
        _state.update { it.copy(canInstall = canInstall(), arabic = isArabic(it.lang)) }
    }

    private fun isInstalled(pkg: String): Boolean =
        pkg.isNotEmpty() && runCatching { app.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    /**
     * Opens Android's uninstall dialog for the installed copy of the current file. Android does not
     * let one app remove another silently, so the user confirms there; [onResume] finishes the job
     * once the app is really gone.
     *
     * Every way out of here is reported: a refused intent used to be swallowed, which is why the
     * button looked dead.
     */
    fun uninstallAndInstall() {
        val a = current ?: return
        val pkg = a.details.packageName
        if (pkg.isEmpty()) return setUninstallError(UninstallError.Failed)
        // Android refuses ACTION_DELETE for the caller's own package, so say so instead of nothing.
        if (pkg == app.packageName) return setUninstallError(UninstallError.Self)
        uninstallTarget = pkg
        val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { app.startActivity(i) }.isSuccess) {
            setUninstallError(UninstallError.None)
        } else {
            uninstallTarget = null
            setUninstallError(UninstallError.Failed)
        }
    }

    private fun setUninstallError(e: UninstallError) {
        _state.update { it.copy(uninstallError = e) }
    }

    /** Back in front: refresh the install permission and finish an uninstall the user just approved. */
    fun onResume() {
        refreshPermission()
        val pkg = uninstallTarget ?: return
        uninstallTarget = null
        if (isInstalled(pkg)) return
        install()
    }

    fun setTheme(m: ThemeMode) { prefs.edit { putInt("theme", m.ordinal) }; _state.update { it.copy(theme = m) } }
    fun setLang(l: Lang) { prefs.edit { putInt("lang", l.ordinal) }; _state.update { it.copy(lang = l, arabic = isArabic(l)) } }

    fun open(uri: Uri) {
        batchQueue = emptyList()
        _state.update { it.copy(phase = Phase.Analyzing, batch = emptyList(), uninstallError = UninstallError.None) }
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { PackageAnalyzer.analyze(app, uri) } }
            val a = r.getOrNull()
            if (a == null) {
                current = null
                val ex = r.exceptionOrNull()
                val reason = if (ex != null) FailReason.Other else FailReason.Unsupported
                _state.update { it.copy(phase = Phase.Failed(null, reason, ex?.message.orEmpty())) }
            } else {
                current = a
                _state.update { it.copy(phase = Phase.Ready(a.details)) }
            }
        }
    }

    fun reset() {
        current = null
        batchQueue = emptyList()
        scope.launch(Dispatchers.IO) { File(app.cacheDir, "incoming").deleteRecursively() }
        _state.update { it.copy(phase = Phase.Idle, uninstallError = UninstallError.None) }
    }

    // ---- Batch install ----

    /** Reads every picked file first, so the list shows what will be installed before anything starts. */
    fun openBatch(uris: List<Uri>) {
        if (uris.isEmpty()) return
        current = null
        _state.update { it.copy(phase = Phase.Analyzing, batch = emptyList(), batchRunning = false, batchProgress = 0f, uninstallError = UninstallError.None) }
        scope.launch {
            val analyzed = withContext(Dispatchers.IO) {
                uris.map { uri -> runCatching { PackageAnalyzer.analyze(app, uri) }.getOrNull() }
            }
            val rows = ArrayList<BatchItem>()
            val queue = ArrayList<Pair<String, Analyzed>>()
            analyzed.forEachIndexed { index, a ->
                val id = "b$index"
                if (a == null) {
                    rows += BatchItem(id, "", "", "", BatchState.Failed, "")
                } else {
                    rows += BatchItem(id, a.details.label, a.details.packageName, a.details.versionName)
                    queue += id to a
                }
            }
            batchQueue = queue
            _state.update { it.copy(phase = Phase.Idle, batch = rows) }
        }
    }

    fun installBatch() {
        val queue = batchQueue
        if (queue.isEmpty() || _state.value.batchRunning) return
        if (!canInstall()) { refreshPermission(); return }
        _state.update { it.copy(batchRunning = true, batchProgress = 0f) }
        scope.launch {
            for ((index, entry) in queue.withIndex()) {
                if (!_state.value.batchRunning) break
                val (id, analyzed) = entry
                setRow(id) { it.copy(state = BatchState.Running) }
                val (status, message) = withContext(Dispatchers.IO) { installOne(analyzed) }
                val ok = status == PackageInstaller.STATUS_SUCCESS
                setRow(id) {
                    it.copy(
                        state = if (ok) BatchState.Installed else BatchState.Failed,
                        message = if (ok) "" else message,
                    )
                }
                val d = analyzed.details
                addHistory(HistoryItem(d.label, d.packageName, d.versionName, timeText(), ok))
                _state.update { it.copy(batchProgress = (index + 1).toFloat() / queue.size) }
            }
            _state.update { it.copy(batchRunning = false) }
        }
    }

    fun cancelBatch() {
        batchQueue = emptyList()
        _state.update { it.copy(batch = emptyList(), batchRunning = false, batchProgress = 0f) }
        scope.launch(Dispatchers.IO) { File(app.cacheDir, "incoming").deleteRecursively() }
    }

    private suspend fun installOne(a: Analyzed): Pair<Int, String> = try {
        val deferred = CompletableDeferred<Pair<Int, String>>()
        pendingResult = deferred
        Installer.commit(app, a) { }
        withTimeoutOrNull(5 * 60 * 1000L) { deferred.await() }
            ?: (PackageInstaller.STATUS_FAILURE to "Timed out")
    } catch (e: Exception) {
        PackageInstaller.STATUS_FAILURE to (e.message ?: "")
    } finally {
        pendingResult = null
    }

    private fun setRow(id: String, change: (BatchItem) -> BatchItem) {
        _state.update { s -> s.copy(batch = s.batch.map { if (it.id == id) change(it) else it }) }
    }

    // ---- One file ----

    fun install() {
        val a = current ?: return
        if (!canInstall()) { refreshPermission(); return }
        _state.update { it.copy(phase = Phase.Installing(a.details, 0f), uninstallError = UninstallError.None) }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Installer.commit(app, a) { p -> _state.update { s -> s.copy(phase = Phase.Installing(a.details, p)) } }
                }
            } catch (e: Exception) {
                finish(false, FailReason.Other, e.message.orEmpty())
            }
        }
    }

    fun onInstallResult(status: Int, message: String) {
        val waiting = pendingResult
        if (waiting != null) {
            if (!waiting.isCompleted) waiting.complete(status to message)
            return
        }
        finish(status == PackageInstaller.STATUS_SUCCESS, reasonOf(status, message), message)
    }

    /** Android reports a downgrade or a key mismatch only in the status message, so read it there. */
    private fun reasonOf(status: Int, message: String): FailReason {
        val upper = message.uppercase()
        return when {
            status == PackageInstaller.STATUS_SUCCESS -> FailReason.Other
            "VERSION_DOWNGRADE" in upper -> FailReason.Downgrade
            "UPDATE_INCOMPATIBLE" in upper || "SIGNATURES DO NOT MATCH" in upper || "INCONSISTENT_CERTIFICATES" in upper -> FailReason.Signature
            status == PackageInstaller.STATUS_FAILURE_BLOCKED -> FailReason.Blocked
            status == PackageInstaller.STATUS_FAILURE_CONFLICT -> FailReason.Conflict
            status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> FailReason.Incompatible
            status == PackageInstaller.STATUS_FAILURE_INVALID -> FailReason.Invalid
            status == PackageInstaller.STATUS_FAILURE_STORAGE -> FailReason.Storage
            status == PackageInstaller.STATUS_FAILURE_ABORTED -> FailReason.Aborted
            else -> FailReason.Other
        }
    }

    private fun finish(ok: Boolean, reason: FailReason, detail: String) {
        val d = current?.details
        if (d != null) addHistory(HistoryItem(d.label, d.packageName, d.versionName, timeText(), ok))
        _state.update {
            it.copy(
                phase = if (ok && d != null) Phase.Success(d) else Phase.Failed(d, reason, detail),
                uninstallError = UninstallError.None,
            )
        }
        // A failed install keeps the file: the user can uninstall the old app and install this one
        // from the same screen without picking it again.
        if (ok) scope.launch(Dispatchers.IO) { File(app.cacheDir, "incoming").deleteRecursively() }
    }

    private fun timeText(): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date())

    fun openApp(pkg: String) {
        val i = app.packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(i)
    }

    fun allowInstalls() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(i)
        }
    }

    fun clearHistory() { prefs.edit().remove("history").apply(); _state.update { it.copy(history = emptyList()) } }

    private fun addHistory(h: HistoryItem) {
        val list = (listOf(h) + _state.value.history).take(50)
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("l", it.label).put("p", it.packageName).put("v", it.versionName).put("t", it.timeText).put("ok", it.ok))
        }
        prefs.edit().putString("history", arr.toString()).apply()
        _state.update { it.copy(history = list) }
    }

    private fun loadHistory(): List<HistoryItem> = try {
        val arr = JSONArray(prefs.getString("history", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(o.getString("l"), o.getString("p"), o.getString("v"), o.getString("t"), o.getBoolean("ok"))
        }
    } catch (_: Exception) { emptyList() }
}
