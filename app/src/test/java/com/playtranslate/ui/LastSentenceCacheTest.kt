package com.playtranslate.ui

import com.playtranslate.language.AnnotatedSpan
import com.playtranslate.language.AnnotationGenerations
import com.playtranslate.language.SentenceAnnotation
import com.playtranslate.language.SourceLangId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Guards the Chinese-variant staleness fix. LastSentenceCache stores ALREADY-
 * LOCALIZED translation + gloss output keyed only by sentence text, so a target
 * or script-variant change (which keeps targetLang == "zh", firing no language-
 * code invalidation) must drop the cache or it serves the stale script when the
 * panel/sheet reopens for the same sentence. The target picker now calls clear()
 * on selection; this verifies clear() actually resets the stale-bearing fields.
 */
class LastSentenceCacheTest {

    @Before fun reset() = LastSentenceCache.clear()

    @Test fun `clear drops localized translation and word results`() {
        LastSentenceCache.setFromTranslationResult(
            original = "请用鼠标",
            translation = "請用滑鼠",                       // Traditional (TW) — already localized
            translationSource = "ml-kit",
            screenText = null,
            wordResults = mapOf("鼠标" to Triple("", "滑鼠", 0)),
            surfaceForms = emptyMap(),
            wordEnrichment = emptyMap(),
        )
        assertEquals("請用滑鼠", LastSentenceCache.translationFor("请用鼠标", null)?.text)
        assertNotNull(LastSentenceCache.wordResults)

        // What the picker now does on a target/variant change.
        LastSentenceCache.clear()

        assertNull(
            "stale translation must not survive a target/variant change",
            LastSentenceCache.translationFor("请用鼠标", null),
        )
        assertNull(LastSentenceCache.wordResults)
        assertNull(LastSentenceCache.surfaceForms)
        assertNull(LastSentenceCache.original)
    }

    // ── snapshotFor: the locked all-or-nothing read ──────────────────────

    @Test fun `snapshotFor returns the word maps only for the matching sentence`() {
        LastSentenceCache.setFromTranslationResult(
            original = "猫が好き",
            translation = "I like cats",
            translationSource = "test",
            screenText = null,
            wordResults = mapOf("猫" to Triple("ねこ", "cat", 3)),
            surfaceForms = mapOf("猫" to "猫"),
            wordEnrichment = mapOf("猫" to WordEnrichment(pitch = listOf(1))),
        )
        val snap = LastSentenceCache.snapshotFor("猫が好き")
        assertNotNull(snap)
        assertEquals("cat", snap!!.results.getValue("猫").second)
        assertEquals(listOf(1), snap.enrichment.getValue("猫").pitch)
        assertEquals("猫", snap.surfaces["猫"])

        assertNull("another sentence's words must not leak",
            LastSentenceCache.snapshotFor("犬が好き"))
    }

    @Test fun `snapshotFor is null when the sentence has no words yet`() {
        LastSentenceCache.setFromTranslationResult(
            original = "猫が好き",
            translation = "I like cats",
            translationSource = "test",
            screenText = null,
            wordResults = null,
            surfaceForms = null,
            wordEnrichment = null,
        )
        assertNull(LastSentenceCache.snapshotFor("猫が好き"))
    }

    @Test fun `stale-generation annotation is withheld, maps still serve`() {
        // Yomitan mutations bump the generation with no cache eviction; a
        // stored annotation from before the bump must fail toward
        // re-annotation (null → callers annotate fresh), never toward
        // rendering pre-import readings. The word maps keep serving — their
        // staleness is bounded by the words-lookup cache-miss refresh.
        val ann = SentenceAnnotation(
            text = "一泊", lang = SourceLangId.JA,
            importGeneration = AnnotationGenerations.current(),
            spans = listOf(AnnotatedSpan(0, 2, "一泊")),
        )
        LastSentenceCache.setFromTranslationResult(
            original = "一泊",
            translation = "one night",
            translationSource = null,
            screenText = null,
            wordResults = mapOf("一泊" to Triple("いっぱく", "stay", 0)),
            surfaceForms = emptyMap(),
            wordEnrichment = emptyMap(),
            annotation = ann,
        )
        assertEquals(ann, LastSentenceCache.snapshotFor("一泊")?.annotation)

        AnnotationGenerations.bump()

        val snapshot = LastSentenceCache.snapshotFor("一泊")
        assertNotNull("maps must still serve after a bump", snapshot)
        assertNull("stale annotation must be withheld", snapshot?.annotation)
    }

    // ── setTranslation: the translation-only write ───────────────────────
    // A result whose rows never settle (hidden Words card) still caches its
    // translation, so the drag lens's open-in-app is served from the cache.

