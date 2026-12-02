package com.playtranslate.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.playtranslate.R
import com.playtranslate.displaySizePx
import com.playtranslate.overlayThemedContext
import com.playtranslate.themeColor
import kotlin.math.abs
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave

/** Region dash pattern (dp) — shared by the drag editor and the camera
 *  snapshot's active-region indicator so the two read as one visual family. */
internal const val REGION_DASH_DP = 8f
internal const val REGION_GAP_DP = 6f

/** Draws dashes along an axis-aligned line at FIXED screen-space positions
 *  (period-aligned to the canvas origin), so the pattern doesn't swim when
 *  the box edges move. Endpoints clip mid-dash. */
internal fun drawScreenSpaceDashes(
    canvas: Canvas,
    paint: Paint,
    x1: Float, y1: Float, x2: Float, y2: Float,
    dashPx: Float, gapPx: Float,
) {
    val period = dashPx + gapPx
    if (y1 == y2) {
        var pos = (x1 / period).toInt() * period
        if (pos > x1) pos -= period
        while (pos < x2) {
            val segStart = pos.coerceAtLeast(x1)
            val segEnd = (pos + dashPx).coerceAtMost(x2)
            if (segEnd > segStart) canvas.drawLine(segStart, y1, segEnd, y1, paint)
            pos += period
        }
    } else {
        var pos = (y1 / period).toInt() * period
        if (pos > y1) pos -= period
        while (pos < y2) {
            val segStart = pos.coerceAtLeast(y1)
            val segEnd = (pos + dashPx).coerceAtMost(y2)
            if (segEnd > segStart) canvas.drawLine(x1, segStart, x1, segEnd, paint)
            pos += period
        }
    }
}

/**
 * Full-screen view placed on the game display via TYPE_ACCESSIBILITY_OVERLAY
 * (and, as a child view, under the camera / Import and Anki screenshot crop
 * editors). All four edges and four corners are independently draggable.
 * The box lives in a frame: the whole view, or a rect inside it
 * ([setContentBounds], a fitted image). The system's back gesture is
 * excluded only where it would steal a drag: the handle bands along the
 * box's left and right edges ([updateGestureExclusion]); elsewhere a back
 * swipe still reaches the host (the crop dialog, the camera). Excluding the
 * whole view never protected more anyway: the system honours at most
 * 200 dp of exclusion per edge, from the bottom up.
 *
 * The top and bottom of the screen have no such way out: a touch that starts
 * in the system's zone there is the system's first (the bars, the home
 * gesture), so a handle resting against either edge is hard to pick up on
 * its dot. Its touch zone reaches well inside the screen, and nothing showed
 * that, so each handle of the box's top and bottom edges within
 * [HINT_SHOW_DP] of the screen's top or bottom draws the reach as a tinted
 * circle ([touchHints]). The hints belong to the box at rest: the touch that starts
 * a drag hides them all, and the release draws those of where the box was
 * left, so none appears or moves under a finger.
 */
class RegionDragView(context: Context) : View(context) {

    companion object {
        /** The smallest box a drag leaves on either axis, in dp. It was 5% of
         *  each axis, which the Thor's short axis (1080 px at 369 dpi, 468 dp)
         *  makes 24 dp, and that size is frozen: as a fraction, a tablet's
         *  floor was several times the one-line box a user may want, and a
         *  portrait phone's width floor was under a fingertip. A box seeded
         *  smaller is kept until a drag grows it. */
        const val MIN_EXTENT_DP = 24f

        /** The touch-area hints' opacity, of 255: a tint the game still
         *  reads through, since a hint lies half inside the box. */
        private const val HINT_ALPHA = 60

        /** A handle is hinted while its dot is within this of the screen's
         *  top or bottom, in dp. A number of its own, under the touch zone:
         *  the zone sizes a hint, not how near the edge one shows. */
        private const val HINT_SHOW_DP = 40f
    }

    // The box, as fractions of the view: edges ordered, inside 0..1. setRegion
    // and the drag math are its only writers and both keep that; the drags
    // also keep each axis at MIN_EXTENT_DP once they have touched it.
    var topFraction    = 0.25f
        private set
    var bottomFraction = 0.75f
        private set
    var leftFraction   = 0.25f
        private set
    var rightFraction  = 0.75f
        private set

    /** Called on every drag move with the updated region. */
    var onRegionChanged: ((com.playtranslate.RegionEntry) -> Unit)? = null
    /** Called when the user starts dragging an edge/corner/center. */
    var onDragStart: (() -> Unit)? = null
    /** Called when the user lifts their finger after dragging. */
    var onDragEnd: (() -> Unit)? = null

