package com.playtranslate.language

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.model.HanziDetail
import com.playtranslate.model.HanziEntry
import com.playtranslate.yomitan.CharacterRow
import com.playtranslate.yomitan.YomitanCategory
import com.playtranslate.yomitan.YomitanDataStore
import com.playtranslate.yomitan.YomitanDictionaryStore
import com.playtranslate.yomitan.importCharacterDictionary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The Hanzi group of a word's page with an imported character dictionary
 * that lists a character under several rows, the shape of CC-CEDICT Hanzi:
 * one row for each line of CC-CEDICT, capitals first, so 沙 is the surname,
 * then sand, then to sift, and 帮 two old variants, then to help. The
 * dictionary goes in through the app's own import; the store hands back
 * every row of the winning dictionary in the dictionary's order
 * ([YomitanDataStore.kanjiFor]) and the engine's row
 * ([ChineseEngine.characterBreakdown]) is one block for each reading in the
 * order the pack's own row has them, where only the first row was read and
 * 沙 showed "surname Sha" under every pinyin. The pack is written in the
 * test with the shipped schema.
 *
 * Single test method on purpose, the constraint of
 * [ChineseDictionaryManagerTest]: the manager is a singleton bound to the
 * first Context that builds it.
 */
@RunWith(RobolectricTestRunner::class)
class ChineseEngineImportedHanziTest {

    // Mutations: the store keeps the first row of a character alone; the
    // rows come back in another order than the dictionary's; a second
    // dictionary's rows are mixed in; the engine hands the row builder the
    // first row alone; rows in kana become blocks of their own; the engine
    // does not hand the word's readings to the row builder.
    @Test fun `every row of the winning character dictionary reaches the Hanzi row, in the row's own order`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ChineseDictionaryManager::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
        YomitanDataStore.resetForTest()
        YomitanDictionaryStore.rootDir(ctx).deleteRecursively()
        writePack(ctx)

        val hanzi = importCharacterDictionary(
            ctx, "Hanzi A",
            listOf(
                CharacterRow("沙", "Shā", listOf("surname Sha")),
                CharacterRow("沙", "shā", listOf("granule", "hoarse", "sand")),
                CharacterRow("沙", "shà", listOf("(dialect) to sift; to sieve")),
                CharacterRow("帮", "bāng", listOf("old variant of 幫|帮[bāng]")),
                CharacterRow("帮", "bāng", listOf("old variant of 幫|帮[bāng]")),
                CharacterRow("帮", "bāng", listOf("to help", "to assist", "gang")),
            ),
        )
        val other = importCharacterDictionary(
            ctx, "Hanzi B",
            listOf(
                CharacterRow("沙", "shā", listOf("the second dictionary's sand")),
                CharacterRow("银", "yín", listOf("the second dictionary's silver")),
                CharacterRow("啄", "zhuó", listOf("to peck")),
                // A character the pack does not list, under two readings.
                CharacterRow("咯", "kǎ", listOf("to cough up")),
                CharacterRow("咯", "luò", listOf("a second reading")),
                // A kanji dictionary's rows, two for one character.
                CharacterRow("学", "ガク", listOf("study")),
                CharacterRow("学", "ガツ", listOf("a second row")),
            ),
        )
        YomitanDictionaryStore.reorder(ctx, YomitanCategory.KANJI, listOf(hanzi.id, other.id))

        // The store: every row of the first dictionary that has the
        // character, as its bank lists them, and none of the second's.
        val rows = YomitanDataStore.kanjiFor(ctx, "zh", listOf('沙', '帮', '银', '猫'))
        assertEquals(
            listOf(
                listOf("Shā") to listOf("surname Sha"),
                listOf("shā") to listOf("granule", "hoarse", "sand"),
                listOf("shà") to listOf("(dialect) to sift; to sieve"),
            ),
            rows.getValue('沙').map { it.onReadings to it.meanings },
        )
        assertEquals(3, rows.getValue('帮').size)
        assertEquals(listOf(listOf("the second dictionary's silver")), rows.getValue('银').map { it.meanings })
        assertEquals(setOf('沙', '帮', '银'), rows.keys)

