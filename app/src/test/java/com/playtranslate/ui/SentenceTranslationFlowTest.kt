package com.playtranslate.ui

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import com.playtranslate.ask.AskQuestion
import com.playtranslate.ask.AskSentence
import com.playtranslate.ask.AskState
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageProfiles
import com.playtranslate.model.PendingTranslation
import com.playtranslate.model.TextSegments
import com.playtranslate.model.TranslationResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * Pins [SentenceTranslationFlow], the one owner of "translate a looked-up
 * sentence into the results VM" (MainActivity's drag sentence, the results
 * activity's sentence mode, the workspace's Sentence tab): a cached
 * translation binds Ready with no backend call; a hidden translation
 * section lands a deferred Ready (pending carrying the lookup-time
 * eligibility snapshot) with no backend call; otherwise the placeholder,
 * then the outcome with the by-key History attach under the pair captured
 * before the call; a backend failure or a missing backend lands "—" on the
 * bound result; a newer show() drops the older call's outcome (generation,
 * not cancellation); completeDeferred runs a sentence-shaped pending once
 * (a repeat call while in flight is one batch), lands it identity-guarded
 * with the pending's eligibility, refuses a capture-shaped pending, and
 * keeps a pending without a backend; a History row tap attaches to the
 * exact row only when the pair matches. A superseded outcome still
 * attaches to its own sentence's row (only its display is dropped). The
 * recording opt-ins are snapshotted at lookup time on the visible path too:
 * a feature enabled while the call is in flight does not record that
 * lookup.
 */
