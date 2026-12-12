package com.playtranslate

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.util.Log
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import com.playtranslate.capture.CaptureCache
import com.playtranslate.capture.CapturedFrame
import com.playtranslate.capture.LiveCaptureSource
import com.playtranslate.capture.OwnWindowMask
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

private const val TAG = "ScreenshotManager"

/**
 * Centralized manager for all `takeScreenshot` calls. Serializes access
 * to the Android rate-limited API (platform constant 333 ms; we enforce
 * 500 ms conservatively via [MIN_SCREENSHOT_INTERVAL_MS]). Manages overlay
 * hide/show for clean captures and provides JPEG file saving.
 *
 * All callers go through [requestClean] or [requestRaw] instead of
 * calling `takeScreenshot` directly. The manager tracks the exact time
 * of each call and `delay()`s the precise remaining cooldown, eliminating
 * guessing, retries, and wasted attempts.
 *
 * Multi-display: the rate limit is enforced GLOBALLY per service (AOSP's
 * AbstractAccessibilityServiceConnection tracks the last-screenshot
 * timestamp in a single field, not per-display). [captureMutex] reflects
 * that constraint — every code path that calls
 * `takeScreenshot` (clean and raw) acquires it. With N selected displays
 * each running its own [Loop], the loops contend on the mutex naturally;
 * effective per-display fps = 1 / (N × interval). [Loop] hoists the
 * formerly-singleton loop state per displayId so each loop has its own
 * `cleanRequested` flag and the "next clean frame is mine" contract holds.
 */
class ScreenshotManager(private val a11y: PlayTranslateAccessibilityService) : LiveCaptureSource {

    /** Single-thread executor for HardwareBuffer → software Bitmap copies. */
    private val bitmapExecutor = Executors.newSingleThreadExecutor()

    /** Serializes every `takeScreenshot` call (clean AND raw paths) so
     *  prepare/restore lifecycles don't overlap and no two raw captures
     *  race past [awaitScreenshotInterval] simultaneously and lose to
     *  AOSP's global timestamp (errorCode 3 / INTERVAL_TIME_SHORT).
     *  Held by [requestClean], [requestRaw], and the loop's per-frame
     *  clean and raw branches. */
    private val captureMutex = Mutex()

    // ── Rate limit tracking ──────────────────────────────────────────────

    /** Timestamp of the most recent `takeScreenshot` call (success or failure). */
    private var lastCaptureTimeMs = 0L

    /** Absolute minimum between takeScreenshot calls (Android API rate limit). */
    internal val MIN_SCREENSHOT_INTERVAL_MS = 500L

    /** [LiveCaptureSource] view of the platform `takeScreenshot` rate limit. */
    override val minCaptureIntervalMs: Long get() = MIN_SCREENSHOT_INTERVAL_MS

    /** User-configurable poll interval for the loop, floored while a
     *  [pokeFastPoll] window is open. Read once per iteration, BEFORE the
     *  inter-frame park — which is why the mode pokes synchronously at
     *  frame RECEIPT (from state its previous cycle computed), not only
     *  from its async OCR work: a receipt-time poke always lands before
     *  this read; an async-only poke lands mid-park and wouldn't be seen
     *  until the following iteration. */
    private fun pollIntervalMs(displayId: Int): Long {
        if (pacing.floorActive(displayId, System.currentTimeMillis())) {
            return MIN_SCREENSHOT_INTERVAL_MS
        }
        val userMs = Prefs(a11y).captureIntervalMs
        return maxOf(userMs, MIN_SCREENSHOT_INTERVAL_MS)
    }

    private val pacing = com.playtranslate.capture.PacingWindow()

    override fun pokeFastPoll(displayId: Int, windowMs: Long) {
        pacing.poke(displayId, System.currentTimeMillis(), windowMs)
    }

