package com.automaker.app

import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import java.io.InputStream
import java.util.zip.ZipInputStream
import org.json.JSONObject

/** Read only package identity, including the base APK in split bundles. */
object ProfileIdentity {
    fun read(source: InputStream, depth: Int = 0): String? {
        val zip = ZipInputStream(source)
        while (true) {
            val entry = zip.nextEntry ?: break
            val name = entry.name.substringAfterLast('/')
            if (depth == 0 && entry.name == "manifest.json") {
                val id = runCatching { JSONObject(limited(zip).decodeToString()).optString("package_name") }.getOrNull()
                if (!id.isNullOrBlank()) return id
            }
            if (entry.name == "AndroidManifest.xml") {
                return AndroidManifestBlock.load(limited(zip).inputStream()).packageName
            }
            if (depth < 2 && (name.endsWith(".apk", true) || name.endsWith(".apks", true))) {
                val id = read(zip, depth + 1)
                if (!id.isNullOrBlank()) return id
            }
        }
        return null
    }

    private fun limited(stream: InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) return out.toByteArray()
            require(out.size() + count <= 4 * 1024 * 1024)
            out.write(buffer, 0, count)
        }
    }
}
