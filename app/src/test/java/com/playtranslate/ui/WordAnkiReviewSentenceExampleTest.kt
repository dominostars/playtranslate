package com.playtranslate.ui

import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.language.PreloadResult
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageEngine
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.language.SourceLanguageProfiles
import com.playtranslate.language.TatoebaCache
import com.playtranslate.language.TatoebaClient
import com.playtranslate.language.TokenSpan
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.DictionaryResponse
import com.playtranslate.model.Headword
import com.playtranslate.model.Sense
import com.playtranslate.vocab.HiddenWordsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.util.ReflectionHelpers
import java.util.concurrent.ConcurrentHashMap

/**
 * The word editor's Word tab ([WordAnkiReviewBinder]) for a word that came
 * with a sentence: the tab shows that sentence in a group of its own, as
 * the Sentence tab holds it at the time, and a word card saved from the tab
 * carries it as its first example ([WordAnkiReviewBinder.wordCardExamples]),
 * until its × takes it off. A word with no sentence has no such group.
 *
 * The test's dictionary lists nothing but 奏でる, so no "More examples" are
 * fetched for 弾く: the sentence is its card's one example, which is also
 * the case of a word no dictionary lists. 奏でる has two, held ready where
 * a fetch looks first ([TatoebaClient]'s cache), so nothing asks the
 * network.
 */
@RunWith(RobolectricTestRunner::class)
class WordAnkiReviewSentenceExampleTest {

    class Host : FragmentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private class FakeEngine : SourceLanguageEngine {
        override val profile = SourceLanguageProfiles[SourceLangId.JA]
        override suspend fun preload(): PreloadResult = PreloadResult.Success
        override suspend fun tokenize(text: String): List<TokenSpan> = emptyList()
        override suspend fun lookup(word: String, reading: String?): DictionaryResponse? =
            if (word == LISTED) DictionaryResponse(listOf(LISTED_ENTRY)) else null
        override fun close() {}
    }

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val opened = mutableListOf<ActivityController<Host>>()

    @Suppress("UNCHECKED_CAST")
    private val engines: ConcurrentHashMap<SourceLangId, SourceLanguageEngine>
        get() = ReflectionHelpers.getStaticField(SourceLanguageEngines::class.java, "cache")

