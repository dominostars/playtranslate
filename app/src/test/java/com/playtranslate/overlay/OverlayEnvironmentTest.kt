package com.playtranslate.overlay

import com.playtranslate.testutil.testEnvironment
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What each policy keeps a window clear of, per backend. Below the bars
 * (MediaProjection) a shown bar covers our windows; above them
 * (accessibility) nothing does, and only the cutout and the bars' room for
 * the pills count.
 */
class OverlayEnvironmentTest {

    private val cutout = Sides(0, 90, 0, 0)
    private val shown = Sides(0, 60, 0, 0)
    private val reserved = Sides(0, 60, 0, 84)

    private fun env(belowBars: Boolean) =
        testEnvironment(1080, 2400, belowBars = belowBars, cutout = cutout, shownBars = shown, reservedBars = reserved)

    @Test fun `below the bars, covered is the cutout and the bars shown`() {
        assertEquals(Sides(0, 90, 0, 0), env(belowBars = true).covered)
        assertEquals(Sides(0, 60, 0, 84).max(cutout), env(belowBars = true).fittedReserved)
    }

    @Test fun `above the bars, covered is the cutout alone, shown or reserved`() {
        assertEquals(cutout, env(belowBars = false).covered)
        assertEquals(cutout, env(belowBars = false).fittedReserved)
    }

    @Test fun `on Android 11 the reserve above the bars counts the bars the window is padded by`() {
        // Android 11 sends every bar to every window: the accessibility
        // backend's sheet hears a side bar it lies above and pads its body
        // by it (ContentInsets), so its columns must be decided without it.
        val android11Above = testEnvironment(
            1080, 2400, belowBars = false, hearsBars = true,
            cutout = cutout, shownBars = shown, reservedBars = Sides(0, 60, 84, 0),
        )
        assertEquals(Sides(0, 90, 84, 0), android11Above.fittedReserved)
        assertEquals("nothing lies over it", cutout, android11Above.covered)
    }

    @Test fun `the bar room counts every bar shown or not on both backends`() {
        assertEquals(Sides(0, 90, 0, 84), env(belowBars = true).barRoom)
        assertEquals(Sides(0, 90, 0, 84), env(belowBars = false).barRoom)
    }

    @Test fun `a bar shown below the bars moves covered, and shown and hidden are different environments`() {
        val hidden = testEnvironment(1080, 2400, shownBars = Sides.NONE, reservedBars = reserved)
        val visible = testEnvironment(1080, 2400, shownBars = Sides(0, 0, 0, 84), reservedBars = reserved)
        assertEquals(0, hidden.covered.bottom)
        assertEquals(84, visible.covered.bottom)
        assert(hidden != visible)
    }

    @Test fun `with no insets known every policy is empty`() {
        val e = testEnvironment(1080, 2400, insetsKnown = false)
        assertEquals(Sides.NONE, e.covered)
        assertEquals(Sides.NONE, e.fittedReserved)
        assertEquals(Sides.NONE, e.barRoom)
    }

    @Test fun `fitted is what the platform's own fit cleared in v3,3,1, per backend and version`() {
        assertEquals("below the bars: what covers", env(belowBars = true).covered, env(belowBars = true).fitted)
        assertEquals("above them on 12 and up: the cutout", cutout, env(belowBars = false).fitted)
        val android11Above = testEnvironment(
            1080, 2400, belowBars = false, hearsBars = true,
            cutout = cutout, shownBars = Sides(0, 60, 0, 84), reservedBars = reserved,
        )
        assertEquals("above them on 11: the shown bars too", Sides(0, 90, 0, 84), android11Above.fitted)
        assertEquals("what covers still ignores them there", cutout, android11Above.covered)
        assertEquals("and so does the icon's dock", cutout, android11Above.dockLines)
    }

    // ── The icon's dock lines ───────────────────────────────────────────
    // A phone in landscape, 1604x720: its camera is a stretch of a side
    // edge, 84 px deep, and its safe inset is a strip of that depth the
    // length of the edge.

    private val camera = CutoutArea(top = 324, bottom = 396, depth = 84)

