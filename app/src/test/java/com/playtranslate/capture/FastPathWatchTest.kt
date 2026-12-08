package com.playtranslate.capture

import com.playtranslate.capture.FastPathWatch.Reading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins [FastPathWatch]: what one or two open-and-start attempts are read as,
 * when a held reading shows the alert, which readings are dropped, and that
 * the test waits for a live start and never runs twice at once. The thread,
 * the main-thread hop, the recorder and the alert are stand-ins the test
 * steps by hand, so each branch is reached deliberately.
 */
class FastPathWatchTest {

    private val ok = FastPathWatch.AAUDIO_OK
    private val refusedStart = FastPathWatch.AAUDIO_ERROR_DISCONNECTED

    /** The stand-ins, and the watch built on them. */
    private inner class Rig(sdkInt: Int = 35) {
        /** What the next attempts return, in order; the last one repeats. */
        val attempts = ArrayDeque<() -> IntArray?>()
        var attemptCount = 0

        /** Tests started and not yet run to their end. */
        val offMain = ArrayDeque<() -> Unit>()
        /** Readings on their way back to main. */
        val posted = ArrayDeque<() -> Unit>()
        /** Requests held for a live start in progress. */
        val held = ArrayDeque<() -> Unit>()

        var liveStartPending = false
        var run: Any? = Any()
        var showResult = true
        var shows = 0
        val logs = mutableListOf<String>()

        val watch = FastPathWatch(
            sdkInt = sdkInt,
            attempt = {
                attemptCount++
                val next = if (attempts.size > 1) attempts.removeFirst() else attempts.first()
                next()
            },
            runOffMain = { offMain += it },
            postToMain = { posted += it },
            whenQuiet = { if (liveStartPending) held += it else it() },
            currentRun = { run },
            show = { shows++; showResult },
            log = { logs += it },
            nowMs = { 0L },
        )

        fun returns(vararg results: IntArray?) {
            attempts.clear()
            results.forEach { r -> attempts += { r } }
        }

        /** Run every test on its "thread", then every reading on "main". */
        fun settle() {
            while (offMain.isNotEmpty() || posted.isNotEmpty()) {
                while (offMain.isNotEmpty()) offMain.removeFirst()()
                while (posted.isNotEmpty()) posted.removeFirst()()
            }
        }

        fun liveStartSettles() {
            liveStartPending = false
            while (held.isNotEmpty()) held.removeFirst()()
        }

        /** One whole test for the current run, reading [results]. */
        fun probe(vararg results: IntArray?) {
            returns(*results)
            watch.request()
            settle()
        }
    }

    private fun held() = arrayOf<IntArray?>(intArrayOf(ok, refusedStart), intArrayOf(ok, refusedStart))
    private fun clear() = arrayOf<IntArray?>(intArrayOf(ok, ok))

    // ── The version gate ─────────────────────────────────────────────────

    @Test
    fun appliesOnAndroid15And16Only() {
        assertFalse(FastPathWatch.applies(33))
        assertFalse(FastPathWatch.applies(34))
        assertTrue(FastPathWatch.applies(35))
        assertTrue(FastPathWatch.applies(36))
        assertFalse(FastPathWatch.applies(37))
    }

    @Test
    fun noTestIsStartedWhereItDoesNotApply() {
        for (sdk in listOf(34, 37)) {
            val rig = Rig(sdkInt = sdk)
            rig.returns(*held())
            rig.watch.onRunStarted()
            assertTrue("sdk $sdk", rig.offMain.isEmpty())
            rig.settle()
            assertEquals("sdk $sdk", 0, rig.attemptCount)
            assertEquals("sdk $sdk", 0, rig.shows)
        }
    }

    // ── What the attempts are read as ────────────────────────────────────

    private fun readingOf(vararg results: IntArray?): Pair<Reading, Int> {
        val rig = Rig()
        rig.returns(*results)
        return rig.watch.read().first to rig.attemptCount
    }

    @Test
    fun aStartThatSucceedsIsClearOnOneAttempt() {
        assertEquals(Reading.CLEAR to 1, readingOf(intArrayOf(ok, ok)))
    }

