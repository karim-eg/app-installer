package com.karim_eg.apkInstaller

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.karim_eg.installer.ui.InstalledApp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Copies an installed app out of the system folders.
 *
 * The APK files of an installed app are readable without root: PackageManager hands us their paths
 * (sourceDir for the base, splitSourceDirs for the split files). The only limit is package visibility:
 * Android 11+ only tells us about apps that have a launcher entry, because that is the one query the
 * manifest declares. Everything else is invisible to us by design, not by a missing permission.
 */
object AppExtractor {

    /** A package file ready to save or share. */
    data class Export(val file: File, val name: String, val mime: String)

    fun installed(ctx: Context): List<InstalledApp> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val found = LinkedHashMap<String, InstalledApp>()
        for (entry in resolved) {
            val ai = entry.activityInfo?.applicationInfo ?: continue
            val pkg = ai.packageName
            if (found.containsKey(pkg)) continue
            val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(pkg)
            val version = runCatching { pm.getPackageInfo(pkg, 0).versionName }.getOrNull().orEmpty()
            val splits = ai.splitSourceDirs?.count { File(it).exists() } ?: 0
            val icon = runCatching { pm.getApplicationIcon(ai) }.getOrNull()?.toImageBitmapOrNull(128)
            found[pkg] = InstalledApp(label, pkg, version, splits, icon)
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    /**
     * Writes the app's package to the cache folder. A single APK is copied as it is. An app with split
     * files is packed into one .xapk that this app can read back: base.apk, the split files under their
     * own names, and a manifest.json.
     */
    fun extract(ctx: Context, pkg: String): Export {
        val pm = ctx.packageManager
        val ai = pm.getApplicationInfo(pkg, 0)
        val dir = File(ctx.cacheDir, "export").apply { deleteRecursively(); mkdirs() }
        val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(pkg)
        val version = runCatching { pm.getPackageInfo(pkg, 0).versionName }.getOrNull().orEmpty()
        val safe = label.replace(Regex("[^A-Za-z0-9._-]"), "_").ifEmpty { pkg.replace('.', '_') }
        val stem = listOf(safe, version).filter { it.isNotBlank() }.joinToString("-")
        val base = File(ai.sourceDir)
        val splits = ai.splitSourceDirs.orEmpty().map { File(it) }.filter { it.exists() }
        if (splits.isEmpty()) {
            val out = File(dir, "$stem.apk")
            base.copyTo(out, overwrite = true)
            return Export(out, out.name, "application/vnd.android.package-archive")
        }
        val out = File(dir, "$stem.xapk")
        val splitNames = ArrayList<String>()
        ZipOutputStream(out.outputStream().buffered()).use { zip ->
            put(zip, base, "base.apk")
            for (split in splits) {
                put(zip, split, split.name)
                splitNames += split.name
            }
            val manifest = JSONObject()
                .put("package_name", pkg)
                .put("name", label)
                .put("version_name", version)
                .put("version_code", versionCodeOf(pm, pkg))
                .put("split_apks", JSONArray(splitNames))
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray())
            zip.closeEntry()
        }
        return Export(out, out.name, "application/octet-stream")
    }

    private fun versionCodeOf(pm: PackageManager, pkg: String): Long = runCatching {
        val info = pm.getPackageInfo(pkg, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }.getOrDefault(0L)

    private fun put(zip: ZipOutputStream, file: File, name: String) {
        zip.putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }
}
