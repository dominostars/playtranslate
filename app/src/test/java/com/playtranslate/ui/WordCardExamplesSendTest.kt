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
import com.playtranslate.R
import com.playtranslate.language.SourceLangId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowContentResolver

/**
 * A word card's send, whole, for the sentence the word came with: the card
 * goes through [sendWordCard] or the one-tap funnel [oneTapSend], and the
 * Anki app's side is a provider that keeps the note it is handed. What is
 * pinned is where the sentence lands on the card, ahead of the "More
 * examples" rows, and that a card's Sentence fields stay empty.
 */
@RunWith(RobolectricTestRunner::class)
class WordCardExamplesSendTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    private lateinit var anki: WordExamplesAnkiSide
    private lateinit var prefs: Prefs

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before
    fun setUp() {
        clearPrefs()
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        anki = WordExamplesAnkiSide()
        ShadowContentResolver.registerProviderInternal(AnkiApp.ANKIDROID.authority, anki)
        prefs = Prefs(app)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        prefs.setTarget("en")
        // No audio is part of what is pinned here.
        prefs.ankiWordAudioEnabled = false
        LastSentenceCache.clear()
    }

    @After
    fun tearDown() {
        LastSentenceCache.clear()
        clearPrefs()
    }

    private val sentence = CardExample(SENTENCE, TRANSLATION)
    private val tatoeba = CardExample("ピアノを弾く。", "I play the piano.")

    private fun sendWord(examples: List<CardExample>): AnkiSendResult = runBlocking {
        app.sendWordCard(
            WordSendInput(
                word = "弾く", reading = "ひく", pos = "", freqScore = 0,
                pitch = emptyList(), frequencies = emptyList(), sourceLangId = SourceLangId.JA,
                screenshot = null, includeWordAudio = false, notes = "",
                definition = WordCardDefinition("to play"),
                examples = examples,
            ),
            prefs.ankiDeckTarget,
        )
    }

    /** The one-tap funnel for 弾く with [sentenceOriginal] as its sentence. */
    private fun oneTap(sentenceOriginal: String?, sentenceTranslation: String?): Pair<AnkiSendResult, CardMode> =
        runBlocking {
            app.oneTapSend(
                word = "弾く", reading = "ひく", pos = "", entry = null, entries = emptyList(),
                fallbackDefinition = "to play", freqScore = 0, pitch = emptyList(), frequencies = emptyList(),
                sentenceOriginal = sentenceOriginal, sentenceScreenText = null,
                sentenceTranslation = sentenceTranslation, wordsPayload = null,
                screenshotPath = null, sourceLangId = SourceLangId.JA,
            )
        }

    private fun field(model: List<String>, name: String): String = anki.notes.single()[model.indexOf(name)]

    // Our own note type: the Examples field. Mutations: the pipeline
    // hands the field no examples; the block goes into Definition.
    @Test
    fun `our own word note type has the sentence first under More examples`() {
        prefs.ankiModelId = -1L

        val result = sendWord(listOf(sentence, tatoeba))

        assertTrue("$result", result is AnkiSendResult.Success)
        val examples = field(PtModels.WORD.fields, "Examples")
        assertTrue(examples, examples.startsWith("<div class=\"gl-section\">${app.getString(R.string.word_detail_more_examples)}</div>"))
        assertInOrder(examples, SENTENCE, TRANSLATION, tatoeba.source, tatoeba.target)
        assertFalse("the definition holds no example", field(PtModels.WORD.fields, "Definition").contains(SENTENCE))
    }

    // A mapped card type: the two places the "More examples" rows go,
    // and no other. Mutations: the Example sentences source is drawn with
    // the header, or from no examples; the block is not put after the
    // Definition panel; a word card fills its Sentence fields.
    @Test
    fun `a mapped card type has it in Example sentences and after its Definition, its Sentence fields empty`() {
        prefs.ankiModelId = 42L
        prefs.ankiModelName = "Mining"
        prefs.setAnkiFieldMapping(
            42L,
            mapOf(
                "Expression" to ContentSource.EXPRESSION,
                "Definition" to ContentSource.DEFINITION,
                "Examples" to ContentSource.EXAMPLE_SENTENCES,
                "Sentence" to ContentSource.SENTENCE,
                "Translation" to ContentSource.SENTENCE_TRANSLATION,
            ),
        )

        val result = sendWord(listOf(sentence, tatoeba))

        assertTrue("$result", result is AnkiSendResult.Success)
        val header = app.getString(R.string.word_detail_more_examples)
        val examples = field(MINING_FIELDS, "Examples")
        assertInOrder(examples, SENTENCE, TRANSLATION, tatoeba.source, tatoeba.target)
        assertFalse("the field has a label of its own", examples.contains(header))
        val definition = field(MINING_FIELDS, "Definition")
        assertInOrder(definition, "to play", header, SENTENCE, TRANSLATION, tatoeba.source)
        assertEquals("", field(MINING_FIELDS, "Sentence"))
        assertEquals("", field(MINING_FIELDS, "Translation"))
    }

    // Mutation: a card with no examples keeps a "More examples" header.
    @Test
    fun `a word card with no examples has an empty Examples field`() {
        prefs.ankiModelId = -1L

        sendWord(emptyList())

        assertEquals("", field(PtModels.WORD.fields, "Examples"))
    }

    // One-tap, Word remembered. Mutations: the funnel's word branch hands
    // the card no sentence; it hands the sentence without the translation
    // its caller holds.
    @Test
    fun `a one-tap word card carries the sentence with the translation its caller holds`() {
        prefs.ankiModelId = -1L
        prefs.ankiPreferredCardMode = CardMode.WORD

        val (result, mode) = oneTap(SENTENCE, TRANSLATION)

        assertTrue("$result", result is AnkiSendResult.Success)
        assertEquals(CardMode.WORD, mode)
        assertInOrder(field(PtModels.WORD.fields, "Examples"), SENTENCE, TRANSLATION)
    }

    // No translation at hand: the sentence alone, and none is made.
    @Test
    fun `with no translation at hand a one-tap word card carries the sentence alone`() {
        prefs.ankiModelId = -1L
        prefs.ankiPreferredCardMode = CardMode.WORD

        val (result, _) = oneTap(SENTENCE, null)

        assertTrue("$result", result is AnkiSendResult.Success)
        val examples = field(PtModels.WORD.fields, "Examples")
        assertTrue(examples, examples.contains(SENTENCE))
        assertFalse("no translation line", examples.contains("gl-ex-tr"))
    }

    // The single-word rule: a sentence that is just the word is no
    // example of it. Mutation: the funnel hands the raw sentence on.
    @Test
    fun `a one-tap word card whose sentence is just the word has no example`() {
        prefs.ankiModelId = -1L

        val (result, mode) = oneTap("弾く", "to play")

        assertTrue("$result", result is AnkiSendResult.Success)
        assertEquals(CardMode.WORD, mode)
        assertEquals("", field(PtModels.WORD.fields, "Examples"))
    }

    /** Each of [parts] is in [html], after the one before it. */
    private fun assertInOrder(html: String, vararg parts: String) {
        var from = 0
        for (part in parts) {
            val at = html.indexOf(part, from)
            assertTrue("\"$part\" is missing, or out of order, in: $html", at >= 0)
            from = at + part.length
        }
    }

    private companion object {
        const val SENTENCE = "一番うまく弾けた！"
        const val TRANSLATION = "I played it the best!"
        val MINING_FIELDS = WordExamplesAnkiSide.MINING_FIELDS
    }
}

/**
 * The Anki app's side of a card's send, for the tests of a word card's
 * examples: a provider that lists two card types, "Mining" (its fields
 * [MINING_FIELDS]) and our own word note type, and keeps each note it is
 * handed.
 */
internal class WordExamplesAnkiSide : ContentProvider() {
    val notes = mutableListOf<List<String>>()

    override fun onCreate() = true

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?,
    ): Cursor? {
        if (uri.lastPathSegment != "models") return null
        return MatrixCursor(arrayOf("_id", "name", "field_names", "type")).apply {
            addRow(arrayOf<Any>(42L, "Mining", MINING_FIELDS.joinToString("\u001f"), 0))
            addRow(arrayOf<Any>(43L, PtModels.WORD.name, PtModels.WORD.fields.joinToString("\u001f"), 0))
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = when (uri.lastPathSegment) {
        "notes" -> {
            notes += values!!.getAsString("flds").split("\u001f")
            Uri.parse("content://unused/notes/1")
        }
        else -> null
    }

    override fun getType(uri: Uri): String? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        val MINING_FIELDS = listOf("Expression", "Definition", "Examples", "Sentence", "Translation")
    }
}
