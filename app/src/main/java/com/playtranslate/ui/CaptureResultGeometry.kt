package com.playtranslate.ui

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure, Android-free geometry for [CaptureResultOverlay] — the over-game capture
 * panel. Isolated here so the height clamp, the side-by-side breakpoint, the
 * remembered posture, and the swipe-away decision can be unit-tested without a
 * view or a window.
 */
object CaptureResultGeometry {

    /** Smallest the panel may shrink to (fraction of display height); also the
     *  height the panel loads at before it grows to fit the result. */
    const val MIN_HEIGHT_FRACTION = 0.20f
    /** Largest the panel may grow to (fraction of display height) — never the
     *  whole screen, so a tap-outside band always remains below it. */
    const val MAX_HEIGHT_FRACTION = 0.90f
    /** Largest fraction the panel auto-grows to when a result lands (it can still
     *  be dragged taller, up to [MAX_HEIGHT_FRACTION]). */
    const val MAX_AUTO_HEIGHT_FRACTION = 0.50f

    /**
     * Minimum width (dp) one section needs before Original and Translation
     * are put side by side: wide enough that each text still reads as a
     * column. (A header no longer sets the floor; its actions fold behind ⋯
     * when they don't fit.) Read by [shouldUseSideBySide]'s callers, the
     * capture sheet and [ResultSectionsLayout].
     */
    const val SIDE_BY_SIDE_FALLBACK_SECTION_DP = 320

    /**
     * Clamp a desired panel height (px) to [[minFraction], [maxFraction]] of
     * [screenHeightPx]. Used for every resize drag.
     */
    fun clampPanelHeight(
        desiredPx: Int,
        screenHeightPx: Int,
        minFraction: Float = MIN_HEIGHT_FRACTION,
        maxFraction: Float = MAX_HEIGHT_FRACTION,
    ): Int {
        if (screenHeightPx <= 0) return desiredPx.coerceAtLeast(0)
        val minPx = (screenHeightPx * minFraction).toInt()
        val maxPx = (screenHeightPx * maxFraction).toInt()
        return desiredPx.coerceIn(minPx, maxPx.coerceAtLeast(minPx))
    }

    /** Smallest panel height (px) — the drag-resize floor; used while loading. */
    fun minPanelHeight(screenHeightPx: Int): Int =
        (screenHeightPx * MIN_HEIGHT_FRACTION).toInt()

    /** Tallest panel height (px) — the drag-resize ceiling, and the auto-size
     *  ceiling for a sheet the user pulled all the way up to its content. */
    fun maxPanelHeight(screenHeightPx: Int): Int =
        (screenHeightPx * MAX_HEIGHT_FRACTION).toInt()

    /** Default auto-size ceiling — [MAX_AUTO_HEIGHT_FRACTION] of the display. */
    fun autoMaxHeight(screenHeightPx: Int): Int =
        (screenHeightPx * MAX_AUTO_HEIGHT_FRACTION).toInt()

    /** Panel height that shows [contentHeightPx] of content, floored at
     *  [MIN_HEIGHT_FRACTION] of the screen and capped at [maxPx] — normally
     *  [autoMaxHeight], but the user's dragged height once they've resized, so a
     *  re-fit neither shrinks below nor auto-grows past it. Drives the grow-to-fit
     *  animation. */
    fun autoPanelHeight(contentHeightPx: Int, screenHeightPx: Int, maxPx: Int): Int {
        if (screenHeightPx <= 0) return contentHeightPx.coerceAtLeast(0)
        val floor = (screenHeightPx * MIN_HEIGHT_FRACTION).toInt()
        return contentHeightPx.coerceIn(floor, maxPx.coerceAtLeast(floor))
    }

    // ── Remembered posture ("it opens how you left it") ─────────────────
    // One persisted float per flow: the auto-size CEILING the user's last drag
    // left behind, as a fraction of the display — deliberately not the height
    // the sheet happened to settle at, so a session that never touched the
    // sheet can't ratchet the next one down to whatever result was on screen.
    // Two sentinels sit outside the fraction range: nothing recorded yet, and
    // parked in the collapsed sliver.

    /** Nothing recorded (the default): auto-size to [MAX_AUTO_HEIGHT_FRACTION]. */
    const val NO_POSTURE = 0f

    /** Left parked in the collapsed sliver — the next flow starts there. */
    const val COLLAPSED_POSTURE = -1f

    /** True when [posture] parks the sheet in its collapsed sliver. */
    fun isCollapsedPosture(posture: Float): Boolean = posture < 0f