    private val density get() = resources.displayMetrics.density

    // The frame the box lives in, in this view's px: null, the default, is
    // the whole view. The fractions are of it, a drag keeps the box inside
    // it and MIN_EXTENT_DP is measured on it; the dim covers the whole view
    // outside the box, and the handles and touch zones reach past the frame
    // (into the letterbox around a fitted image).
    private var contentBounds: RectF? = null

    /** The box's frame: null for the whole view, else a non-empty rect in
     *  this view's px (a fitted image's rect). The fractions keep their
     *  values, so a box seeded against one frame lands in the same place of
     *  the next (a host resize). */
    fun setContentBounds(bounds: RectF?) {
        require(bounds == null || (bounds.width() > 0f && bounds.height() > 0f)) {
            "content bounds must be null or non-empty: $bounds"
        }
        contentBounds = bounds?.let { RectF(it) }
        updateGestureExclusion()
        invalidate()
    }

    private val frameLeft: Float get() = contentBounds?.left ?: 0f
    private val frameTop: Float get() = contentBounds?.top ?: 0f
    private val frameW: Float get() = contentBounds?.width() ?: width.toFloat()
    private val frameH: Float get() = contentBounds?.height() ?: height.toFloat()

    /** [MIN_EXTENT_DP] as a fraction of each axis of the frame. */
    private val minExtentX: Float get() = if (frameW > 0f) MIN_EXTENT_DP * density / frameW else 0f
    private val minExtentY: Float get() = if (frameH > 0f) MIN_EXTENT_DP * density / frameH else 0f

    /** The box in this view's px. */
    fun boxInView(out: RectF) {
        out.set(
            frameLeft + frameW * leftFraction,
            frameTop + frameH * topFraction,
            frameLeft + frameW * rightFraction,
            frameTop + frameH * bottomFraction,
        )
    }

    // View(context) constructor stores the raw service context; theme
    // attrs aren't bound on it. Wrap it to resolve pt* tokens the same
    // way activities do.
    private val themedContext = overlayThemedContext(context)
    private val accentColor: Int = themedContext.themeColor(R.attr.ptAccent)
    private val dividerColor: Int = themedContext.themeColor(R.attr.ptDivider)