    private fun cacheWithWords(sentence: String) = LastSentenceCache.setFromTranslationResult(
        original = sentence,
        translation = "old translation",
        translationSource = "old backend",
        screenText = null,
        wordResults = mapOf("猫" to Triple("ねこ", "cat", 3)),
        surfaceForms = mapOf("猫" to "猫"),
        wordEnrichment = mapOf("猫" to WordEnrichment(pitch = listOf(1))),
        annotation = annotationFor(sentence),
    )

    @Test fun `setTranslation for the cached sentence keeps its words`() {
        cacheWithWords("猫が好き")
        val results = LastSentenceCache.wordResults
        val surfaces = LastSentenceCache.surfaceForms
        val enrichment = LastSentenceCache.wordEnrichment
        val annotation = LastSentenceCache.sentenceAnnotation
        assertNotNull(annotation)

        LastSentenceCache.setTranslation("猫が好き", "I like cats", "new backend", null)

        assertEquals("猫が好き", LastSentenceCache.original)
        assertEquals(
            LastSentenceCache.TranslationOutcome("I like cats", "new backend"),
            LastSentenceCache.translationFor("猫が好き", null),
        )
        assertSame(results, LastSentenceCache.wordResults)
        assertSame(surfaces, LastSentenceCache.surfaceForms)
        assertSame(enrichment, LastSentenceCache.wordEnrichment)
        assertSame(annotation, LastSentenceCache.sentenceAnnotation)
    }

    @Test fun `setTranslation for another sentence clears the words`() {
        cacheWithWords("猫が好き")

        LastSentenceCache.setTranslation("犬が好き", "I like dogs", "backend", null)

        assertEquals("犬が好き", LastSentenceCache.original)
        assertEquals(
            LastSentenceCache.TranslationOutcome("I like dogs", "backend"),
            LastSentenceCache.translationFor("犬が好き", null),
        )
        assertNull("the other sentence's words must not survive", LastSentenceCache.wordResults)
        assertNull(LastSentenceCache.surfaceForms)
        assertNull(LastSentenceCache.wordEnrichment)
        assertNull(LastSentenceCache.sentenceAnnotation)
    }

    @Test fun `a translation-only write is a translation hit`() = runBlocking {
        LastSentenceCache.setTranslation("猫が好き", "I like cats", "backend", null)
        var translated = false
        val outcome = LastSentenceCache.awaitOrStartTranslation("猫が好き", null) {
            translated = true
            LastSentenceCache.TranslationOutcome("fresh", "fresh backend")
        }
        assertFalse("a cached translation must not hit the backend", translated)
        assertEquals(LastSentenceCache.TranslationOutcome("I like cats", "backend"), outcome)
    }

    @Test fun `snapshotFor follows the words a translation-only write kept`() {
        LastSentenceCache.setTranslation("犬が好き", "I like dogs", "backend", null)
        assertNull("a translation alone has no words to snapshot",
            LastSentenceCache.snapshotFor("犬が好き"))

        cacheWithWords("猫が好き")
        LastSentenceCache.setTranslation("猫が好き", "I like cats", "backend", null)
        val snap = LastSentenceCache.snapshotFor("猫が好き")
        assertNotNull("the kept words still snapshot", snap)
        assertEquals("cat", snap!!.results.getValue("猫").second)
    }

    // ── A translation is of a sentence within a screen text ─────────────
    // The same words cut from another screen, or translated alone, are
    // another translation: the cache serves one only to who asks for the
    // sentence within the screen text it was made within.

    private val screenA = "昨日のこと。猫が好き。"
    private val screenB = "名前\n猫が好き。また明日。"

    @Test fun `a translation is served only for the screen text it was made within`() {
        LastSentenceCache.setTranslation("猫が好き。", "I like cats (A)", "backend", screenA)

        assertEquals("I like cats (A)", LastSentenceCache.translationFor("猫が好き。", screenA)?.text)
        assertNull("the same words on another screen", LastSentenceCache.translationFor("猫が好き。", screenB))
        assertNull("the same words alone", LastSentenceCache.translationFor("猫が好き。", null))
        assertNull("another sentence", LastSentenceCache.translationFor("犬が好き。", screenA))
    }

    @Test fun `a translation made of the sentence alone is not one made within a screen`() {
        LastSentenceCache.setTranslation("猫が好き。", "I like cats", "backend", null)

        assertEquals("I like cats", LastSentenceCache.translationFor("猫が好き。", null)?.text)
        assertNull(LastSentenceCache.translationFor("猫が好き。", screenA))
    }

    @Test fun `a full result's translation is cached within the screen text the result says`() {
        LastSentenceCache.setFromTranslationResult(
            original = "猫が好き。", translation = "I like cats (A)", translationSource = "backend",
            screenText = screenA,
            wordResults = mapOf("猫" to Triple("ねこ", "cat", 3)),
            surfaceForms = emptyMap(), wordEnrichment = emptyMap(),
        )
        assertEquals("I like cats (A)", LastSentenceCache.translationFor("猫が好き。", screenA)?.text)
        assertNull(LastSentenceCache.translationFor("猫が好き。", null))
    }