    /**
     * The auto-size ceiling [posture] implies on a [screenHeightPx] display:
     * the remembered height, or the default [autoMaxHeight] when nothing was
     * recorded — the collapsed sliver included, since its reading height was
     * never chosen. A ceiling only ever caps: the sheet still grows to no more
     * than the content needs (see [autoPanelHeight]).
     */
    fun postureCeiling(posture: Float, screenHeightPx: Int): Int {
        if (posture <= NO_POSTURE) return autoMaxHeight(screenHeightPx)
        // ROUND, don't truncate: px → fraction → px runs on every open/dismiss
        // cycle, and float error lands the product a hair either side of the
        // original pixel. Truncating would take the low side every time and walk
        // the remembered height down a pixel per capture.
        return (screenHeightPx * posture).roundToInt()
            .coerceIn(minPanelHeight(screenHeightPx), maxPanelHeight(screenHeightPx))
    }

    /**
     * The posture to persist for a sheet whose auto-size ceiling is [ceilingPx]
     * — or [COLLAPSED_POSTURE] when it rests in the sliver, whose own height is
     * a fixed strip rather than a fraction of any particular display.
     */
    fun postureFor(ceilingPx: Int, screenHeightPx: Int, collapsed: Boolean): Float {
        if (collapsed) return COLLAPSED_POSTURE
        if (screenHeightPx <= 0) return NO_POSTURE
        return (ceilingPx.toFloat() / screenHeightPx)
            .coerceIn(MIN_HEIGHT_FRACTION, MAX_HEIGHT_FRACTION)
    }

    /**
     * True when the panel is wide enough to show source | divider | target
     * side-by-side: each column gets `(panelWidthPx - dividerPx) / 2`, which must
     * be at least [perSectionMinPx]. Below that, the sections stack.
     */
    fun shouldUseSideBySide(panelWidthPx: Int, dividerPx: Int, perSectionMinPx: Int): Boolean {
        if (panelWidthPx <= 0) return false
        val perSection = (panelWidthPx - dividerPx) / 2
        return perSection >= perSectionMinPx
    }

    // ── Parked strip placement ──────────────────────────────────────────
    // While the sheet rests in its sliver the on-frame boxes draw OVER the
    // strip (CaptureResultOverlay.chipsOverSheet). The strip stays the full
    // width, its hint row centred, as long as no box would draw over the
    // row; when one would, the strip shrinks to the widest stretch of the
    // bottom edge no box covers, the row centred in it, and the row drops
    // to its glyph alone when that strip can't seat the text.

    /** The parked strip: its horizontal extent [[start], [end]) in px, the
     *  centre x of its hint row, and whether the full row (glyph + text)
     *  fits there or only the glyph does. */
    data class ParkedStrip(val start: Int, val end: Int, val hintCenterX: Int, val textFits: Boolean)

    /**
     * Place the parked strip against the boxes covering it. [coveredSpans]
     * are the horizontal extents (px, half-open, any order, overlaps
     * allowed) of the boxes that reach into the strip. The strip keeps the
     * full [screenWidthPx], its hint row centred with its text, while every
     * box stays clear of the centred full row plus [clearancePx] on each
     * side: a box elsewhere in the strip never moves it. Only a box that
     * would draw over that area shrinks the strip, to the widest stretch of
     * the width no box covers, kept [boxGapPx] clear of each box that
     * bounds it and running to the screen edge where the stretch does (of
     * equally wide strips the one nearest the screen's centre, then the
     * leftmost). The row is centred in it and shows its text only when the
     * strip seats the full [fullRowWidthPx] with [sidePadPx] to spare on
     * both sides. A strip is never narrower than the glyph with that pad on
     * both sides, nor than [minStripPx] (its two rounded corners): where no
     * stretch seats one, the strip stays the full width beneath the boxes,
     * and the glyph alone goes to the widest stretch inside [sidePadPx] of
     * the screen edges, clamped to stay inside that pad, or to the screen's
     * centre when the boxes cover the width end to end.
     */
    fun placeParkedStrip(
        coveredSpans: List<IntRange>,
        screenWidthPx: Int,
        fullRowWidthPx: Int,
        glyphWidthPx: Int,
        sidePadPx: Int,
        boxGapPx: Int,
        clearancePx: Int,
        minStripPx: Int,
    ): ParkedStrip {
        val mid = screenWidthPx / 2
        // Unmoved while the centred row's own area (clearance included) is
        // clear: the strip only ever shrinks out of a box's way.
        val labelStart = mid - fullRowWidthPx / 2 - clearancePx
        val labelEnd = mid + fullRowWidthPx / 2 + clearancePx
        if (coveredSpans.none { it.first < labelEnd && it.last + 1 > labelStart }) {
            return ParkedStrip(0, screenWidthPx, mid, true)
        }
        // The strip each uncovered stretch of the whole width would hold:
        // the gap kept on a side a box bounds, none where the stretch runs
        // to the screen edge.
        val strips = uncoveredStretches(coveredSpans, 0, screenWidthPx).mapNotNull { stretch ->
            val start = if (stretch[0] > 0) stretch[0] + boxGapPx else stretch[0]
            val end = if (stretch[1] < screenWidthPx) stretch[1] - boxGapPx else stretch[1]
            if (end > start) intArrayOf(start, end) else null
        }
        val strip = widest(strips, mid)
        val glyphStripPx = maxOf(glyphWidthPx + 2 * sidePadPx, minStripPx)
        if (strip != null && strip[1] - strip[0] >= glyphStripPx) {
            val textFits = strip[1] - strip[0] >= fullRowWidthPx + 2 * sidePadPx
            return ParkedStrip(strip[0], strip[1], (strip[0] + strip[1]) / 2, textFits)
        }
        // No stretch seats a strip: it stays the full width beneath the
        // boxes, its glyph in the widest stretch inside the edge pad.
        val usableStart = sidePadPx
        val usableEnd = screenWidthPx - sidePadPx
        val gap = widest(uncoveredStretches(coveredSpans, usableStart, usableEnd), mid)
        val lo = usableStart + glyphWidthPx / 2
        val hi = usableEnd - glyphWidthPx / 2
        val center = if (gap == null || lo > hi) mid else ((gap[0] + gap[1]) / 2).coerceIn(lo, hi)
        return ParkedStrip(0, screenWidthPx, center, false)
    }