    private val darkPaint = Paint().apply {
        color = Color.argb(200, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        style = Paint.Style.STROKE
    }
    private val accentDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dotFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#E8E8E8".toColorInt()
        style = Paint.Style.FILL
    }
    private val dotStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = HINT_ALPHA
        style = Paint.Style.FILL
    }
    // Every hinted handle's circle as one path: circles that overlap (on a
    // short or a narrow box) fill once, where separate draws would stack
    // their alpha in the overlap.
    private val hintPath = Path()
    // Dash params in dp — fixed screen-space intervals
    private val dashLen = REGION_DASH_DP
    private val gapLen = REGION_GAP_DP

    // The two handle bands, reused on every box change (allocating per
    // frame is lint DrawAllocation).
    private val leftHandleBand = Rect()
    private val rightHandleBand = Rect()
    private val gestureRectList = listOf(leftHandleBand, rightHandleBand)

    internal enum class DragTarget {
        NONE, MIDDLE,
        TOP, BOTTOM, LEFT, RIGHT,
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
    }

    private var dragging     = DragTarget.NONE
    private var lastX        = 0f
    private var lastY        = 0f
    private var middleDragW  = 0f
    private var middleDragH  = 0f

    private val touchZone get() = 52f * density
    private val cornerLen get() = 28f * density

    /** How far each handle's dot sits outside the box, along its axis. */
    private val handleOut get() = 3f * density

    /** A hint's radius: the touch zone as it reaches from the dot. The zone
     *  is measured from the box's edge and the dot sits [handleOut] outside
     *  it, so a circle round the dot stays inside the zone at this radius. */
    private val hintRadius get() = touchZone - handleOut

    // The height of the screen this view is on, read at each layout (a
    // rotation lays the view out again). 0 on no display: nothing is hinted.
    private var screenHeightPx = 0
    private val locationOnScreen = IntArray(2)

    /** Seeds the box as it comes, edges ordered and clamped to the screen. A
     *  box under [MIN_EXTENT_DP] is kept, not grown: the camera's crop editor
     *  confirms an untouched box back as a change, and a drag grows the box
     *  the first time it moves an edge. The icon menu's drag-to-select box
     *  is only touch-slop wide at its smallest, and a 3.3.0 seed 42 px wide
     *  at the left edge crashed the first drag in a clamp whose bounds had
     *  crossed (Galaxy S23+, 2026-10-07). */
    fun setRegion(top: Float, bottom: Float, left: Float = 0.25f, right: Float = 0.75f) {
        topFraction    = minOf(top, bottom).coerceIn(0f, 1f)
        bottomFraction = maxOf(top, bottom).coerceIn(0f, 1f)
        leftFraction   = minOf(left, right).coerceIn(0f, 1f)
        rightFraction  = maxOf(left, right).coerceIn(0f, 1f)
        updateGestureExclusion()
        invalidate()
    }

    /** An edge moving toward the screen's start, held at 0 and at [limit],
     *  [MIN_EXTENT_DP] from its opposite. A box seeded under it puts the
     *  limit past the screen edge, and the screen edge wins; coerceIn
     *  throws on a crossed range. */
    private fun heldFromStart(v: Float, limit: Float): Float = v.coerceIn(0f, maxOf(0f, limit))

    /** The mirror: an edge moving toward the screen's end, held at [limit]
     *  and at 1. */
    private fun heldToEnd(v: Float, limit: Float): Float = v.coerceIn(minOf(limit, 1f), 1f)

    fun getRegion() = Pair(topFraction, bottomFraction)
    fun getFullRegion() = arrayOf(topFraction, bottomFraction, leftFraction, rightFraction)

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        screenHeightPx = display?.let { context.createDisplayContext(it).displaySizePx().y } ?: 0
        updateGestureExclusion()
    }

    /** The eight handles: what a touch on each drags, and its dot's centre
     *  in this view's px. */
    private inline fun forEachHandle(visit: (target: DragTarget, x: Float, y: Float) -> Unit) {
        val t = frameTop + frameH * topFraction
        val b = frameTop + frameH * bottomFraction
        val l = frameLeft + frameW * leftFraction
        val r = frameLeft + frameW * rightFraction
        val cx = (l + r) / 2f
        val cy = (t + b) / 2f
        val out = handleOut
        visit(DragTarget.TOP_LEFT, l - out, t - out)
        visit(DragTarget.TOP_RIGHT, r + out, t - out)
        visit(DragTarget.BOTTOM_LEFT, l - out, b + out)
        visit(DragTarget.BOTTOM_RIGHT, r + out, b + out)
        visit(DragTarget.TOP, cx, t - out)
        visit(DragTarget.BOTTOM, cx, b + out)
        visit(DragTarget.LEFT, l - out, cy)
        visit(DragTarget.RIGHT, r + out, cy)
    }

    /** The handles whose reach is hinted: those on the box's top and bottom
     *  edges whose dots are within [HINT_SHOW_DP] of the top or the bottom
     *  of a screen [screenHeight] px tall, on which this view's top edge is
     *  [viewTopOnScreen] px down. The screen's edges, not the view's: the
     *  Anki crop page sits in a card inset from them.
     *
     *  Never the two side handles. One is that near the screen's top or
     *  bottom only on a box at most twice that distance tall, which is
     *  shorter than two touch zones, and there it has no zone of its own
     *  ([targetAt]: every touch beside it is within reach of the top or the
     *  bottom edge, and the corners take it), so a circle round it would
     *  show a reach it does not have. */
    private inline fun forEachHintedHandle(
        viewTopOnScreen: Int,
        screenHeight: Int,
        visit: (target: DragTarget, x: Float, y: Float) -> Unit,
    ) {
        val near = HINT_SHOW_DP * density
        forEachHandle { target, x, y ->
            val onScreen = viewTopOnScreen + y
            val nearEdge = onScreen < near || onScreen > screenHeight - near
            if (nearEdge && target != DragTarget.LEFT && target != DragTarget.RIGHT) visit(target, x, y)
        }
    }

    /** A hinted handle: what it drags, and the circle drawn round its dot. */
    internal data class TouchHint(val target: DragTarget, val x: Float, val y: Float, val radius: Float)

    /** The hints [onDraw] draws, while nothing is being dragged, for this
     *  view at [viewTopOnScreen] on a screen [screenHeight] px tall, as
     *  data. */
    internal fun touchHints(viewTopOnScreen: Int, screenHeight: Int): List<TouchHint> {
        val hints = ArrayList<TouchHint>()
        val radius = hintRadius
        forEachHintedHandle(viewTopOnScreen, screenHeight) { target, x, y ->
            hints.add(TouchHint(target, x, y, radius))
        }
        return hints
    }

    /** Keep the system's back gesture off the box's left and right handle
     *  bands (the touch zone either side of each edge, the box's height
     *  plus a zone at each end), clipped to the view; nowhere else. */
    private fun updateGestureExclusion() {
        if (width <= 0 || height <= 0) return
        val tz = touchZone
        val t = (frameTop + frameH * topFraction - tz).toInt().coerceIn(0, height)
        val b = (frameTop + frameH * bottomFraction + tz).toInt().coerceIn(0, height)
        val l = frameLeft + frameW * leftFraction
        val r = frameLeft + frameW * rightFraction
        leftHandleBand.set((l - tz).toInt().coerceIn(0, width), t, (l + tz).toInt().coerceIn(0, width), b)
        rightHandleBand.set((r - tz).toInt().coerceIn(0, width), t, (r + tz).toInt().coerceIn(0, width), b)
        systemGestureExclusionRects = gestureRectList
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val t = frameTop + frameH * topFraction
        val b = frameTop + frameH * bottomFraction
        val l = frameLeft + frameW * leftFraction
        val r = frameLeft + frameW * rightFraction
        val dp = density

        cardBorderPaint.strokeWidth = 2f * dp
        accentDashPaint.strokeWidth = 2f * dp
        dotStrokePaint.strokeWidth = 2f * dp
        val dotRadius = 5f * dp

        // Dark area outside the box — one full-screen rect with the box
        // clipped out. Four abutting band rects don't tessellate at the
        // shared fractional edges: a hairline transparent seam shows at
        // y=t and y=b across the whole screen.
        canvas.withSave {
            clipOutRect(l, t, r, b)
            drawRect(0f, 0f, w, h, darkPaint)
        }

        // The reach of each handle resting against the screen's top or
        // bottom, under the border and the dots. None during a drag, of a
        // handle or of the whole box.
        hintPath.rewind()
        if (dragging == DragTarget.NONE && screenHeightPx > 0) {
            getLocationOnScreen(locationOnScreen)
            val hintR = hintRadius
            forEachHintedHandle(locationOnScreen[1], screenHeightPx) { _, x, y ->
                hintPath.addCircle(x, y, hintR, Path.Direction.CW)
            }
        }
        canvas.drawPath(hintPath, hintPaint)

        // Card-colored solid border
        val half = cardBorderPaint.strokeWidth / 2f
        canvas.drawRect(l - half, t - half, r + half, b + half, cardBorderPaint)

        // Accent dashed border — screen-space stable (dashes at fixed positions)
        val dashPx = dashLen * dp
        val gapPx = gapLen * dp
        drawScreenSpaceDashes(canvas, accentDashPaint, l, t, r, t, dashPx, gapPx) // top
        drawScreenSpaceDashes(canvas, accentDashPaint, r, t, r, b, dashPx, gapPx) // right
        drawScreenSpaceDashes(canvas, accentDashPaint, l, b, r, b, dashPx, gapPx) // bottom
        drawScreenSpaceDashes(canvas, accentDashPaint, l, t, l, b, dashPx, gapPx) // left

        // 8 dots (muted fill + accent border): 4 corners + 4 midpoints,
        // each pushed outward from the box center along its axis.
        forEachHandle { _, x, y -> drawDot(canvas, x, y, dotRadius) }
    }

    private fun drawDot(canvas: Canvas, x: Float, y: Float, radius: Float) {
        canvas.drawCircle(x, y, radius, dotFillPaint)
        canvas.drawCircle(x, y, radius, dotStrokePaint)
    }

    /** Required by ClickableViewAccessibility — this view is drag-only, no
     *  single-tap action. Drag handles aren't a meaningful accessibility
     *  surface; the region picker exposes its actions via separate
     *  buttons. */
    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /** What a touch landing at ([x], [y]) in this view drags. */
    internal fun targetAt(x: Float, y: Float): DragTarget {
        val t  = frameTop + frameH * topFraction
        val b  = frameTop + frameH * bottomFraction
        val l  = frameLeft + frameW * leftFraction
        val r  = frameLeft + frameW * rightFraction
        val tz = touchZone
        // Of two opposite edges both within reach, the finger is on
        // the nearer one. A box narrower than the touch zone has
        // every touch within reach of both, and a fixed order gave
        // its right handle to the left edge, which the minimum-size
        // rule then held against the screen edge: no drag moved it.
        val dTop    = abs(y - t)
        val dBottom = abs(y - b)
        val dLeft   = abs(x - l)
        val dRight  = abs(x - r)
        val nearTop    = dTop < tz && dTop <= dBottom
        val nearBottom = dBottom < tz && dBottom < dTop
        val nearLeft   = dLeft < tz && dLeft <= dRight
        val nearRight  = dRight < tz && dRight < dLeft

        return when {
            // Corners first (highest priority)
            nearTop    && nearLeft  -> DragTarget.TOP_LEFT
            nearTop    && nearRight -> DragTarget.TOP_RIGHT
            nearBottom && nearLeft  -> DragTarget.BOTTOM_LEFT
            nearBottom && nearRight -> DragTarget.BOTTOM_RIGHT
            // Edges
            nearTop    && x in l..r -> DragTarget.TOP
            nearBottom && x in l..r -> DragTarget.BOTTOM
            nearLeft   && y in t..b -> DragTarget.LEFT
            nearRight  && y in t..b -> DragTarget.RIGHT
            // Interior — move the whole box
            x in l..r && y in t..b -> DragTarget.MIDDLE
            else -> DragTarget.NONE
        }
    }

    // onTouchEvent runs the drag state machine; there is no "click"
    // outcome to route through performClick. See performClick comment.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w  = frameW
        val h  = frameH
        val x  = event.x
        val y  = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                dragging = targetAt(x, y)
                if (dragging == DragTarget.MIDDLE) {
                    middleDragW = rightFraction - leftFraction
                    middleDragH = bottomFraction - topFraction
                }
                lastX = x; lastY = y
                if (dragging != DragTarget.NONE) {
                    // The hints go with this touch, before any move.
                    invalidate()
                    onDragStart?.invoke()
                }
                return dragging != DragTarget.NONE
            }

            MotionEvent.ACTION_MOVE -> {
                if (dragging == DragTarget.NONE) return false
                val dx = (x - lastX) / w
                val dy = (y - lastY) / h
                lastX = x; lastY = y
                val minX = minExtentX
                val minY = minExtentY

                when (dragging) {
                    DragTarget.TOP         -> topFraction    = heldFromStart(topFraction + dy, bottomFraction - minY)
                    DragTarget.BOTTOM      -> bottomFraction = heldToEnd(bottomFraction + dy, topFraction + minY)
                    DragTarget.LEFT        -> leftFraction   = heldFromStart(leftFraction + dx, rightFraction - minX)
                    DragTarget.RIGHT       -> rightFraction  = heldToEnd(rightFraction + dx, leftFraction + minX)
                    DragTarget.TOP_LEFT    -> {
                        topFraction  = heldFromStart(topFraction + dy, bottomFraction - minY)
                        leftFraction = heldFromStart(leftFraction + dx, rightFraction - minX)
                    }
                    DragTarget.TOP_RIGHT   -> {
                        topFraction   = heldFromStart(topFraction + dy, bottomFraction - minY)
                        rightFraction = heldToEnd(rightFraction + dx, leftFraction + minX)
                    }
                    DragTarget.BOTTOM_LEFT -> {
                        bottomFraction = heldToEnd(bottomFraction + dy, topFraction + minY)
                        leftFraction   = heldFromStart(leftFraction + dx, rightFraction - minX)
                    }
                    DragTarget.BOTTOM_RIGHT -> {
                        bottomFraction = heldToEnd(bottomFraction + dy, topFraction + minY)
                        rightFraction  = heldToEnd(rightFraction + dx, leftFraction + minX)
                    }
                    DragTarget.MIDDLE -> {
                        val newTop  = heldFromStart(topFraction + dy, 1f - middleDragH)
                        val newLeft = heldFromStart(leftFraction + dx, 1f - middleDragW)
                        topFraction    = newTop;  bottomFraction = newTop  + middleDragH
                        leftFraction   = newLeft; rightFraction  = newLeft + middleDragW
                    }
                    DragTarget.NONE -> {}
                }
                updateGestureExclusion()
                invalidate()
                onRegionChanged?.invoke(com.playtranslate.RegionEntry("", topFraction, bottomFraction, leftFraction, rightFraction))
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging != DragTarget.NONE) {
                    dragging = DragTarget.NONE
                    // At rest again: the hints of where the box was left.
                    invalidate()
                    onDragEnd?.invoke()
                }
            }
        }
        return true
    }
}
