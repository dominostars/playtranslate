package com.playtranslate.overlay

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Display
import android.view.SurfaceControl
import android.view.View
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * SurfaceFlinger's own report that a window of ours has stopped showing.
 *
 * A clean capture hides our windows and then has to know the hide reached
 * the compositor before it shoots. Counting our own frames does not say so:
 * a frame callback runs before the traversal that sends the change, a
 * window-alpha update travels one-way through the window manager, and
 * SurfaceFlinger latches on its own schedule (the floating menu in the first
 * "Capture Screen" shot, 2026-11-28: gone with ten frames, there with two).
 *
 * The report: [hide] makes the window's root draw nothing
 * ([View.setTransitionAlpha], which multiplies with the root's own alpha
 * and so leaves a root that animates its alpha alone), and a
 * [SurfaceControl.Transaction.addTransactionCommittedListener] rides that
 * same frame ([android.view.AttachedSurfaceControl.applyTransactionOnDraw]).
 * ViewRootImpl merges the transaction into the frame's own buffer
 * transaction, and SurfaceFlinger sends on-commit callbacks right after it
 * latches buffers, before it composites (read in the Android 13 to 16
 * ViewRootImpl and the Android 13 and 15 SurfaceFlinger; the listener is
 * API 33). So the report means: the empty frame is in SurfaceFlinger's
 * state, and a screenshot asked for now cannot show the window.
 *
 * That holds when the empty frame is drawn, and two cases are known where
 * it is not and the report comes all the same. ViewRootImpl applies the
 * transaction on its own, with no frame behind it, when the window's
 * renderer is not enabled at the call (its isHardwareEnabled, which nothing
 * public asks: [View.isHardwareAccelerated], all [Platform.canReport] has,
 * says only that the window was set up with a renderer), and when the draw
 * produces no buffer (read in the Android 16 ViewRootImpl). Such a report
 * is early and says nothing about the window, and nothing public tells it
 * from a true one. What is left then is what every capture had before
 * reports existed, no less: the window-alpha hide and the two frames
 * [OverlayHost.OverlayState.awaitHidden] always waits. It is logged as
 * acknowledged all the same. No ordinary state of a visible overlay is
 * known to do either (found in review, 2026-11-29; never reproduced).
 *
 * The window-alpha hide the callers already do stays as it is. It cannot
 * carry the listener, and it is the only hide where [hide] returns null.
 *
 * Main-thread only, like every window mutation in this app.
 */
internal object CompositorAck {

    /** Failure bound on one report: past this the capture goes on without
     *  it (the window-alpha hide has had that long too). The size of the
     *  mirror's freshness budget, which was sized to clear a settled Thor
     *  screen's roughly 100 ms composition tick; a report normally arrives
     *  within a frame or two. */
    const val TIMEOUT_MS = 250L

    /**
     * Frames a mirrored stream (MediaProjection's whole-display mirror) is
     * given after a report before the hide counts as out of the frames it
     * DELIVERS. The report says SurfaceFlinger has the hide. The mirror's
     * frame that shows it is drawn in the composition that report came out
     * of and reaches the reader a moment later, so the newest frame in hand
     * as the report lands is as likely the one before.
     *
     * A wait, not a proof: a mirror more than this late still hands over
     * the older frame. Frames carry no mark of the state they show, and a
     * wait for "the next delivery" never ends on a still screen, where the
     * hide's own frame may be the last one and already in. Not for a
     * screenshot, which is composed when asked for. Only after a report:
     * the two-frame estimate that stands in where there is none is counted
     * from the hide, as it always was.
     */
    const val MIRROR_FRAMES = 2

    /** What the platform can do for one window. A seam for tests, where
     *  nothing composites (precedent: [OwnWindowClock.now]). */
    interface Platform {
        /** Whether [root]'s next frame can carry a commit listener. */
        fun canReport(root: View): Boolean

        /** Run [onCommitted] on the main thread once SurfaceFlinger has
         *  latched [root]'s next frame. False when it could not be
         *  attached; [onCommitted] then never runs. */
        fun onNextFrameCommitted(root: View, onCommitted: () -> Unit): Boolean
    }

    internal var platform: Platform = FrameworkPlatform

    /**
     * Make [root], a window's root view, draw nothing, and report when
     * SurfaceFlinger has that frame. Null, with [root] left as it was, when
     * this window has no such report: below API 33, not attached, not
     * hardware accelerated (the transaction would apply at once, ahead of
     * the frame), root not visible or without a size (no frame is drawn, and
     * on Android 13 the transaction then waits for the next one that is),
     * display off. The caller keeps its frame count for those. Undo with
     * [show]. A report that comes is not always a true one: see the class
     * comment for the two cases this cannot rule out.
     */
    fun hide(root: View): Deferred<Unit>? {
        if (!platform.canReport(root)) return null
        val committed = CompletableDeferred<Unit>()
        val before = root.transitionAlpha
        // A frame has to be drawn for the listener to ride: the alpha
        // change invalidates, and a root already empty is invalidated
        // outright.
        if (before != 0f) root.transitionAlpha = 0f else root.invalidate()
        val attached = try {
            platform.onNextFrameCommitted(root) { committed.complete(Unit) }
        } catch (_: Exception) {
            false
        }
        if (!attached) {
            if (before != 0f) root.transitionAlpha = before
            return null
        }
        return committed
    }

    /** Let [root] draw again after [hide]. Safe on a root never hidden and
     *  safe twice. */
    fun show(root: View) {
        if (root.transitionAlpha != 1f) root.transitionAlpha = 1f
    }

    private object FrameworkPlatform : Platform {
        private val main = Handler(Looper.getMainLooper())

        override fun canReport(root: View): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                root.isAttachedToWindow &&
                root.isHardwareAccelerated &&
                root.visibility == View.VISIBLE &&
                root.width > 0 && root.height > 0 &&
                root.display?.state != Display.STATE_OFF

        override fun onNextFrameCommitted(root: View, onCommitted: () -> Unit): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && attach(root, onCommitted)

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        private fun attach(root: View, onCommitted: () -> Unit): Boolean {
            val surface = root.rootSurfaceControl ?: return false
            // Never closed here: Android 13 keeps this object until the
            // render thread merges it, later releases merge it at once.
            val transaction = SurfaceControl.Transaction()
            // The callback arrives on a binder thread. Front of the main
            // queue, as ViewRootImpl does with its own commit callbacks:
            // whoever waits hears as soon as the main thread is free.
            transaction.addTransactionCommittedListener({ main.postAtFrontOfQueue(it) }) { onCommitted() }
            return surface.applyTransactionOnDraw(transaction)
        }
    }
}

/** Suspend for [frames] of this thread's Choreographer frames: the estimate
 *  of commit latency the capture paths have always used, and still the only
 *  one where [CompositorAck.hide] has no report. Needs a Looper thread. */
internal suspend fun awaitFrames(frames: Int) {
    repeat(frames) {
        suspendCancellableCoroutine<Unit> { cont ->
            Choreographer.getInstance().postFrameCallback {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }
}
