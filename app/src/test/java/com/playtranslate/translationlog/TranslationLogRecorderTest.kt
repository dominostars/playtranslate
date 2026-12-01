package com.playtranslate.translationlog

import android.content.Context
import android.graphics.Rect
import com.playtranslate.language.SourceLangId
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Pins the recorder's decision→sink mapping and the two-feature
 * independence contract: Append inserts (history) / pushes (ring);
 * Replace updates the SAME row (awaiting the async insert's id) and
 * replaces in the ring; Suppress touches nothing; both-prefs-off is a
 * no-op; a language switch recreates the gate and clears the ring.
 * Uses a fake sink + Unconfined scope so async paths run synchronously.
 */
@RunWith(RobolectricTestRunner::class)
class TranslationLogRecorderTest {

    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val box = Rect(100, 800, 1800, 1000)

    private class FakeSink : TranslationLogRecorder.HistorySink {
        data class Row(
            var sourceText: String,
            var translation: String?,
            val provenance: String,
            val sessionId: String,
            var normKey: String,
            val sourceLang: String,
            val sourceLangId: SourceLangId,
            val targetLang: String,
            var backend: String? = null,
        )

        val rows = LinkedHashMap<Long, Row>()
        private var nextId = 1L

        override suspend fun insert(
            atMs: Long, sourceText: String, translation: String?, sourceLang: String,
            sourceLangId: SourceLangId, targetLang: String, provenance: String, sessionId: String,
            normKey: String, rect: Rect?, backendDisplayName: String?,
        ): Long {
            val id = nextId++
            rows[id] = Row(
                sourceText, translation, provenance, sessionId, normKey,
                sourceLang, sourceLangId, targetLang, backendDisplayName,
            )
            return id
        }

        override suspend fun update(rowId: Long, sourceText: String, translation: String?, normKey: String) {
            val row = rows.getValue(rowId)
            row.sourceText = sourceText
            row.translation = translation
            row.normKey = normKey
        }

        override suspend fun attachByKey(
            normKey: String, translation: String,
            sourceLang: String, sourceLangId: SourceLangId, targetLang: String, backendDisplayName: String?,
        ): Int {
            // Mirrors the store's match: pair code, exact language, target.
            val target = rows.entries.lastOrNull {
                it.value.normKey == normKey && it.value.translation.isNullOrEmpty() &&
                    it.value.sourceLang == sourceLang && it.value.sourceLangId == sourceLangId &&
                    it.value.targetLang == targetLang
            } ?: return 0
            target.value.translation = translation
            return 1
        }

        override suspend fun attachById(rowId: Long, translation: String, backendDisplayName: String?) {
            rows.getValue(rowId).apply {
                this.translation = translation
                if (backendDisplayName != null) backend = backendDisplayName
            }
        }

        override suspend fun attachCaptureTranslation(
            sessionId: String, normKey: String, translation: String,
            sourceLang: String, targetLang: String, backendDisplayName: String?,
        ): TranslationHistoryStore.CaptureAttachOutcome {
            // Mirror of the store's session-scoped, ATTACH-ONLY decision.
            val match = rows.entries.lastOrNull {
                it.value.sessionId == sessionId && it.value.normKey == normKey &&
                    it.value.sourceLang == sourceLang && it.value.targetLang == targetLang
            } ?: return TranslationHistoryStore.CaptureAttachOutcome.NONE
            return if (match.value.translation.isNullOrEmpty()) {
                match.value.translation = translation
                if (backendDisplayName != null) match.value.backend = backendDisplayName
                TranslationHistoryStore.CaptureAttachOutcome.ATTACHED
            } else {
                TranslationHistoryStore.CaptureAttachOutcome.ALREADY
            }
        }
    }

    private lateinit var sink: FakeSink
    private lateinit var recorder: TranslationLogRecorder

    @Before
    fun setUp() {
        Prefs(ctx).translationHistoryEnabled = true
        Prefs(ctx).llmContextEnabled = true
        // The active pair: the context ring admits a late translation only
        // while its pair is still this one.
        Prefs(ctx).sourceLang = "ja"
        Prefs(ctx).setTarget("en")
        sink = FakeSink()
        recorder = TranslationLogRecorder(
            ctx, sink, CoroutineScope(Dispatchers.Unconfined),
        )
    }

    @Test
    fun appendInsertsRowAndPushesContextPair() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello, everyone.", box, SourceLangId.JA, "en")
        assertEquals(1, sink.rows.size)
        val row = sink.rows.getValue(1L)
        assertEquals("こんにちは、世界のみなさん。", row.sourceText)
        assertEquals(TranslationHistoryStore.PROVENANCE_AUTO, row.provenance)
        val block = recorder.contextBlockFor("ja", "en")
        assertTrue(block.contains("こんにちは、世界のみなさん。 → Hello, everyone."))
        assertTrue(block.endsWith("\n\n"))
    }

    @Test
    fun aRecentLineTheCallsScreenTextHoldsIsLeftOutOfTheBlock() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello, everyone.", box, SourceLangId.JA, "en")
        assertTrue(recorder.contextBlockFor("ja", "en").isNotEmpty())
        // The line as one group of a screen, among others. Compared as the
        // lines' own keys are, so the line break and the spacing around it
        // do not hide it.
        assertEquals(
            "",
            recorder.contextBlockFor("ja", "en", screenText = "アリス\nこんにちは、世界のみなさん。 それから？"),
        )
        // Another screen's text holds nothing of it.
        assertTrue(recorder.contextBlockFor("ja", "en", screenText = "別の画面の文章です。").isNotEmpty())
    }

    @Test
    fun theSourceLinesFollowTheSameSwitchAndTheSameScreenSkipAsTheBlock() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello, everyone.", box, SourceLangId.JA, "en")
        assertEquals(listOf("こんにちは、世界のみなさん。"), recorder.recentSourceLinesFor("ja", "en"))
        // On the call's screen: left out, as the block leaves it out.
        assertEquals(
            emptyList<String>(),
            recorder.recentSourceLinesFor("ja", "en", screenText = "アリス\nこんにちは、世界のみなさん。 それから？"),
        )
        // The switch off: none, with the line still in the ring.
        Prefs(ctx).llmContextEnabled = false
        assertEquals(emptyList<String>(), recorder.recentSourceLinesFor("ja", "en"))
        assertEquals("", recorder.contextBlockFor("ja", "en"))
        Prefs(ctx).llmContextEnabled = true
        assertEquals(listOf("こんにちは、世界のみなさん。"), recorder.recentSourceLinesFor("ja", "en"))
    }

    @Test
    fun replaceUpdatesTheSameRowAndTheRing() {
        recorder.onShown("こんにちは、世界", "Hello, world", box, SourceLangId.JA, "en")
        recorder.onShown("こんにちは、世界のみなさん。", "Hello, everyone in the world.", box, SourceLangId.JA, "en")
        // Typewriter growth: still ONE row, holding the fullest read.
        assertEquals(1, sink.rows.size)
        assertEquals("こんにちは、世界のみなさん。", sink.rows.getValue(1L).sourceText)
        val block = recorder.contextBlockFor("ja", "en")
        assertTrue(block.contains("Hello, everyone in the world."))
        assertTrue(!block.contains("Hello, world\n"))
    }

    @Test
    fun suppressedCommitsTouchNothing() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en") // dup
        recorder.onShown("12:41", "12:41", box, SourceLangId.JA, "en") // noise
        assertEquals(1, sink.rows.size)
    }

    @Test
    fun bothPrefsOffIsANoOp() {
        Prefs(ctx).translationHistoryEnabled = false
        Prefs(ctx).llmContextEnabled = false
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(0, sink.rows.size)
        assertEquals("", recorder.contextBlockFor("ja", "en"))
    }

    @Test
    fun historyOffContextOnStillFeedsTheRing() {
        Prefs(ctx).translationHistoryEnabled = false
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(0, sink.rows.size)
        assertTrue(recorder.contextBlockFor("ja", "en").isNotEmpty())
    }

    @Test
    fun targetSwitchStartsFreshState_reReadLineRecordsUnderNewPair() {
        // Codex regression: target-blind session state let a re-read line
        // die as an old-target duplicate and let a typewriter supersession
        // update the old-pair row with a new-pair translation.
        recorder.onShown("こんにちは、世界", "Hello, world", box, SourceLangId.JA, "en")
        recorder.onShown("こんにちは、世界", "Bonjour le monde", box, SourceLangId.JA, "fr")
        // New pair ⇒ new row, not a duplicate of the (ja,en) entry.
        assertEquals(2, sink.rows.size)
        assertEquals("en", sink.rows.getValue(1L).targetLang)
        assertEquals("fr", sink.rows.getValue(2L).targetLang)
        assertTrue(sink.rows.getValue(1L).sessionId != sink.rows.getValue(2L).sessionId)
        // Old-pair context cleared; new pair present.
        assertEquals("", recorder.contextBlockFor("ja", "en"))
        assertTrue(recorder.contextBlockFor("ja", "fr").contains("Bonjour"))
    }

    @Test
    fun typewriterGrowthNeverSupersedesAcrossATargetSwitch() {
        recorder.onShown("こんにちは、世界", "Hello, world", box, SourceLangId.JA, "en")
        // The grown read arrives under a NEW target: must append its own
        // row — the (ja,en) row keeps its original text and translation.
        recorder.onShown("こんにちは、世界のみなさん。", "Bonjour tout le monde.", box, SourceLangId.JA, "fr")
        assertEquals(2, sink.rows.size)
        assertEquals("こんにちは、世界", sink.rows.getValue(1L).sourceText)
        assertEquals("Hello, world", sink.rows.getValue(1L).translation)
        assertEquals("fr", sink.rows.getValue(2L).targetLang)
    }

    @Test
    fun languageSwitchClearsRingAndStartsNewSession() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        val firstSession = sink.rows.getValue(1L).sessionId
        recorder.onShown("Bonjour tout le monde, mes amis.", "Hello everyone.", box, SourceLangId.FR, "en")
        // Old-language pair must not leak into the new language's context.
        assertEquals("", recorder.contextBlockFor("ja", "en"))
        assertTrue(recorder.contextBlockFor("fr", "en").isNotEmpty())
        assertTrue(sink.rows.getValue(2L).sessionId != firstSession)
    }

    @Test
    fun liveStopClearsContextButHistoryPersists() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        recorder.onLiveStopped()
        assertEquals("", recorder.contextBlockFor("ja", "en"))
        assertEquals(1, sink.rows.size)
    }

    @Test
    fun deliberateProvenanceIsRecordedUngated() {
        recorder.onShownDeliberate(
            "アリス", "Alice", null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
        )
        assertEquals(
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
            sink.rows.getValue(1L).provenance,
        )
    }

    @Test
    fun contextOnlyUseDoesNotBlockPersistenceAfterHistoryEnables() {
        // Codex regression: with history off / context on, the gate marks
        // lines seen while nothing persists; flipping history on must let
        // re-sightings record.
        Prefs(ctx).translationHistoryEnabled = false
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(0, sink.rows.size)
        assertTrue(recorder.contextBlockFor("ja", "en").isNotEmpty())

        Prefs(ctx).translationHistoryEnabled = true
        recorder.onHistoryEnabled()
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(1, sink.rows.size)
        // Ring continuity survived the flip (independence both ways).
        assertTrue(recorder.contextBlockFor("ja", "en").isNotEmpty())
    }

    @Test
    fun clearHistoryResetsDedupe_sameLineRecordsAgain() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(1, sink.rows.size)
        recorder.onHistoryCleared()
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(2, sink.rows.size)
    }

    @Test
    fun deleteEntryResetsItsDedupe_sameLineRecordsAgain() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        val key = sink.rows.getValue(1L).normKey
        recorder.onEntryDeleted(key)
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(2, sink.rows.size)
        // An untouched line still dedupes.
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals(2, sink.rows.size)
    }

    @Test
    fun deliberateTranslationAttachesToItsSourceOnlyEntry() {
        // Drag lookup: source recorded at release, translation arrives later
        // from the dual-screen flow — same row, completed in place.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        assertEquals(1, sink.rows.size)
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP, "TestBackend",
        )
        assertEquals(1, sink.rows.size)
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        // Attach-style update: the backend that produced the translation
        // sticks to the row (the supersession update would drop it).
        assertEquals("TestBackend", sink.rows.getValue(1L).backend)
        // The completed pair enters the context ring.
        assertTrue(recorder.contextBlockFor("ja", "en").contains("Hello, everyone."))
    }

    @Test
    fun historyEntryTranslationAttachesToTheExactRow_neverItsTwin() {
        // Codex regression: twin translation-less rows share a normKey
        // across sessions; tapping the OLDER row must fill row 1, not the
        // newest key match.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        recorder.onHistoryCleared() // new session: gate forgets, rows persist
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        assertEquals(2, sink.rows.size)
        recorder.onHistoryEntryTranslated(
            1L, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
        )
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        assertEquals(null, sink.rows.getValue(2L).translation)
        // The completed pair still feeds the context ring.
        assertTrue(recorder.contextBlockFor("ja", "en").contains("Hello, everyone."))
    }

    @Test
    fun crossPairDelayedTranslationRecordsFresh_neverCorruptsTheOldPairRow() {
        // Codex regression: row recorded translation-less under (ja,en);
        // the target language switches before the delayed translation
        // lands. The (ja,fr) translation must not touch the (ja,en) row.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Bonjour tout le monde.", SourceLangId.JA, "fr",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(null, sink.rows.getValue(1L).translation) // old pair untouched
        assertEquals(2, sink.rows.size)                         // fresh row, new pair
        assertEquals("fr", sink.rows.getValue(2L).targetLang)
        assertEquals("Bonjour tout le monde.", sink.rows.getValue(2L).translation)
    }

    @Test
    fun deliberateTranslationAttachesByKeyWhenRowIsNoLongerTracked() {
        // A History-tapped entry can be far older than the recorder's
        // tracked window: the attach must reach the store by key.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        recorder.onHistoryCleared() // drops the tracked-row map (not the sink rows)
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        assertEquals(1, sink.rows.size)
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
    }

    @Test
    fun deliberateTranslationWithoutTrackedRowFallsBackToAppend() {
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Hello.", SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        // The no-row fallback hops to Main for the fresh record.
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(1, sink.rows.size)
        assertEquals("Hello.", sink.rows.getValue(1L).translation)
    }

    @Test
    fun contextBlockRespectsLanguagePair() {
        recorder.onShown("こんにちは、世界のみなさん。", "Hello.", box, SourceLangId.JA, "en")
        assertEquals("", recorder.contextBlockFor("ja", "fr"))
    }

    // ── Deferred captures: null rows at capture, onCaptureTranslated later ──

    @Test
    fun deferredCaptureRowRecordsNullThenAttachFillsExactlyThatRow() {
        val token = recorder.beginCaptureSession()
        recorder.onCaptureShown(
            token, "こんにちは、世界のみなさん。", null, box, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
        )
        assertEquals(1, sink.rows.size)
        assertEquals(null, sink.rows.getValue(1L).translation)
        // Deferral: nothing reaches the LLM context ring for a null row.
        assertEquals("", recorder.contextBlockFor("ja", "en"))

        recorder.onCaptureTranslated(
            token.sessionId, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            contextEligible = true, "DeepL",
        )
        // Attached in place — no fresh row — and the ring gets the pair now.
        assertEquals(1, sink.rows.size)
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        assertTrue(recorder.contextBlockFor("ja", "en").contains("Hello, everyone."))
    }

    @Test
    fun captureAttachWithRowsGoneWritesNothing() {
        // History cleared (or FIFO-pruned) between capture and reveal:
        // ATTACH-ONLY — the reveal must not resurrect pre-clear text.
        val token = recorder.beginCaptureSession()
        recorder.onCaptureTranslated(
            token.sessionId, "こんにちは、世界のみなさん。", "Hello.", SourceLangId.JA, "en",
            contextEligible = false,
        )
        assertEquals(0, sink.rows.size)
    }

    @Test
    fun optedOutCaptureStaysUnrecordedAfterPrefsFlipOn() {
        // Codex round-3 regression: History + context OFF at capture time —
        // no rows were written, so the pending carries sessionId = null and
        // contextEligible = false. The user enables BOTH before revealing;
        // the completion must still write nothing anywhere.
        recorder.onCaptureTranslated(
            null, "こんにちは、世界のみなさん。", "Hello.", SourceLangId.JA, "en",
            contextEligible = false,
        )
        assertEquals(0, sink.rows.size)
        assertEquals("", recorder.contextBlockFor("ja", "en"))
    }

    @Test
    fun deliberateAttachHonorsLookupTimeContextOptOut() {
        // Drag lookup made with context OFF (contextEligible=false in the
        // pending), context enabled before the reveal: the row still gets
        // its translation, but the ring must not receive an opted-out lookup.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
            contextEligible = false,
        )
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        assertEquals("", recorder.contextBlockFor("ja", "en"))
    }

    @Test
    fun deliberateAttachHonorsLookupTimeHistoryOptOut() {
        // Lookup made with History OFF (no row recorded, historyEligible
        // false) but context on at both ends: the reveal must not record a
        // fresh row even with History now enabled — the ring alone is fed.
        recorder.onDeliberateTranslation(
            "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
            historyEligible = false,
            contextEligible = true,
        )
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(0, sink.rows.size)
        assertTrue(recorder.contextBlockFor("ja", "en").contains("Hello, everyone."))
    }

    @Test
    fun historyEntryAttachHonorsLookupTimeContextOptOut() {
        // History-row tap with context OFF at tap time, enabled before the
        // reveal: the exact-row attach proceeds (the row's recording consent
        // predates the tap) but the ring stays clean.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        recorder.onHistoryEntryTranslated(
            1L, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            contextEligible = false,
        )
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        assertEquals("", recorder.contextBlockFor("ja", "en"))
    }

    @Test
    fun contextEligibleHistoryOffFeedsOnlyTheRing() {
        // History off at capture (no rows, sessionId null) but context opted
        // in at both ends: the reveal feeds the ring, touches no rows.
        recorder.onCaptureTranslated(
            null, "こんにちは、世界のみなさん。", "Hello.", SourceLangId.JA, "en",
            contextEligible = true,
        )
        assertEquals(0, sink.rows.size)
        assertTrue(recorder.contextBlockFor("ja", "en").contains("Hello."))
    }

    @Test
    fun captureAttachDoesNotStealATrackedDeliberateRow() {
        // A drag lookup recorded the same text translation-less and IS
        // tracked in rowIds. The capture's late attach must fill the CAPTURE
        // row (attachByKey picks the newest translation-less match), never
        // attachById the deliberate row — that one belongs to the drag
        // flow's own onDeliberateTranslation.
        recorder.onShownDeliberate(
            "こんにちは、世界のみなさん。", null, null, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        val token = recorder.beginCaptureSession()
        recorder.onCaptureShown(
            token, "こんにちは、世界のみなさん。", null, box, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
        )
        assertEquals(2, sink.rows.size)

        recorder.onCaptureTranslated(
            token.sessionId, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            contextEligible = false,
        )
        assertEquals(2, sink.rows.size)
        // The capture row (session-scoped match) got the text …
        assertEquals("Hello, everyone.", sink.rows.getValue(2L).translation)
        // … and the tracked drag row stays null for its own flow to fill.
        assertEquals(null, sink.rows.getValue(1L).translation)
    }

    @Test
    fun repeatCaptureAttachIsIdempotent() {
        // A second completion for the same capture — stash-reshow rebind,
        // cross-surface trigger, retry — must be a durable no-op once the
        // first attach filled the row: no fresh-insert fallback, no
        // duplicate ring push. Per-surface dedupe cannot see across UI
        // instances; the store boundary owns this.
        val token = recorder.beginCaptureSession()
        recorder.onCaptureShown(
            token, "こんにちは、世界のみなさん。", null, box, SourceLangId.JA, "en",
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
        )
        recorder.onCaptureTranslated(
            token.sessionId, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            contextEligible = true,
        )
        recorder.onCaptureTranslated(
            token.sessionId, "こんにちは、世界のみなさん。", "Hello, everyone.", SourceLangId.JA, "en",
            contextEligible = true,
        )
        assertEquals(1, sink.rows.size)
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        // The ring got the pair exactly once (block contains one arrow line).
        val block = recorder.contextBlockFor("ja", "en")
        assertEquals(1, block.split("Hello, everyone.").size - 1)
    }

    /** A Simplified/Traditional switch is a NEW session, like any other pair
     *  change: the two share the pair code "zh", and a session keyed by that
     *  code let a Traditional re-read supersede a Simplified row in place,
     *  leaving the row tagged with the wrong variant for History's Add to
     *  Anki (Codex adversarial, 2026-10-06). */
    @Test
    fun switchingChineseVariantStartsANewSessionAndTagsRowsExactly() {
        recorder.onShown("這是一個很長的句子，大家好。", "Hello.", box, SourceLangId.ZH, "en")
        assertEquals(1, sink.rows.size)
        assertEquals(SourceLangId.ZH, sink.rows.getValue(1L).sourceLangId)
        // The same text under the sibling variant is not a duplicate of the
        // Simplified session: a fresh row, tagged Traditional.
        recorder.onShown("這是一個很長的句子，大家好。", "Hello.", box, SourceLangId.ZH_HANT, "en")
        assertEquals(2, sink.rows.size)
        assertEquals(SourceLangId.ZH_HANT, sink.rows.getValue(2L).sourceLangId)
        // A fuller read under the other variant never supersedes in place.
        recorder.onShown("這是一個很長的句子，大家好。再見。", "Hello. Bye.", box, SourceLangId.ZH, "en")
        assertEquals(3, sink.rows.size)
        assertEquals(SourceLangId.ZH, sink.rows.getValue(3L).sourceLangId)
        assertEquals("這是一個很長的句子，大家好。", sink.rows.getValue(2L).sourceText)
        // Within one variant, supersession still updates in place.
        recorder.onShown("這是一個很長的句子，大家好。再見。明天見。", "Hello. Bye. See you.", box, SourceLangId.ZH, "en")
        assertEquals(3, sink.rows.size)
        assertEquals("這是一個很長的句子，大家好。再見。明天見。", sink.rows.getValue(3L).sourceText)
    }

    /** A lookup recorded under Simplified, translated after the user moved to
     *  Traditional: the tracked row fails the exact-language check, and the
     *  store's by-key fallback (mirrored by the fake) refuses it too, so the
     *  translation records fresh under Traditional and the Simplified row keeps
     *  its empty slot (Codex adversarial, 2026-10-06). */
    @Test
    fun lateTranslationUnderTheOtherVariantRecordsFreshInsteadOfFillingTheOldRow() {
        Prefs(ctx).sourceLang = "zh"
        recorder.onShownDeliberate(
            "這是一個很長的句子，大家好。", null, null, SourceLangId.ZH, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        assertEquals(1, sink.rows.size)
        Prefs(ctx).sourceLang = "zh-Hant"
        recorder.onDeliberateTranslation(
            "這是一個很長的句子，大家好。", "Hello.", SourceLangId.ZH_HANT, "en",
            TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(2, sink.rows.size)
        assertEquals(null, sink.rows.getValue(1L).translation)
        assertEquals(SourceLangId.ZH, sink.rows.getValue(1L).sourceLangId)
        assertEquals("Hello.", sink.rows.getValue(2L).translation)
        assertEquals(SourceLangId.ZH_HANT, sink.rows.getValue(2L).sourceLangId)
    }

    /** A deferred capture that completes after a variant switch still fills
     *  its own History row, but stays out of the LLM context ring: the ring
     *  was cleared by the switch and holds only the new session's pairs. */
    @Test
    fun deferredCompletionAfterAVariantSwitchStaysOutOfTheContextRing() {
        Prefs(ctx).sourceLang = "zh"
        val token = recorder.beginCaptureSession()
        recorder.onCaptureShown(
            token, "這是一個很長的句子，大家好。", null, box, SourceLangId.ZH, "en",
            TranslationHistoryStore.PROVENANCE_ONE_SHOT,
        )
        // The switch: the live stream under Traditional opens a new session.
        Prefs(ctx).sourceLang = "zh-Hant"
        recorder.onShown("另一個很長的句子，你們大家好。", "Hi, everyone.", box, SourceLangId.ZH_HANT, "en")
        recorder.onCaptureTranslated(
            token.sessionId, "這是一個很長的句子，大家好。", "Hello, everyone.", SourceLangId.ZH, "en",
            contextEligible = true, "DeepL",
        )
        assertEquals("Hello, everyone.", sink.rows.getValue(1L).translation)
        val block = recorder.contextBlockFor("zh", "en")
        assertTrue(block.contains("Hi, everyone."))
        assertFalse("the previous variant's pair must not re-enter the ring", block.contains("Hello, everyone."))
    }
}
