package com.playtranslate.ui

import com.playtranslate.overlay.CutoutArea
import com.playtranslate.overlay.OverlayEnvironment
import com.playtranslate.overlay.Sides
import com.playtranslate.testutil.testEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [IconDock]: where the floating icon's window goes for a dock slot, per
 * rotation, bar side and cutout. Numbers are the Moto G (2025)'s: a 720x1604
 * display at 280 dpi, an 84 px (48 dp) three-button navigation bar that sits
 * at the bottom in portrait, on the right in rotation 90 and on the left in
 * rotation 270, an 80 dp (140 px) icon window and the 48 dp (84 px) gesture
 * clearance. The window's centre sits on the dock line, so x is the line less
 * half the window. The camera's numbers are an example, not that phone's: a
 * cutout 72 px long in the middle of a side edge in landscape, 84 px deep.
 */
class IconDockTest {

    private val view = 140
    private val half = view / 2
    private val gesture = 84
    private val bar = 84
    private val none = Sides.NONE

    /** The camera's stretch of a landscape side edge, and the two centres at
     *  which the window meets it without standing over it. */
    private val camera = CutoutArea(top = 324, bottom = 396, depth = 84)
    private val above = camera.top - half
    private val below = camera.bottom + half

    /** A display whose shown bars are [bars], on the backend whose windows
     *  lie below them. */
    private fun bars(screenW: Int, screenH: Int, bars: Sides) = testEnvironment(screenW, screenH, shownBars = bars)

    /** The phone in landscape with its camera on the left edge, the right,
     *  or neither, and nothing else on the display. */
    private fun landscape(left: CutoutArea? = null, right: CutoutArea? = null, belowBars: Boolean = true) =
        testEnvironment(1604, 720, belowBars = belowBars, cutoutLeft = left, cutoutRight = right)

    private fun place(env: OverlayEnvironment, left: Boolean, f: Float = 0.5f) =
        IconDock.place(env, left, f, view, gesture)

    private fun place(screenW: Int, screenH: Int, insets: Sides, left: Boolean, f: Float = 0.5f) =
        place(bars(screenW, screenH, insets), left, f)

    @Test fun `portrait with the bar at the bottom puts both docks on the display edge`() {
        val insets = Sides(0, 0, 0, bar)
        assertEquals(720 - half, place(720, 1604, insets, left = false).x)
        assertEquals(-half, place(720, 1604, insets, left = true).x)
    }

    @Test fun `a bar on the bottom edge lifts the range by its height, and the whole disc clears it`() {
        val insets = Sides(0, 0, 0, bar)
        val shown = IconDock.verticalRange(bars(720, 1604, insets), gesture)
        val hidden = IconDock.verticalRange(bars(720, 1604, none), gesture)
        assertEquals(84..1520, hidden)
        assertEquals("the clearance inside the bar's dock line", 84..(1604 - bar - gesture), shown)
        val lowest = IconDock.centreY(bars(720, 1604, insets), gesture, 1f)
        assertTrue("the disc's bottom above the bar", lowest + half <= 1604 - bar)
        assertEquals(802 - half, place(720, 1604, none, left = false).y)
    }

    @Test fun `rotation 90 with the bar on the right moves the right dock inboard and leaves the left`() {
        val insets = Sides(0, 0, bar, 0)
        assertEquals("line on the bar's inner edge", 1604 - bar - half, place(1604, 720, insets, left = false).x)
        assertEquals(-half, place(1604, 720, insets, left = true).x)
    }

    @Test fun `rotation 270 with the bar on the left moves the left dock inboard and keeps the right on the display edge`() {
        val insets = Sides(bar, 0, 0, 0)
        assertEquals(bar - half, place(1604, 720, insets, left = true).x)
        assertEquals("not past the display (the platform shift was 1618)", 1604 - half, place(1604, 720, insets, left = false).x)
    }

    @Test fun `a hidden bar contributes nothing so an immersive game keeps the docks on the display edges`() {
        assertEquals(-half, place(1604, 720, none, left = true).x)
        assertEquals(1604 - half, place(1604, 720, none, left = false).x)
    }

    @Test fun `a top inset lifts the range's top the same way, each edge by its own inset`() {
        val range = IconDock.verticalRange(bars(720, 1604, Sides(0, 70, 0, 120)), gesture)
        assertEquals((70 + gesture)..(1604 - 120 - gesture), range)
    }

