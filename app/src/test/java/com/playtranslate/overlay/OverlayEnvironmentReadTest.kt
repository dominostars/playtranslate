package com.playtranslate.overlay

import android.graphics.Insets
import android.graphics.Rect
import android.view.DisplayCutout
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowMetrics
import com.playtranslate.DisplayGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * [OverlayEnvironment.from]: what the environment takes from one
 * window-metrics answer, run against the platform's own objects. A 1604x720
 * phone in landscape whose camera is a 72 px stretch of one side edge, 84 px
 * deep, which the platform reports twice over: as a safe inset of 84 px the
 * length of that edge, and as the rectangle the camera is in. The query
 * behind the answer is not run here: this JVM's window manager reports no
 * cutout.
 */
@RunWith(RobolectricTestRunner::class)
class OverlayEnvironmentReadTest {

    private val width = 1604
    private val height = 720

    /** The answer for a display with [cutout], whose safe insets are [safe],
     *  under an app that shows the bars [bars]. */
    private fun metrics(cutout: DisplayCutout?, safe: Insets = Insets.NONE, bars: Insets = Insets.NONE): WindowMetrics {
        val insets = WindowInsets.Builder()
            .setDisplayCutout(cutout)
            .setInsets(WindowInsets.Type.displayCutout(), safe)
            .setInsets(WindowInsets.Type.navigationBars(), bars)
            .setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(), bars)
            .build()
        return WindowMetrics(Rect(0, 0, width, height), insets, 1f)
    }

    private fun read(metrics: WindowMetrics, belowBars: Boolean = false) =
        OverlayEnvironment.from(metrics, Surface.ROTATION_90, belowBars)!!

    @Test fun `a camera on the left edge is that edge's area, and its inset stays what content keeps clear of`() {
        val safe = Insets.of(84, 0, 0, 0)
        val env = read(metrics(DisplayCutout(safe, Rect(0, 324, 84, 396), null, null, null), safe))
        assertEquals(DisplayGeometry(width, height, Surface.ROTATION_90), env.geometry)
        assertEquals(CutoutArea(top = 324, bottom = 396, depth = 84), env.cutoutArea(left = true))
        assertNull(env.cutoutArea(left = false))
        assertEquals(Sides(84, 0, 0, 0), env.covered)
        assertEquals(Sides.NONE, env.dockLines)
    }

    @Test fun `a camera on the right edge is that edge's area, its depth counted from that edge`() {
        val safe = Insets.of(0, 0, 84, 0)
        val env = read(metrics(DisplayCutout(safe, null, null, Rect(width - 84, 324, width, 396), null), safe))
        assertEquals(CutoutArea(top = 324, bottom = 396, depth = 84), env.cutoutArea(left = false))
        assertNull(env.cutoutArea(left = true))
        assertEquals(Sides(0, 0, 84, 0), env.covered)
        assertEquals(Sides.NONE, env.dockLines)
    }

    @Test fun `curved edges stay in the dock lines, beside a camera and without one`() {
        val safe = Insets.of(84, 12, 20, 12)
        val curves = Insets.of(30, 12, 20, 12)
        val env = read(metrics(DisplayCutout(safe, Rect(0, 324, 84, 396), null, null, null, curves), safe))
        assertEquals("left: the curve beside the camera; the others: their insets", Sides(30, 12, 20, 12), env.dockLines)
        assertEquals(Sides(84, 12, 20, 12), env.covered)
    }

    @Test fun `a camera on the top edge, as in portrait, is no side's area and its inset stays in the dock lines`() {
        val safe = Insets.of(0, 84, 0, 0)
        val env = read(metrics(DisplayCutout(safe, null, Rect(324, 0, 396, 84), null, null), safe))
        assertNull(env.cutoutArea(left = true))
        assertNull(env.cutoutArea(left = false))
        assertEquals(Sides(0, 84, 0, 0), env.dockLines)
    }

    @Test fun `a display with no cutout has no area and no inset`() {
        val env = read(metrics(cutout = null))
        assertNull(env.cutoutArea(left = true))
        assertNull(env.cutoutArea(left = false))
        assertEquals(Sides.NONE, env.covered)
        assertEquals(Sides.NONE, env.dockLines)
    }

    @Test fun `a shown bar is in the dock lines below the bars and not above them, beside a camera on the other edge`() {
        val safe = Insets.of(84, 0, 0, 0)
        val answer = metrics(DisplayCutout(safe, Rect(0, 324, 84, 396), null, null, null), safe, bars = Insets.of(0, 0, 84, 0))
        assertEquals(Sides(0, 0, 84, 0), read(answer, belowBars = true).dockLines)
        assertEquals(Sides(84, 0, 84, 0), read(answer, belowBars = true).covered)
        assertEquals(Sides.NONE, read(answer, belowBars = false).dockLines)
    }

    @Test fun `an answer with no size is no environment`() {
        val empty = WindowMetrics(Rect(0, 0, 0, 0), WindowInsets.Builder().build(), 1f)
        assertNull(OverlayEnvironment.from(empty, Surface.ROTATION_0, belowBars = false))
    }
}