    // ── Capture diagnostics ──────────────────────────────────────────────
    //
    // Ported from MediaProjectionController's served/failed counters (the
    // "a capture layer that fails silently costs days" lesson, 2026-07-10):
    // individual failures already log inline, but a PERSISTENTLY failing
    // takeScreenshot needs a trend line in a log export, not scattered
    // one-off lines. Counts are per REQUEST, not per attempt — requestClean's
    // internal retry is one request; the counters describe what consumers
    // experienced. All counting sites run on the main-dispatched capture
    // coroutines; @Volatile mirrors the MP counters for read visibility.

    @Volatile private var cleanServedCount = 0L
    @Volatile private var rawServedCount = 0L
    @Volatile private var cleanFailedCount = 0L
    @Volatile private var rawFailedCount = 0L
    @Volatile private var lastFailReason = ""
    private var summaryLastEmitMs = 0L
    private var summaryLastTotal = 0L

    /** Cadence of the counter summary — matches the MP stream summary. */
    private val SUMMARY_INTERVAL_MS = 5_000L

    private fun noteOutcome(clean: Boolean, served: Boolean) {
        if (served) {
            if (clean) cleanServedCount++ else rawServedCount++
        } else {
            if (clean) cleanFailedCount++ else rawFailedCount++
        }
        maybeEmitSummary()
    }

    /** Rate-limited counter summary, emitted from capture completions — a
     *  pull source that isn't being asked to capture has nothing to report,
     *  so there is no timer and no heartbeat (unlike the MP stream, where
     *  silence itself is a signal). The window rolls even while
     *  debugLiveMode is off so enabling it mid-session shows recent rates,
     *  not a session-length backlog. Same line shape as the MP summary for
     *  log tooling. */
    private fun maybeEmitSummary() {
        val now = System.currentTimeMillis()
        if (summaryLastEmitMs == 0L) {
            summaryLastEmitMs = now
            return
        }
        if (now - summaryLastEmitMs < SUMMARY_INTERVAL_MS) return
        val total = cleanServedCount + rawServedCount + cleanFailedCount + rawFailedCount
        val delta = total - summaryLastTotal
        val windowSecs = (now - summaryLastEmitMs) / 1000
        summaryLastEmitMs = now
        summaryLastTotal = total
        if (!Prefs(a11y).debugLiveMode) return
        val failed = cleanFailedCount + rawFailedCount
        val failSuffix =
            if (failed > 0) " failed=$rawFailedCount/$cleanFailedCount last=\"$lastFailReason\""
            else ""
        DetectionLog.log(
            "A11y capture: +$delta captures/${windowSecs}s " +
                "(rawServed=$rawServedCount cleanServed=$cleanServedCount$failSuffix)"
        )
    }

    /** Human-readable reason for a takeScreenshot [errorCode] — the API-30
     *  platform codes, by literal so no SDK constant dependency. */
    private fun failReason(errorCode: Int): String = when (errorCode) {
        1 -> "code=1 (internal error)"
        2 -> "code=2 (no accessibility access)"
        3 -> "code=3 (rate limit)"
        4 -> "code=4 (invalid display)"
        else -> "code=$errorCode"
    }

    // ── Public API ───────────────────────────────────────────────────────

    /**
     * Request a clean screenshot with all overlays hidden.
     *
     * Suspends until the rate limit clears, hides overlays, waits for the
     * compositor to flush the overlay-free frame, captures, and restores
     * overlays. The caller owns the returned [Bitmap] and must recycle it.
     */
    /** Accessibility screenshots are always the full display, system UI
     *  included — stamp every served frame accordingly ([CapturedFrame]).
     *  [ownOverlaysBlanked] is the serve-site's cleanliness: clean paths
     *  blanked our windows before the grab, raw paths left them visible.
     *  The single serve point for this source, so the own-window mask
     *  ([OwnWindowMask]) lives here: the continuous loop never goes through
     *  [requestClean], and a whole-display screenshot always CAN contain
     *  our activity windows. [maskOwnWindows] is the consumer's opt-out. */
    private suspend fun stamp(
        bitmap: Bitmap,
        displayId: Int,
        ownOverlaysBlanked: Boolean,
        maskOwnWindows: Boolean,
    ): CapturedFrame =
        CapturedFrame(
            if (maskOwnWindows) OwnWindowMask.maskServedFrame(bitmap, displayId) else bitmap,
            includesSystemUi = true,
            includesOwnOverlays = !ownOverlaysBlanked,
        )

