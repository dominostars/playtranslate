package com.playtranslate.ui

import com.playtranslate.overlay.OverlayEnvironment
import com.playtranslate.overlay.Sides

/**
 * Where the floating icon's window goes for a dock slot on a display as it
 * is ([OverlayEnvironment]), as pure geometry.
 *
 * A slot is an edge plus a fraction of the vertical range, the form the
 * persisted position takes. The window is a [place]'s `viewSize` square whose
 * CENTRE sits on the dock line, so half of it lies past the line: off the
 * display, or over a bar the line is inboard of. [FloatingOverlayIcon] draws
 * its disc clipped at that line, so the visible part is the same edge slice
 * wherever the line is. The dock line is the display edge moved inboard by
 * what lies over the window along the whole of that edge
 * ([OverlayEnvironment.dockLines]): a navigation bar the app beneath shows
 * persistently, or a curved edge. The top and bottom edges have dock lines of
 * the same kind, moved inboard by that side's inset (a status or navigation
 * bar the window lies below, a cutout), and the centre keeps `gestureInset`
 * inside them, so the whole disc clears a bar on that edge by the margin it
 * keeps from a bare edge. Until 2026-10-11 the bar and the clearance were
 * taken as alternatives (the larger of the two), which on a phone whose bar
 * is as tall as the clearance put the centre on the bar's edge and the disc's
 * lower half under the bar at the lowest slot (Codex adversarial review).
 *
 * A display cutout on a side edge (the camera of a phone in landscape) is on
 * one stretch of that edge ([OverlayEnvironment.cutoutArea]), and the window
 * keeps off that stretch, not off the edge: a slot level with it rests at
 * the nearer end of the stretch, on its dock line like any other ([place],
 * which also says when that does not apply). Until 2026-12-06 the cutout
 * moved the dock line inboard by its safe inset like a bar, the whole length
 * of the edge, so the icon stood that far off the edge at every height.
 */
object IconDock {

    /** The clearance the icon's centre keeps inside the top and bottom dock
     *  lines ([verticalRange]): off the system gesture zones on a bare edge,
     *  and the same margin above a bar the window lies below. */
    const val GESTURE_INSET_DP = 48f

    /** Window origin (the top-left of the `viewSize` square). */
    data class Place(val x: Int, val y: Int)

    /** The centre's vertical range: `first` at the top, `last` at the bottom,
     *  each `gestureInset` inside that edge's dock line (the edge moved
     *  inboard by its inset). Collapses to a single value when the screen is
     *  shorter than the two clearances together. */
    fun verticalRange(env: OverlayEnvironment, gestureInset: Int): IntRange {
        val lines = env.dockLines
        val min = lines.top + gestureInset
        val max = env.geometry.height - lines.bottom - gestureInset
        return if (max < min) min..min else min..max
    }

    /** The centre y for [fraction] of the range, 0 at the top, 1 at the bottom.
     *  A fraction outside 0..1 (unset or corrupt) reads as the middle. The
     *  slot's own height: [place] moves a window level with a cutout off it. */
    fun centreY(env: OverlayEnvironment, gestureInset: Int, fraction: Float): Int {
        val range = verticalRange(env, gestureInset)
        val f = if (fraction in 0f..1f) fraction else 0.5f
        return (range.first + f * (range.last - range.first)).toInt().coerceIn(range)
    }

    /** The fraction a centre y lands on, the inverse of [centreY]; 0.5 when
     *  the range has collapsed. */
    fun fraction(centreY: Int, env: OverlayEnvironment, gestureInset: Int): Float {
        val range = verticalRange(env, gestureInset)
        val span = range.last - range.first
        if (span <= 0) return 0.5f
        return ((centreY - range.first).toFloat() / span).coerceIn(0f, 1f)
    }

    /** The dock line's x for an edge: the display edge moved inboard by what
     *  lies along it ([OverlayEnvironment.dockLines]). */
    fun dockX(env: OverlayEnvironment, edgeLeft: Boolean): Int = lineX(env, edgeLeft, line(env, edgeLeft))

    /**
     * The window's place for a slot: its centre on the edge's dock line at
     * the slot's height ([centreY]), except level with a cutout on that edge
     * ([OverlayEnvironment.cutoutArea]). A window that would stand over the
     * cutout's stretch of the edge rests at the nearer end of the stretch
     * instead, its bottom at the stretch's top or its top at the stretch's
     * bottom, whichever is nearer the slot's height and inside the vertical
     * range, the upper one when they are equally near. The slot keeps the
     * height it was given: the same slot on another edge, or in another
     * rotation, is where the user left it.
     *
     * Where neither end is inside the range (a notch that takes all of the
     * edge the icon can reach) the window stays at the slot's height and its
     * dock line is the one content keeps to ([OverlayEnvironment.covered]):
     * the edge moved inboard by the cutout's safe inset, beside the cutout,
     * which was the line at every height until 2026-12-06.
     *
     * A cutout no deeper than the dock line lies wholly outboard of it, where
     * nothing of the icon is drawn, and moves nothing.
     */
    fun place(
        env: OverlayEnvironment,
        edgeLeft: Boolean,
        fraction: Float,
        viewSize: Int,
        gestureInset: Int,
    ): Place {
        val half = viewSize / 2
        var line = line(env, edgeLeft)
        var cy = centreY(env, gestureInset, fraction)
        val cutout = env.cutoutArea(edgeLeft)
        if (cutout != null && cutout.depth > line) {
            // The two centres at which the window meets the stretch without
            // standing over it.
            val above = cutout.top - (viewSize - half)
            val below = cutout.bottom + half
            if (cy > above && cy < below) {
                val range = verticalRange(env, gestureInset)
                val aboveFits = above in range
                val belowFits = below in range
                when {
                    aboveFits && (!belowFits || cy - above <= below - cy) -> cy = above
                    belowFits -> cy = below
                    else -> line = side(env.covered, edgeLeft)
                }
            }
        }
        return Place(x = lineX(env, edgeLeft, line) - half, y = cy - half)
    }

    /** How far in from its edge the dock line lies. */
    private fun line(env: OverlayEnvironment, edgeLeft: Boolean): Int = side(env.dockLines, edgeLeft)

    private fun side(sides: Sides, edgeLeft: Boolean): Int = if (edgeLeft) sides.left else sides.right

    /** The x of a line [inboard] pixels in from an edge. */
    private fun lineX(env: OverlayEnvironment, edgeLeft: Boolean, inboard: Int): Int =
        if (edgeLeft) inboard else env.geometry.width - inboard
}
