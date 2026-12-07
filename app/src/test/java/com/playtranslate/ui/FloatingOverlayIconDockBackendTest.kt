package com.playtranslate.ui

import android.content.Context
import android.graphics.PixelFormat
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.overlay.CutoutArea
import com.playtranslate.overlay.OverlayEnvironment
import com.playtranslate.overlay.Sides
import com.playtranslate.testutil.testEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Which bars the floating icon's dock stays inboard of depends on where its
 * window lies in Z, which the environment knows ([com.playtranslate.overlay.OverlayEnvironment.dockLines]).
 * Below the bars (TYPE_APPLICATION_OVERLAY, the MediaProjection backend) a
 * shown navigation bar would cover it, so the dock line moves inboard of the
 * bar. Above them (an accessibility overlay) nothing covers it: it docks on
 * the display edge, visible and reachable over the buttons. An inboard dock
 * there hid the window's outer half over the bar's inner strip while that
 * half kept the bar's touches (Codex adversarial review, 2026-10-10).
 *
 * A display cutout is the same on both: it does not move the dock line of
 * the edge it is on, and the icon's window keeps off it by its height
 * ([IconDock.place], which has the rule and where it does not apply).
 */
@RunWith(RobolectricTestRunner::class)
class FloatingOverlayIconDockBackendTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val view = FloatingOverlayIcon(ctx).viewSizePx

    /** The icon's window as the host's layout places it at rest on the right
     *  edge's [fraction] slot in [env]. */
    private fun rest(env: OverlayEnvironment, fraction: Float = 0.5f): WindowManager.LayoutParams {
        val icon = FloatingOverlayIcon(ctx)
        val p = WindowManager.LayoutParams(
            icon.viewSizePx, icon.viewSizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        )
        icon.setSlot(FloatingOverlayIcon.Edge.RIGHT.ordinal, fraction)
        icon.layoutAtRest(env, p)
        return p
    }

    /** The icon's dock line on the right edge's middle slot over a 1080x2400
     *  display whose navigation bar is 84 px wide on the right, on the
     *  backend whose windows lie [belowBars] or above them. */
    private fun dockX(belowBars: Boolean): Int =
        rest(testEnvironment(W, H, belowBars = belowBars, shownBars = Sides(0, 0, 84, 0))).x + view / 2

    @Test
    fun `below the bars, a right dock sits inboard of the right bar`() {
        assertEquals(W - 84, dockX(belowBars = true))
    }

    @Test
    fun `above the bars, the same display docks on its edge`() {
        assertEquals(W, dockX(belowBars = false))
    }

    @Test
    fun `a cutout on the icon's edge leaves the icon on the display edge, off the cutout's stretch, on both backends`() {
        // The middle of the right edge, where the middle slot is.
        val camera = CutoutArea(top = H / 2 - 50, bottom = H / 2 + 50, depth = 90)
        for (belowBars in listOf(true, false)) {
            val with = testEnvironment(W, H, belowBars = belowBars, cutoutRight = camera)
            val without = testEnvironment(W, H, belowBars = belowBars)

            val level = rest(with)
            assertEquals("belowBars=$belowBars: on the edge", W, level.x + view / 2)
            assertTrue(
                "belowBars=$belowBars: the middle slot is level with the cutout",
                rest(without).y < camera.bottom && rest(without).y + view > camera.top,
            )
            assertTrue(
                "belowBars=$belowBars: off its stretch, window ${level.y}..${level.y + view}",
                level.y + view <= camera.top || level.y >= camera.bottom,
            )

            val away = rest(with, fraction = 0f)
            assertEquals("belowBars=$belowBars: on the edge", W, away.x + view / 2)
            assertEquals("belowBars=$belowBars: at the slot's own height", rest(without, fraction = 0f).y, away.y)
        }
    }

    private companion object {
        const val W = 1080
        const val H = 2400
    }
}