    /** The stretches of [[lo], [hi]) that [coveredSpans] leave uncovered,
     *  as [start, end) pairs in x order, the two ends included. */
    private fun uncoveredStretches(coveredSpans: List<IntRange>, lo: Int, hi: Int): List<IntArray> {
        if (hi <= lo) return emptyList()
        // Merge the covered spans, clamped to the range, into disjoint
        // [start, end) runs in x order.
        val merged = mutableListOf<IntArray>()
        for (span in coveredSpans.sortedBy { it.first }) {
            val a = span.first.coerceIn(lo, hi)
            val b = (span.last + 1).coerceIn(lo, hi)
            if (b <= a) continue
            val last = merged.lastOrNull()
            if (last != null && a <= last[1]) last[1] = maxOf(last[1], b) else merged += intArrayOf(a, b)
        }
        val out = mutableListOf<IntArray>()
        var cursor = lo
        for (run in merged) {
            if (run[0] > cursor) out += intArrayOf(cursor, run[0])
            cursor = run[1]
        }
        if (hi > cursor) out += intArrayOf(cursor, hi)
        return out
    }

    /** The widest of [stretches] ([start, end) pairs in x order); of equally
     *  wide ones the one whose centre is nearest [mid], then the leftmost. */
    private fun widest(stretches: List<IntArray>, mid: Int): IntArray? {
        var best: IntArray? = null
        for (s in stretches) {
            val cur = best
            val width = s[1] - s[0]
            val curWidth = cur?.let { it[1] - it[0] } ?: -1
            val nearer = cur != null && width == curWidth &&
                abs((s[0] + s[1]) / 2 - mid) < abs((cur[0] + cur[1]) / 2 - mid)
            if (width > curWidth || nearer) best = s
        }
        return best
    }

    /**
     * On release of a panel drag, decide whether to throw the sheet away. Both
     * inputs are measured in the AWAY direction — how far the sheet has been
     * pushed toward the edge it exits by, and how fast it was moving there — so
     * the caller mirrors them for a top sheet and passes them straight through
     * for a bottom one.
     *
     * Dismiss when the sheet was pushed past [dismissDistancePx], or thrown
     * faster than [flingVelThreshold] AFTER clearing [flingDistancePx]. Speed
     * alone deliberately does not qualify: a quick drag down to minimize the
     * sheet is fast at release too, and reading that as a swipe-away dismissed
     * panels the user meant to keep.
     */
    fun shouldDismissFromDrag(
        draggedAwayPx: Float,
        velocityAwayPx: Float,
        dismissDistancePx: Float,
        flingDistancePx: Float,
        flingVelThreshold: Float,
    ): Boolean {
        if (draggedAwayPx <= 0f) return false
        if (draggedAwayPx >= dismissDistancePx) return true
        return velocityAwayPx >= flingVelThreshold && draggedAwayPx >= flingDistancePx
    }
}