    @Test fun `fraction round-trips through centreY, and an unset fraction reads as the middle`() {
        val env = bars(720, 1604, Sides(0, 0, 0, bar))
        for (f in listOf(0f, 0.25f, 0.5f, 0.9f, 1f)) {
            val cy = IconDock.centreY(env, gesture, f)
            assertEquals(f, IconDock.fraction(cy, env, gesture), 0.001f)
        }
        assertEquals(IconDock.centreY(env, gesture, 0.5f), IconDock.centreY(env, gesture, -1f))
        assertEquals(IconDock.centreY(env, gesture, 0.5f), IconDock.centreY(env, gesture, 7f))
    }

    @Test fun `a screen shorter than the two clearances collapses the range to the top clearance`() {
        val short = bars(720, 100, none)
        assertEquals(84..84, IconDock.verticalRange(short, gesture))
        assertEquals(84, IconDock.centreY(short, gesture, 1f))
        assertEquals(0.5f, IconDock.fraction(84, short, gesture), 0f)
    }

    // ── A cutout on the dock's edge ─────────────────────────────────────
    // The slots used are eighths of the 84..636 range, whose centres are
    // whole pixels: 0.25 is 222, 0.375 is 291, 0.5 is 360, 0.625 is 429 and
    // 0.75 is 498. The window stands over the camera's stretch for a centre
    // strictly between 254 and 466.

    @Test fun `away from the camera's height the window docks on the display edge, on either backend`() {
        for (belowBars in listOf(true, false)) {
            for (f in listOf(0f, 0.25f, 0.75f, 1f)) {
                val onLeft = landscape(left = camera, belowBars = belowBars)
                assertEquals("left f=$f", IconDock.Place(-half, IconDock.centreY(onLeft, gesture, f) - half), place(onLeft, left = true, f = f))
                val onRight = landscape(right = camera, belowBars = belowBars)
                assertEquals("right f=$f", IconDock.Place(1604 - half, IconDock.centreY(onRight, gesture, f) - half), place(onRight, left = false, f = f))
            }
        }
    }

    @Test fun `level with the camera the window rests at the nearer end of its stretch, on the edge`() {
        assertEquals("above it", IconDock.Place(-half, above - half), place(landscape(left = camera), left = true, f = 0.375f))
        assertEquals("below it", IconDock.Place(-half, below - half), place(landscape(left = camera), left = true, f = 0.625f))
        assertEquals("above it", IconDock.Place(1604 - half, above - half), place(landscape(right = camera), left = false, f = 0.375f))
        assertEquals("below it", IconDock.Place(1604 - half, below - half), place(landscape(right = camera), left = false, f = 0.625f))
    }

    @Test fun `equally near both ends, it rests above`() {
        val env = landscape(right = camera)
        assertEquals("the middle slot is the camera's middle", (camera.top + camera.bottom) / 2, IconDock.centreY(env, gesture, 0.5f))
        assertEquals(IconDock.Place(1604 - half, above - half), place(env, left = false))
    }

    @Test fun `no slot leaves the window over the camera's stretch, and every slot is on the edge`() {
        val env = landscape(left = camera)
        val range = IconDock.verticalRange(env, gesture)
        // An even window and an odd one, whose lower half is a pixel taller.
        for (size in listOf(view, view + 1)) {
            var restsAtItsTop = false
            var restsAtItsBottom = false
            for (cy in range) {
                val p = IconDock.place(env, true, IconDock.fraction(cy, env, gesture), size, gesture)
                assertEquals("on the edge for a centre of $cy", -(size / 2), p.x)
                assertTrue("clear of the stretch for a centre of $cy, size $size", p.y + size <= camera.top || p.y >= camera.bottom)
                assertTrue("inside the range for a centre of $cy", p.y + size / 2 in range)
                restsAtItsTop = restsAtItsTop || p.y + size == camera.top
                restsAtItsBottom = restsAtItsBottom || p.y == camera.bottom
            }
            assertTrue("a window of $size rests against the stretch's top, no gap", restsAtItsTop)
            assertTrue("a window of $size rests against the stretch's bottom, no gap", restsAtItsBottom)
        }
    }

    @Test fun `an end outside the vertical range sends the window to the other one`() {
        // A camera near the top corner: the place above it is off the range.
        val high = CutoutArea(top = 100, bottom = 180, depth = 84)
        val env = landscape(left = high)
        assertEquals("the top slot is level with it", 84, IconDock.centreY(env, gesture, 0f))
        assertEquals(IconDock.Place(-half, high.bottom), place(env, left = true, f = 0f))
        // And one near the bottom corner, the other way.
        val low = CutoutArea(top = 540, bottom = 620, depth = 84)
        assertEquals(IconDock.Place(-half, low.top - view), place(landscape(left = low), left = true, f = 1f))
    }