    @Test
    fun aStartRefusedTwiceIsHeld() {
        assertEquals(Reading.HELD to 2, readingOf(*held()))
    }

    @Test
    fun aRefusalFollowedByASuccessIsClear() {
        // A route change between the first open and its start reads as a
        // refusal once; the second attempt is what tells it apart.
        assertEquals(Reading.CLEAR to 2, readingOf(intArrayOf(ok, refusedStart), intArrayOf(ok, ok)))
    }

    @Test
    fun aRefusalFollowedByAnythingElseIsUnknown() {
        assertEquals(Reading.UNKNOWN to 2, readingOf(intArrayOf(ok, refusedStart), null))
        assertEquals(Reading.UNKNOWN to 2, readingOf(intArrayOf(ok, refusedStart), intArrayOf(-896, ok)))
        assertEquals(Reading.UNKNOWN to 2, readingOf(intArrayOf(ok, refusedStart), intArrayOf(ok, -898)))
    }

    @Test
    fun aFailedOpenAnotherStartErrorOrNoLibraryIsUnknownOnOneAttempt() {
        assertEquals(Reading.UNKNOWN to 1, readingOf(intArrayOf(-896, ok)))
        // A failed open is not a refusal even when the start slot holds one.
        assertEquals(Reading.UNKNOWN to 1, readingOf(intArrayOf(-896, refusedStart)))
        assertEquals(Reading.UNKNOWN to 1, readingOf(intArrayOf(ok, -898)))
        assertEquals(Reading.UNKNOWN to 1, readingOf(null))
        assertEquals(Reading.UNKNOWN to 1, readingOf(intArrayOf(ok)))
    }

    @Test
    fun anAttemptThatThrowsALinkErrorIsUnknown() {
        val rig = Rig()
        rig.attempts += { throw UnsatisfiedLinkError("no audioprobe") }
        assertEquals(Reading.UNKNOWN, rig.watch.read().first)
    }

    // ── When a held reading shows the alert ──────────────────────────────

    @Test
    fun heldShowsOnceAndNotAgainWhileItStaysHeld() {
        val rig = Rig()
        rig.probe(*held())
        assertEquals(1, rig.shows)
        rig.probe(*held())
        rig.probe(*held())
        assertEquals(1, rig.shows)
    }

    @Test
    fun anAlertThatDidNotComeUpIsOfferedAgain() {
        val rig = Rig()
        rig.showResult = false
        rig.probe(*held())
        assertEquals(1, rig.shows)
        rig.showResult = true
        rig.probe(*held())
        assertEquals(2, rig.shows)
        rig.probe(*held())
        assertEquals(2, rig.shows)
    }

    @Test
    fun clearArmsTheNextHeld() {
        val rig = Rig()
        rig.probe(*held())
        rig.probe(*clear())
        assertEquals(1, rig.shows)
        rig.probe(*held())
        assertEquals(2, rig.shows)
    }

    @Test
    fun clearAndUnknownShowNothing() {
        val rig = Rig()
        rig.probe(*clear())
        rig.probe(null)
        assertEquals(0, rig.shows)
    }

    @Test
    fun unknownChangesNothing() {
        // Shown, then unknown: still told.
        val told = Rig()
        told.probe(*held())
        told.probe(null)
        told.probe(*held())
        assertEquals(1, told.shows)
        // Never shown, then unknown: still to be told.
        val untold = Rig()
        untold.probe(null)
        untold.probe(*held())
        assertEquals(1, untold.shows)
    }

    @Test
    fun theEndOfTheSessionArmsTheNextOne() {
        val rig = Rig()
        rig.probe(*held())
        rig.watch.onSessionEnded()
        // Ending a session starts no test by itself.
        assertTrue(rig.offMain.isEmpty())
        rig.probe(*held())
        assertEquals(2, rig.shows)
    }