    private fun sp() = ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)

    @Before
    fun setUp(): Unit = runBlocking {
        sp().edit().clear().commit()
        Prefs(ctx).sourceLang = "ja"
        Prefs(ctx).setTarget("en")
        engines[SourceLangId.JA] = FakeEngine()
        HiddenWordsStore.resetForTest(ctx)
        LastSentenceCache.clear()
    }

    @After
    fun tearDown() {
        opened.forEach { it.pause().stop().destroy() }
        opened.clear()
        shadowOf(Looper.getMainLooper()).idle()
        LastSentenceCache.clear()
        runBlocking { HiddenWordsStore.resetForTest(ctx) }
        SourceLanguageEngines.release(SourceLangId.JA)
        sp().edit().clear().commit()
    }

    // Mutations: the group is never filled once the sentence content is
    // built; the card's examples leave the sentence out.
    @Test
    fun `the Word tab shows the sentence the word came with, and its card carries it`() {
        val controller = open(SENTENCE, TRANSLATION)

        assertTrue("the Sentence group shows", group(controller).isVisible)
        assertEquals(
            listOf(ctx.getString(R.string.anki_group_sentence), SENTENCE, TRANSLATION, "✕"),
            texts(group(controller)),
        )
        assertEquals(listOf(CardExample(SENTENCE, TRANSLATION)), binder(controller).wordCardExamples())
    }

    // Mutations: the × redraws nothing; it hides the row and the card
    // still carries the sentence.
    @Test
    fun `its remove button takes the sentence off the tab and off the card`() {
        val controller = open(SENTENCE, TRANSLATION)

        remove(group(controller)).performClick()
        settle()

        assertFalse("the group is gone", group(controller).isVisible)
        assertEquals(emptyList<CardExample>(), binder(controller).wordCardExamples())
    }

    // Mutations: the group shows empty for an editor with no sentence
    // content; a sentence that is just the word counts as one.
    @Test
    fun `a word that came with no sentence, or with itself as one, has no Sentence group`() {
        for (sentence in listOf(null, "弾く")) {
            val controller = open(sentence, null)

            assertFalse("sentence=$sentence", group(controller).isVisible)
            assertEquals("sentence=$sentence", emptyList<CardExample>(), binder(controller).wordCardExamples())
        }
    }

    // The translation is fetched after the editor opens: here one already
    // on its way for the sentence, which the editor's own fetch joins.
    // Mutations: the row never says a translation is coming; it is not
    // redrawn when the fetch lands, and keeps saying so.
    @Test
    fun `while its translation is on its way the row says so, then shows it`() {
        val gate = CompletableDeferred<LastSentenceCache.TranslationOutcome>()
        CoroutineScope(Dispatchers.Unconfined).launch {
            LastSentenceCache.awaitOrStartTranslation(SENTENCE, null) { gate.await() }
        }

        val controller = open(SENTENCE, null)

        assertEquals(
            listOf(ctx.getString(R.string.anki_group_sentence), SENTENCE, ctx.getString(R.string.status_translating), "✕"),
            texts(group(controller)),
        )
        assertEquals(
            "a card saved now has the sentence alone",
            listOf(CardExample(SENTENCE, "")),
            binder(controller).wordCardExamples(),
        )

        gate.complete(LastSentenceCache.TranslationOutcome(TRANSLATION, null))
        settleUntil { TRANSLATION in texts(group(controller)) }

        assertEquals(
            listOf(ctx.getString(R.string.anki_group_sentence), SENTENCE, TRANSLATION, "✕"),
            texts(group(controller)),
        )
        assertEquals(listOf(CardExample(SENTENCE, TRANSLATION)), binder(controller).wordCardExamples())
    }

    // The card's order, and the "More examples" list's own removals.
    // Mutations: the sentence goes after the list; a row removed from
    // the list is still on the card.
    @Test
    fun `the sentence comes before the More examples rows, less the ones removed`() {
        val (first, second) = listedExamples()

        val controller = open(LISTED_SENTENCE, TRANSLATION, word = LISTED, reading = "かなでる")
        settleUntil { binder(controller).wordCardExamples().size == 3 }

        assertEquals(
            listOf(
                CardExample(LISTED_SENTENCE, TRANSLATION),
                CardExample(first.source, first.target),
                CardExample(second.source, second.target),
            ),
            binder(controller).wordCardExamples(),
        )

        remove(moreExamples(controller)).performClick()
        settle()

        assertEquals(
            listOf(CardExample(LISTED_SENTENCE, TRANSLATION), CardExample(second.source, second.target)),
            binder(controller).wordCardExamples(),
        )
    }

    // The Sentence tab is where the sentence is edited; the Word tab and
    // its card follow. Mutations: the group is not redrawn on the flip to
    // Word; the card's example is the launch sentence.
    @Test
    fun `an edit made on the Sentence tab is what the Word tab shows and the card carries`() {
        val controller = open(SENTENCE, TRANSLATION)
        val etOriginal = view(controller).findViewById<EditText>(R.id.etAnkiOriginal)
        etOriginal.requestFocus()
        etOriginal.setText(EDITED)
        etOriginal.clearFocus()
        // The edit's own translation fill finds no service here and lands
        // with nothing: the old translation went with the old sentence.
        settleUntil { ctx.getString(R.string.status_translating) !in texts(group(controller)) }
        assertEquals(listOf(CardExample(EDITED, "")), binder(controller).wordCardExamples())
        // Then a translation typed there, which no fill announces.
        view(controller).findViewById<EditText>(R.id.etAnkiTranslation).setText(TYPED)

        modePill(controller, R.string.anki_mode_word).performClick()
        settle()

        assertEquals(
            listOf(ctx.getString(R.string.anki_group_sentence), EDITED, TYPED, "✕"),
            texts(group(controller)),
        )
        assertEquals(listOf(CardExample(EDITED, TYPED)), binder(controller).wordCardExamples())
    }

    // The Save button itself, for each tab, against an Anki app that
    // keeps the note. Mutation: the Word tab's Save hands the card the
    // "More examples" rows alone, or none.
    @Test
    fun `a word card saved from the Word tab has the sentence, then the More examples rows`() {
        val anki = ankiSide()
        Prefs(ctx).ankiModelId = -1L
        Prefs(ctx).ankiPreferredCardMode = CardMode.WORD
        val pairs = listedExamples()

        val controller = open(LISTED_SENTENCE, TRANSLATION, word = LISTED, reading = "かなでる")
        settleUntil { binder(controller).wordCardExamples().size == 3 }
        view(controller).findViewById<View>(R.id.btnWordAnkiSend).performClick()
        settleUntil { anki.notes.isNotEmpty() }

        val examples = anki.notes.single()[PtModels.WORD.fields.indexOf("Examples")]
        assertInOrder(examples, LISTED_SENTENCE, TRANSLATION, pairs[0].source, pairs[1].source)
    }

    // A sentence card from the same editor is the sentence: its examples
    // are the "More examples" rows and no more, as before. Mutation: the
    // Sentence tab's Save hands the word card's examples on.
    @Test
    fun `a sentence card saved from the Sentence tab has the More examples rows and not its own sentence among them`() {
        val anki = ankiSide()
        Prefs(ctx).ankiModelId = 42L
        Prefs(ctx).ankiModelName = "Mining"
        Prefs(ctx).setAnkiFieldMapping(
            42L,
            mapOf(
                "Expression" to ContentSource.EXPRESSION,
                "Examples" to ContentSource.EXAMPLE_SENTENCES,
                "Sentence" to ContentSource.SENTENCE,
            ),
        )
        val pairs = listedExamples()

        val controller = open(LISTED_SENTENCE, TRANSLATION, word = LISTED, reading = "かなでる")
        settleUntil { binder(controller).wordCardExamples().size == 3 }
        view(controller).findViewById<View>(R.id.btnWordAnkiSend).performClick()
        settleUntil { anki.notes.isNotEmpty() }

        val note = anki.notes.single()
        val examples = note[WordExamplesAnkiSide.MINING_FIELDS.indexOf("Examples")]
        assertInOrder(examples, pairs[0].source, pairs[1].source)
        assertFalse(examples, examples.contains(LISTED_SENTENCE))
        assertTrue(
            "the sentence is the card's Sentence field",
            note[WordExamplesAnkiSide.MINING_FIELDS.indexOf("Sentence")].contains(LISTED_SENTENCE),
        )
    }

    /** An Anki app that is ready, with a deck chosen, and keeps the notes
     *  it is handed; no audio goes on a card here. */
    private fun ankiSide(): WordExamplesAnkiSide {
        val app = ctx as android.app.Application
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        val anki = WordExamplesAnkiSide()
        ShadowContentResolver.registerProviderInternal(AnkiApp.ANKIDROID.authority, anki)
        val prefs = Prefs(ctx)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        prefs.ankiWordAudioEnabled = false
        prefs.ankiSentenceAudioEnabled = false
        return anki
    }

    /** Two "More examples" of [LISTED], held where a fetch looks before
     *  it asks the network. The cache's key: the word and the two Tatoeba
     *  language codes, U+0001 between them. */
    private fun listedExamples(): List<TatoebaClient.SentencePair> {
        val pairs = listOf(
            TatoebaClient.SentencePair("彼女はピアノを奏でる。", "She plays the piano."),
            TatoebaClient.SentencePair("風が歌を奏でる。", "The wind plays a song."),
        )
        tatoebaCache().put("$LISTED\u0001jpn\u0001eng", pairs)
        return pairs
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

    private fun open(
        sentence: String?,
        translation: String?,
        word: String = "弾く",
        reading: String = "ひく",
    ): ActivityController<Host> {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        opened += controller
        WordAnkiReviewSheet.newInstance(
            word, reading, "Godan verb", "to play", null,
            sentenceOriginal = sentence, sentenceTranslation = translation,
            sentenceWordResults = sentence?.let { mapOf("一番" to Triple("いちばん", "most", 5)) },
            sourceLangId = SourceLangId.JA,
        ).showNow(controller.get().supportFragmentManager, TAG + opened.size)
        settle()
        return controller
    }

    private fun sheet(controller: ActivityController<Host>): WordAnkiReviewSheet =
        controller.get().supportFragmentManager.fragments.filterIsInstance<WordAnkiReviewSheet>().single()

    private fun view(controller: ActivityController<Host>): View = sheet(controller).requireDialog().window!!.decorView

    /** The sheet's binder (private production state, read rather than
     *  widened). */
    private fun binder(controller: ActivityController<Host>): WordAnkiReviewBinder =
        WordAnkiReviewSheet::class.java.declaredFields
            .first { it.type == WordAnkiReviewBinder::class.java }
            .apply { isAccessible = true }.get(sheet(controller)) as WordAnkiReviewBinder

    /** The Word tab's Sentence group. */
    private fun group(controller: ActivityController<Host>): ViewGroup =
        WordAnkiReviewBinder::class.java.getDeclaredField("sentenceExampleGroup")
            .apply { isAccessible = true }.get(binder(controller)) as ViewGroup

    /** The Word tab's "More examples" group. */
    private fun moreExamples(controller: ActivityController<Host>): ViewGroup =
        WordAnkiReviewBinder::class.java.getDeclaredField("moreExamplesGroup")
            .apply { isAccessible = true }.get(binder(controller)) as ViewGroup

    /** Where a "More examples" fetch looks before it asks the network
     *  (private production state, read rather than widened). */
    private fun tatoebaCache(): TatoebaCache =
        TatoebaClient::class.java.getDeclaredField("cache")
            .apply { isAccessible = true }.get(TatoebaClient) as TatoebaCache

    /** Every text a view tree shows, top to bottom, blanks and hidden
     *  views left out. */
    private fun texts(view: View): List<String> = when {
        !view.isVisible -> emptyList()
        view is TextView -> listOf(view.text.toString()).filter { it.isNotBlank() }
        view is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun find(view: View, match: (View) -> Boolean): View? = when {
        match(view) -> view
        view is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { find(view.getChildAt(it), match) }
        else -> null
    }

    private fun remove(group: View): View {
        val label = ctx.getString(R.string.anki_word_remove_content_description)
        return find(group) { it.contentDescription?.toString() == label }!!
    }

    private fun modePill(controller: ActivityController<Host>, label: Int): View {
        val text = ctx.getString(label)
        val toggle = view(controller).findViewById<ViewGroup>(R.id.wordAnkiToolbarToggle)
        return find(toggle) { it is TextView && it.text.toString() == text }!!
    }

    private fun settle() {
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idle()
            runBlocking { HiddenWordsStore.loaded(ctx, SourceLangId.JA) }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** [settle] until [done], for a fill that runs off the main thread;
     *  bounded, so one that never lands fails the assertion after it. */
    private fun settleUntil(done: () -> Boolean) {
        repeat(40) {
            settle()
            if (done()) return
            Thread.sleep(25)
        }
    }

    private companion object {
        const val TAG = "word-anki-test-"
        const val SENTENCE = "一番うまく弾けた！"
        const val TRANSLATION = "I played it the best!"
        const val EDITED = "うまく弾けた。"
        const val TYPED = "I played it well."

        /** The one word the test's dictionary lists, a word no other
         *  test's editor opens, since its "More examples" stay in
         *  [TatoebaClient]'s cache for the life of the test JVM. */
        const val LISTED = "奏でる"
        const val LISTED_SENTENCE = "静かに奏でた。"
        val LISTED_ENTRY = DictionaryEntry(
            slug = LISTED, packId = 2L, isCommon = false, tags = emptyList(), jlpt = emptyList(),
            headwords = listOf(Headword(LISTED, "かなでる")),
            senses = listOf(Sense(listOf("to play (an instrument)"), listOf("verb"), emptyList(), emptyList(), emptyList())),
        )
    }
}