    override suspend fun requestClean(displayId: Int, maskOwnWindows: Boolean): CapturedFrame? = captureMutex.withLock {
        awaitScreenshotInterval()

        val hideStart = System.currentTimeMillis()
        val state = a11y.prepareForCleanCapture(displayId)
        try {
            // Not before SurfaceFlinger has the hide: its own report where a
            // window can give one, two frames where none can (see
            // OverlayState.awaitHidden).
            state.awaitHidden()

            var bitmap = doTakeScreenshot(displayId) {
                // Fast-path restore: triggered as soon as the screenshot
                // buffer is captured, so overlays come back during the
                // bitmap copy. The finally below is the safety net.
                a11y.restoreAfterCapture(state)
                android.util.Log.d("DetectionLog", "OVERLAY HIDDEN for ${System.currentTimeMillis() - hideStart}ms (requestClean)")
            }

            if (bitmap == null) {
                DetectionLog.log("Clean capture failed, retrying...")
                awaitScreenshotInterval()
                val retryState = a11y.prepareForCleanCapture(displayId)
                val retry = try {
                    retryState.awaitHidden()
                    doTakeScreenshot(displayId) {
                        a11y.restoreAfterCapture(retryState)
                    }
                } finally {
                    a11y.restoreAfterCapture(retryState)
                }
                bitmap = retry
                if (retry == null) DetectionLog.log("Clean capture retry also failed")
            }
            noteOutcome(clean = true, served = bitmap != null)
            bitmap?.let { stamp(it, displayId, ownOverlaysBlanked = true, maskOwnWindows = maskOwnWindows) }
        } finally {
            // Belt-and-suspenders: the takeScreenshot callback can fail to
            // fire (coroutine cancellation discards the OS-side request, OS
            // hang past timeout, etc.) which would otherwise leave overlays
            // permanently blanked. Always restore before returning. For an
            // answer that comes after its wait has ended this is the ONLY
            // restore: the hook above is not run then ([ScreenshotCall]).
            // restoreAfterCapture is idempotent (always writes alpha=1) so
            // a double-restore on the success path is harmless. The mutex
            // around this whole block guarantees no other capture sees the
            // intermediate alpha=0 state.
            a11y.restoreAfterCapture(state)
        }
    }

    /**
     * Request a raw screenshot with overlays visible.
     *
     * Used for scene-change detection where we compare non-overlay pixels.
     * Suspends until the rate limit clears. No overlay management.
     * The caller owns the returned [Bitmap] and must recycle it.
     *
     * Does NOT retry on failure. The previous transparent-retry logic was
     * unsafe when [onCaptured] mutates UI state (e.g. alpha restoration) —
     * the callback fires once on first-attempt failure, so any retry would
     * capture with the restored UI visible, contaminating the bitmap. Callers
     * that need retry must re-prepare UI state and call again.
     *
     * [onCaptured] is not run for a capture whose wait ended first (the
     * timeout, a cancelled caller): see [LiveCaptureSource.requestRaw].
     */
    override suspend fun requestRaw(
        displayId: Int,
        onCaptured: (() -> Unit)?,
        maskOwnWindows: Boolean,
    ): CapturedFrame? = captureMutex.withLock {
        awaitScreenshotInterval()
        val bitmap = doTakeScreenshot(displayId, onCaptured)
        if (bitmap == null) DetectionLog.log("Raw capture failed")
        noteOutcome(clean = false, served = bitmap != null)
        bitmap?.let { stamp(it, displayId, ownOverlaysBlanked = false, maskOwnWindows = maskOwnWindows) }
    }

