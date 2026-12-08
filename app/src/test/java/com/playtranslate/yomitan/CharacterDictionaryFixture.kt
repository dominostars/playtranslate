package com.playtranslate.yomitan

import android.content.Context
import android.net.Uri
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One row of a character dictionary's kanji bank, as a zip writes it:
 *  `[character, onyomi, kunyomi, tags, meanings, stats]`. */
internal data class CharacterRow(val character: String, val reading: String, val meanings: List<String>)

/**
 * A Yomitan character dictionary titled [title] holding [rows] in this
 * order, written as a zip and taken in through the app's own import
 * ([YomitanDictionaryStore.import]), the path a picked file takes. It
 * declares no language, as CC-CEDICT Hanzi does, so it serves every source
 * language. Returns the registered dictionary.
 */
internal suspend fun importCharacterDictionary(ctx: Context, title: String, rows: List<CharacterRow>): YomitanDictionary {
    fun quoted(text: String) = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    val bank = rows.joinToString(",", "[", "]") { row ->
        "[${quoted(row.character)},${quoted(row.reading)},\"\",\"\",[${row.meanings.joinToString(",", transform = ::quoted)}],{}]"
    }
    val zip = File.createTempFile("character-dictionary", ".zip", ctx.cacheDir)
    ZipOutputStream(zip.outputStream()).use { out ->
        out.putNextEntry(ZipEntry("index.json"))
        out.write("""{"title":${quoted(title)},"format":3,"revision":"1"}""".toByteArray())
        out.closeEntry()
        out.putNextEntry(ZipEntry("kanji_bank_1.json"))
        out.write(bank.toByteArray())
        out.closeEntry()
    }
    val uri = Uri.fromFile(zip)
    shadowOf(ctx.contentResolver).registerInputStream(uri, zip.inputStream())
    val result = YomitanDictionaryStore.import(ctx, uri)
    assertTrue("import of $title: $result", result is YomitanImportResult.Success)
    return (result as YomitanImportResult.Success).dictionary
}
