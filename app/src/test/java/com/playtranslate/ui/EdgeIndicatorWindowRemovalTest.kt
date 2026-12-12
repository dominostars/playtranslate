package com.playtranslate.ui

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Looper
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.overlay.OverlayHost
import com.playtranslate.overlay.OverlayPlacement
import com.playtranslate.overlay.OwnWindows
import com.playtranslate.overlay.WindowChurnGate
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * The edge indicator's two views when the window they are in is removed the
 * way every overlay window of the app is: [OverlayHost.removeOverlayWindow],
 * which ends in the deferred [WindowManager.removeView] ([WindowChurnGate]).
 * The platform does not tell a view of such a window that it stopped being
 * visible ([android.view.View.onVisibilityAggregated] is skipped: the root
 * has lost its parent by the time the detach is dispatched), so each view's
 * detach hook has to stop its own motion. An endless animator left running
 * is held by the main thread's animation loop and holds its view, the view's
 * parent and so the whole closed sheet: on a device, one sheet a capture
 * (the heap dump of 2026-12-12).
 *
 * Pins: the ring breathes and a working rail sweeps while their window is
 * up; after the removal the root is out of its window, the ring is not
 * breathing and the rail is not sweeping; the same root added again runs
 * both again.
 *
 * What is read is each view's own state (its animator field, through
 * [EdgeRingView.isBreathing] and [EdgeRailView.isSweeping]), not an animator
 * running on: Robolectric makes an endless repeat finite
 * (ShadowValueAnimator.setRepeatCount), so here the animator ends by itself
 * and holds nothing. Native graphics, because a legacy window never attaches
 * its content view ([EdgeIndicatorTest]'s class doc).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EdgeIndicatorWindowRemovalTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val host = OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    private val wm = OwnWindows.manager(ctx)!!

    private val indicator = EdgeIndicator(ctx, Color.RED, sheetCornerRadiusPx = 21f)

    /** A window's root holding the two views, as the sheet's root does. */
    private val root = FrameLayout(ctx).apply {
        addView(indicator.ring, MATCH, MATCH)
        addView(indicator.rail, MATCH, MATCH)
    }

    @After fun tearDown() {
        host.removeAll()
        idle(5)
    }

    private fun idle(seconds: Long) =
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    private fun add() {
        val params = WindowManager.LayoutParams(
            MATCH, MATCH, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
        )
        assertTrue(host.addOverlayWindow(root, wm, params, Display.DEFAULT_DISPLAY, OverlayPlacement.Fixed))
        idle(1)
        assertTrue("precondition: the root is in its window", root.isAttachedToWindow)
    }

    /** Remove the window as the app does, and let the gate's deferred
     *  removal land. */
    private fun remove() {
        assertTrue(host.removeOverlayWindow(root))
        idle(WindowChurnGate.MAX_LINGER_MS / 1000 + 1)
        assertFalse("precondition: the root is out of its window", root.isAttachedToWindow)
    }

    @Test fun `the ring breathes and a working rail sweeps while their window is up`() {
        indicator.working = true
        add()

        assertTrue(indicator.ring.isBreathing)
        assertTrue(indicator.rail.isSweeping)
    }

    @Test fun `a removed window stops the ring's breathe`() {
        add()
        assertTrue("precondition: breathing while shown", indicator.ring.isBreathing)

        remove()

        assertFalse(indicator.ring.isBreathing)
    }

    @Test fun `a removed window stops a working rail's sweep`() {
        indicator.working = true
        add()
        assertTrue("precondition: sweeping while shown and working", indicator.rail.isSweeping)

        remove()

        assertFalse(indicator.rail.isSweeping)
    }

    @Test fun `the same root added again runs both again`() {
        indicator.working = true
        add()
        remove()

        add()

        assertTrue(indicator.ring.isBreathing)
        assertTrue(indicator.rail.isSweeping)
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    }
}
