package com.echomusic.android.data

import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 旧版体验包重打包的（本机）集成校验：拿 `dist/` 下的真实历史安装包跑一遍
 * [ApkRepackager.repackage]，检查产物是不是一个结构完整的 zip（包名 / 应用名 / v2 签名用
 * `aapt2 dump badging`、`apksigner verify`、`zipalign -c` 另行核对）。
 *
 * CI 上没有 `dist/`，用 [assumeTrue] 跳过，不会让流水线变红。
 */
class ApkRepackagerTest {

    private val projectDir: File = File("").absoluteFile
    private val keyStore: ByteArray by lazy {
        File(projectDir, "src/main/assets/legacy-signing.p12").readBytes()
    }

    private fun repackage(srcName: String, versionName: String, code: Int, oldLabel: String): File {
        val src = File(projectDir, "../../dist/$srcName")
        assumeTrue("缺少历史包 fixture: ${src.path}", src.exists())
        val out = File(projectDir, "build/tmp/legacy-test/Frostune-$versionName-legacy.apk")
        out.parentFile.mkdirs()
        if (out.exists()) out.delete()
        ApkRepackager.repackage(
            src = src,
            dst = out,
            newPackage = "com.echomusic.android.v$code",
            oldPackage = "com.echomusic.android",
            oldLabel = oldLabel,
            newLabel = "$oldLabel $versionName",
            keyStoreBytes = keyStore,
            alias = "legacy",
            password = "frostune-legacy".toCharArray(),
        )
        return out
    }

    @Test
    fun repackages202WithNewPackageAndLabel() {
        val out = repackage("Frostune-2.0.2-release.apk", "2.0.2", 29, "Frostune")
        assertTrue(out.exists() && out.length() > 0L)
        ZipFile(out).use { zip ->
            val names = zip.entries().asSequence().map { it.name }.toList()
            assertTrue(names.contains("AndroidManifest.xml"))
            assertTrue(names.contains("resources.arsc"))
            assertTrue(names.none { it == "META-INF/MANIFEST.MF" })
            assertTrue(
                names.none { n ->
                    n.startsWith("META-INF/") &&
                        (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA"))
                },
            )
            // resources.arsc 必须不压缩（Android 11+ 对 targetSdk ≥ 30 的要求）
            assertTrue(zip.getEntry("resources.arsc").method == java.util.zip.ZipEntry.STORED)
        }
    }

    @Test
    fun repackages1180NamedEchoMusic() {
        val out = repackage("EchoMusic-Android-1.19.0-release.apk", "1.19.0", 25, "EchoMusic")
        assertTrue(out.exists() && out.length() > 0L)
        ZipFile(out).use { zip -> assertTrue(zip.entries().asSequence().any { it.name == "AndroidManifest.xml" }) }
    }
}
