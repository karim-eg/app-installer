package com.karim_eg.installer.ui

import androidx.compose.ui.graphics.ImageBitmap

enum class Lang { System, English, Arabic }

enum class ThemeMode { System, Light, Dark }

enum class PackageKind(val label: String) {
    Apk("APK"), Xapk("XAPK"), Apks("APKS"), Apkm("APKM"), Aab("AAB"), Unknown("?")
}

/** Why an install did not finish. The UI turns this into a localized message. */
enum class FailReason { Blocked, Conflict, Incompatible, Invalid, Storage, Aborted, Unsupported, Downgrade, Signature, Other }

/** One signing certificate, already formatted for display. */
data class Certificate(
    val sha256: String,
    val subject: String,
    val issuer: String,
    val algorithm: String,
    val validUntil: String,
)

/**
 * The key a file is signed with and, when the app is installed, the key the installed copy has.
 * [mismatch] means Android will refuse to update the installed app with this file.
 */
data class Signatures(
    val file: List<Certificate> = emptyList(),
    val installed: List<Certificate> = emptyList(),
    val mismatch: Boolean = false,
    val error: String = "",
) {
    val known: Boolean get() = file.isNotEmpty()
}

/** One permission a package asks for. [dangerous] marks the ones Android treats as sensitive. */
data class PermissionItem(val name: String, val label: String, val dangerous: Boolean)

/** How the file's version sits against the installed one. */
enum class VersionRelation { NotInstalled, Newer, Same, Older, Unknown }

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
    val versionCode: Long = 0,
    val installedCode: Long = 0,
    val versionRelation: VersionRelation = VersionRelation.Unknown,
    val signatures: Signatures = Signatures(),
    val permissions: List<PermissionItem> = emptyList(),
)

sealed interface Phase {
    data object Idle : Phase
    data object Analyzing : Phase
    data class Ready(val details: PackageDetails) : Phase
    data class Installing(val details: PackageDetails, val progress: Float) : Phase
    data class Success(val details: PackageDetails) : Phase
    data class Failed(val details: PackageDetails?, val reason: FailReason, val detail: String) : Phase
}

data class HistoryItem(
    val label: String,
    val packageName: String,
    val versionName: String,
    val timeText: String,
    val ok: Boolean,
)

/** An app installed on this phone, as the Apps tab lists it. */
data class InstalledApp(
    val label: String,
    val packageName: String,
    val versionName: String,
    val splitCount: Int,
    val icon: ImageBitmap?,
)

/** Where one file of a batch stands. */
enum class BatchState { Pending, Running, Installed, Failed }

data class BatchItem(
    val id: String,
    val label: String,
    val packageName: String,
    val versionName: String,
    val state: BatchState = BatchState.Pending,
    val message: String = "",
)

/** Set when a file is ready and the screen should ask the user where to save it. */
data class ExportRequest(
    val id: Long,
    val suggestedName: String,
    val mimeType: String,
    val bytes: Long,
)

/** The one-line result of saving or sharing a file. The UI turns this into a localized message. */
enum class Notice { Exported, ExportFailed, ShareFailed }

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
    val apps: List<InstalledApp> = emptyList(),
    val appsLoading: Boolean = false,
    /** Package name whose files are being packed right now. */
    val exportingPackage: String? = null,
    val export: ExportRequest? = null,
    val notice: Notice? = null,
    val batch: List<BatchItem> = emptyList(),
    val batchRunning: Boolean = false,
    val batchProgress: Float = 0f,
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
    fun loadApps()
    fun saveApp(packageName: String)
    fun shareApp(packageName: String)
    fun pickBatch()
    fun installBatch()
    fun cancelBatch()
}
