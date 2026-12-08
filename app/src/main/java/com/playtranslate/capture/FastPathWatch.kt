package com.playtranslate.capture

/**
 * Whether another app holds a low-latency ("fast path", AAudio MMAP) output
 * stream that was opened before our playback capture was registered, and the
 * rule for telling the user once.
 *
 * Why it matters: on Android 14 and later such a stream stays outside every
 * recording for as long as it lives, so the game is audible and the ring
 * holds none of it; and on Android 15 and 16, while our capture is registered,
 * a new low-latency stream that joins it has its start refused, so an app
 * opened then can come up silent. Nothing public names the app that holds the
 * stream: the alert this drives says "your game" on the assumption that it is
 * the one being played.
 *
 * The test ([read]): with our capture registered, open a low-latency shared
 * output stream and start it. With no such stream open, the open is refused
 * the fast path and falls back to the mixer, and the start succeeds. With one
 * open, our stream joins it at open, and the start is refused, which the
 * AAudio client reports as DISCONNECTED whatever the cause; a second open and
 * start tells that from a route change that happened to land in between.
 *
 * Android 15 and 16 only ([applies]). Android 13 moves a running stream when a
 * capture starts, so there is nothing to find and a test taken in that instant
 * could read a stream on its way out. Android 14's builds differ in whether
 * the refusal reaches a stream of our own uid and cannot be told apart.
 * Android 17 refuses at open, where the stream falls back to the mixer and an
 * app sees nothing.
 *
 * Everything that touches a thread, the recorder or the screen is handed in,
 * so every branch here runs in a JVM test:
 * @param attempt one open and start, as `[openResult, startResult]`, or null
 *   when the native library is not there. Blocking; called off the main thread.
 * @param runOffMain starts [attempt]'s thread. A thread of its own: an AAudio
 *   open can hang for good on a broken device, and nothing may wait for it.
 * @param postToMain how a reading comes back to the main thread.
 * @param whenQuiet runs its argument now, or once the live start in progress
 *   has settled: a live start reads a pattern it draws on screen, and neither
 *   the test's alert nor anything else of ours may cover it.
 * @param currentRun the recorder run in progress (its AudioRecord), or null.
 * @param show puts the alert up; true when it is on screen afterwards.
 * @param log one line per reading.
 *
 * Main-thread only, [read] aside.
 */
internal class FastPathWatch(
    private val sdkInt: Int,
    private val attempt: () -> IntArray?,
    private val runOffMain: (() -> Unit) -> Unit,
    private val postToMain: (() -> Unit) -> Unit,
    private val whenQuiet: (() -> Unit) -> Unit,
    private val currentRun: () -> Any?,
    private val show: () -> Boolean,
    private val log: (String) -> Unit,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {

    enum class Reading {
        /** A fast-path stream that predates our capture is open. */
        HELD,
        /** None is: our own stream got the mixer path and started. */
        CLEAR,
        /** The test could not say. */
        UNKNOWN,
    }

    /** Whether the test means anything on this Android version. */
    val applies: Boolean get() = applies(sdkInt)

    /** May the next HELD reading show the alert. True until it has shown;
     *  true again after a CLEAR reading or the end of the session. */
    private var armed = true

    /** A test is on its thread. At most one: a hung one must not be joined by
     *  another at every recorder start. Set and cleared on main only, never
     *  from the test's thread, so a hung test leaves it set for good and this
     *  watch simply stops asking. */
    private var inFlight = false

    /** The recorder began a run: test for it, once no live start is in
     *  progress. */
    fun onRunStarted() = request()

    /** The alert was up when a live start began and came down for it: it may
     *  show again, and the test is taken again once that start has settled.
     *  Not for an alert the user already closed, which no live start brings
     *  back. */
    fun onAlertTakenDownForLiveStart() {
        armed = true
        request()
    }

    /** The screen-record session ended: the next one is told afresh. */
    fun onSessionEnded() {
        armed = true
    }

    /** Ask for a test of the current run. Also how a reading that landed
     *  while a live start was in progress is taken again after it. */
    fun request() {
        if (!applies) return
        whenQuiet {
            val run = currentRun() ?: return@whenQuiet
            if (inFlight) return@whenQuiet
            inFlight = true
            runOffMain {
                val started = nowMs()
                val (reading, detail) = read()
                val elapsed = nowMs() - started
                postToMain { deliver(run, reading, detail, elapsed) }
            }
        }
    }

    private fun deliver(run: Any, reading: Reading, detail: String, elapsedMs: Long) {
        inFlight = false
        val now = currentRun()
        if (now !== run) {
            // The run this was taken for has ended: what it read is about a
            // capture that is gone. A run in progress now started while this
            // one was on its thread and was turned away by [inFlight].
            log("fast-path probe: $reading ($detail) in $elapsedMs ms, for a run that ended; dropped")
            if (now != null) request()
            return
        }
        log("fast-path probe: $reading ($detail) in $elapsedMs ms")
        when (reading) {
            Reading.HELD -> if (armed && show()) armed = false
            Reading.CLEAR -> armed = true
            Reading.UNKNOWN -> Unit
        }
    }

    /** The test itself: up to two attempts. Blocking. The second value is
     *  the raw results, for the log. */
    internal fun read(): Pair<Reading, String> {
        val first = attemptSafely()
        val detail = StringBuilder(describe(first))
        if (!refused(first)) return verdict(first) to detail.toString()
        val second = attemptSafely()
        detail.append("; ").append(describe(second))
        val reading = when {
            refused(second) -> Reading.HELD
            else -> verdict(second)
        }
        return reading to detail.toString()
    }

    private fun attemptSafely(): IntArray? =
        try {
            attempt()
        } catch (t: Throwable) {
            // A missing or unloadable library is an Error, not an Exception.
            null
        }

    companion object {
        /** `AAUDIO_OK`. */
        const val AAUDIO_OK = 0

        /** `AAUDIO_ERROR_DISCONNECTED` (`AAUDIO_ERROR_BASE` -900, plus one). */
        const val AAUDIO_ERROR_DISCONNECTED = -899

        fun applies(sdkInt: Int): Boolean = sdkInt in 35..36

        private fun opened(results: IntArray?): Boolean =
            results != null && results.size >= 2 && results[0] == AAUDIO_OK

        private fun refused(results: IntArray?): Boolean =
            opened(results) && results!![1] == AAUDIO_ERROR_DISCONNECTED

        /** A single attempt's meaning when it was not a refusal. */
        private fun verdict(results: IntArray?): Reading =
            if (opened(results) && results!![1] == AAUDIO_OK) Reading.CLEAR else Reading.UNKNOWN

        private fun describe(results: IntArray?): String =
            if (results == null || results.size < 2) "no library"
            else "open=${results[0]} start=${results[1]}"
    }
}