@RunWith(RobolectricTestRunner::class)
class SentenceTranslationFlowTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val prefs get() = Prefs(ctx)
    private val sourceCode get() = SourceLanguageProfiles[prefs.sourceLangId].translationCode

    private class FakeBackend : SentenceTranslationFlow.Backend {
        /** Each translate() awaits the next gate; a gate completed ahead of
         *  time returns immediately. */
        val gates = ArrayDeque<CompletableDeferred<SentenceTranslationFlow.Outcome>>()
        val calls = mutableListOf<String>()
        /** The pair each call was asked to translate under. */
        val pairs = mutableListOf<Pair<SourceLangId, String>>()
        /** The screen text each call was handed, null with none. */
        val screenTexts = mutableListOf<String?>()
        val lookups = mutableListOf<List<Any?>>()
        val rows = mutableListOf<List<Any?>>()

        fun gate(): CompletableDeferred<SentenceTranslationFlow.Outcome> =
            CompletableDeferred<SentenceTranslationFlow.Outcome>().also { gates.addLast(it) }

        fun ready(text: String, note: String? = null, backend: String? = "DeepL") =
            gate().also { it.complete(SentenceTranslationFlow.Outcome(text, note, backend)) }

        override suspend fun translate(
            text: String, sourceLangId: SourceLangId, targetLang: String, screenText: String?,
        ): SentenceTranslationFlow.Outcome {
            calls += text
            pairs += sourceLangId to targetLang
            screenTexts += screenText
            val g = gates.removeFirstOrNull() ?: error("no gate queued for '$text'")
            return g.await()
        }

        override fun attachLookup(
            source: String, translation: String, sourceLangId: com.playtranslate.language.SourceLangId, targetLang: String,
            backendDisplayName: String?, historyEligible: Boolean, contextEligible: Boolean,
        ) {
            lookups += listOf(source, translation, com.playtranslate.language.SourceLanguageProfiles[sourceLangId].translationCode, targetLang, backendDisplayName, historyEligible, contextEligible)
        }

        override fun attachHistoryRow(
            rowId: Long, source: String, translation: String, sourceLangId: com.playtranslate.language.SourceLangId, targetLang: String,
            backendDisplayName: String?, contextEligible: Boolean,
        ) {
            rows += listOf(rowId, source, translation, com.playtranslate.language.SourceLanguageProfiles[sourceLangId].translationCode, targetLang, backendDisplayName, contextEligible)
        }
    }

    private lateinit var scope: CoroutineScope
    private lateinit var vm: TranslationResultViewModel

    @Before
    fun setUp() {
        clearPrefs()
        prefs.setTarget("en")
        prefs.hideTranslationSection = false
        // Both recording opt-ins ON unless a cell says otherwise: the attach
        // cells assert the lookup-time snapshot rides through as true.
        prefs.translationHistoryEnabled = true
        prefs.llmContextEnabled = true
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        vm = TranslationResultViewModel(scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        idle()
        clearPrefs()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun flow(
        backend: SentenceTranslationFlow.Backend?,
        historyRow: SentenceTranslationFlow.HistoryRow? = null,
    ) = SentenceTranslationFlow(ctx, vm, scope, backend = { backend }, historyRow = historyRow)

    private fun ready(): TranslationResult = (vm.result.value as ResultState.Ready).result

    @Test
    fun `cached translation binds Ready with no backend call`() {
        val b = FakeBackend()
        flow(b).show("こんにちは", "/shot.jpg", null, SentenceTranslationFlow.Cached("Hello", "Lens"))
        idle()
        val r = ready()
        assertEquals("Hello", r.translatedText)
        assertEquals("Lens", r.backendDisplayName)
        assertEquals("/shot.jpg", r.screenshotPath)
        assertNull(r.pendingTranslation)
        assertTrue(b.calls.isEmpty())
    }

    @Test
    fun `hidden translation section defers with the lookup-time eligibility snapshot`() {
        prefs.hideTranslationSection = true
        prefs.translationHistoryEnabled = true
        prefs.llmContextEnabled = false
        val b = FakeBackend()
        flow(b).show("こんにちは", null, null)
        idle()
        val r = ready()
        assertEquals("", r.translatedText)
        val p = r.pendingTranslation
        assertNotNull(p)
        assertEquals(listOf("こんにちは"), p!!.groupTexts)
        assertEquals("en", p.targetLang)
        assertFalse(p.isCapture)
        assertTrue(p.historyEligible)
        assertFalse(p.contextEligible)
        assertTrue("no backend call while deferred", b.calls.isEmpty())
    }

    @Test
    fun `placeholder then outcome with the by-key attach under the captured pair`() {
        val b = FakeBackend()
        val gate = b.gate()
        flow(b).show("こんにちは", null, null)
        assertTrue(vm.result.value is ResultState.Translating)
        assertEquals(listOf("こんにちは"), b.calls)
        // ONE pair snapshot: a target change mid-flight relabels neither the
        // backend call, nor the attach, nor the displayed result's context.
        val capturedSource = sourceCode
        val capturedSourceId = prefs.sourceLangId
        prefs.setTarget("de")
        gate.complete(SentenceTranslationFlow.Outcome("Hello", "note", "DeepL"))
        idle()
        val r = ready()
        assertEquals("Hello", r.translatedText)
        assertEquals("note", r.note)
        assertEquals("DeepL", r.backendDisplayName)
        assertEquals(listOf(capturedSourceId to "en"), b.pairs)
        assertEquals(listOf(listOf<Any?>("こんにちは", "Hello", capturedSource, "en", "DeepL", true, true)), b.lookups)
        assertEquals("the result claims the pair it was translated under", "en", r.langContext.targetLang)
        assertEquals(capturedSourceId, r.langContext.sourceLangId)
    }

    @Test
    fun `completeDeferred runs and attaches under the pending's pair, not the reveal-time prefs`() {
        prefs.hideTranslationSection = true
        val b = FakeBackend()
        val f = flow(b)
        f.show("こんにちは", null, null)
        idle()
        val deferred = ready()
        val lookupSourceId = deferred.langContext.sourceLangId
        val lookupSource = SourceLanguageProfiles[lookupSourceId].translationCode
        // Both sides of the pair change between the deferral and the reveal.
        prefs.setTarget("de")
        prefs.sourceLang = SourceLangId.entries.first { it != lookupSourceId }.code
        prefs.hideTranslationSection = false
        val gate = b.gate()
        assertTrue(f.completeDeferred())
        assertEquals(listOf(lookupSourceId to "en"), b.pairs)
        gate.complete(SentenceTranslationFlow.Outcome("Hello", null, "DeepL"))
        idle()
        val r = ready()
        assertEquals("Hello", r.translatedText)
        assertNull(r.pendingTranslation)
        assertEquals("the attach records under the lookup-time pair", listOf(lookupSource, "en"),
            b.lookups.single().let { listOf(it[2], it[3]) })
        assertEquals("the result keeps the context it was translated under", "en", r.langContext.targetLang)
        assertEquals(lookupSourceId, r.langContext.sourceLangId)
    }

    @Test
    fun `the visible path attaches under the lookup-time opt-ins, not the completion-time prefs`() {
        prefs.translationHistoryEnabled = false
        prefs.llmContextEnabled = false
        val b = FakeBackend()
        val gate = b.gate()
        flow(b).show("こんにちは", null, null)
        // Both features enabled while the (slow, online) call is in flight.
        prefs.translationHistoryEnabled = true
        prefs.llmContextEnabled = true
        gate.complete(SentenceTranslationFlow.Outcome("Hello", null, "DeepL"))
        idle()
        assertEquals("Hello", ready().translatedText)
        assertEquals(listOf(false, false), b.lookups.single().let { listOf(it[5], it[6]) })

        // And the other way round: opted in at lookup, the flags ride as true
        // (the recorder ANDs them with the prefs at attach time).
        val b2 = FakeBackend()
        b2.ready("Hallo")
        flow(b2).show("こんばんは", null, null)
        idle()
        assertEquals(listOf(true, true), b2.lookups.single().let { listOf(it[5], it[6]) })
    }

    @Test
    fun `backend failure lands the failed marker instead of a stuck placeholder`() {
        val b = FakeBackend()
        val gate = b.gate()
        flow(b).show("こんにちは", null, null)
        gate.completeExceptionally(IllegalStateException("boom"))
        idle()
        assertEquals(SentenceTranslationFlow.FAILED_TRANSLATION, ready().translatedText)
        assertTrue(b.lookups.isEmpty())
    }

    @Test
    fun `no backend lands the failed marker`() {
        flow(null).show("こんにちは", null, null)
        idle()
        assertEquals(SentenceTranslationFlow.FAILED_TRANSLATION, ready().translatedText)
    }

    @Test
    fun `a newer show drops the older outcome`() {
        val b = FakeBackend()
        val first = b.gate()
        val second = b.gate()
        val f = flow(b)
        f.show("一", null, null)
        f.show("二", null, null)
        first.complete(SentenceTranslationFlow.Outcome("one", null, null))
        idle()
        assertEquals("二", (vm.result.value as ResultState.Translating).originalText)
        second.complete(SentenceTranslationFlow.Outcome("two", null, null))
        idle()
        assertEquals("two", ready().translatedText)
        assertEquals("二", ready().originalText)
        // Only the DISPLAY is dropped: each outcome still attaches to its
        // own sentence's History row (the attach is keyed by the sentence).
        assertEquals(listOf("一", "二"), b.lookups.map { it[0] })
    }

    @Test
    fun `completeDeferred runs a sentence-shaped pending once and lands it`() {
        prefs.hideTranslationSection = true
        prefs.translationHistoryEnabled = false
        prefs.llmContextEnabled = true
        val b = FakeBackend()
        val f = flow(b)
        f.show("こんにちは", null, null)
        idle()
        val pending = ready().pendingTranslation!!
        val gate = b.gate()
        assertTrue(f.completeDeferred())
        // A repeat trigger for the same pending while in flight is one batch.
        assertTrue(f.completeDeferred())
        assertEquals(listOf("こんにちは"), b.calls)
        gate.complete(SentenceTranslationFlow.Outcome("Hello", null, "DeepL"))
        idle()
        val r = ready()
        assertEquals("Hello", r.translatedText)
        assertNull(r.pendingTranslation)
        // The attach honors the pending's LOOKUP-time snapshot, not prefs.
        assertEquals(listOf(false, true), b.lookups.single().let { listOf(it[5], it[6]) })
        assertEquals(pending.groupTexts, listOf("こんにちは"))
    }

    @Test
    fun `completeDeferred refuses a capture-shaped pending and keeps a backend-less one`() {
        val b = FakeBackend()
        val f = flow(b)
        val capture = PendingTranslation(listOf("x"), SourceLangId.JA, "en", isCapture = true)
        vm.displayResult(
            TranslationResult(
                originalText = "x", segments = TextSegments.ofText("x"), translatedText = "",
                timestamp = "", pendingTranslation = capture, langContext = prefs.langContext(),
            ),
            ctx,
        )
        assertFalse(f.completeDeferred())
        assertTrue(b.calls.isEmpty())

        prefs.hideTranslationSection = true
        flow(null).apply {
            show("こんにちは", null, null)
            idle()
            assertTrue("sentence-shaped: handled by keeping the pending", completeDeferred())
        }
        assertNotNull(ready().pendingTranslation)
    }

    @Test
    fun `completeDeferred failure lands the marker on the still-current pending only`() {
        prefs.hideTranslationSection = true
        val b = FakeBackend()
        val f = flow(b)
        f.show("こんにちは", null, null)
        idle()
        val gate = b.gate()
        f.completeDeferred()
        gate.completeExceptionally(IllegalStateException("boom"))
        idle()
        val r = ready()
        assertEquals(SentenceTranslationFlow.FAILED_TRANSLATION, r.translatedText)
        assertNull(r.pendingTranslation)
    }

    @Test
    fun `history row attaches to the exact row only when the pair matches`() {
        val b = FakeBackend()
        b.ready("Hello")
        flow(b, SentenceTranslationFlow.HistoryRow(42L, sourceCode, null, "en")).show("こんにちは", null, null)
        idle()
        assertEquals(listOf(42L, "こんにちは", "Hello", sourceCode, "en", "DeepL", true), b.rows.single())
        assertTrue(b.lookups.isEmpty())

        val b2 = FakeBackend()
        b2.ready("Hallo")
        flow(b2, SentenceTranslationFlow.HistoryRow(42L, sourceCode, null, "de")).show("こんにちは", null, null)
        idle()
        assertTrue("cross-pair result stays display-only", b2.rows.isEmpty())
        assertTrue(b2.lookups.isEmpty())
        assertEquals("Hallo", ready().translatedText)
    }

    /** The two Chinese variants share the pair code: a row stored under one
     *  must not take a translation made under the other, while a v1 row (no
     *  exact language stored) still attaches by the pair (Codex adversarial,
     *  2026-10-06). */
    @Test
    fun `history row stored under the other Chinese variant stays display-only`() {
        prefs.sourceLang = SourceLangId.ZH_HANT.code
        val b = FakeBackend()
        b.ready("Hello")
        flow(b, SentenceTranslationFlow.HistoryRow(42L, "zh", SourceLangId.ZH, "en")).show("這是一個句子", null, null)
        idle()
        assertTrue("the Simplified row keeps its translation slot", b.rows.isEmpty())
        assertTrue(b.lookups.isEmpty())
        assertEquals("Hello", ready().translatedText)

        val b2 = FakeBackend()
        b2.ready("Hello")
        flow(b2, SentenceTranslationFlow.HistoryRow(42L, "zh", null, "en")).show("這是一個句子", null, null)
        idle()
        assertEquals(1, b2.rows.size)
    }

    private fun clearPrefs() {
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    // ── The screen text a sentence was cut from ──────────────────────────

    private val screen = "名前\n昨日のこと。こんにちは。また明日。"

    @Test
    fun `a sentence shown with its screen text is translated within it and its result carries it`() {
        val b = FakeBackend()
        b.ready("Hello")
        flow(b).show("こんにちは。", null, screen)
        idle()
        assertEquals(listOf<String?>(screen), b.screenTexts)
        assertEquals(screen, ready().screenText)
    }

    @Test
    fun `a sentence's translation is cached as made within its screen text`() {
        // The lens seeds a card and a page from the one-sentence cache only
        // with a translation made within the same screen text
        // ([LastSentenceCache.translationFor]); the result's write says
        // which it was.
        LastSentenceCache.clear()
        val b = FakeBackend()
        b.ready("Hello")
        flow(b).show("こんにちは。", null, screen)
        idle()
        assertEquals("Hello", LastSentenceCache.translationFor("こんにちは。", screen)?.text)
        assertNull("not a translation of the sentence alone", LastSentenceCache.translationFor("こんにちは。", null))
    }

    @Test
    fun `a sentence shown with no screen text is translated alone and its result carries none`() {
        // A History row, a sentence that was all its screen held: whatever
        // the same words were once shown with.
        val b = FakeBackend()
        b.ready("Hello")
        b.ready("Hello")
        val f = flow(b)
        f.show("こんにちは。", null, screen)
        idle()
        f.show("こんにちは。", null, null)
        idle()
        assertEquals(listOf(screen, null), b.screenTexts)
        assertNull(ready().screenText)
    }

    @Test
    fun `a translation the opener already holds still leaves the screen text on the result`() {
        // Not translated here, but a service picked for the result and a
        // card made from it read the result's.
        val b = FakeBackend()
        flow(b).show("こんにちは。", null, screen, SentenceTranslationFlow.Cached("Hello", "Lens"))
        idle()
        assertTrue(b.calls.isEmpty())
        assertEquals(screen, ready().screenText)
    }

    @Test
    fun `a deferred sentence keeps its screen text for the completion`() {
        prefs.hideTranslationSection = true
        val b = FakeBackend()
        val f = flow(b)
        f.show("こんにちは。", null, screen)
        idle()
        assertTrue("deferred: nothing translated yet", b.calls.isEmpty())
        assertEquals(screen, ready().screenText)

        b.ready("Hello")
        assertTrue(f.completeDeferred())
        idle()
        assertEquals(listOf<String?>(screen), b.screenTexts)
        assertEquals("Hello", ready().translatedText)
        assertEquals("a landed completion keeps the result's screen text", screen, ready().screenText)
    }

    @Test
    fun `an edit of the result's source drops its screen text`() {
        val b = FakeBackend()
        b.ready("Hello")
        flow(b).show("こんにちは。", null, screen)
        idle()
        vm.updateOriginalText("こんばんは。", ctx)
        idle()
        assertNull(ready().screenText)
    }

    // ── The Ask answer the opener already holds ──────────────────────────

    private fun carried(shelved: Boolean = false) = CarriedAnswer(
        AskState.Answered(AskQuestion.Custom("Why は?"), "It marks the topic.", "Test LLM"), shelved,
    )

    /** The sentence the page's render binds the Ask session to for the
     *  result on show ([TranslationResultContent.render]): a session about
     *  this very sentence keeps its answer through that render, and one
     *  about anything else loses it. */
    private fun sentenceOnShow(): AskSentence = ready().let { askSentence(it.originalText, it.langContext) }

    private fun assertOnShowWith(answer: CarriedAnswer, how: String) {
        assertEquals("$how: the session holds the answer as it was left", answer, vm.ask.carried())
        assertEquals("$how: about the sentence the render binds", sentenceOnShow(), vm.ask.sentence)
    }

    // The three ways a sentence goes on show. Mutations: the answer is not
    // handed to the model's session; the shelving is dropped; the session
    // is given the answer about the text under another pair than the
    // result's (the Chinese target, whose answers are keyed by script).
    @Test
    fun `a sentence shown with the opener's Ask answer has it in the session, about the result's own sentence`() {
        val cached = FakeBackend()
        flow(cached).show("こんにちは", null, null, SentenceTranslationFlow.Cached("Hello", "Lens"), carried())
        idle()
        assertOnShowWith(carried(), "a translation the opener holds")

        prefs.hideTranslationSection = true
        flow(FakeBackend()).show("こんばんは", null, null, asked = carried(shelved = true))
        idle()
        assertNotNull("precondition: deferred", ready().pendingTranslation)
        assertOnShowWith(carried(shelved = true), "a hidden translation")
        prefs.hideTranslationSection = false

        val b = FakeBackend()
        val gate = b.gate()
        flow(b).show("さようなら", null, null, asked = carried())
        assertTrue("precondition: still translating", vm.result.value is ResultState.Translating)
        assertEquals(
            "over the placeholder, about the sentence its render binds",
            askSentence("さようなら", prefs.langContext()), vm.ask.sentence,
        )
        assertEquals(carried(), vm.ask.carried())
        gate.complete(SentenceTranslationFlow.Outcome("Goodbye", null, "DeepL"))
        idle()
        assertOnShowWith(carried(), "a translation that lands")

        prefs.setTarget("zh", com.playtranslate.language.ChineseScriptVariant.TRADITIONAL)
        flow(FakeBackend()).show("おはよう", null, null, SentenceTranslationFlow.Cached("早安", "Lens"), carried())
        idle()
        assertOnShowWith(carried(), "a Chinese target")
    }

    // The service connecting again shows the sentence again while it is on
    // show, with no answer to hand over. Mutations: a show with none ends
    // the question in hand; it leaves a session with nothing asked bound
    // to the sentence.
    @Test
    fun `a sentence shown with no answer leaves the session as it is`() {
        val f = flow(FakeBackend())
        f.show("こんにちは", null, null, SentenceTranslationFlow.Cached("Hello", "Lens"))
        idle()
        assertNull("nothing bound by the flow itself", vm.ask.sentence)
        assertEquals(AskState.Idle, vm.ask.state.value)

        f.show("こんにちは", null, null, SentenceTranslationFlow.Cached("Hello", "Lens"), carried(shelved = true))
        idle()
        f.show("こんにちは", null, null, SentenceTranslationFlow.Cached("Hello", "Lens"))
        idle()
        assertOnShowWith(carried(shelved = true), "shown again")
    }
}
