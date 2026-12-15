package com.karim_eg.apkInstaller

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.OpenableColumns
import com.karim_eg.apkInstaller.R
import com.karim_eg.installer.ui.PackageDetails
import com.karim_eg.installer.ui.PackageKind
import com.karim_eg.installer.ui.PermissionItem
import com.karim_eg.installer.ui.Signatures
import com.karim_eg.installer.ui.VersionRelation
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.abs

class Analyzed(
    val details: PackageDetails,
    val file: File,
    val kind: PackageKind,
    val apkEntries: List<String>,
)

object PackageAnalyzer {
    fun analyze(ctx: Context, uri: Uri): Analyzed? {
        val dir = File(ctx.cacheDir, "incoming").apply { deleteRecursively(); mkdirs() }
        var name = "package"
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) name = it.getString(0)
        }
        if (name == "package") uri.lastPathSegment?.let { name = it.substringAfterLast('/') }
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, safe)
        ctx.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } ?: return null
        return analyzeFile(ctx, file, name)
    }

    private fun analyzeFile(ctx: Context, file: File, displayName: String): Analyzed? {
        val zip = try { ZipFile(file) } catch (_: Exception) { return null }
        zip.use { z ->
            val names = z.entries().asSequence().map { it.name }.toList()
            val set = names.toHashSet()
            val isAab = names.any { it.startsWith("base/manifest/") } || set.contains("BundleConfig.pb")
            if (isAab) {
                val out = File(file.parentFile, "converted.apk")
                AabConverter(
                    File(ctx.applicationInfo.nativeLibraryDir, "libaapt2.so"),
                    Build.SUPPORTED_ABIS.map { it }.toList(),
                ) { ctx.resources.openRawResource(R.raw.converted_key) }
                    .convert(file, File(file.parentFile, "work"), out)
                val d = fromApkFile(ctx, out, displayName, PackageKind.Aab, 1, file.length(), null)
                    ?: throw AabConverter.Failure("The converted APK could not be read")
                return Analyzed(d, out, PackageKind.Apk, emptyList())
            }
            if (set.contains("AndroidManifest.xml")) {
                val d = fromApkFile(ctx, file, displayName, PackageKind.Apk, 1, file.length(), null) ?: return null
                return Analyzed(d, file, PackageKind.Apk, emptyList())
            }
            val hasToc = set.contains("toc.pb")
            var apks = names.filter { it.endsWith(".apk", true) && !it.endsWith("/") }
            if (hasToc) apks = apks.filter { it.startsWith("splits/") }
            if (apks.isEmpty()) return null
            val kind = when {
                set.contains("manifest.json") -> PackageKind.Xapk
                set.contains("info.json") -> PackageKind.Apkm
                else -> PackageKind.Apks
            }
            val chosen = SplitPicker.pick(ctx, apks)
            val base = SplitPicker.baseOf(chosen)
            val baseFile = File(file.parentFile, "base-extracted.apk")
            z.getInputStream(z.getEntry(base)).use { i -> baseFile.outputStream().use { i.copyTo(it) } }
            val fallback = readJson(z, "manifest.json") ?: readJson(z, "info.json")
            val d = fromApkFile(ctx, baseFile, displayName, kind, chosen.size, file.length(), fallback)
                ?: return null
            baseFile.delete()
            return Analyzed(d, file, kind, chosen)
        }
    }

    private fun readJson(z: ZipFile, name: String): JSONObject? = try {
        z.getEntry(name)?.let { JSONObject(z.getInputStream(it).bufferedReader().readText()) }
    } catch (_: Exception) { null }

    private fun fromApkFile(
        ctx: Context, apk: File, displayName: String, kind: PackageKind,
        splitCount: Int, size: Long, json: JSONObject?,
    ): PackageDetails? {
        val pm = ctx.packageManager
        val info = pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_PERMISSIONS)
        if (info == null && json == null) return null
        var label = displayName.substringBeforeLast('.')
        val pkg = info?.packageName ?: json?.optString("package_name").orEmpty()
        val ai = info?.applicationInfo
        if (ai != null) {
            ai.sourceDir = apk.absolutePath
            ai.publicSourceDir = apk.absolutePath
            try { ai.loadLabel(pm).toString().takeIf { it.isNotBlank() }?.let { label = it } } catch (_: Exception) {}
        } else {
            json?.optString("name")?.takeIf { it.isNotBlank() }?.let { label = it }
        }
        val bitmap = if (ai != null) {
            runCatching { ai.loadIcon(pm).toImageBitmapOrNull() }.getOrNull()
        } else null
        val version = info?.versionName ?: json?.optString("version_name").orEmpty()
        val code = if (info != null) versionCodeOf(info) else json?.optLong("version_code") ?: 0L
        var installedVersion: String? = null
        var installedCode = 0L
        if (pkg.isNotEmpty()) {
            runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()?.let {
                installedVersion = it.versionName ?: "?"
                installedCode = versionCodeOf(it)
            }
        }
        val relation = when {
            installedVersion == null -> VersionRelation.NotInstalled
            code <= 0L || installedCode <= 0L -> VersionRelation.Unknown
            code > installedCode -> VersionRelation.Newer
            code < installedCode -> VersionRelation.Older
            else -> VersionRelation.Same
        }
        val permissions = info?.requestedPermissions.orEmpty().map {
            PermissionItem(it, permissionLabel(it), isDangerous(pm, it))
        }
        // A converted AAB is signed with this app's own key, so comparing it with the installed copy
        // would only repeat what the AAB notice already says.
        val signatures = if (kind == PackageKind.Aab) Signatures() else SignatureReader.report(ctx, apk, pkg)
        return PackageDetails(
            fileName = displayName, kind = kind, label = label, packageName = pkg,
            versionName = version, sizeBytes = size, splitCount = splitCount,
            permissionCount = info?.requestedPermissions?.size ?: 0,
            icon = bitmap, installedVersion = installedVersion,
            versionCode = code, installedCode = installedCode, versionRelation = relation,
            signatures = signatures, permissions = permissions,
        )
    }

    private fun versionCodeOf(info: android.content.pm.PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    private fun isDangerous(pm: PackageManager, name: String): Boolean = try {
        val p = pm.getPermissionInfo(name, 0)
        // The base protection level is the low nibble; the flags above it are not part of the level.
        (p.protectionLevel and 0xF) == PermissionInfo.PROTECTION_DANGEROUS
    } catch (_: Exception) { false }

    /** android.permission.READ_CONTACTS becomes "Read contacts". */
    private fun permissionLabel(name: String): String {
        val words = name.substringAfterLast('.').split('_').filter { it.isNotEmpty() }
            .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
        return words.ifEmpty { name }
    }
}