    @Test
    fun anAlertTakenDownForALiveStartIsOfferedAgainAfterIt() {
        val rig = Rig()
        rig.probe(*held())
        assertEquals(1, rig.shows)

        rig.liveStartPending = true
        rig.returns(*held())
        rig.watch.onAlertTakenDownForLiveStart()
        // Nothing runs while the start is in progress.
        assertTrue(rig.offMain.isEmpty())
        rig.settle()
        assertEquals(1, rig.shows)

        rig.liveStartSettles()
        rig.settle()
        assertEquals(2, rig.shows)
    }

    // ── Runs, threads and live starts ────────────────────────────────────

    @Test
    fun aRunStartedDuringALiveStartIsTestedOnceItSettles() {
        val rig = Rig()
        rig.liveStartPending = true
        rig.returns(*held())
        rig.watch.onRunStarted()
        assertTrue(rig.offMain.isEmpty())
        assertEquals(0, rig.attemptCount)

        rig.liveStartSettles()
        assertEquals(1, rig.offMain.size)
        rig.settle()
        assertEquals(1, rig.shows)
    }

    @Test
    fun aRunThatEndedWhileItWaitedForALiveStartIsNotTested() {
        val rig = Rig()
        rig.liveStartPending = true
        rig.returns(*held())
        rig.watch.onRunStarted()
        rig.run = null
        rig.liveStartSettles()
        assertTrue(rig.offMain.isEmpty())
        assertEquals(0, rig.attemptCount)
    }

    @Test
    fun noTestIsStartedWithNoRun() {
        val rig = Rig()
        rig.run = null
        rig.returns(*held())
        rig.watch.request()
        assertTrue(rig.offMain.isEmpty())
    }

    @Test
    fun aReadingForARunThatEndedIsDropped() {
        val rig = Rig()
        rig.returns(*held())
        rig.watch.onRunStarted()
        rig.run = null // the recorder stopped while the test was on its thread
        rig.settle()
        assertEquals(0, rig.shows)
        assertTrue(rig.logs.single().contains("dropped"))
        // And it did not use up the alert: the next run's held shows.
        rig.run = Any()
        rig.probe(*held())
        assertEquals(1, rig.shows)
    }

    @Test
    fun aRunThatReplacedTheTestedOneIsTestedAfterIt() {
        val rig = Rig()
        rig.returns(*clear())
        rig.watch.onRunStarted()
        // The recorder restarted before the reading came back: the new run's
        // own request is turned away, one test being on its thread already.
        rig.run = Any()
        rig.watch.onRunStarted()
        assertEquals(1, rig.offMain.size)

        // The first reading lands: dropped, and the current run is tested.
        rig.returns(*held())
        rig.offMain.removeFirst()()
        rig.posted.removeFirst()()
        assertEquals(0, rig.shows)
        assertEquals(1, rig.offMain.size)
        rig.settle()
        assertEquals(1, rig.shows)
    }

    @Test
    fun onlyOneTestIsOnItsThreadAtATime() {
        val rig = Rig()
        rig.returns(*held())
        rig.watch.onRunStarted()
        rig.watch.request()
        rig.watch.request()
        assertEquals(1, rig.offMain.size)
        rig.settle()
        assertEquals(1, rig.shows)
        // Once it has come back, the next request starts one again.
        rig.watch.request()
        assertEquals(1, rig.offMain.size)
    }

    @Test
    fun aTestThatNeverReturnsIsNeverJoinedByAnother() {
        val rig = Rig()
        rig.returns(*held())
        rig.watch.onRunStarted()
        // Its thread hangs in the audio service: the reading is never posted.
        rig.offMain.clear()
        rig.run = Any()
        rig.watch.onRunStarted()
        rig.watch.onSessionEnded()
        rig.watch.request()
        assertTrue(rig.offMain.isEmpty())
        assertEquals(0, rig.shows)
    }

    @Test
    fun everyReadingIsLoggedWithItsRawResults() {
        val rig = Rig()
        rig.probe(*held())
        val line = rig.logs.single()
        assertTrue(line, line.contains("HELD"))
        assertTrue(line, line.contains("open=$ok start=$refusedStart; open=$ok start=$refusedStart"))
    }
}