    @Test fun `asking for the sentence within another screen text translates it again, and keeps its words`() = runBlocking {
        cacheWithWords("猫が好き") // its translation was made of the sentence alone
        val words = LastSentenceCache.wordResults
        val asked = AtomicInteger()

        val outcome = LastSentenceCache.awaitOrStartTranslation("猫が好き", screenA) {
            asked.incrementAndGet()
            LastSentenceCache.TranslationOutcome("in view of A", "backend")
        }

        assertEquals("a translation made alone is no hit", 1, asked.get())
        assertEquals("in view of A", outcome?.text)
        assertEquals("in view of A", LastSentenceCache.translationFor("猫が好き", screenA)?.text)
        assertNull("the one made alone gave up its place", LastSentenceCache.translationFor("猫が好き", null))
        assertSame("the words are the sentence's, whatever it is translated within", words, LastSentenceCache.wordResults)

        // The same ask again is a hit.
        LastSentenceCache.awaitOrStartTranslation("猫が好き", screenA) {
            asked.incrementAndGet()
            LastSentenceCache.TranslationOutcome("again", "backend")
        }
        assertEquals(1, asked.get())
    }

    @Test fun `an asker joins a translation in flight only for the same screen text`() = runBlocking {
        val gateA = CompletableDeferred<LastSentenceCache.TranslationOutcome>()
        val gateB = CompletableDeferred<LastSentenceCache.TranslationOutcome>()
        val startedA = AtomicInteger()
        val startedB = AtomicInteger()

        // Each ask runs up to its own await before the next line, so the
        // asks are in flight, in this order, while A's gate is still shut.
        // A plain async would not start until the first await below, after
        // A's gate had opened, and nothing would be in flight to join.
        fun askA() = async(start = CoroutineStart.UNDISPATCHED) {
            LastSentenceCache.awaitOrStartTranslation("猫が好き。", screenA) { startedA.incrementAndGet(); gateA.await() }
        }
        fun askB() = async(start = CoroutineStart.UNDISPATCHED) {
            LastSentenceCache.awaitOrStartTranslation("猫が好き。", screenB) { startedB.incrementAndGet(); gateB.await() }
        }

        val a1 = askA()
        val a2 = askA()
        val b = askB()
        // B's request took the pending slot; A's is left to finish for
        // those who await it, and its landing does not free B's slot.
        val b2 = askB()
        gateA.complete(LastSentenceCache.TranslationOutcome("in view of A", "backend"))
        assertEquals("in view of A", a1.await()?.text)
        assertEquals("in view of A", a2.await()?.text)
        val b3 = askB()
        gateB.complete(LastSentenceCache.TranslationOutcome("in view of B", "backend"))
        assertEquals("in view of B", b.await()?.text)
        assertEquals("in view of B", b2.await()?.text)
        assertEquals("in view of B", b3.await()?.text)

        assertEquals("one request for the sentence within A", 1, startedA.get())
        assertEquals("one request for the sentence within B", 1, startedB.get())
    }

    // ── One-tap supplied-payload freshness gate ──────────────────────────
    // A supplier's snapshot is trusted only while its annotation proves it
    // describes THIS sentence under the CURRENT import generation — the
    // adversarial-review bypass shape: settled rows captured pre-import,
    // one-tap sent post-import.

    private fun payload(annotation: SentenceAnnotation?) = LastSentenceCache.WordsPayload(
        results = mapOf("一泊" to Triple("いっぱく", "stay", 0)),
        surfaces = emptyMap(), enrichment = emptyMap(), annotation = annotation,
    )

    private fun annotationFor(text: String) = SentenceAnnotation(
        text = text, lang = SourceLangId.JA,
        importGeneration = AnnotationGenerations.current(),
        spans = listOf(AnnotatedSpan(0, text.length, text)),
    )

    @Test fun `supplied payload with current matching annotation is trusted`() {
        assertEquals(true, payload(annotationFor("一泊")).isTrustedFor("一泊"))
    }

    @Test fun `supplied payload without annotation is never trusted`() {
        assertEquals(false, payload(null).isTrustedFor("一泊"))
    }

    @Test fun `supplied payload for a different sentence is never trusted`() {
        assertEquals(false, payload(annotationFor("二泊")).isTrustedFor("一泊"))
    }

    @Test fun `a generation bump untrusts previously settled payloads`() {
        val p = payload(annotationFor("一泊"))
        assertEquals(true, p.isTrustedFor("一泊"))
        AnnotationGenerations.bump()
        assertEquals(false, p.isTrustedFor("一泊"))
    }
}