    @Test fun `a notch that takes all the edge the window can reach puts the window beside it, at the slot's height`() {
        val notch = CutoutArea(top = 100, bottom = 640, depth = 84)
        for (f in listOf(0f, 0.5f, 1f)) {
            val onLeft = landscape(left = notch)
            assertEquals("left f=$f", IconDock.Place(notch.depth - half, IconDock.centreY(onLeft, gesture, f) - half), place(onLeft, left = true, f = f))
            val onRight = landscape(right = notch)
            assertEquals("right f=$f", IconDock.Place(1604 - notch.depth - half, IconDock.centreY(onRight, gesture, f) - half), place(onRight, left = false, f = f))
        }
        // The line there is the one content keeps to: a safe inset the
        // display reports deeper than the notch is the line, as it was
        // before the notch's own place was read.
        val deeper = testEnvironment(1604, 720, cutout = Sides(100, 0, 0, 0), cutoutLeft = notch)
        assertEquals(IconDock.Place(100 - half, 360 - half), place(deeper, left = true))
    }

    @Test fun `a bar as deep as the camera stands between it and the window, which docks beside the bar at the slot's height`() {
        val env = testEnvironment(1604, 720, shownBars = Sides(bar, 0, 0, 0), cutoutLeft = camera)
        assertEquals(IconDock.Place(bar - half, 360 - half), place(env, left = true))
    }

    @Test fun `a bar shallower than the camera moves the line and the window still keeps off the camera's stretch`() {
        val env = testEnvironment(1604, 720, shownBars = Sides(60, 0, 0, 0), cutoutLeft = camera)
        assertEquals("away from it", IconDock.Place(60 - half, 222 - half), place(env, left = true, f = 0.25f))
        assertEquals("level with it", IconDock.Place(60 - half, above - half), place(env, left = true, f = 0.375f))
    }

    @Test fun `a camera on the other edge moves nothing on this one`() {
        assertEquals(IconDock.Place(-half, 360 - half), place(landscape(right = camera), left = true))
        assertEquals(IconDock.Place(1604 - half, 360 - half), place(landscape(left = camera), left = false))
    }

    @Test fun `a side inset with no area moves the line inboard like a bar, and a curved edge does beside a camera`() {
        // A curved edge, or a cutout the display does not locate: a strip
        // the length of the edge.
        val strip = testEnvironment(1604, 720, belowBars = false, cutout = Sides(90, 0, 0, 0))
        assertEquals(IconDock.Place(90 - half, 360 - half), place(strip, left = true))
        // A curved edge that also holds a camera: the curve is the line, and
        // the camera is kept off along it.
        val curved = testEnvironment(1604, 720, belowBars = false, waterfall = Sides(30, 0, 0, 0), cutoutLeft = camera)
        assertEquals(IconDock.Place(30 - half, 222 - half), place(curved, left = true, f = 0.25f))
        assertEquals(IconDock.Place(30 - half, above - half), place(curved, left = true, f = 0.375f))
    }

    @Test fun `each edge by its kind, the top and bottom by the cutout's strip and a side by its area`() {
        // Portrait: the camera is on the top edge, which the icon does not
        // dock on, and its strip stays the top of the range. Upside down it
        // is the bottom's.
        val top = testEnvironment(720, 1604, belowBars = false, cutout = Sides(0, 70, 0, 0))
        assertEquals((70 + gesture)..(1604 - gesture), IconDock.verticalRange(top, gesture))
        assertEquals(-half, place(top, left = true).x)
        assertEquals(720 - half, place(top, left = false).x)
        val bottom = testEnvironment(720, 1604, belowBars = false, cutout = Sides(0, 0, 0, 70))
        assertEquals(gesture..(1604 - 70 - gesture), IconDock.verticalRange(bottom, gesture))
        // Landscape: the same camera is a stretch of a side edge, which
        // leaves the line on the display edge and the range whole.
        assertEquals(gesture..(720 - gesture), IconDock.verticalRange(landscape(left = camera), gesture))
        assertEquals(0, IconDock.dockX(landscape(left = camera), edgeLeft = true))
        assertEquals(1604, IconDock.dockX(landscape(right = camera), edgeLeft = false))
    }
}
