package com.playtranslate.ui

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.Prefs
import com.playtranslate.language.SourceLangId
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.yomitan.YomitanDataStore
import com.playtranslate.yomitan.YomitanDictionaryStore
import com.playtranslate.yomitan.importTermDictionary
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowContentResolver
import java.io.File

/**
 * A card's send, whole, for a dictionary that draws images: the dictionary
 * is taken in through the app's own import, the card goes through
 * [sendWordCard] or [sendSentenceCard], and the Anki app's side is a
 * provider that keeps what it is handed. What is pinned is which images
 * reach the Anki app, and that the card's fields name the files it answered
 * with.
 */
@RunWith(RobolectricTestRunner::class)
class AnkiDictImagesSendTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val authority = AnkiApp.ANKIDROID.authority

    private val numberSvg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1 1'><rect width='1' height='1'/></svg>"
        .toByteArray()
    private val catPng = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 1, 2, 3)

    /** One entry in jitenbot's shape: its sense number an image (drawn
     *  twice), text, an illustration, and an image the zip does not hold. */
    private val termBank = """[["猫","ねこ","","",0,[{"type":"structured-content","content":[
        {"tag":"span","content":{"tag":"img","path":"icons/1-fill.svg","width":1,"height":1,"sizeUnits":"em","appearance":"monochrome","title":"1"}},
        "ねこ。家畜。",
        {"tag":"span","content":{"tag":"img","path":"icons/1-fill.svg","width":1,"height":1,"sizeUnits":"em","appearance":"monochrome"}},
        {"tag":"img","path":"graphics/cat.png","collapsible":true,"collapsed":true},
        {"tag":"img","path":"icons/missing.svg"}
      ]}],0,""]]"""

    private val images = mapOf("icons/1-fill.svg" to numberSvg, "graphics/cat.png" to catPng)

    /** What the Anki app kept. */
    private class AnkiSide(private val cacheDir: File) : ContentProvider() {
        class Stored(val preferredName: String, val name: String, val bytes: ByteArray)

        val media = mutableListOf<Stored>()
        val notes = mutableListOf<List<String>>()
        val order = mutableListOf<String>()
        var refuses: (fileName: String) -> Boolean = { false }

        override fun onCreate() = true

        override fun query(
            uri: Uri, projection: Array<out String>?, selection: String?,
            selectionArgs: Array<out String>?, sortOrder: String?,
        ): Cursor? {
            if (uri.lastPathSegment != "models") return null
            return MatrixCursor(arrayOf("_id", "name", "field_names", "type")).apply {
                addRow(arrayOf<Any>(42L, "Mining", listOf("Expression", "Reading", "Definition").joinToString("\u001f"), 0))
                addRow(arrayOf<Any>(43L, PtModels.WORD.name, PtModels.WORD.fields.joinToString("\u001f"), 0))
                addRow(arrayOf<Any>(44L, "Basic", "Front\u001fBack", 0))
                addRow(arrayOf<Any>(45L, PtModels.SENTENCE.name, PtModels.SENTENCE.fields.joinToString("\u001f"), 0))
            }
        }

        override fun insert(uri: Uri, values: ContentValues?): Uri? = when (uri.lastPathSegment) {
            "media" -> {
                // The file as the app's FileProvider names it: its cache
                // root, then the path under it.
                val shared = Uri.parse(values!!.getAsString("file_uri"))
                val file = File(File(cacheDir, "anki-dict-images"), shared.pathSegments.drop(1).joinToString("/"))
                val preferred = values.getAsString("preferred_name")
                order += "media"
                if (refuses(file.name)) null
                else {
                    // A name of the Anki app's own making, as older
                    // AnkiDroid versions give.
                    val name = "${preferred}_7.${file.extension}"
                    media += Stored(preferred, name, file.readBytes())
                    Uri.fromFile(File("/collection.media/$name"))
                }
            }
            "notes" -> {
                order += "note"
                notes += values!!.getAsString("flds").split("\u001f")
                Uri.parse("content://unused/notes/1")
            }
            else -> null
        }

        override fun getType(uri: Uri): String? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    private lateinit var anki: AnkiSide
    private lateinit var prefs: Prefs

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before
    fun setUp() {
        clearPrefs()
        runBlocking { YomitanDataStore.resetForTest() }
        YomitanDictionaryStore.rootDir(app).deleteRecursively()
        // The FileProvider keeps, for the life of the process, the folders
        // it resolved its paths against, and each test here has a cache
        // folder of its own: left alone, every test after the first is
        // refused a file under "the" cache folder. On a device the folder
        // never changes.
        androidx.core.content.FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }
            .let { (it.get(null) as MutableMap<*, *>).clear() }
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        anki = AnkiSide(app.cacheDir)
        ShadowContentResolver.registerProviderInternal(authority, anki)
        prefs = Prefs(app)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
    }

    @After
    fun tearDown() {
        runBlocking { YomitanDataStore.resetForTest() }
        YomitanDictionaryStore.rootDir(app).deleteRecursively()
        clearPrefs()
    }

    /** The card type "Mining" with [mapping], its fields being Expression,
     *  Reading and Definition. */
    private fun mapped(mapping: Map<String, ContentSource>) {
        prefs.ankiModelId = 42L
        prefs.ankiModelName = "Mining"
        prefs.setAnkiFieldMapping(42L, mapping)
    }

    private val drawsDefinition = mapOf(
        "Expression" to ContentSource.EXPRESSION, "Definition" to ContentSource.DEFINITION,
    )

    /** Imports the dictionary and looks 猫 up in it: the one group, whose
     *  one sense kept its glossary. */
    private suspend fun importedCat(css: String? = null): List<com.playtranslate.model.ImportedSenseGroup> {
        importTermDictionary(
            app, "三省堂 テスト", termBank,
            images + (css?.let { mapOf("styles.css" to it.toByteArray()) } ?: emptyMap()),
        )
        val groups = YomitanDataStore.termSensesFor(app, "ja", "猫", setOf("ねこ")).groups
        assertEquals("the lookup found the entry, with its glossary kept", listOf(true), groups.flatMap { g -> g.senses.map { it.scRowid != null } })
        return groups
    }

    /** Imports the dictionary, looks 猫 up in it and sends its word card. */
    private fun sendCat(
        css: String? = null,
        oversizePrompt: (suspend () -> Boolean)? = null,
    ): AnkiSendResult = runBlocking {
        val groups = importedCat(css)
        val entry = DictionaryEntry(
            slug = "猫", isCommon = null, tags = emptyList(), jlpt = emptyList(),
            headwords = emptyList(), senses = emptyList(), importedSenses = groups,
        )
        app.sendWordCard(
            WordSendInput(
                word = "猫", reading = "ねこ", pos = "", freqScore = 0,
                pitch = emptyList(), frequencies = emptyList(), sourceLangId = SourceLangId.JA,
                screenshot = null, includeWordAudio = false, notes = "",
                definition = WordCardDefinition("cat", entry),
                examples = emptyList(),
            ),
            prefs.ankiDeckTarget,
            oversizePrompt = oversizePrompt,
        )
    }

    /** Imports the dictionary and sends the sentence card of 猫が好き, its
     *  one word 猫 with the definition the lookup found, highlighted or not. */
    private fun sendCatSentence(highlighted: Boolean): AnkiSendResult = runBlocking {
        val senses = importedCat().flatMap { group ->
            group.senses.map { sense ->
                SenseDisplay(
                    pos = listOf(group.source), definition = sense.definition, misc = emptyList(),
                    imported = true, scRowid = sense.scRowid, dictId = group.dictId,
                )
            }
        }
        app.sendSentenceCard(
            SentenceSendInput(
                original = "猫が好き", translation = "I like cats",
                words = listOf(SentenceAnkiHtmlBuilder.WordEntry("猫", "ねこ", "cat", senses = senses)),
                selectedWords = if (highlighted) setOf("猫") else emptySet(),
                sourceLangId = SourceLangId.JA, screenshot = null, includeSentenceAudio = false, notes = "",
            ),
            prefs.ankiDeckTarget,
        )
    }

    private fun count(text: String, part: String) = text.split(part).size - 1

    private val standIn = Regex("ptdict_[0-9a-f]{16}_0{19}")

    // Mutations: the card is built with no names; the rows built for the
    // size probe are kept for the card, which then names files that do not
    // exist; an image drawn twice is stored twice; the name written is the
    // one asked for and not the one the Anki app gave; the note goes in
    // before its images.
    @Test
    fun `a word card draws its dictionary's images under the names the Anki app gave them`() {
        mapped(drawsDefinition)

        val result = sendCat()

        assertTrue("$result", result is AnkiSendResult.Success)
        assertEquals("the number once, the picture once, nothing for the missing file", 2, anki.media.size)
        val number = anki.media.single { it.name.endsWith(".svg") }
        val picture = anki.media.single { it.name.endsWith(".png") }
        assertArrayEquals(numberSvg, number.bytes)
        assertArrayEquals(catPng, picture.bytes)
        assertEquals(dictImageFileName("icons/1-fill.svg", numberSvg), "${number.preferredName}.svg")

        val definition = anki.notes.single()[2]
        assertEquals(definition, 2, count(definition, "src=\"${number.name}\""))
        assertEquals(definition, 1, count(definition, "src=\"${picture.name}\""))
        assertEquals("the missing image is not drawn", 3, count(definition, "<img "))
        assertFalse("a stand-in name reached the card", standIn.containsMatchIn(definition))
        assertFalse(definition, definition.contains("pt-media.internal"))
        assertEquals("the rule for the monochrome number", 1, count(definition, AnkiCardCss.MONOCHROME_NIGHT_STYLE))
        assertEquals(listOf("media", "media", "note"), anki.order)
    }

    // Our own note type goes through the other builder. Mutation: the
    // names are handed to the mapped card types' builder alone.
    @Test
    fun `our own word note type draws them too`() {
        prefs.ankiModelId = -1L

        val result = sendCat()

        assertTrue("$result", result is AnkiSendResult.Success)
        val definition = anki.notes.single()[PtModels.WORD.fields.indexOf("Definition")]
        val number = anki.media.single { it.name.endsWith(".svg") }
        assertEquals(definition, 2, count(definition, "src=\"${number.name}\""))
        assertFalse(standIn.containsMatchIn(definition))
        assertEquals(2, anki.media.size)
    }

    // A card's builders draw every content source; the card type keeps the
    // ones it maps. Mutation: every image a builder was asked for is
    // stored, and a card type with no definition field fills the Anki
    // app's media with files no card shows.
    @Test
    fun `a card type whose fields draw no definition stores no dictionary image`() {
        mapped(mapOf("Expression" to ContentSource.EXPRESSION, "Reading" to ContentSource.READING))

        val result = sendCat()

        assertTrue("$result", result is AnkiSendResult.Success)
        assertEquals(listOf("猫", "ねこ", ""), anki.notes.single())
        assertEquals(emptyList<String>(), anki.media.map { it.name })
    }

    /** A stylesheet that takes the card past the size budget once it is
     *  scoped and inlined. */
    private val hugeCss = ".rule-of-some-length{color:red}\n".repeat(12_000)

    // Mutations: the images of the full card are stored though the plain
    // one is sent; the plain card is built with the full card's rows.
    @Test
    fun `a card too large for its dictionaries' markup goes as plain text and stores no dictionary image`() {
        mapped(drawsDefinition)

        val result = sendCat(css = hugeCss)

        assertEquals(true, (result as AnkiSendResult.Success).definitionsSimplified)
        val definition = anki.notes.single()[2]
        assertTrue(definition, definition.contains("ねこ。家畜。"))
        assertFalse(definition, definition.contains("<img"))
        assertFalse(definition, definition.contains("<style>"))
        assertEquals(emptyList<String>(), anki.media.map { it.name })
    }

    // Mutation: the images are stored before the user is asked.
    @Test
    fun `declining the plain card stores nothing`() {
        mapped(drawsDefinition)

        val result = sendCat(css = hugeCss, oversizePrompt = { false })

        assertEquals(AnkiSendResult.Declined, result)
        assertEquals(emptyList<String>(), anki.order)
    }

    // Mutations: an image the Anki app refuses fails the send; it is
    // drawn with no address; it takes the other images with it.
    @Test
    fun `an image the Anki app refuses is left out and the card is saved with the others`() {
        mapped(drawsDefinition)
        anki.refuses = { it.endsWith(".png") }

        val result = sendCat()

        assertTrue("$result", result is AnkiSendResult.Success)
        val definition = anki.notes.single()[2]
        val number = anki.media.single()
        assertEquals(definition, 2, count(definition, "src=\"${number.name}\""))
        assertEquals("the refused picture is not drawn", 2, count(definition, "<img "))
        assertEquals(listOf("media", "media", "note"), anki.order)
    }

    // A Basic card type is filled by a third path. Mutation: the names are
    // not handed to it.
    @Test
    fun `a Basic card type draws them on its back`() {
        prefs.ankiModelId = 44L
        prefs.ankiModelName = "Basic"

        val result = sendCat()

        assertTrue("$result", result is AnkiSendResult.Success)
        val back = anki.notes.single()[1]
        val number = anki.media.single { it.name.endsWith(".svg") }
        assertEquals(back, 2, count(back, "src=\"${number.name}\""))
        assertEquals(2, anki.media.size)
    }

    // ── The sentence card ───────────────────────────────────────────────

    // Mutations: the sentence send reads no image; its mapped card types'
    // builder is not handed the names.
    @Test
    fun `a sentence card draws the images of its words table`() {
        mapped(mapOf("Expression" to ContentSource.SENTENCE, "Definition" to ContentSource.WORDS_TABLE))

        val result = sendCatSentence(highlighted = true)

        assertTrue("$result", result is AnkiSendResult.Success)
        val table = anki.notes.single()[2]
        val number = anki.media.single { it.name.endsWith(".svg") }
        assertEquals(table, 2, count(table, "src=\"${number.name}\""))
        assertFalse(standIn.containsMatchIn(table))
        assertEquals("the rule, once, ahead of the cells", 1, count(table, AnkiCardCss.MONOCHROME_NIGHT_STYLE))
        assertEquals(2, anki.media.size)
    }

    // Mutation: our own sentence note type's builder is not handed the names.
    @Test
    fun `our own sentence note type draws them too`() {
        prefs.ankiModelId = -1L

        val result = sendCatSentence(highlighted = true)

        assertTrue("$result", result is AnkiSendResult.Success)
        val table = anki.notes.single()[PtModels.SENTENCE.fields.indexOf("WordsTable")]
        val number = anki.media.single { it.name.endsWith(".svg") }
        assertEquals(table, 2, count(table, "src=\"${number.name}\""))
        assertFalse(standIn.containsMatchIn(table))
    }

    // A card type made for one word's definition (Lapis) maps that and no
    // words table, and the builder still draws the table of every word.
    // Mutation: what the builder drew is stored, and each sentence card
    // leaves the images of all its words in the Anki app's media.
    @Test
    fun `a sentence card stores no image of a word its fields do not draw`() {
        mapped(mapOf("Expression" to ContentSource.SENTENCE, "Definition" to ContentSource.DEFINITION))

        val result = sendCatSentence(highlighted = false)

        assertTrue("$result", result is AnkiSendResult.Success)
        assertEquals("nothing is highlighted, so there is no definition", "", anki.notes.single()[2])
        assertEquals(emptyList<String>(), anki.media.map { it.name })
    }
}
