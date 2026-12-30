package com.echomusic.android.data

import com.android.apksig.ApkSigner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * 旧版体验包重打包（关于 → 版本时间线 → 体验此版本）：
 *
 * 1. 把下载到的历史版本 APK 的 `AndroidManifest.xml`（二进制 AXML）里与「应用身份」有关的字符串改写：
 *    `package`（applicationId）、`<provider>` 的 authorities（`<包名>.fileprovider` / `<包名>.androidx-startup`）、
 *    由 applicationId 派生的自定义权限 `<包名>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`；
 *    **组件类名（`com.echomusic.android.EchoApp` 等）保持不变** —— 旧版的 dex 类还在原包名下，改掉会 ClassNotFound；
 * 2. 把 `resources.arsc` 全局字符串池里的应用名（`Frostune` / `EchoMusic`）改成带版本号的新名字，
 *    方便在桌面上区分新旧版本；
 * 3. 丢掉原签名（`META-INF/` 下的 `.SF` / `.RSA` / `.DSA` / `.EC` 与 `MANIFEST.MF`），按原压缩方式重新打 zip
 *    （STORED 条目重新做 4 字节 / `*.so` 页对齐，`resources.arsc` 保持不压缩）；
 * 4. 用随包内置的旧版体验专用密钥（`assets/legacy-signing.p12`）重新签 v2 签名（不启用 v1，minSdk 24 起足够）。
 *
 * 结果是一个**新包名、可独立安装**的应用，可与当前版本同时装在手机上（新旧共存）。
 *
 * 二进制改写只动「字符串池内容」（索引不变、清掉 SORTED 标记），不改 chunk 结构与索引引用关系；
 * 该算法已用 `aapt2 dump badging/xmltree`、`apksigner verify`、`zipalign -c` 在真实发布包上验证过。
 */
object ApkRepackager {

    class RepackageException(message: String) : Exception(message)

    private const val POOL_TYPE = 0x0001
    private const val FLAG_SORTED = 0x1
    private const val FLAG_UTF8 = 0x100
    private const val AXML_HEADER_SIZE = 8
    private const val ARSC_HEADER_SIZE = 12

    /**
     * 把 [src] 重新打包成 [dst]：applicationId 改成 [newPackage]，应用名从 [oldLabel] 改成 [newLabel]，
     * 再用 [keyStoreBytes]（PKCS12）里的 [alias] 密钥重签。
     */
    fun repackage(
        src: File,
        dst: File,
        newPackage: String,
        oldPackage: String,
        oldLabel: String,
        newLabel: String,
        keyStoreBytes: ByteArray,
        alias: String,
        password: CharArray,
    ): File {
        val tmp = File(dst.parentFile, dst.name + ".raw")
        repackZip(src, tmp, newPackage, oldPackage, oldLabel, newLabel)
        sign(tmp, dst, keyStoreBytes, alias, password)
        tmp.delete()
        return dst
    }

    // region 二进制字符串池改写