    /**
     * Save a bitmap to the screenshot cache directory as JPEG, keyed on
     * [displayId]. Returns the file path. Uses JPEG for speed (~10-30 ms vs
     * PNG's 50-200 ms).
     *
     * The cache stays bounded to one file per (display × writer): this
     * manager writes `capture-d{displayId}.jpg` per display, and the
     * accessibility-service `precapture.jpg` / drag-flow `drag.jpg` paths
     * each own their own filenames. Per-display files prevent a concurrent
     * capture on display B from clobbering display A's screenshot before
     * the user opens its detail view or saves to Anki.
     *
     * Callers MUST use the returned path; there's no global "last clean
     * path" accessor anymore — it would inherently lose the per-display
     * binding the moment a second display fires a capture.
     */
    override fun saveToCache(bitmap: Bitmap, displayId: Int): String? =
        CaptureCache.save(a11y, bitmap, displayId)

    // ── Continuous poll loop (live mode) ─────────────────────────────────

    /**
     * Per-display loop state. One instance per running [startLoop] target;
     * each loop owns its own [cleanRequested] flag so callers' "the next
     * frame is mine" contract still holds when N loops are running. The
     * shared [captureMutex] serializes their `takeScreenshot` calls at the
     * platform rate limit.
     */
    private class Loop(
        val displayId: Int,
        var job: Job? = null,
        @Volatile var cleanRequested: Boolean = false,
    )

    private val loops: MutableMap<Int, Loop> = mutableMapOf()

    /**
     * Start a continuous screenshot loop for [displayId]. Each frame is
     * delivered to [onCleanFrame] or [onRawFrame] depending on whether a
     * clean capture was requested for THIS display via [requestCleanCapture].
     * Multiple loops on different displays can coexist; the global
     * [captureMutex] enforces serialization at the platform rate limit.
     */
    override fun startLoop(
        displayId: Int,
        scope: CoroutineScope,
        onCleanFrame: (CapturedFrame) -> Unit,
        onRawFrame: (CapturedFrame) -> Unit
    ) {
        stopLoop(displayId)
        // First frame is always clean — every caller wants a clean
        // baseline before [onRawFrame] starts producing diffs against
        // [cleanRef]. Bake it into the loop's initial state instead of
        // making callers chain requestCleanCapture(displayId) before
        // every startLoop, which silently no-ops because the loop entry
        // doesn't exist yet at that point.
        val loop = Loop(displayId = displayId, cleanRequested = true)
        loops[displayId] = loop
        loop.job = scope.launch {
            while (isActive) {
                // Outer pacing: user's poll interval (floored at the platform
                // rate limit). Inside the mutex below we re-check the interval
                // — that gates the actual capture and applies even when the
                // outer pacing already passed (e.g. another loop just took a
                // frame and bumped lastCaptureTimeMs).
                val elapsed = System.currentTimeMillis() - lastCaptureTimeMs
                val waitMs = pollIntervalMs(displayId) - elapsed
                if (waitMs > 0) delay(waitMs)
                val isClean = loop.cleanRequested
                if (isClean) {
                    loop.cleanRequested = false
                    DetectionLog.log("Loop[$displayId]: taking clean screenshot...")
                    val hideStart = System.currentTimeMillis()
                    val bitmap = captureMutex.withLock {
                        awaitScreenshotInterval()
                        val state = a11y.prepareForCleanCapture(displayId)
                        try {
                            state.awaitHidden()
                            doTakeScreenshot(displayId) {
                                a11y.restoreAfterCapture(state)
                                android.util.Log.d("DetectionLog", "OVERLAY HIDDEN for ${System.currentTimeMillis() - hideStart}ms (loop[$displayId])")
                            }
                        } finally {
                            // See comment in requestClean — guarantees restore
                            // even if the screenshot callback never fires.
                            a11y.restoreAfterCapture(state)
                        }
                    }
                    noteOutcome(clean = true, served = bitmap != null)
                    if (bitmap != null) {
                        DetectionLog.log("Loop[$displayId]: clean frame captured (${bitmap.width}x${bitmap.height})")
                        onCleanFrame(stamp(bitmap, displayId, ownOverlaysBlanked = true, maskOwnWindows = true))
                    } else {
                        DetectionLog.log("Loop[$displayId]: clean capture failed")
                    }
                } else {
                    val bitmap = captureMutex.withLock {
                        awaitScreenshotInterval()
                        doTakeScreenshot(displayId)
                    }
                    noteOutcome(clean = false, served = bitmap != null)
                    if (bitmap != null) {
                        onRawFrame(stamp(bitmap, displayId, ownOverlaysBlanked = false, maskOwnWindows = true))
                    }
                    // null = timeout or failure, logged by doTakeScreenshot
                }
            }
        }
    }

