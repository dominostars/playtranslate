package com.playtranslate.yomitan

import android.content.Context
import android.net.Uri
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * A Yomitan term dictionary titled [title], written as a zip and taken in
 * through the app's own import ([YomitanDictionaryStore.import]), the path
 * a picked file takes. [termBank] is the whole of `term_bank_1.json`;
 * [files] are the zip's other entries by path: a dictionary's images and
 * its `styles.css`. It declares no language, so it serves every source
 * language. Returns the registered dictionary.
 */
internal suspend fun importTermDictionary(
    ctx: Context,
    title: String,
    termBank: String,
    files: Map<String, ByteArray> = emptyMap(),
): YomitanDictionary {
    val zip = File.createTempFile("term-dictionary", ".zip", ctx.cacheDir)
    ZipOutputStream(zip.outputStream()).use { out ->
        out.putNextEntry(ZipEntry("index.json"))
        val quoted = "\"" + title.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        out.write("""{"title":$quoted,"format":3,"revision":"1"}""".toByteArray())
        out.closeEntry()
        out.putNextEntry(ZipEntry("term_bank_1.json"))
        out.write(termBank.toByteArray())
        out.closeEntry()
        for ((path, bytes) in files) {
            out.putNextEntry(ZipEntry(path))
            out.write(bytes)
            out.closeEntry()
        }
    }
    val uri = Uri.fromFile(zip)
    shadowOf(ctx.contentResolver).registerInputStream(uri, zip.inputStream())
    val result = YomitanDictionaryStore.import(ctx, uri)
    assertTrue("import of $title: $result", result is YomitanImportResult.Success)
    return (result as YomitanImportResult.Success).dictionary
}
