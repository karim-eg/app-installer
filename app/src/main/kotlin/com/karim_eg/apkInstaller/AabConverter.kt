package com.karim_eg.apkInstaller

import com.android.apksig.ApkSigner
import java.io.File
import java.io.InputStream
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Turns the base module of an .aab into one installable, signed APK.
 *
 * An AAB keeps its manifest and resources in protobuf form. aapt2 (shipped as a native binary) converts
 * them to the normal binary form. We then repack, align and sign the result.
 * Only the base module is used: dynamic feature modules and asset packs are not merged in.
 */
class AabConverter(
    private val aapt2: File,
    private val deviceAbis: List<String>,
    private val keyStream: () -> InputStream,
) {
    class Failure(message: String) : Exception(message)

    fun convert(aab: File, work: File, out: File) {
        work.mkdirs()
        val protoApk = File(work, "proto.apk")
        val binaryApk = File(work, "binary.apk")
        val alignedApk = File(work, "aligned.apk")
        buildProtoApk(aab, protoApk)
        runAapt2(protoApk, binaryApk)
        align(binaryApk, alignedApk)
        sign(alignedApk, out)
        protoApk.delete(); binaryApk.delete(); alignedApk.delete()
    }

    private fun buildProtoApk(aab: File, dest: File) {
        ZipFile(aab).use { z ->
            val names = z.entries().asSequence().filter { !it.isDirectory }.map { it.name }.toList()
            if (names.none { it == "base/manifest/AndroidManifest.xml" }) throw Failure("No base module in this AAB")
            // Keep only the best-matching CPU folder, like bundletool does for a single device.
            val libAbis =
                names.filter { it.startsWith("base/lib/") }.map { it.split('/')[2] }.toSet()
            val bestAbi = deviceAbis.firstOrNull { it in libAbis }
            ZipOutputStream(dest.outputStream().buffered()).use { zo ->
                val seen = HashSet<String>()
                for (n in names) {
                    if (!n.startsWith("base/")) continue
                    val rel = n.removePrefix("base/")
                    val target = when {
                        rel == "manifest/AndroidManifest.xml" -> "AndroidManifest.xml"
                        rel == "resources.pb" -> "resources.pb"
                        rel.startsWith("dex/") -> rel.removePrefix("dex/")
                        rel.startsWith("root/") -> rel.removePrefix("root/")
                        rel.startsWith("res/") || rel.startsWith("assets/") -> rel
                        rel.startsWith("lib/") -> if (rel.split('/')
                                .getOrNull(1) == bestAbi
                        ) rel else null

                        else -> null
                    } ?: continue
                    if (target.startsWith("META-INF/")) continue
                    if (!seen.add(target)) continue
                    zo.putNextEntry(ZipEntry(target))
                    z.getInputStream(z.getEntry(n)).use { it.copyTo(zo) }
                    zo.closeEntry()
                }
            }
        }
    }

    private fun runAapt2(input: File, output: File) {
        val p = ProcessBuilder(
            aapt2.absolutePath,
            "convert",
            "--output-format",
            "binary",
            "-o",
            output.absolutePath,
            input.absolutePath,
        ).redirectErrorStream(true).start()
        val log = p.inputStream.readBytes().toString(Charsets.UTF_8)
        val code = p.waitFor()
        if (code != 0 || !output.exists()) throw Failure("aapt2 failed ($code): ${log.take(300)}")
    }

    /** Stored entries (resources.arsc, .so) start on 4 byte / 16 KB boundaries so Android 11+ and 16 KB phones accept them. */
    private fun align(input: File, output: File) {
        ZipFile(input).use { z ->
            val counter = CountingOut(output.outputStream().buffered())
            ZipOutputStream(counter).use { zo ->
                for (e in z.entries().asSequence()) {
                    if (e.isDirectory) continue
                    val needStored = e.name == "resources.arsc" || e.name.endsWith(".so")
                    val ne = ZipEntry(e.name)
                    if (needStored) {
                        val data = z.getInputStream(e).use { it.readBytes() }
                        val crc = CRC32().apply { update(data) }
                        ne.method = ZipEntry.STORED
                        ne.size = data.size.toLong(); ne.compressedSize =
                            data.size.toLong(); ne.crc = crc.value
                        val align = if (e.name.endsWith(".so")) 16384 else 4
                        val dataStart = counter.count + 30 + e.name.toByteArray().size
                        var pad = ((align - dataStart % align) % align).toInt()
                        if (pad in 1..3) pad += align
                        if (pad > 0) {
                            val extra = ByteArray(pad)
                            extra[0] = 0x35; extra[1] = 0xD9.toByte()
                            extra[2] = ((pad - 4) and 0xFF).toByte(); extra[3] =
                                (((pad - 4) shr 8) and 0xFF).toByte()
                            ne.extra = extra
                        }
                        zo.putNextEntry(ne); zo.write(data)
                    } else {
                        ne.method = ZipEntry.DEFLATED
                        zo.putNextEntry(ne)
                        z.getInputStream(e).use { it.copyTo(zo) }
                    }
                    zo.closeEntry()
                }
            }
        }
    }

    private fun sign(input: File, output: File) {
        val ks = KeyStore.getInstance("PKCS12")
        keyStream().use { ks.load(it, "installer".toCharArray()) }
        val alias = ks.aliases().nextElement()
        val key = ks.getKey(alias, "installer".toCharArray()) as PrivateKey
        val cert = ks.getCertificate(alias) as X509Certificate
        val cfg = ApkSigner.SignerConfig.Builder("converted", key, listOf(cert)).build()
        try {
            ApkSigner.Builder(listOf(cfg))
                .setInputApk(input).setOutputApk(output)
                .setV1SigningEnabled(true).setV2SigningEnabled(true).setV3SigningEnabled(true)
                .setCreatedBy("App Installer")
                .build().sign()
        } catch (e: Exception) {
            // apksig wraps the real error; show the innermost cause so a failure is diagnosable.
            var root: Throwable = e
            while (root.cause != null && root.cause !== root) root = root.cause!!
            throw Failure("signing failed: ${root.javaClass.simpleName}: ${root.message}")
        }
    }

    private class CountingOut(private val o: java.io.OutputStream) : java.io.OutputStream() {
        var count = 0L
        override fun write(b: Int) {
            o.write(b); count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            o.write(b, off, len); count += len
        }

        override fun flush() = o.flush()
        override fun close() = o.close()
    }
}