        // The engine: one block a reading, the word's reading first and the
        // surname last, with the dictionary's meanings.
        val engine = ChineseEngine(ctx)
        fun entries(word: String, reading: String?) =
            runBlocking { engine.characterBreakdown(word, reading) }.map { it.literal to (it as HanziDetail).entries }
        assertEquals(
            listOf(
                '沙' to listOf(
                    HanziEntry(listOf("shā"), listOf("granule", "hoarse", "sand")),
                    HanziEntry(listOf("shà"), listOf("(dialect) to sift; to sieve")),
                    HanziEntry(listOf("Shā"), listOf("surname Sha")),
                ),
            ),
            entries("沙", "shā"),
        )
        assertEquals(
            listOf("shà", "shā", "Shā"),
            entries("沙", "shà").single().second.map { it.readings.single() },
        )
        // 帮: the rows that only point at another form are gone.
        assertEquals(listOf('帮' to listOf(HanziEntry(listOf("bāng"), listOf("to help", "to assist", "gang")))), entries("帮", "bāng"))
        // One row for a character is one block, under its own reading (the
        // pack's too), and the second dictionary serves what the first lacks.
        assertEquals(listOf('银' to listOf(HanziEntry(listOf("yín"), listOf("the second dictionary's silver")))), entries("银", "yín"))
        // A character the pack does not list keeps the reading its one row
        // carries, where it showed the meanings with no pinyin.
        assertEquals(listOf('啄' to listOf(HanziEntry(listOf("zhuó"), listOf("to peck")))), entries("啄", null))
        // The word's reading leads there too, where the pack has no place
        // for either reading and the dictionary's order would stand.
        assertEquals(listOf("kǎ", "luò"), entries("咯", null).single().second.map { it.readings.single() })
        assertEquals(listOf("luò", "kǎ"), entries("咯", "luò").single().second.map { it.readings.single() })
        // Rows in kana are a kanji dictionary's, however many: the first
        // under the pack's pinyin, never kana blocks of their own.
        assertEquals(listOf('学' to listOf(HanziEntry(listOf("xué"), listOf("study")))), entries("学", "xué"))

        // With the dictionaries gone the row is the pack's again.
        YomitanDictionaryStore.delete(ctx, hanzi.id)
        YomitanDictionaryStore.delete(ctx, other.id)
        assertEquals(
            listOf(listOf("granule", "sand", "CL:粒[lì]"), listOf("(dialect) to sift; to sieve"), listOf("surname Sha")),
            entries("沙", "shā").single().second.map { it.meanings },
        )
    }

    private fun writePack(ctx: Context) {
        val dbFile = LanguagePackStore.dictDbFor(ctx, SourceLangId.ZH)
        dbFile.parentFile!!.mkdirs()
        if (dbFile.exists()) dbFile.delete()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { db ->
            db.execSQL("CREATE TABLE entry (id INTEGER PRIMARY KEY, is_common INTEGER NOT NULL DEFAULT 0, freq_score INTEGER NOT NULL DEFAULT 0)")
            db.execSQL("CREATE TABLE headword (entry_id INTEGER NOT NULL, position INTEGER NOT NULL, text TEXT NOT NULL)")
            db.execSQL("CREATE TABLE reading (entry_id INTEGER NOT NULL, position INTEGER NOT NULL, text TEXT NOT NULL, no_kanji INTEGER NOT NULL DEFAULT 0)")
            db.execSQL("CREATE TABLE sense (entry_id INTEGER NOT NULL, position INTEGER NOT NULL, pos TEXT NOT NULL, glosses TEXT NOT NULL, misc TEXT NOT NULL DEFAULT '')")
            db.execSQL("CREATE INDEX idx_headword_text ON headword(text)")
            fun line(id: Long, simplified: String, traditional: String?, reading: String, glosses: List<String>) {
                db.execSQL("INSERT INTO entry VALUES ($id, 0, 47)")
                db.execSQL("INSERT INTO headword VALUES ($id, 0, '$simplified')")
                if (traditional != null) db.execSQL("INSERT INTO headword VALUES ($id, 1, '$traditional')")
                db.execSQL("INSERT INTO reading VALUES ($id, 0, '$reading', 0)")
                db.execSQL("INSERT INTO sense VALUES ($id, 0, '', '${glosses.joinToString("\t")}', '')")
            }
            // The pack's own line order, the surname's line first.
            line(1, "沙", null, "Sha1", listOf("surname Sha"))
            line(2, "沙", null, "sha1", listOf("granule", "sand", "CL:粒[li4]"))
            line(3, "沙", null, "sha4", listOf("(dialect) to sift; to sieve"))
            line(4, "帮", "幫", "bang1", listOf("to help"))
            line(5, "银", "銀", "yin2", listOf("silver"))
            line(6, "学", "學", "xue2", listOf("to learn"))
        }
    }
}