    /** Flag the next loop iteration on [displayId] to take a clean capture. */
    override fun requestCleanCapture(displayId: Int) {
        loops[displayId]?.cleanRequested = true
    }

    /** Flag the next loop iteration on every running display to take a
     *  clean capture. Used by callers that don't track per-display loops. */
    override fun requestCleanCaptureAll() {
        loops.values.forEach { it.cleanRequested = true }
    }

    /** Stop the loop for [displayId]. No-op if no loop is running there. */
    override fun stopLoop(displayId: Int) {
        loops.remove(displayId)?.job?.cancel()
    }

    /** Stop every running loop. */
    override fun stopAllLoops() {
        loops.values.forEach { it.job?.cancel() }
        loops.clear()
    }

    /** True iff a loop is running for [displayId]. */
    override fun isLoopRunning(displayId: Int): Boolean =
        loops[displayId]?.job?.isActive == true

    /** True iff any loop is running across all displays. */
    override val hasAnyLoop: Boolean get() = loops.values.any { it.job?.isActive == true }

    override fun destroy() {
        stopAllLoops()
        bitmapExecutor.shutdown()
    }

    // ── Internal ─────────────────────────────────────────────────────────

    /**
     * Suspend until enough time has passed since the last `takeScreenshot`
     * call to avoid the Android rate limit (error code 3).
     */
    private suspend fun awaitScreenshotInterval() {
        val elapsed = System.currentTimeMillis() - lastCaptureTimeMs
        val waitMs = MIN_SCREENSHOT_INTERVAL_MS - elapsed
        if (waitMs > 0) {
            delay(waitMs)
        }
    }

    /**
     * Bridge `takeScreenshot` to a suspend function. Copies the
     * HardwareBuffer to a software ARGB_8888 bitmap on [bitmapExecutor].
     *
     * @param onCaptured Optional callback invoked on the main thread the instant
     *   the screenshot buffer is captured, BEFORE the bitmap copy. Use this to
     *   restore overlays as early as possible — the copy runs in the background.
     *   Not invoked once the wait has ended (the 3 s timeout, a cancelled
     *   caller), however late the answer then comes ([ScreenshotCall]): a
     *   caller restores in its own `finally` as well.
     */
    private suspend fun doTakeScreenshot(displayId: Int, onCaptured: (() -> Unit)? = null): Bitmap? {
        // AccessibilityService.takeScreenshot is API 30+. Below that the
        // accessibility backend is never active (the service is component-disabled
        // and the resolver forces MediaProjection), so this path is unreachable —
        // the guard keeps the API-30 calls off the API-29 compile path.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        lastCaptureTimeMs = System.currentTimeMillis()
        // THIS attempt's call: it carries the platform's failure code, read
        // below. Null code on timeout: the OS never called back.
        var call: ScreenshotCall? = null
        val bmp = withTimeoutOrNull(3000L) {
            suspendCancellableCoroutine { cont ->
                val made = ScreenshotCall(displayId, cont, onCaptured, bitmapExecutor)
                call = made
                a11y.takeScreenshot(displayId, a11y.mainExecutor, made)
            }
        }
        if (bmp == null) {
            // Accurate reason for the counters + log: the previous single
            // "timed out (3s)" line also mislabeled onFailure errors as
            // timeouts.
            val reason = call?.failureCode?.let(::failReason) ?: "timeout (3s)"
            lastFailReason = reason
            DetectionLog.log("Screenshot failed: $reason")
        }
        return bmp
    }
}

