package com.karim_eg.apkInstaller

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.karim_eg.installer.ui.PackageKind
import java.util.zip.ZipFile

object Installer {
    /** Streams every chosen APK into one install session and commits it. The result arrives in [InstallReceiver]. */
    fun commit(ctx: Context, a: Analyzed, progress: (Float) -> Unit) {
        val installer = ctx.packageManager.packageInstaller
        val params =
            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        val session = installer.openSession(id)
        try {
            if (a.kind == PackageKind.Apk) {
                val total = a.file.length().coerceAtLeast(1)
                var done = 0L
                a.file.inputStream().use { input ->
                    session.openWrite("base.apk", 0, total).use { out ->
                        done = copy(input, out, done, total, progress)
                        session.fsync(out)
                    }
                }
            } else {
                ZipFile(a.file).use { zip ->
                    val total = a.apkEntries.sumOf { zip.getEntry(it).size.coerceAtLeast(0) }
                        .coerceAtLeast(1)
                    var done = 0L
                    a.apkEntries.forEachIndexed { i, name ->
                        val e = zip.getEntry(name)
                        zip.getInputStream(e).use { input ->
                            session.openWrite("split_$i.apk", 0, e.size).use { out ->
                                done = copy(input, out, done, total, progress)
                                session.fsync(out)
                            }
                        }
                    }
                }
            }
            val intent = Intent(ctx, InstallReceiver::class.java).setPackage(ctx.packageName)
            val pi = PendingIntent.getBroadcast(
                ctx,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(pi.intentSender)
        } catch (e: Exception) {
            session.abandon()
            throw e
        } finally {
            session.close()
        }
    }

    private fun copy(
        input: java.io.InputStream,
        out: java.io.OutputStream,
        start: Long,
        total: Long,
        progress: (Float) -> Unit
    ): Long {
        val buf = ByteArray(256 * 1024)
        var done = start
        var lastReport = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            done += n
            if (done - lastReport > 1024 * 1024) {
                lastReport = done; progress(done.toFloat() / total)
            }
        }
        progress(done.toFloat() / total)
        return done
    }
}
