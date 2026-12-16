package com.karim_eg.installer.ui

import androidx.compose.ui.graphics.ImageBitmap

enum class Lang { System, English, Arabic }

enum class ThemeMode { System, Light, Dark }

enum class PackageKind(val label: String) {
    Apk("APK"), Xapk("XAPK"), Apks("APKS"), Apkm("APKM"), Aab("AAB"), Unknown("?")
}

/** Why an install did not finish. The UI turns this into a localized message. */
enum class FailReason { Blocked, Conflict, Incompatible, Invalid, Storage, Aborted, Unsupported, Other }

data class PackageDetails(
    val fileName: String,
    val kind: PackageKind,
    val label: String,
    val packageName: String,
    val versionName: String,
    val sizeBytes: Long,
    val splitCount: Int,
    val permissionCount: Int,
    val icon: ImageBitmap?,
    val installedVersion: String?,
)

sealed interface Phase {
    data object Idle : Phase
    data object Analyzing : Phase
    data class Ready(val details: PackageDetails) : Phase
    data class Installing(val details: PackageDetails, val progress: Float) : Phase
    data class Success(val details: PackageDetails) : Phase
    data class Failed(val details: PackageDetails?, val reason: FailReason, val detail: String) :
        Phase
}

data class HistoryItem(
    val label: String,
    val packageName: String,
    val versionName: String,
    val timeText: String,
    val ok: Boolean,
)

data class UiState(
    val phase: Phase = Phase.Idle,
    val history: List<HistoryItem> = emptyList(),
    val theme: ThemeMode = ThemeMode.System,
    val lang: Lang = Lang.System,
    /** True when the screen should be Arabic (chosen, or system language is Arabic). */
    val arabic: Boolean = false,
    val canInstall: Boolean = true,
    val appVersion: String = "",
    /** True when the consent SDK says the user must be able to reopen the ads privacy form. */
    val privacyOptionsRequired: Boolean = false,
)

interface Actions {
    fun pickFile()
    fun install()
    fun reset()
    fun openApp(packageName: String)
    fun allowInstalls()
    fun clearHistory()
    fun setTheme(mode: ThemeMode)
    fun setLang(lang: Lang)
    fun showPrivacyOptions()
}