/**
 * One `takeScreenshot` call, as the callback Android is handed for it.
 *
 * Android keeps the callback after it has answered: it sits behind a binder
 * stub the system process lets go of in its own time, minutes later (ten of
 * ten captures were still held five minutes in, 2026-12-12). Whatever the
 * callback can reach lives that long, and through the continuation that is
 * the whole capture that asked: its coroutine and, for a capture over the
 * game, its sheet. So the call holds what a caller owns only until it is
 * used or the wait ends (the timeout, a cancelled caller), whichever comes
 * first: the continuation until the copied bitmap or the failure is handed
 * to it, [onCaptured] until the answer runs it.
 *
 * An answer that comes after the wait has ended runs no hook and resumes
 * nothing; its buffer is still closed and its bitmap recycled. The hook is
 * dropped with the wait, not kept for a late answer, because a late run of
 * it does harm: the hook restores the overlays a clean capture blanked, the
 * caller has restored them itself by then (its `finally`), and a newer
 * clean capture may have the same windows blanked again, which a late
 * restore would put back into its shot (Codex adversarial review,
 * 2026-12-12). A hook's work is therefore never left to the hook alone.
 *
 * The slots are safe from any thread. That a hook never overlaps a newer
 * capture's blank also rests on the answer and the waits sharing a thread,
 * as they do here: the answer comes on the main executor and every capture
 * that blanks windows runs on the main thread.
 */
@RequiresApi(Build.VERSION_CODES.R)
internal class ScreenshotCall(
    private val displayId: Int,
    cont: CancellableContinuation<Bitmap?>,
    /** Run on the answer's thread the instant the answer is in, before the
     *  bitmap copy ([ScreenshotManager]'s early overlay restore); not run
     *  once the wait has ended. */
    onCaptured: (() -> Unit)?,
    /** Runs the HardwareBuffer to software Bitmap copy. */
    private val copyOn: Executor,
) : AccessibilityService.TakeScreenshotCallback {

    private val waiting = AtomicReference<CancellableContinuation<Bitmap?>?>(cont)
    private val captured = AtomicReference<(() -> Unit)?>(onCaptured)

    /** The platform's error code, once it has answered with a failure; null
     *  for a success and while no answer has come. */
    @Volatile
    var failureCode: Int? = null
        private set

    init {
        // The wait ended with no answer used: nothing of the caller's stays.
        cont.invokeOnCancellation {
            waiting.set(null)
            captured.set(null)
        }
    }

    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
        // Restore overlays at once: the buffer is captured, and the copy can
        // run with them back.
        captured.getAndSet(null)?.invoke()
        copyOn.execute {
            val hwBitmap = Bitmap
                .wrapHardwareBuffer(screenshot.hardwareBuffer, screenshot.colorSpace)
            val bmp = hwBitmap?.copy(Bitmap.Config.ARGB_8888, true)
            hwBitmap?.recycle()
            screenshot.hardwareBuffer.close()
            // Taken only now, not when the answer came: a wait that ends
            // while this copy is queued or running empties the slot, so the
            // queue holds nothing of a caller that has gone.
            val cont = waiting.getAndSet(null)
            if (cont != null && cont.isActive) cont.resume(bmp)
            else bmp?.recycle()
        }
    }

    override fun onFailure(errorCode: Int) {
        Log.w(TAG, "takeScreenshot failed on display $displayId, code=$errorCode")
        failureCode = errorCode
        captured.getAndSet(null)?.invoke()
        val cont = waiting.getAndSet(null)
        if (cont != null && cont.isActive) cont.resume(null)
    }
}