    /** 解析 `d` 里第一个 ResStringPool（位于 [rootHeaderSize] 之后），用 [transform] 改写内容。无改动返回 null。 */
    private fun rewriteFirstPool(
        d: ByteArray,
        rootHeaderSize: Int,
        transform: (String) -> String,
    ): ByteArray? {
        val off = rootHeaderSize
        val type = u16(d, off)
        if (type != POOL_TYPE) throw RepackageException("资源文件头部不是字符串池（0x%04x）".format(type))
        val headerSize = u16(d, off + 2)
        val chunkSize = u32(d, off + 4)
        val stringCount = u32(d, off + 8)
        val styleCount = u32(d, off + 12)
        val flags = u32(d, off + 16)
        val stringsStart = u32(d, off + 20)
        val stylesStart = u32(d, off + 24)
        val utf8 = flags and FLAG_UTF8 != 0

        val strings = ArrayList<String>(stringCount)
        for (i in 0 until stringCount) {
            val strOff = u32(d, off + headerSize + i * 4)
            strings.add(decodeString(d, off + stringsStart + strOff, utf8))
        }
        val newStrings = strings.map(transform)
        if (newStrings == strings) return null

        // 风格数据（style）原样搬运：它只通过索引引用字符串池，偏移都是相对 style 数据起点
        val styleOffsetsStart = off + headerSize + stringCount * 4
        val styleOffsets = d.copyOfRange(styleOffsetsStart, styleOffsetsStart + styleCount * 4)
        val styleData = if (styleCount > 0 && stylesStart != 0) {
            d.copyOfRange(off + stylesStart, off + chunkSize)
        } else {
            ByteArray(0)
        }

        // 重建字符串数据区
        val offsetsOut = ByteArrayOutputStream()
        val dataOut = ByteArrayOutputStream()
        for (s in newStrings) {
            writeU32(offsetsOut, dataOut.size())
            dataOut.write(encodeString(s, utf8))
        }
        while (dataOut.size() % 4 != 0) dataOut.write(0)
        val newHeaderSize = 28
        val newStringsStart = newHeaderSize + stringCount * 4 + styleCount * 4
        val newStylesStart = if (styleCount > 0) newStringsStart + dataOut.size() else 0
        if (styleCount > 0) {
            dataOut.write(styleData)
            while (dataOut.size() % 4 != 0) dataOut.write(0)
        }
        val newChunkSize = newStringsStart + dataOut.size()

        val pool = ByteArrayOutputStream()
        writeU16(pool, POOL_TYPE)
        writeU16(pool, newHeaderSize)
        writeU32(pool, newChunkSize)
        writeU32(pool, stringCount)
        writeU32(pool, styleCount)
        writeU32(pool, flags and FLAG_SORTED.inv()) // 内容变了，顺序不再保证：清掉 SORTED 标记
        writeU32(pool, newStringsStart)
        writeU32(pool, newStylesStart)
        pool.write(offsetsOut.toByteArray())
        pool.write(styleOffsets)
        pool.write(dataOut.toByteArray())

        val out = ByteArrayOutputStream(d.size + 512)
        out.write(d, 0, off)
        out.write(pool.toByteArray())
        out.write(d, off + chunkSize, d.size - off - chunkSize)
        val result = out.toByteArray()
        writeU32At(result, 4, result.size) // 根 chunk 的 size 跟着变
        return result
    }

    private fun patchManifest(d: ByteArray, newPackage: String, oldPackage: String): ByteArray {
        val replacements = mapOf(
            oldPackage to newPackage,
            "$oldPackage.fileprovider" to "$newPackage.fileprovider",
            "$oldPackage.androidx-startup" to "$newPackage.androidx-startup",
            "$oldPackage.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" to
                "$newPackage.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
        )
        return rewriteFirstPool(d, AXML_HEADER_SIZE) { replacements[it] ?: it }
            ?: throw RepackageException("AndroidManifest.xml 里没找到原包名 $oldPackage")
    }

    private fun patchLabel(d: ByteArray, oldLabel: String, newLabel: String): ByteArray? {
        if (oldLabel == newLabel) return null
        return rewriteFirstPool(d, ARSC_HEADER_SIZE) { if (it == oldLabel) newLabel else it }
            ?: throw RepackageException("resources.arsc 里没找到应用名 $oldLabel")
    }

    private fun decodeString(d: ByteArray, start: Int, utf8: Boolean): String {
        var p = start
        if (utf8) {
            var n = d[p++].toInt() and 0xFF
            if (n and 0x80 != 0) n = ((n and 0x7F) shl 8) or (d[p++].toInt() and 0xFF)
            var byteLen = d[p++].toInt() and 0xFF
            if (byteLen and 0x80 != 0) byteLen = ((byteLen and 0x7F) shl 8) or (d[p++].toInt() and 0xFF)
            return String(d, p, byteLen, Charsets.UTF_8)
        }
        var n = u16(d, p)
        p += 2
        if (n and 0x8000 != 0) {
            n = ((n and 0x7FFF) shl 16) or u16(d, p)
            p += 2
        }
        return String(d, p, n * 2, Charsets.UTF_16LE)
    }

    private fun encodeString(s: String, utf8: Boolean): ByteArray {
        val out = ByteArrayOutputStream()
        if (utf8) {
            val raw = s.toByteArray(Charsets.UTF_8)
            val u16 = s.length
            if (u16 > 0x7F) {
                out.write((u16 ushr 8) or 0x80)
                out.write(u16 and 0xFF)
            } else {
                out.write(u16)
            }
            if (raw.size > 0x7F) {
                out.write((raw.size ushr 8) or 0x80)
                out.write(raw.size and 0xFF)
            } else {
                out.write(raw.size)
            }
            out.write(raw)
            out.write(0)
            return out.toByteArray()
        }
        val raw = s.toByteArray(Charsets.UTF_16LE)
        val n = s.length
        if (n > 0x7FFF) {
            writeU16(out, 0x8000 or (n ushr 16))
            writeU16(out, n and 0xFFFF)
        } else {
            writeU16(out, n)
        }
        out.write(raw)
        out.write(0)
        out.write(0)
        return out.toByteArray()
    }

