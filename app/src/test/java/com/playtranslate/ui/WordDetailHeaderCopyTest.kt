package com.playtranslate.ui

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.language.PreloadResult
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageEngine
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.language.SourceLanguageProfiles
import com.playtranslate.language.TokenSpan
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.DictionaryResponse
import com.playtranslate.model.Headword
import com.playtranslate.model.Sense
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowToast
import org.robolectric.util.ReflectionHelpers
import java.util.concurrent.ConcurrentHashMap

/**
 * A long press on the word page's header as the page builds it: the real
 * [WordDetailBinder] bound on the page's layout in an Activity, over an
 * engine of the test's that lists a word with two readings and a kana word.
 *
 * Pins: a long press on the headword copies the word and one on a reading
 * under it copies that reading, each with the Copied toast, as a long press
 * on the Translation's text copies it; what is copied is the word or the
 * reading alone, where the text on show has its accent's numbers after it;
 * a reading's tap is still there; the headword copies the word the page was
 * opened on while its entry is out, and when there is none; and once an
 * entry is shown under another form than the one asked for, it copies the
 * form shown.
 */
@RunWith(RobolectricTestRunner::class)
class WordDetailHeaderCopyTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private companion object {
        fun entry(slug: String, id: Long, gloss: String, vararg headwords: Headword) = DictionaryEntry(
            slug = slug, packId = id, isCommon = false, tags = emptyList(), jlpt = emptyList(),
            headwords = headwords.toList(),
            senses = listOf(Sense(listOf(gloss), listOf("noun"), emptyList(), emptyList(), emptyList())),
        )

        /** Two readings of one spelling, each with an accent. */
        val TODAY = entry(
            "今日", 1L, "today",
            Headword("今日", "きょう", pitch = listOf(1)), Headword("今日", "こんにち", pitch = listOf(0)),
        )

        /** A kana word: no reading apart from itself, and its accent drawn
         *  on the title. */
        val CAT = entry("ねこ", 2L, "cat", Headword(null, "ねこ", pitch = listOf(1)))

