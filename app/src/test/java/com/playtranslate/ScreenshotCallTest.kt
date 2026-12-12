package com.playtranslate

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.hardware.HardwareBuffer
import android.os.SystemClock
import android.view.Display
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.lang.ref.Reference
import java.lang.ref.WeakReference
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * [ScreenshotCall], the callback Android is handed for one `takeScreenshot`:
 * what it does with an answer, and what it still holds afterwards. Android
 * keeps the callback after it has answered (behind a binder stub, for
 * minutes), so whatever the call can reach lives that long; through the
 * continuation that was a capture's whole coroutine and its closed sheet
 * (the heap dump of 2026-12-12).
 *
 * Each test starts a real wait, as `doTakeScreenshot` does, and keeps the
 * call for its whole length, which is Android's hold. A marker object stands
 * for what the caller owns: carried by the waiting coroutine's context
 * (reached through the continuation) or held by the `onCaptured` hook.
 *
 * Pins, an answer while the wait is on: a failure ends the wait with
 * nothing, runs the hook once and keeps its code; a success runs the hook
 * once, ends the wait and closes its buffer; after either, the call reaches
 * neither the caller nor what the hook holds.
 *
 * Pins, a wait that ended first (the timeout, a cancelled caller): the call
 * lets go of the caller and of the hook at once, with no answer; an answer
 * that comes after runs no hook and resumes nothing (a late restore would
 * un-blank a newer clean capture), a failure still keeps its code and a
 * success still closes its buffer; and a wait that ends while its copy is
 * queued behind a busy executor is let go of there too, the copy then
 * resuming nothing.
 *
 * Not pinned here: the bitmap a success gives. Robolectric's legacy graphics
 * wrap no hardware buffer, so the wait ends with nothing; the copy itself is
 * the device's to show.
 *
 * "Reaches" is read by garbage collection: a weak reference to the marker
 * clears, within a bounded number of collections, exactly when nothing
 * strong leads to it.
 */
@RunWith(RobolectricTestRunner::class)
class ScreenshotCallTest {

    /** Puts [marker] in a coroutine's context, where its continuations
     *  reach it. */
    private class Carrier(val marker: Any) : AbstractCoroutineContextElement(Carrier) {
        companion object Key : CoroutineContext.Key<Carrier>
    }

    private enum class Holder { CONTEXT, HOOK }

    /** What a test keeps of a wait: the call (Android's hold), the marker
     *  weakly, what the wait was given and how often the hook ran. The
     *  wait's job is kept only for a test that ends the wait later
     *  ([endWait]), and no longer than that: a job reaches its context. */
    private class Started(
        val call: ScreenshotCall,
        val marker: WeakReference<Any>,
        val outcome: CompletableDeferred<Bitmap?>,
        val hooks: AtomicInteger,
        private var job: Job?,
    ) {
        /** End the wait as the timeout or a cancelled caller does. */
        fun endWait() {
            checkNotNull(job) { "started without endLater" }.cancel()
            job = null
        }
    }

    /** A copy executor that is busy: what it is given waits in [queued]
     *  until the test runs it. */
    private class Busy : Executor {
        val queued = ArrayList<Runnable>()
        override fun execute(command: Runnable) {
            queued += command
        }

        fun runQueued() {
            val due = ArrayList(queued)
            queued.clear()
            due.forEach(Runnable::run)
        }
    }

    private val scope = CoroutineScope(Dispatchers.Unconfined)

    /** Start a wait on a new call whose marker is held by [heldBy] and whose
     *  copies run on [copyOn]. With [cancelFirst] the wait ends before any
     *  answer; with [endLater] the test ends it itself ([Started.endWait]).
     *  Everything else of the wait (the marker itself, and the job unless
     *  [endLater]) stays in this frame. */
    private fun start(
        heldBy: Holder,
        cancelFirst: Boolean = false,
        copyOn: Executor = DIRECT,
        endLater: Boolean = false,
    ): Started {
        val marker = Any()
        val hooks = AtomicInteger()
        val outcome = CompletableDeferred<Bitmap?>()
        var call: ScreenshotCall? = null
        val onCaptured: () -> Unit =
            if (heldBy == Holder.HOOK) {
                { hooks.incrementAndGet(); marker.hashCode() }
            } else {
                { hooks.incrementAndGet() }
            }
        val context: CoroutineContext = if (heldBy == Holder.CONTEXT) Carrier(marker) else EmptyCoroutineContext
        val job = scope.launch(context, start = CoroutineStart.UNDISPATCHED) {
            outcome.complete(
                suspendCancellableCoroutine { cont ->
                    call = ScreenshotCall(Display.DEFAULT_DISPLAY, cont, onCaptured, copyOn)
                },
            )
        }
        if (cancelFirst) job.cancel()
        return Started(call!!, WeakReference(marker), outcome, hooks, job.takeIf { endLater })
    }

    /** A screenshot as the platform answers with one. Built here: the one
     *  Robolectric's own `takeScreenshot` makes has a buffer whose usage
     *  flags lack the sampled-image one, and wrapping it throws. */
    private fun screenshot(): AccessibilityService.ScreenshotResult = ReflectionHelpers.callConstructor(
        AccessibilityService.ScreenshotResult::class.java,
        ClassParameter.from(
            HardwareBuffer::class.java,
            HardwareBuffer.create(1, 1, HardwareBuffer.RGBA_8888, 1, HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE),
        ),
        ClassParameter.from(ColorSpace::class.java, ColorSpace.get(ColorSpace.Named.SRGB)),
        ClassParameter.from(Long::class.javaPrimitiveType, SystemClock.elapsedRealtimeNanos()),
    )

