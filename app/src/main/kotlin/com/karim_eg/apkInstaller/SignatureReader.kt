package com.karim_eg.apkInstaller

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.android.apksig.ApkVerifier
import com.karim_eg.installer.ui.Certificate
import com.karim_eg.installer.ui.Signatures
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reads the signing certificates of a package file and of an installed app, so the app can show the
 * SHA-256 of the key and warn when the two differ.
 *
 * The file side uses apksig, the library that already signs the APKs converted from an AAB. The
 * installed side reads what PackageManager reports: no root and no extra permission are needed.
 */
object SignatureReader {

    /** What the file is signed with, plus a message when nothing could be read. */
    fun report(ctx: Context, apk: File?, pkg: String): Signatures {
        if (apk == null) return Signatures()
        val (fileCerts, error) = ofFile(apk)
        val installed = if (pkg.isEmpty()) emptyList() else ofInstalled(ctx, pkg)
        val mismatch = installed.isNotEmpty() && fileCerts.isNotEmpty() &&
            fileCerts.none { f -> installed.any { it.sha256 == f.sha256 } }
        return Signatures(file = fileCerts, installed = installed, mismatch = mismatch, error = error)
    }

    private fun ofFile(apk: File): Pair<List<Certificate>, String> = try {
        val result = ApkVerifier.Builder(apk).build().verify()
        val certs = result.signerCertificates.orEmpty().map { format(it) }
        certs to ""
    } catch (e: Exception) {
        emptyList<Certificate>() to (e.message ?: e.javaClass.simpleName)
    }

    private fun ofInstalled(ctx: Context, pkg: String): List<Certificate> = try {
        val pm = ctx.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signing = info.signingInfo
            if (signing == null) emptyList() else {
                val signers = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
                signers.orEmpty().mapNotNull { format(it.toByteArray()) }
            }
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures.orEmpty().mapNotNull { format(it.toByteArray()) }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun format(bytes: ByteArray): Certificate? = try {
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(bytes.inputStream()) as X509Certificate
        Certificate(
            sha256 = sha256(cert.encoded),
            subject = cert.subjectDN?.name.orEmpty(),
            issuer = cert.issuerDN?.name.orEmpty(),
            algorithm = cert.sigAlgName.orEmpty(),
            validUntil = date(cert.notAfter),
        )
    } catch (_: Exception) {
        null
    }

    private fun format(cert: X509Certificate): Certificate = Certificate(
        sha256 = sha256(cert.encoded),
        subject = cert.subjectDN?.name.orEmpty(),
        issuer = cert.issuerDN?.name.orEmpty(),
        algorithm = cert.sigAlgName.orEmpty(),
        validUntil = date(cert.notAfter),
    )

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    private fun date(moment: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(moment)
}