        /** A verb, which the dictionary answers for its past form too. */
        val EAT = entry("食べる", 3L, "to eat", Headword("食べる", "たべる"))
    }

    /** The test's dictionary: 今日, ねこ, and 食べる, which 食べた finds
     *  too, and nothing else. */
    private class FakeEngine : SourceLanguageEngine {
        /** While set, every lookup waits for it. */
        @Volatile var hold: CompletableDeferred<Unit>? = null
        override val profile = SourceLanguageProfiles[SourceLangId.JA]
        override suspend fun preload(): PreloadResult = PreloadResult.Success
        override suspend fun tokenize(text: String): List<TokenSpan> = listOf(TokenSpan(text, text))
        override suspend fun lookup(word: String, reading: String?): DictionaryResponse? {
            hold?.await()
            val found = if (word == "食べた") EAT else listOf(TODAY, CAT, EAT).firstOrNull { it.slug == word }
            return found?.let { DictionaryResponse(listOf(it)) }
        }
        override fun close() {}
    }

    private class QuietUi : WordDetailBinder.Ui {
        var alive = true
        override val isAlive: Boolean get() = alive
        override fun sentenceContext(): SentenceContext? = null
        override fun wordLens(): WordLensHost? = null
        override fun openDictionaryWord(word: String, reading: String?, surface: String?, lookupForm: String, lookupReading: String?) {}
        override fun openWordDetail(word: String, reading: String?, surface: String?, lookupForm: String, lookupReading: String?) {}
        override fun openAnkiReview(args: WordDetailBinder.WordAnkiArgs) {}
        override fun openFieldMapping(result: AnkiSendResult.NeedsMapping, mode: CardMode, fallback: WordDetailBinder.WordAnkiArgs) {}
        override fun present(builder: OverlayAlert.Builder) {}
        override fun launchOneTap(
            send: suspend () -> Pair<AnkiSendResult, CardMode>,
            presentResult: (Pair<AnkiSendResult, CardMode>) -> Unit,
        ) {}
        override fun onAskNeedsLlm() {}
    }

    private val app: Context = ApplicationProvider.getApplicationContext()
    private lateinit var controller: ActivityController<Host>
    private lateinit var activity: Host
    private lateinit var root: View
    private lateinit var binder: WordDetailBinder
    private val ui = QuietUi()
    private val engine = FakeEngine()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private fun sp() = app.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)

    @Suppress("UNCHECKED_CAST")
    private val engines: ConcurrentHashMap<SourceLangId, SourceLanguageEngine>
        get() = ReflectionHelpers.getStaticField(SourceLanguageEngines::class.java, "cache")

    @Before fun setUp() {
        sp().edit().clear().commit()
        Prefs(app).sourceLang = "ja"
        Prefs(app).setTarget("en")
        engines[SourceLangId.JA] = engine
        controller = Robolectric.buildActivity(Host::class.java).setup()
        activity = controller.get()
    }

    @After fun tearDown() {
        ui.alive = false
        engine.hold?.complete(Unit)
        if (::binder.isInitialized) binder.release()
        scope.cancel()
        controller.pause().stop().destroy()
        idle()
        SourceLanguageEngines.release(SourceLangId.JA)
        sp().edit().clear().commit()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun awaitUntil(what: String, done: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (true) {
            idle()
            if (done()) return
            check(System.currentTimeMillis() < deadline) { "never: $what" }
            Thread.sleep(5)
        }
    }

    private val content: LinearLayout get() = root.findViewById(R.id.detailContent)
    private val headword: TextView get() = root.findViewById(R.id.tvDetailHeadword)

    private fun all(v: View): List<View> =
        listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } }.orEmpty())

    /** The page of [word], bound and no further: its lookup may be out. */
    private fun bind(word: String) {
        root = LayoutInflater.from(activity).inflate(R.layout.bottom_sheet_word_detail, null)
        activity.setContentView(root)
        binder = WordDetailBinder(activity, scope, ui)
        binder.bind(root, WordDetailBinder.Args(word = word, reading = null, surface = null, screenshotPath = null))
    }

    /** The page of [word], its lookup answered: the spinner that stands in
     *  the body for the lookup, a child of the content itself, is gone. */
    private fun open(word: String) {
        bind(word)
        awaitUntil("the lookup of $word is answered") {
            (0 until content.childCount).none { content.getChildAt(it) is ProgressBar }
        }
    }

    /** The view of the reading that reads [kana], whatever follows it. */
    private fun reading(kana: String): TextView =
        all(content).filterIsInstance<TextView>().single { it.text.toString().substringBefore(' ') == kana }

    private fun clip(): String? =
        app.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()

    private val copied get() = activity.getString(R.string.toast_copied)

    // Mutations: the headword takes no long press; a reading's copies the
    // word, or the other reading; either copies the text it shows.
    @Test fun `a long press on the headword copies the word, and one on a reading copies that reading alone`() {
        open("今日")
        assertEquals("precondition: the readings show their accents' numbers", "きょう [1]", reading("きょう").text.toString())

        assertTrue("the long press is taken", headword.performLongClick())
        assertEquals("今日", clip())
        assertEquals(copied, ShadowToast.getTextOfLatestToast())

        assertTrue(reading("こんにち").performLongClick())
        assertEquals("こんにち", clip())
        assertTrue(reading("きょう").performLongClick())
        assertEquals("きょう", clip())
        assertEquals(3, ShadowToast.shownToastCount())
        assertTrue("a reading's tap, which speaks it, is still its own", reading("きょう").hasOnClickListeners())
    }

    // Mutation: the copy read from the title's text.
    @Test fun `a kana word's title copies the word without the accent's numbers it shows`() {
        open("ねこ")
        assertEquals("precondition: the title carries the accent", "ねこ [1]", headword.text.toString())

        assertTrue(headword.performLongClick())

        assertEquals("ねこ", clip())
        assertEquals(copied, ShadowToast.getTextOfLatestToast())
    }

    // Mutation: the title copies only once an entry has named its headword.
    @Test fun `the headword copies the word the page was opened on while its entry is out, and when there is none`() {
        engine.hold = CompletableDeferred()
        bind("今日")
        idle()
        assertTrue("while the lookup is out", headword.performLongClick())
        assertEquals("今日", clip())

        binder.release()
        engine.hold = null
        open("犬")
        assertTrue("a word with no entry", headword.performLongClick())
        assertEquals("犬", clip())
        assertEquals(2, ShadowToast.shownToastCount())
    }

    // Mutation: the title goes on copying the word the page was opened on
    // once its entry has put another in its place.
    @Test fun `once the entry's own form is the title, that form is what the headword copies`() {
        open("食べた")
        assertEquals("precondition: the title is the entry's form, not the one asked for", "食べる", headword.text.toString())

        assertTrue(headword.performLongClick())

        assertEquals("食べる", clip())
        assertEquals(copied, ShadowToast.getTextOfLatestToast())
    }
}
