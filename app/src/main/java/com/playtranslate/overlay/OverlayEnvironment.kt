package com.playtranslate.overlay

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowMetrics
import androidx.annotation.RequiresApi
import com.playtranslate.DisplayGeometry
import com.playtranslate.displaySizePx
import com.playtranslate.displayWindowMetrics

/** Per-side distances in pixels from the display's edges. */
data class Sides(val left: Int, val top: Int, val right: Int, val bottom: Int) {

    /** The larger of the two on each side: what keeps clear of both. */
    fun max(other: Sides): Sides = Sides(
        maxOf(left, other.left),
        maxOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )

    companion object {
        val NONE = Sides(0, 0, 0, 0)
    }
}

/**
 * The stretch of a side edge of the display that the display cutout takes
 * out of it (the camera of a phone held in landscape): from [top] to
 * [bottom] down the edge, reaching [depth] pixels in from it. The platform's
 * bounding rectangle of the non-functional area on that edge
 * (`DisplayCutout.getBoundingRectLeft` and `getBoundingRectRight`), in the
 * edge's own terms, so that the two side edges read alike. An area set back
 * from its edge counts from the edge: the gap between them is not kept.
 */
data class CutoutArea(val top: Int, val bottom: Int, val depth: Int) {

    companion object {

        /** The area a cutout rectangle on the left edge takes, or null for
         *  an empty one, which is how the platform says the cutout takes
         *  none of that edge. */
        fun onLeft(rect: Rect): CutoutArea? =
            if (rect.isEmpty) null else CutoutArea(rect.top, rect.bottom, depth = rect.right)

        /** The same on the right edge of a display [width] pixels wide,
         *  whose depth counts in from that edge. */
        fun onRight(rect: Rect, width: Int): CutoutArea? =
            if (rect.isEmpty) null else CutoutArea(rect.top, rect.bottom, depth = width - rect.left)
    }
}

/**
 * What one display offers a window of ours laid out in display pixels
 * ([OverlayHost.applyOverlayLayoutDefaults]: no inset fitting, the cutout
 * entered), read from the display's own state in one query and never from
 * one of our windows. An accessibility overlay lies above the system bars
 * and from Android 12 is never dispatched their sources (Android 11 sends
 * every source to every window), so only the display's state answers the
 * same way on both backends and every version.
 *
 * A surface reads it through a policy, never through the raw bars, because
 * the raw bars mean different things per backend: a window BELOW the bars
 * ([belowBars], the MediaProjection backend's TYPE_APPLICATION_OVERLAY) is
 * covered by a shown bar, while one above them (the accessibility backend)
 * covers the bar instead. Each policy says what it keeps clear of on each.
 *
 * Placement that must follow this goes through [OverlayHost]: a window
 * added as [OverlayPlacement.Placed] gets its layout run against the
 * current environment at its add and again whenever the environment it
 * was laid out with goes stale. Reading [read] directly is for a decision
 * taken once, at one event (the icon's snap at its release, the capture
 * sheet's columns at its build); anything read that way and kept is stale
 * at the next bar toggle or rotation.
 *
 * Below R there is no window-metrics query: every policy is [Sides.NONE]
 * and [insetsKnown] is false, which is what v3.3.1 placed against there
 * (below R the platform still fits our fixed-size windows). From R the query
 * can fail ([displayWindowMetrics]), and then the read is [provisional]: no
 * insets and the coarser read's size. From R the
 * platform no longer fits our windows, so that is not something to lay them
 * out against; [OverlayHost.environment] keeps the display's last real read
 * in its place.
 */