    // endregion

    // region zip 重打包 + 对齐 + 签名

    private fun isSignatureFile(name: String): Boolean {
        if (name == "META-INF/MANIFEST.MF") return true
        if (!name.startsWith("META-INF/")) return false
        val upper = name.uppercase()
        return upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC")
    }

    private fun repackZip(
        src: File,
        dst: File,
        newPackage: String,
        oldPackage: String,
        oldLabel: String,
        newLabel: String,
    ) {
        ZipFile(src).use { zip ->
            val counter = CountingOutputStream(FileOutputStream(dst).let { java.io.BufferedOutputStream(it) })
            ZipOutputStream(counter).use { zos ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.isDirectory || isSignatureFile(e.name)) continue
                    var data = zip.getInputStream(e).use { it.readBytes() }
                    if (e.name == "AndroidManifest.xml") {
                        data = patchManifest(data, newPackage, oldPackage)
                    } else if (e.name == "resources.arsc") {
                        patchLabel(data, oldLabel, newLabel)?.let { data = it }
                    }
                    val stored = e.method == ZipEntry.STORED
                    val out = ZipEntry(e.name)
                    out.time = e.time
                    if (stored) {
                        out.method = ZipEntry.STORED
                        out.size = data.size.toLong()
                        out.compressedSize = data.size.toLong()
                        out.crc = CRC32().apply { update(data) }.value
                        val align = if (e.name.endsWith(".so")) 4096 else 4
                        val extra = e.extra ?: ByteArray(0)
                        val nameLen = e.name.toByteArray(Charsets.UTF_8).size
                        val pos = counter.count
                        val pad = ((align - ((pos + 30 + nameLen + extra.size) % align)) % align).toInt()
                        out.extra = extra + ByteArray(pad)
                    } else {
                        out.method = ZipEntry.DEFLATED
                        out.extra = e.extra
                    }
                    zos.putNextEntry(out)
                    zos.write(data)
                    zos.closeEntry()
                }
            }
        }
    }

    private fun sign(src: File, dst: File, keyStoreBytes: ByteArray, alias: String, password: CharArray) {
        val keyStore = runCatching {
            KeyStore.getInstance("PKCS12").apply { load(ByteArrayInputStream(keyStoreBytes), password) }
        }.getOrElse { throw RepackageException("签名密钥库读取失败：${it.message}") }
        val key = (keyStore.getKey(alias, password) as? PrivateKey)
            ?: throw RepackageException("签名密钥库缺少别名 $alias")
        val cert = (keyStore.getCertificate(alias) as? X509Certificate)
            ?: throw RepackageException("签名密钥库缺少证书 $alias")
        val config = ApkSigner.SignerConfig.Builder(alias, key, listOf(cert)).build()
        val signer = ApkSigner.Builder(listOf(config))
            .setInputApk(src)
            .setOutputApk(dst)
            .setMinSdkVersion(24)
            .setV1SigningEnabled(false)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(false)
            .build()
        signer.sign()
    }

    // endregion

    // region 小工具

    private class CountingOutputStream(private val out: OutputStream) : OutputStream() {
        var count: Long = 0
            private set

        override fun write(b: Int) {
            out.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            count += len
        }

        override fun flush() = out.flush()
        override fun close() = out.close()
    }

    private fun u16(d: ByteArray, p: Int): Int =
        (d[p].toInt() and 0xFF) or ((d[p + 1].toInt() and 0xFF) shl 8)

    private fun u32(d: ByteArray, p: Int): Int =
        (d[p].toInt() and 0xFF) or
            ((d[p + 1].toInt() and 0xFF) shl 8) or
            ((d[p + 2].toInt() and 0xFF) shl 16) or
            ((d[p + 3].toInt() and 0xFF) shl 24)

    private fun writeU16(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
    }

    private fun writeU32(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 24) and 0xFF)
    }

    private fun writeU32At(d: ByteArray, p: Int, v: Int) {
        d[p] = (v and 0xFF).toByte()
        d[p + 1] = ((v ushr 8) and 0xFF).toByte()
        d[p + 2] = ((v ushr 16) and 0xFF).toByte()
        d[p + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    // endregion
}
