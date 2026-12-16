package com.karim_eg.apkInstaller

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import com.karim_eg.installer.ui.FailReason
import com.karim_eg.installer.ui.HistoryItem
import com.karim_eg.installer.ui.Lang
import com.karim_eg.installer.ui.Phase
import com.karim_eg.installer.ui.ThemeMode
import com.karim_eg.installer.ui.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    private val prefs get() = app.getSharedPreferences("installer", Context.MODE_PRIVATE)

    fun init(application: Application) {
        app = application
        val theme = ThemeMode.entries.getOrElse(
            prefs.getInt(
                "theme",
                ThemeMode.Dark.ordinal
            )
        ) { ThemeMode.Dark }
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

    fun setTheme(m: ThemeMode) {
        prefs.edit { putInt("theme", m.ordinal) }; _state.update { it.copy(theme = m) }
    }

    fun setLang(l: Lang) {
        prefs.edit { putInt("lang", l.ordinal) }; _state.update {
            it.copy(
                lang = l,
                arabic = isArabic(l)
            )
        }
    }

    fun open(uri: Uri) {
        _state.update { it.copy(phase = Phase.Analyzing) }
        scope.launch {
            val r =
                withContext(Dispatchers.IO) { runCatching { PackageAnalyzer.analyze(app, uri) } }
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
        scope.launch(Dispatchers.IO) { File(app.cacheDir, "incoming").deleteRecursively() }
        _state.update { it.copy(phase = Phase.Idle) }
    }

    fun install() {
        val a = current ?: return
        if (!canInstall()) {
            refreshPermission(); return
        }
        _state.update { it.copy(phase = Phase.Installing(a.details, 0f)) }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Installer.commit(
                        app,
                        a
                    ) { p -> _state.update { s -> s.copy(phase = Phase.Installing(a.details, p)) } }
                }
            } catch (e: Exception) {
                finish(false, FailReason.Other, e.message.orEmpty())
            }
        }
    }

    fun onInstallResult(status: Int, message: String) {
        if (status == PackageInstaller.STATUS_SUCCESS) {
            finish(true, FailReason.Other, ""); return
        }
        val reason = when (status) {
            PackageInstaller.STATUS_FAILURE_BLOCKED -> FailReason.Blocked
            PackageInstaller.STATUS_FAILURE_CONFLICT -> FailReason.Conflict
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> FailReason.Incompatible
            PackageInstaller.STATUS_FAILURE_INVALID -> FailReason.Invalid
            PackageInstaller.STATUS_FAILURE_STORAGE -> FailReason.Storage
            PackageInstaller.STATUS_FAILURE_ABORTED -> FailReason.Aborted
            else -> FailReason.Other
        }
        finish(false, reason, message)
    }

    private fun finish(ok: Boolean, reason: FailReason, detail: String) {
        val d = current?.details
        if (d != null) addHistory(
            HistoryItem(
                d.label,
                d.packageName,
                d.versionName,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date()),
                ok
            )
        )
        _state.update {
            it.copy(
                phase = if (ok && d != null) Phase.Success(d) else Phase.Failed(
                    d,
                    reason,
                    detail
                )
            )
        }
        scope.launch(Dispatchers.IO) { File(app.cacheDir, "incoming").deleteRecursively() }
    }

    fun openApp(pkg: String) {
        val i = app.packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(i)
    }

    fun allowInstalls() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val i = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}")
            )
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(i)
        }
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply(); _state.update { it.copy(history = emptyList()) }
    }

    private fun addHistory(h: HistoryItem) {
        val list = (listOf(h) + _state.value.history).take(50)
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("l", it.label).put("p", it.packageName).put("v", it.versionName)
                    .put("t", it.timeText).put("ok", it.ok)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
        _state.update { it.copy(history = list) }
    }

    private fun loadHistory(): List<HistoryItem> = try {
        val arr = JSONArray(prefs.getString("history", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(
                o.getString("l"),
                o.getString("p"),
                o.getString("v"),
                o.getString("t"),
                o.getBoolean("ok")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