    @Test fun `with no cutout area on a side the dock lines are what covers`() {
        for (belowBars in listOf(true, false)) {
            val e = env(belowBars)
            assertEquals("belowBars=$belowBars", e.covered, e.dockLines)
            assertEquals(null, e.cutoutArea(left = true))
            assertEquals(null, e.cutoutArea(left = false))
        }
        val sideStrip = testEnvironment(1604, 720, belowBars = false, cutout = Sides(90, 0, 0, 0))
        assertEquals("an inset the display does not locate stays a strip", Sides(90, 0, 0, 0), sideStrip.dockLines)
    }

    @Test fun `a cutout area on a side takes its safe inset out of that side's dock line and leaves it in what covers`() {
        val left = testEnvironment(1604, 720, belowBars = false, cutoutLeft = camera)
        assertEquals("content keeps out of the whole inset", Sides(84, 0, 0, 0), left.covered)
        assertEquals("the pills too", Sides(84, 0, 0, 0), left.barRoom)
        assertEquals(Sides.NONE, left.dockLines)
        assertEquals(camera, left.cutoutArea(left = true))
        assertEquals(null, left.cutoutArea(left = false))

        val right = testEnvironment(1604, 720, belowBars = false, cutoutRight = camera)
        assertEquals(Sides(0, 0, 84, 0), right.covered)
        assertEquals(Sides.NONE, right.dockLines)
        assertEquals(camera, right.cutoutArea(left = false))
        assertEquals(null, right.cutoutArea(left = true))
    }

    @Test fun `the dock lines count a shown bar below the bars and not above them, beside a cutout area as without one`() {
        val bars = Sides(60, 30, 0, 0)
        val below = testEnvironment(1604, 720, belowBars = true, cutoutLeft = camera, shownBars = bars)
        assertEquals(Sides(60, 30, 0, 0), below.dockLines)
        assertEquals("what covers keeps the inset", Sides(84, 30, 0, 0), below.covered)
        val above = testEnvironment(1604, 720, belowBars = false, cutoutLeft = camera, shownBars = bars, reservedBars = bars)
        assertEquals(Sides.NONE, above.dockLines)
    }

    @Test fun `each edge's dock line by its kind`() {
        // A curved edge is a strip on every edge; the cutout's safe inset is
        // one on the top and bottom, which the icon does not dock on, and on
        // a side without an area; a side with an area keeps only its curve.
        val e = testEnvironment(
            1604, 720, belowBars = false,
            cutout = Sides(0, 70, 0, 50), waterfall = Sides(30, 10, 20, 10),
            cutoutLeft = camera, cutoutRight = camera,
        )
        assertEquals("left: the curve, not the camera's inset", 30, e.dockLines.left)
        assertEquals("right: the same", 20, e.dockLines.right)
        assertEquals("top: the safe inset", 70, e.dockLines.top)
        assertEquals("bottom: the safe inset", 50, e.dockLines.bottom)
        assertEquals("what covers: the safe inset on every edge", Sides(84, 70, 84, 50), e.covered)
    }

    @Test fun `an environment made from an area alone has the safe inset a display would report for it`() {
        val e = testEnvironment(1604, 720, belowBars = false, waterfall = Sides(0, 12, 0, 0), cutoutRight = camera)
        assertEquals(Sides(0, 12, 84, 0), e.covered)
    }

    @Test fun `windows hear the bars below them from R, and above them only on Android 11`() {
        val q = android.os.Build.VERSION_CODES.Q
        val r = android.os.Build.VERSION_CODES.R
        val s = android.os.Build.VERSION_CODES.S
        assertEquals(false, OverlayEnvironment.hearsBars(belowBars = true, sdk = q))
        assertEquals(true, OverlayEnvironment.hearsBars(belowBars = true, sdk = r))
        assertEquals(true, OverlayEnvironment.hearsBars(belowBars = true, sdk = s))
        assertEquals(false, OverlayEnvironment.hearsBars(belowBars = false, sdk = q))
        assertEquals(true, OverlayEnvironment.hearsBars(belowBars = false, sdk = r))
        assertEquals(false, OverlayEnvironment.hearsBars(belowBars = false, sdk = s))
    }
}