data class OverlayEnvironment(
    val geometry: DisplayGeometry,
    /** The backend's windows lie below the system bars in Z
     *  (TYPE_APPLICATION_OVERLAY): a shown bar covers them. */
    val belowBars: Boolean,
    /** The backend's windows are dispatched the bars: below them, and every
     *  window on Android 11, which sends every source to every window (the
     *  filtering to the windows above came in Android 12). */
    val hearsBars: Boolean,
    /** False when no insets could be read (below R, or a failed query). */
    val insetsKnown: Boolean,
    /** A stand-in for a query that failed from R on: no insets, and the size
     *  of the coarser read ([displaySizePx]'s fallback), which can be wrong
     *  (DisplaySize.kt). Never equal to a real read, so a window laid out
     *  against it is laid out again by the next real one. */
    val provisional: Boolean,
    /** The display cutout's safe insets: per edge, how far the cutout
     *  reaches in from it, as a strip the whole length of that edge. Where
     *  the platform tells a window not to put content, which is more than
     *  where the cutout is: [cutoutLeft], [cutoutRight] and [waterfall] say
     *  that. */
    private val cutout: Sides,
    /** The part of [cutout] that is a curved edge of the display (a
     *  waterfall), which does run the whole length of its edge. */
    private val waterfall: Sides,
    /** The area the cutout takes out of the left edge, and of the right, or
     *  null where it takes none of that edge. */
    private val cutoutLeft: CutoutArea?,
    private val cutoutRight: CutoutArea?,
    /** Status and navigation bars the app beneath shows persistently now. A
     *  swipe-revealed (transient) bar reads as hidden in the display's state
     *  (InsetsPolicy.getInsetsForWindowMetrics), so it never counts. */
    private val shownBars: Sides,
    /** The same bars whether shown or not. */
    private val reservedBars: Sides,
) {

    /** What a window of this backend keeps its content clear of now: the
     *  display cutout's safe insets and, below the bars, the bars the app
     *  beneath shows, which lie over it. On the accessibility backend the
     *  bars lie under our windows and are not counted. For content placed
     *  beside the icon, which follows changes (the menu card and what is
     *  placed around it); the icon itself docks by [dockLines]. */
    val covered: Sides get() = overWindow(cutout)

    /**
     * The floating icon's dock lines ([com.playtranslate.ui.IconDock]): per
     * edge, how far in from it the line lies. [covered], except on a side
     * edge where the cutout has an area ([cutoutArea]): there the cutout
     * counts only as a curved edge, since its safe inset is a strip the
     * length of the edge and the cutout is on one stretch of it, which the
     * icon keeps off by its height instead
     * ([com.playtranslate.ui.IconDock.place]). The icon is drawn cut at its
     * dock line, as if attached there, so a line moved inboard by the safe
     * inset left it standing off the edge with nothing beside it at every
     * height but the camera's, whatever the app beneath showed: the platform
     * reports the inset from the display's cutout alone (android-16
     * `com.android.server.wm.DisplayFrames.update`). A field report of
     * 2026-12-06, an icon off the edge of a phone in landscape under a
     * full-screen game, is read as this. A side inset with no area (a curved
     * edge, or a cutout the display does not locate) stays in the line, and
     * so does the cutout's inset on the top and bottom edges, which the icon
     * does not dock on: there it only bounds the icon's travel.
     */
    val dockLines: Sides get() = overWindow(
        Sides(
            left = if (cutoutLeft == null) cutout.left else waterfall.left,
            top = cutout.top,
            right = if (cutoutRight == null) cutout.right else waterfall.right,
            bottom = cutout.bottom,
        ),
    )

    /** The area the cutout takes out of the left or the right edge, for the
     *  icon docked on that edge to keep off; null when the cutout takes none
     *  of it. */
    fun cutoutArea(left: Boolean): CutoutArea? = if (left) cutoutLeft else cutoutRight

    /** [cutoutPart] and, where this backend's windows lie below the bars,
     *  the bars the app beneath shows. */
    private fun overWindow(cutoutPart: Sides): Sides =
        if (belowBars) cutoutPart.max(shownBars) else cutoutPart

    /** What the platform's own inset fit kept a fixed-size window of ours
     *  clear of before our windows were laid out in display pixels (v3.3.1):
     *  the cutout and every bar the window is dispatched that is showing.
     *  Below the bars that is [covered]; above them it is the cutout alone on
     *  Android 12 and up, and the shown bars too on Android 11, where the bars
     *  are dispatched to every window. For a surface whose clearance follows
     *  the released behaviour on each version (the region editor's chrome,
     *  which on Android 11 stayed off the navigation buttons). */
    val fitted: Sides get() = if (hearsBars) cutout.max(shownBars) else cutout

    /** [fitted] with the bars counted whether shown or not: the most a
     *  window's own insets can take from it, for a decision made once that a
     *  bar shown later must not invalidate (the capture sheet's one or two
     *  columns, whose body pads itself by its own window's insets,
     *  [com.playtranslate.ui.ContentInsets]). Keyed, as that padding is, on
     *  whether the window is dispatched the bars, not on whether they lie
     *  over it: on Android 11 the accessibility backend's sheet is dispatched
     *  a side bar it lies above, and pads by it. */
    val fittedReserved: Sides get() = if (hearsBars) cutout.max(reservedBars) else cutout

    /** The room every system bar takes, shown or not, and the cutout, on
     *  BOTH backends: the translation-error pills and the no-text pill keep
     *  out of it. Above the bars a pill drawn over one would hide it and
     *  take its touches; below them a bar the game reveals with a swipe would
     *  land on the pill. */
    val barRoom: Sides get() = cutout.max(reservedBars)

    companion object {

        /**
         * The environment of [display], read through [displayContext] (a
         * context of that display), or null when the display reports no size
         * (it went away). One window-metrics query gives the size
         * and every inset, so they always agree; the window context behind it
         * is fresh each time ([displayWindowMetrics]: a cached one reported
         * pre-rotation bounds).
         */
        fun read(displayContext: Context, display: Display?, belowBars: Boolean): OverlayEnvironment? {
            val rotation = display?.rotation ?: Surface.ROTATION_0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val metrics = displayContext.displayWindowMetrics()
                if (metrics != null) return from(metrics, rotation, belowBars)
            }
            // Below R there is no window-metrics query: the size comes from
            // the coarser read and nothing is inset, which is what v3.3.1
            // placed against there. From R the query failed: the same, as a
            // stand-in ([provisional]).
            val size = displayContext.displaySizePx()
            if (size.x <= 0 || size.y <= 0) return null
            return OverlayEnvironment(
                DisplayGeometry(size.x, size.y, rotation),
                belowBars,
                hearsBars(belowBars),
                insetsKnown = false,
                provisional = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
                cutout = Sides.NONE,
                waterfall = Sides.NONE,
                cutoutLeft = null,
                cutoutRight = null,
                shownBars = Sides.NONE,
                reservedBars = Sides.NONE,
            )
        }

        /**
         * The environment one window-metrics query describes, or null when
         * it reports no size: the size, the cutout and the bars all from
         * [metrics], so they always agree. [read]'s reading of the platform's
         * answer, apart from the query itself, so that it can be run against
         * real platform objects.
         */
        @RequiresApi(Build.VERSION_CODES.R)
        internal fun from(metrics: WindowMetrics, rotation: Int, belowBars: Boolean): OverlayEnvironment? {
            val bounds = metrics.bounds
            if (bounds.width() <= 0 || bounds.height() <= 0) return null
            val insets = metrics.windowInsets
            val bars = WindowInsets.Type.systemBars()
            val hears = hearsBars(belowBars)
            // The cutout itself, from the same query as its insets: null when
            // the display has none.
            val displayCutout = insets.displayCutout
            return OverlayEnvironment(
                DisplayGeometry(bounds.width(), bounds.height(), rotation),
                belowBars,
                hears,
                insetsKnown = true,
                provisional = false,
                cutout = insets.getInsets(WindowInsets.Type.displayCutout()).toSides(),
                waterfall = displayCutout?.waterfallInsets?.toSides() ?: Sides.NONE,
                cutoutLeft = displayCutout?.let { CutoutArea.onLeft(it.boundingRectLeft) },
                cutoutRight = displayCutout?.let { CutoutArea.onRight(it.boundingRectRight, bounds.width()) },
                // Where no window hears the bars, no policy reads which are
                // shown, and nothing would follow them: kept, they would make
                // every bar toggle look like a change of the environment that
                // moves nothing.
                shownBars = if (hears) insets.getInsets(bars).toSides() else Sides.NONE,
                reservedBars = insets.getInsetsIgnoringVisibility(bars).toSides(),
            )
        }

        /** The environment of the display [context] belongs to (a display
         *  context, an activity, or a wrapper of either): for a one-off
         *  decision by a surface that knows its context but not its display
         *  id (the capture sheet, which may be hosted by an activity on any
         *  screen). */
        fun read(context: Context, belowBars: Boolean): OverlayEnvironment? {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try { context.display } catch (_: UnsupportedOperationException) { null }
            } else null
            return read(context, display, belowBars)
        }

        /** Whether a backend's windows are dispatched the system bars on this
         *  device: below the bars always, above them only on Android 11
         *  ([hearsBars]). */
        fun hearsBars(belowBars: Boolean, sdk: Int = Build.VERSION.SDK_INT): Boolean =
            sdk >= Build.VERSION_CODES.R && (belowBars || sdk == Build.VERSION_CODES.R)

        /** For tests and pure callers: an environment from explicit values.
         *  The cutout's safe insets are at least what its curved edges and
         *  its areas take, as the platform derives them (android-16
         *  `DisplayCutout.computeSafeInsets`), so an environment made here
         *  from an area alone is one a display could report. */
        fun of(
            geometry: DisplayGeometry,
            belowBars: Boolean,
            cutout: Sides = Sides.NONE,
            shownBars: Sides = Sides.NONE,
            reservedBars: Sides = shownBars,
            insetsKnown: Boolean = true,
            hearsBars: Boolean = belowBars,
            provisional: Boolean = false,
            waterfall: Sides = Sides.NONE,
            cutoutLeft: CutoutArea? = null,
            cutoutRight: CutoutArea? = null,
        ): OverlayEnvironment =
            OverlayEnvironment(
                geometry, belowBars, hearsBars, insetsKnown, provisional,
                cutout = cutout.max(waterfall)
                    .max(Sides(left = cutoutLeft?.depth ?: 0, top = 0, right = cutoutRight?.depth ?: 0, bottom = 0)),
                waterfall = waterfall,
                cutoutLeft = cutoutLeft,
                cutoutRight = cutoutRight,
                shownBars = shownBars,
                reservedBars = reservedBars,
            )

        private fun android.graphics.Insets.toSides() = Sides(left, top, right, bottom)
    }
}
