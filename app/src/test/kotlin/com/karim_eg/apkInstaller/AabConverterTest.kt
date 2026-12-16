package com.karim_eg.apkInstaller

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AabConverterTest {
    @Test
    fun convertsRealAab() {
        val aab = File("/tmp/test.aab")
        val aapt2 = File("/tmp/a2/x64/build-tools/aapt2")
        if (!aab.exists() || !aapt2.exists()) return
        val out = File("/tmp/aabout/out.apk")
        out.parentFile.mkdirs()
        AabConverter(
            aapt2,
            listOf("arm64-v8a")
        ) { File("src/main/res/raw/converted_key.p12").inputStream() }
            .convert(aab, File("/tmp/aabout/work"), out)
        assertTrue(out.length() > 1000)
    }
}
