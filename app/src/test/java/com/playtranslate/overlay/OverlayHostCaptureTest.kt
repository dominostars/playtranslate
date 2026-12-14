package com.playtranslate.overlay

import android.content.Context
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

/**
 * A clean capture's hide. First what it waits on before it shoots:
 * SurfaceFlinger's commit report for every window it blanked and every one
 * just removed ([CompositorAck]), with the two-frame count as the floor and
 * as the stand-in where a window cannot report.
 *
 * Then: a window added while a clean capture of its display is in flight goes up
 * blanked and comes back with that capture's restore, so it can't reach a
 * frame stamped free of our overlays (Codex 2026-09-27: a translation-error
 * pill reported mid-capture could). Windows on other displays, and windows
 * added once the capture restored, go up as given.
 *
 * Last: a window hidden without being removed ([OverlayHost.setWindowHidden],
 * the capture sheet aside under a page) is a third writer of a window's
 * alpha, and each order it can meet a capture's blank and restore in ends
 * with the window as its owner last asked.
 */
@RunWith(RobolectricTestRunner::class)
class OverlayHostCaptureTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val host = OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    private val wm = OwnWindows.manager(ctx)!!
    private val display = Display.DEFAULT_DISPLAY

    private fun add(alpha: Float = 1f, displayId: Int = display): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            100, 100, 0,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, android.graphics.PixelFormat.TRANSLUCENT,
        ).apply { this.alpha = alpha }
        host.addOverlayWindow(View(ctx), wm, params, displayId, OverlayPlacement.Fixed)
        return params
    }

    private val frameworkPlatform = CompositorAck.platform
    private val scope = CoroutineScope(Dispatchers.Main)

    @After fun tearDown() {
        scope.cancel()
        ShadowChoreographer.setPaused(false)
        host.removeAll()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        CompositorAck.platform = frameworkPlatform
    }

    /** SurfaceFlinger's commit reports, given when the test says. Nothing
     *  composites under Robolectric, so the real ones never come. */
    private class Reports(private val able: Boolean) : CompositorAck.Platform {
        val asked = mutableListOf<View>()

        /** Windows that cannot report though the others can: a root that
         *  is hidden draws no frame for a report to ride. */
        val mute = mutableSetOf<View>()
        private val waiting = mutableListOf<() -> Unit>()

        override fun canReport(root: View) = able && root !in mute

        override fun onNextFrameCommitted(root: View, onCommitted: () -> Unit): Boolean {
            asked += root
            waiting += onCommitted
            return true
        }

        fun reportOne() = waiting.removeAt(0)()

        fun reportAll() {
            while (waiting.isNotEmpty()) reportOne()
        }
    }

    /** Install the test's reports, and frames that come only as the looper
     *  clock moves (16 ms apart), so "before the two frames" is a moment a
     *  test can stand in. */
    private fun reports(able: Boolean = true): Reports {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        return Reports(able).also { CompositorAck.platform = it }
    }

    private fun addView(): View {
        val view = View(ctx)
        val params = WindowManager.LayoutParams(
            100, 100, 0,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, android.graphics.PixelFormat.TRANSLUCENT,
        )
        host.addOverlayWindow(view, wm, params, display, OverlayPlacement.Fixed)
        return view
    }

    /** Run what is due; with [ms], move the clock that far a frame at a
     *  time, which is how paced frames are delivered. */
    private fun idle(ms: Long = 0) {
        val looper = shadowOf(Looper.getMainLooper())
        if (ms == 0L) {
            looper.idle()
            return
        }
        var left = ms
        while (left > 0) {
            val step = minOf(16L, left)
            looper.idleFor(Duration.ofMillis(step))
            left -= step
        }
    }

    /** Start waiting on [capture]'s hide, as a capture path does; the
     *  returned read is null while it still waits. */
    private fun waitOn(capture: OverlayHost.OverlayState): () -> OverlayHost.HideProof? {
        var proof: OverlayHost.HideProof? = null
        scope.launch { proof = capture.awaitHidden() }
        return { proof }
    }

    // ── The hide's commit report ─────────────────────────────────────────

    @Test fun `a capture does not go on before every window it blanked has been reported gone`() {
        val reports = reports()
        val first = addView()
        val second = addView()

        val capture = host.prepareForCleanCapture(display)
        assertEquals(listOf(first, second), reports.asked)
        assertEquals("each draws nothing for the report to ride", 0f, first.transitionAlpha)
        assertEquals(0f, second.transitionAlpha)
        val proof = waitOn(capture)

        idle(100)
        assertNull("two frames are not a report", proof())
        assertFalse(capture.anyHideReported)
        reports.reportOne()
        idle()
        assertNull("one window may still be in the frames", proof())
        reports.reportOne()
        idle()
        assertEquals(OverlayHost.HideProof.ACKNOWLEDGED, proof())
        assertTrue("what a mirrored stream's capture gives its extra frames after", capture.anyHideReported)

        host.restoreAfterCapture(capture)
        assertEquals(1f, first.transitionAlpha)
        host.restoreAfterCapture(capture)   // the finally
        assertEquals(1f, second.transitionAlpha)
    }

    @Test fun `a report that beats the two frames still waits them out`() {
        val reports = reports()
        addView()
        val capture = host.prepareForCleanCapture(display)
        val proof = waitOn(capture)

        reports.reportAll()
        idle()
        assertNull("the frame count is the floor", proof())
        idle(100)
        assertEquals(OverlayHost.HideProof.ACKNOWLEDGED, proof())
        host.restoreAfterCapture(capture)
    }

    @Test fun `a window just removed is waited on too`() {
        val reports = reports()
        val menu = addView()
        host.removeOverlayWindow(menu)
        assertEquals("the removal asks for its own report", listOf(menu), reports.asked)
        assertTrue(WindowChurnGate.hasUncompositedGhostOn(display))

        val capture = host.prepareForCleanCapture(display)
        val proof = waitOn(capture)
        idle(100)
        assertNull("it may still be in the frames", proof())

        reports.reportAll()
        idle()
        assertEquals("the report is all a screenshot waits for", OverlayHost.HideProof.ACKNOWLEDGED, proof())
        host.restoreAfterCapture(capture)
    }

    @Test fun `a removed window counts for two more frames after its report, for a mirrored stream`() {
        val reports = reports()
        val menu = addView()
        host.removeOverlayWindow(menu)

        reports.reportAll()
        idle()
        assertTrue(
            "the stream's frame that shows it gone is still on its way",
            WindowChurnGate.hasUncompositedGhostOn(display),
        )
        val during = host.prepareForCleanCapture(display)
        assertTrue("so a capture of the stream does not take the frame in hand", during.uncompositedGhost)
        assertTrue("and its report is one that capture counts", during.anyHideReported)
        val proof = waitOn(during)
        idle(16)
        assertTrue("one frame is not two", WindowChurnGate.hasUncompositedGhostOn(display))

        idle(100)
        assertFalse(WindowChurnGate.hasUncompositedGhostOn(display))
        assertEquals(
            "nothing but the frame count held this capture: the report was in",
            OverlayHost.HideProof.ACKNOWLEDGED, proof(),
        )
        host.restoreAfterCapture(during)

        val after = host.prepareForCleanCapture(display)
        assertFalse(after.uncompositedGhost)
        host.restoreAfterCapture(after)
    }

    @Test fun `a removed window that cannot report counts for the two frames it always did`() {
        reports(able = false)
        val menu = addView()
        host.removeOverlayWindow(menu)

        assertTrue(WindowChurnGate.hasUncompositedGhostOn(display))
        idle(16)
        assertTrue("one frame is not two", WindowChurnGate.hasUncompositedGhostOn(display))
        idle(16)
        assertFalse("and no frames on top of the estimate", WindowChurnGate.hasUncompositedGhostOn(display))
    }

    @Test fun `where a window cannot report, the two frames stand for it as they did`() {
        val reports = reports(able = false)
        val view = addView()

        val capture = host.prepareForCleanCapture(display)
        assertTrue(reports.asked.isEmpty())
        assertEquals("its drawing is left alone", 1f, view.transitionAlpha)
        val proof = waitOn(capture)
        idle()
        assertNull(proof())
        idle(100)
        assertEquals(OverlayHost.HideProof.ESTIMATED, proof())
        assertFalse("no report came: a mirrored stream is owed no frames on top", capture.anyHideReported)
        host.restoreAfterCapture(capture)
    }

    @Test fun `a removed window's two-frame estimate is not a report`() {
        val reports = reports()
        val menu = addView()
        reports.mute += menu
        host.removeOverlayWindow(menu)
        assertTrue(reports.asked.isEmpty())
        assertTrue(WindowChurnGate.hasUncompositedGhostOn(display))

        val capture = host.prepareForCleanCapture(display)
        assertTrue("the capture waits on it all the same", capture.uncompositedGhost)
        val proof = waitOn(capture)
        idle(100)
        assertEquals(OverlayHost.HideProof.ESTIMATED, proof())
        assertFalse(
            "the estimate already stands for commit and delivery: no frames on top",
            capture.anyHideReported,
        )
        host.restoreAfterCapture(capture)
    }

    @Test fun `a report that came counts though another's never did`() {
        val reports = reports()
        addView()
        addView()

        val capture = host.prepareForCleanCapture(display)
        val proof = waitOn(capture)
        idle(CompositorAck.TIMEOUT_MS - 50)
        assertNull(proof())
        reports.reportOne()
        idle(100)
        assertEquals("one window never reported", OverlayHost.HideProof.TIMED_OUT, proof())
        assertTrue(
            "the stream is still owed its frames after the one that did, just before the bound",
            capture.anyHideReported,
        )
        host.restoreAfterCapture(capture)
    }

    @Test fun `a window that cannot report does not end the wait for one that can`() {
        val reports = reports()
        val hidden = addView()
        reports.mute += hidden
        val shown = addView()

        val capture = host.prepareForCleanCapture(display)
        assertEquals(listOf(shown), reports.asked)
        val proof = waitOn(capture)
        idle(100)
        assertNull("the two frames stand for the one window, not for the other's report", proof())
        assertFalse(capture.anyHideReported)

        reports.reportAll()
        idle()
        assertEquals("not every hide was reported", OverlayHost.HideProof.ESTIMATED, proof())
        assertTrue(
            "but one was: what a mirrored stream's capture gives its extra frames after",
            capture.anyHideReported,
        )
        host.restoreAfterCapture(capture)
    }

    @Test fun `a report that never comes is waited on once, and that window is not asked again`() {
        val reports = reports()
        addView()

        val first = host.prepareForCleanCapture(display)
        val proof = waitOn(first)
        idle(CompositorAck.TIMEOUT_MS - 50)
        assertNull(proof())
        idle(100)
        assertEquals(OverlayHost.HideProof.TIMED_OUT, proof())
        assertFalse("nothing came: no frames on top of the bound", first.anyHideReported)
        host.restoreAfterCapture(first)

        val second = host.prepareForCleanCapture(display)
        assertEquals("asked the once", 1, reports.asked.size)
        val again = waitOn(second)
        idle(100)
        assertEquals("the frame count alone, with no wait on a report", OverlayHost.HideProof.ESTIMATED, again())
        host.restoreAfterCapture(second)
    }

    // ── Windows added while a capture is in flight ───────────────────────

    @Test fun `a window added during a clean capture goes up blanked and comes back with it`() {
        val before = add()
        val capture = host.prepareForCleanCapture(display)
        val during = add()
        val dimmed = add(alpha = 0.5f)

        assertEquals(0f, before.alpha)
        assertEquals("added mid-capture: kept out of the frame", 0f, during.alpha)
        assertEquals(0f, dimmed.alpha)

        host.restoreAfterCapture(capture)

        assertEquals(1f, before.alpha)
        assertEquals(1f, during.alpha)
        assertEquals("back at the alpha it was added with", 0.5f, dimmed.alpha)
    }

    @Test fun `once the capture restored, a window goes up as given, even if the restore runs again`() {
        val capture = host.prepareForCleanCapture(display)
        host.restoreAfterCapture(capture)   // the fast path, as the screenshot lands

        val after = add()
        assertEquals("the capture is over: nothing holds it back", 1f, after.alpha)

        host.restoreAfterCapture(capture)   // the finally
        assertEquals(1f, after.alpha)
    }

    @Test fun `a capture of another display leaves this one's new windows alone`() {
        val capture = host.prepareForCleanCapture(display + 1)
        val here = add()
        assertEquals(1f, here.alpha)
        host.restoreAfterCapture(capture)
    }

    // ── A window hidden without being removed ────────────────────────────

    /** A window as a sheet has it: touchable, focusable, watching for
     *  touches outside it. */
    private fun sheetWindow(alpha: Float = 1f): Pair<View, WindowManager.LayoutParams> {
        val view = View(ctx)
        val params = WindowManager.LayoutParams(
            100, 100, 0,
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, android.graphics.PixelFormat.TRANSLUCENT,
        ).apply { this.alpha = alpha }
        host.addOverlayWindow(view, wm, params, display, OverlayPlacement.Fixed)
        return view to params
    }

    private fun WindowManager.LayoutParams.has(flag: Int) = flags and flag != 0

    // Mutations: the window keeps its alpha; it stays touchable, focusable
    // or still hears touches outside it; it comes back at full alpha.
    @Test fun `a hidden window shows nothing and takes no touch, key or outside touch, and comes back at its own alpha`() {
        val (view, params) = sheetWindow(alpha = 0.5f)

        host.setWindowHidden(view, true)

        assertEquals(0f, params.alpha)
        assertTrue(params.has(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        assertTrue(params.has(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE))
        assertFalse(params.has(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))

        host.setWindowHidden(view, false)

        assertEquals("the alpha it was hidden at", 0.5f, params.alpha)
    }

    // Mutation: a second hide takes the hidden alpha, 0, for the window's own.
    @Test fun `hiding a window twice keeps the alpha it comes back to`() {
        val (view, params) = sheetWindow(alpha = 0.5f)

        host.setWindowHidden(view, true)
        host.setWindowHidden(view, true)
        host.setWindowHidden(view, false)

        assertEquals(0.5f, params.alpha)
    }

    // hide, capture, restore, show. Mutations: the capture blanks the
    // hidden window and its restore shows it; the capture waits on a report
    // from it.
    @Test fun `a capture that starts while a window is hidden leaves it alone`() {
        val reports = reports()
        val (view, params) = sheetWindow()
        host.setWindowHidden(view, true)

        val capture = host.prepareForCleanCapture(display)
        assertFalse("nothing to blank", capture.blankedAnything)
        assertTrue("no report asked of it", reports.asked.isEmpty())
        host.restoreAfterCapture(capture)

        assertEquals("still hidden", 0f, params.alpha)
        host.setWindowHidden(view, false)
        assertEquals(1f, params.alpha)
    }

    // capture, hide, restore, show. Mutations: the restore puts the hidden
    // window back on the screen; the window comes back at the blank's
    // alpha, 0; it comes back drawing nothing, the blank's empty frame
    // never undone.
    @Test fun `a window hidden while a capture has it blanked stays hidden at the restore, and comes back as the capture found it`() {
        reports()
        val (view, params) = sheetWindow(alpha = 0.5f)
        val capture = host.prepareForCleanCapture(display)
        assertEquals("blanked, and asked to draw nothing", 0f, view.transitionAlpha)

        host.setWindowHidden(view, true)
        host.restoreAfterCapture(capture)

        assertEquals("the restore leaves it hidden", 0f, params.alpha)
        assertEquals("but lets it draw again", 1f, view.transitionAlpha)
        host.setWindowHidden(view, false)
        assertEquals("the alpha the capture found, not its blank", 0.5f, params.alpha)
    }

    // hide, capture, show, restore. Mutations: the window is shown into the
    // capture's frame; it is never shown, no restore knowing of it.
    @Test fun `a window shown again during a capture stays out of its frame and comes back with it`() {
        val (view, params) = sheetWindow(alpha = 0.5f)
        host.setWindowHidden(view, true)
        val capture = host.prepareForCleanCapture(display)

        host.setWindowHidden(view, false)
        assertEquals("kept out of the frame", 0f, params.alpha)

        host.restoreAfterCapture(capture)
        assertEquals(0.5f, params.alpha)
    }

    // capture, hide, show, restore. Mutation: the show does not know the
    // capture already holds the window, and shows it into the frame.
    @Test fun `a window hidden and shown again inside one capture comes back with it, once`() {
        val (view, params) = sheetWindow()
        val capture = host.prepareForCleanCapture(display)

        host.setWindowHidden(view, true)
        host.setWindowHidden(view, false)
        assertEquals("the capture is still in flight", 0f, params.alpha)

        host.restoreAfterCapture(capture)
        assertEquals(1f, params.alpha)
    }

    // Mutation: a window removed while hidden counts as one that was
    // showing, and a capture waits on a hide that produces no frame.
    @Test fun `a window removed while hidden is no window a capture waits on`() {
        val (view, _) = sheetWindow()
        host.setWindowHidden(view, true)

        host.removeOverlayWindow(view)

        assertFalse(WindowChurnGate.hasUncompositedGhostOn(display))
    }

    // Mutation: hiding reaches for a window the host does not hold.
    @Test fun `hiding a view that is no window of the host does nothing`() {
        host.setWindowHidden(View(ctx), true)
        host.setWindowHidden(View(ctx), false)
    }
}