    private fun assertCollected(what: String, started: Started) {
        repeat(40) {
            if (started.marker.get() == null) return
            System.gc()
            Thread.sleep(25)
        }
        fail("$what is still reachable from the call")
    }

    // ── An answer while the wait is on ───────────────────────────────────

    @Test fun `a failure ends the wait with nothing, runs the hook once and lets go of the caller`() {
        val s = start(Holder.CONTEXT)

        s.call.onFailure(INTERNAL_ERROR)

        assertTrue("the wait ended", s.outcome.isCompleted)
        assertNull(runBlocking { s.outcome.await() })
        assertEquals(1, s.hooks.get())
        assertEquals(INTERNAL_ERROR, s.call.failureCode)
        assertCollected("the caller", s)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `the hook is let go of once a failure has run it`() {
        val s = start(Holder.HOOK)

        s.call.onFailure(INTERNAL_ERROR)

        assertEquals(1, s.hooks.get())
        assertCollected("what the hook holds", s)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `a success runs the hook once, ends the wait, closes its buffer and lets go of the caller`() {
        val s = start(Holder.CONTEXT)
        val shot = screenshot()

        s.call.onSuccess(shot)

        assertEquals(1, s.hooks.get())
        assertTrue("the wait ended", s.outcome.isCompleted)
        assertNull("no failure was answered", s.call.failureCode)
        assertTrue("the buffer is closed", shot.hardwareBuffer.isClosed)
        assertCollected("the caller", s)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `the hook is let go of once a success has run it`() {
        val s = start(Holder.HOOK)

        s.call.onSuccess(screenshot())

        assertEquals(1, s.hooks.get())
        assertCollected("what the hook holds", s)
        Reference.reachabilityFence(s.call)
    }

    // ── A wait that ended first ──────────────────────────────────────────

    @Test fun `a wait that ended lets go of the caller before any answer`() {
        val s = start(Holder.CONTEXT, cancelFirst = true)

        assertTrue("the wait was cancelled, not answered", s.outcome.isActive)
        assertEquals(0, s.hooks.get())
        assertCollected("the caller", s)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `a wait that ended lets go of the hook before any answer`() {
        val s = start(Holder.HOOK, cancelFirst = true)

        assertEquals("the hook did not run", 0, s.hooks.get())
        assertCollected("what the hook holds", s)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `a failure that comes after the wait ended runs no hook and resumes nothing`() {
        val s = start(Holder.CONTEXT, cancelFirst = true)

        s.call.onFailure(INTERNAL_ERROR)

        assertEquals("a late restore would un-blank a newer capture", 0, s.hooks.get())
        assertFalse("nothing was given to a wait that had ended", s.outcome.isCompleted)
        assertEquals("its code is still kept", INTERNAL_ERROR, s.call.failureCode)
    }

    @Test fun `a success that comes after the wait ended runs no hook, resumes nothing and closes its buffer`() {
        val s = start(Holder.CONTEXT, cancelFirst = true)
        val shot = screenshot()

        s.call.onSuccess(shot)

        assertEquals("a late restore would un-blank a newer capture", 0, s.hooks.get())
        assertFalse("nothing was given to a wait that had ended", s.outcome.isCompleted)
        assertTrue("the buffer is closed all the same", shot.hardwareBuffer.isClosed)
    }

    @Test fun `a wait that ends while its copy is queued is let go of, and the copy then resumes nothing`() {
        val busy = Busy()
        val s = start(Holder.CONTEXT, copyOn = busy, endLater = true)
        val shot = screenshot()

        s.call.onSuccess(shot)
        assertEquals("the hook ran at the answer, ahead of the copy", 1, s.hooks.get())
        assertEquals("precondition: the copy is queued", 1, busy.queued.size)
        assertFalse("precondition: the wait is still on", s.outcome.isCompleted)

        s.endWait()

        assertCollected("the caller, with its copy still queued", s)
        Reference.reachabilityFence(busy)

        busy.runQueued()

        assertFalse("nothing was given to a wait that had ended", s.outcome.isCompleted)
        assertTrue("the buffer is closed all the same", shot.hardwareBuffer.isClosed)
        Reference.reachabilityFence(s.call)
    }

    @Test fun `a copy that was queued gives the wait its answer once it runs`() {
        val busy = Busy()
        val s = start(Holder.CONTEXT, copyOn = busy)
        val shot = screenshot()

        s.call.onSuccess(shot)
        assertFalse("precondition: the wait is on while the copy is queued", s.outcome.isCompleted)
        assertFalse("precondition: the buffer is open until the copy", shot.hardwareBuffer.isClosed)

        busy.runQueued()

        assertTrue("the wait ended", s.outcome.isCompleted)
        assertTrue("the buffer is closed", shot.hardwareBuffer.isClosed)
        assertCollected("the caller", s)
        Reference.reachabilityFence(s.call)
    }

    private companion object {
        /** `AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERNAL_ERROR`. */
        const val INTERNAL_ERROR = 1

        /** Runs at once, on the caller's thread. */
        val DIRECT = Executor { it.run() }
    }
}
