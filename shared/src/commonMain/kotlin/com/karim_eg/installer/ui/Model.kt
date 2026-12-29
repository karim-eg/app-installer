package com.karim_eg.installer.ui

import androidx.compose.ui.graphics.ImageBitmap

enum class Lang { System, English, Arabic }

enum class ThemeMode { System, Light, Dark }

/**
 * Where an ad sits, so the host picks the unit for each spot. The install strip is the compact one
 * directly above the Install button; the history row rides inside the history list.
 */
enum class AdPlacement { HomeBottom, InstallStrip, HistoryRow }

enum class PackageKind(val label: String) {
    Apk("APK"), Xapk("XAPK"), Apks("APKS"), Apkm("APKM"), Aab("AAB"), Unknown("?")
}


enum class FailReason { Blocked, Conflict, Incompatible, Invalid, Storage, Aborted, Unsupported, Downgrade, Signature, Other }


data class Certificate(
    val sha256: String,
    val subject: String,
    val issuer: String,
    val algorithm: String,
    val validUntil: String,
)


data class Signatures(
    val file: List<Certificate> = emptyList(),
    val installed: List<Certificate> = emptyList(),
    val mismatch: Boolean = false,
    val error: String = "",
) {
    val known: Boolean get() = file.isNotEmpty()
}


data class PermissionItem(val name: String, val label: String, val dangerous: Boolean)

enum class VersionRelation { NotInstalled, Newer, Same, Older, Unknown }

/** Why Android will refuse this file over the copy already installed. */
enum class ConflictKind { None, Signature, Downgrade, Both }

/** Why the "Uninstall and install" button could not open Android's uninstall screen. */
enum class UninstallError {
    None,

    /** The picked file is this installer itself: an app cannot remove itself. */
    Self,

    /** The system uninstall screen refused to open. */
    Failed,
}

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
) {
    /**
     * True when this file cannot go over the installed app: it is signed with a different key, or it
     * is an older version. Android refuses both, so the installed copy has to be removed first.
     *
     * A bundle converted on the phone is left out on purpose: it is re-signed with App Installer's
     * own key, so the comparison would flag every AAB. Its own notice covers that case.
     */
    val conflict: ConflictKind
        get() = when {
            installedVersion == null -> ConflictKind.None
            signatures.mismatch && versionRelation == VersionRelation.Older -> ConflictKind.Both
            signatures.mismatch -> ConflictKind.Signature
            versionRelation == VersionRelation.Older -> ConflictKind.Downgrade
            else -> ConflictKind.None
        }
}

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

enum class BatchState { Pending, Running, Installed, Failed }

data class BatchItem(
    val id: String,
    val label: String,
    val packageName: String,
    val versionName: String,
    val state: BatchState = BatchState.Pending,
    val message: String = "",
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
    val batch: List<BatchItem> = emptyList(),
    val batchRunning: Boolean = false,
    val batchProgress: Float = 0f,
    /** Set when "Uninstall and install" could not start, so the card can say why. */
    val uninstallError: UninstallError = UninstallError.None,
)

interface Actions {
    fun pickFiles()
    fun install()
    fun reset()
    fun openApp(packageName: String)
    fun allowInstalls()
    fun clearHistory()
    fun setTheme(mode: ThemeMode)
    fun setLang(lang: Lang)
    fun showPrivacyOptions()
    fun installBatch()
    fun cancelBatch()

    /** Removes the installed copy of the current file, then installs it. */
    fun uninstallAndInstall()
}