/** Chooses which APKs of a split package fit this device (CPU, screen density, languages). */
object SplitPicker {
    private val abis = setOf("arm64_v8a", "armeabi_v7a", "armeabi", "x86", "x86_64", "mips", "mips64")
    private val densities = linkedMapOf(
        "ldpi" to 120, "mdpi" to 160, "tvdpi" to 213, "hdpi" to 240,
        "xhdpi" to 320, "xxhdpi" to 480, "xxxhdpi" to 640,
    )

    private fun stem(entry: String) = entry.substringAfterLast('/').removeSuffix(".apk").removeSuffix(".APK")

    /** The config token of a split name (like "arm64_v8a"), or null for a base or feature split. */
    private fun configOf(entry: String): String? {
        val n = stem(entry)
        return when {
            n.startsWith("split_config.") -> n.removePrefix("split_config.")
            n.startsWith("config.") -> n.removePrefix("config.")
            n.startsWith("base-master") -> null
            n.startsWith("base-") -> n.removePrefix("base-")
            n.contains("-") -> n.substringAfterLast('-').takeIf { isConfig(it) }
            else -> null
        }?.replace('-', '_')
    }

    private fun isConfig(t: String) =
        t in abis || t in densities || Regex("^[a-z]{2,3}(_[A-Za-z0-9]+)?$").matches(t)

    fun baseOf(entries: List<String>): String {
        val noConfig = entries.filter { configOf(it) == null }
        return noConfig.firstOrNull { stem(it) == "base" || stem(it).startsWith("base-master") }
            ?: noConfig.firstOrNull { !stem(it).startsWith("split_") }
            ?: noConfig.firstOrNull() ?: entries.first()
    }

    fun pick(ctx: Context, all: List<String>): List<String> {
        if (all.size == 1) return all
        val deviceAbis = Build.SUPPORTED_ABIS.map { it.replace('-', '_') }
        val dpi = ctx.resources.displayMetrics.densityDpi
        val nearest = densities.entries.minByOrNull { abs(it.value - dpi) }!!.key
        val langs = LocaleList.getDefault().let { l -> (0 until l.size()).map { l[it].language } }.toMutableSet()
            .apply { add("en"); add(Locale.getDefault().language) }
        val out = mutableListOf<String>()
        // ABI: only the best match for this device.
        val bestAbi = deviceAbis.firstOrNull { a -> all.any { configOf(it) == a } }
        for (e in all) {
            val c = configOf(e)
            val keep = when {
                c == null -> true
                c in abis -> c == bestAbi
                c in densities -> c == nearest
                else -> c.substringBefore('_') in langs
            }
            if (keep) out += e
        }
        return out.ifEmpty { all }
    }
}
