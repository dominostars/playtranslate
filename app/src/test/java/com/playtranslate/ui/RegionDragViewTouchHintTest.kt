package com.playtranslate.ui

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.R
import com.playtranslate.displaySizePx
import com.playtranslate.ui.RegionDragView.DragTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.sin

/**
 * A handle resting against the top or bottom of the screen is hard to pick
 * up on its dot: a touch that starts there is the system's first (the bars,
 * the home gesture). Its touch zone reaches well inside the screen, so each
 * such handle draws that reach as a tinted circle. Pinned here: which
 * handles are hinted (those of the box's top and bottom edges within 40 dp
 * of the SCREEN's top or bottom, wherever the view sits on it; never the two
 * side handles, which have no zone of their own that near an edge),
 * that a hint tells the truth (every point of it drags a handle, and its own
 * handle while the box is big enough to keep the handles' zones apart), that
 * the view draws the hints of the place it is laid out at, and that it draws
 * them only for a box at rest (the touch that starts a drag hides them all,
 * and the release shows those of where the box was left).
 *
 * A landscape phone, 2400 x 1080 px at 3x: a handle is hinted within 120 px
 * of the top or bottom, the touch zone is 156 px, a handle's dot sits 9 px
 * outside the box and a hint's radius is 147 px.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp-land-xxhdpi")
class RegionDragViewTouchHintTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun view(w: Int = W, h: Int = H): RegionDragView = RegionDragView(ctx).also {
        it.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        it.layout(0, 0, w, h)
    }

    /** The hinted handles of a view that covers its screen. */
    private fun RegionDragView.hinted(): Set<DragTarget> =
        touchHints(viewTopOnScreen = 0, screenHeight = height).map { it.target }.toSet()

    // ── Which handles ───────────────────────────────────────────────────

    @Test fun `a box clear of the screen's top and bottom hints nothing`() {
        val v = view()
        v.setRegion(top = 0.25f, bottom = 0.75f)
        assertEquals(emptySet<DragTarget>(), v.hinted())
    }

    @Test fun `each side of the box is hinted against its own edge of the screen`() {
        // top, bottom -> the hinted handles. The left and right edges of the
        // screen hint nothing: the system's gesture is excluded there.
        val rows = listOf(
            Triple(0f, 0.5f, TOP_ROW),
            Triple(0.5f, 1f, BOTTOM_ROW),
            Triple(0f, 1f, TOP_ROW + BOTTOM_ROW),
        )
        for ((top, bottom, expected) in rows) {
            val v = view()
            v.setRegion(top = top, bottom = bottom, left = 0f, right = 1f)
            assertEquals("box $top..$bottom", expected, v.hinted())
        }
    }

    @Test fun `a handle is hinted from 40 dp away and no nearer the middle`() {
        // The bottom handles' dots sit OUT below the box's bottom edge.
        val edge = H - SHOW - OUT
        val clear = view()
        clear.setRegion(top = 0.4f, bottom = (edge - 2f) / H)
        assertEquals(emptySet<DragTarget>(), clear.hinted())
        val near = view()
        near.setRegion(top = 0.4f, bottom = (edge + 2f) / H)
        assertEquals(BOTTOM_ROW, near.hinted())
        // The mirror: the top handles' dots sit OUT above the top edge.
        val clearTop = view()
        clearTop.setRegion(top = (SHOW + OUT + 2f) / H, bottom = 0.6f)
        assertEquals(emptySet<DragTarget>(), clearTop.hinted())
        val nearTop = view()
        nearTop.setRegion(top = (SHOW + OUT - 2f) / H, bottom = 0.6f)
        assertEquals(TOP_ROW, nearTop.hinted())
    }

    @Test fun `a short box against an edge hints both its rows and neither side handle`() {
        // A one-line subtitle box: every dot, the side ones too, is within
        // 40 dp of the bottom.
        val v = view()
        v.setRegion(top = (H - 100f) / H, bottom = (H - 10f) / H)
        assertEquals(TOP_ROW + BOTTOM_ROW, v.hinted())
    }

    @Test fun `a side handle that near an edge has no touch area of its own`() {
        // Why the side handles are never hinted: the tallest box whose side
        // dots are still within 40 dp of the bottom (it rests on the bottom,
        // a hair under 80 dp tall) gives every touch round them to a corner
        // or to its top or bottom edge. If this stops holding, the side
        // handles want hints.
        val v = view()
        v.setRegion(top = (H - 2 * SHOW + 4f) / H, bottom = 1f, left = 0.25f, right = 0.75f)
        val box = RectF().also(v::boxInView)
        for (x in listOf(box.left - OUT, box.right + OUT)) {
            val side = RegionDragView.TouchHint(DragTarget.NONE, x, box.centerY(), ZONE - OUT)
            assertTrue("near enough the bottom to be hinted", H - side.y < SHOW)
            val points = v.pointsOf(side)
            assertTrue(points.size > 50)
            for ((px, py) in points) {
                val target = v.targetAt(px, py)
                assertTrue("($px, $py) drags $target", target != DragTarget.LEFT && target != DragTarget.RIGHT)
            }
        }
    }

    @Test fun `the screen's edges count, not the view's`() {
        // The Anki crop page: a card inset from the screen. The box fills
        // the view, so its handles rest on the view's own edges.
        val v = view(h = 600)
        v.setRegion(top = 0f, bottom = 1f)
        fun hintedAt(viewTop: Int) =
            v.touchHints(viewTop, screenHeight = H).map { it.target }.toSet()
        assertEquals("mid-screen", emptySet<DragTarget>(), hintedAt(240))
        assertEquals("on the screen's top", TOP_ROW, hintedAt(0))
        assertEquals("on the screen's bottom", BOTTOM_ROW, hintedAt(H - 600))
    }

    @Test fun `a framed box is judged where its frame puts it`() {
        // A fitted image letterboxed above and below: the box fills it and
        // still ends 200 px short of the screen's top and bottom.
        val v = view()
        v.setContentBounds(RectF(0f, 200f, W.toFloat(), H - 200f))
        v.setRegion(top = 0f, bottom = 1f)
        assertEquals(emptySet<DragTarget>(), v.hinted())
        // The same box in a frame that reaches the bottom.
        v.setContentBounds(RectF(0f, 200f, W.toFloat(), H.toFloat()))
        assertEquals(BOTTOM_ROW, v.hinted())
    }

    // ── A hint tells the truth ──────────────────────────────────────────

    /** Points across a hint's circle that are on the view: the centre out
     *  to just inside the rim, every 15 degrees. */
    private fun RegionDragView.pointsOf(hint: RegionDragView.TouchHint): List<Pair<Float, Float>> {
        val points = ArrayList<Pair<Float, Float>>()
        for (ring in 0..10) {
            val r = hint.radius * 0.99f * ring / 10f
            for (step in 0 until 24) {
                val a = Math.toRadians(step * 15.0)
                val x = hint.x + r * cos(a).toFloat()
                val y = hint.y + r * sin(a).toFloat()
                if (x >= 0f && x < width && y >= 0f && y < height) points += x to y
            }
        }
        return points
    }

    @Test fun `every point of a hint drags the handle it surrounds`() {
        // A box against both edges, big enough that no two handles' zones
        // meet inside a hint.
        val v = view()
        v.setRegion(top = 0f, bottom = 1f, left = 0.25f, right = 0.75f)
        val hints = v.touchHints(0, H)
        assertEquals(6, hints.size)
        for (hint in hints) {
            val points = v.pointsOf(hint)
            assertTrue("${hint.target} has points on the view", points.size > 50)
            for ((x, y) in points) {
                assertEquals("${hint.target} at ($x, $y)", hint.target, v.targetAt(x, y))
            }
        }
    }

    @Test fun `every point of a short box's hints drags a handle`() {
        // The hints overlap here and the nearer edge takes each touch, so a
        // point need not drag the handle it is nearest; it never moves the
        // whole box and never misses.
        for ((top, bottom) in listOf((H - 100f) to (H - 10f), 10f to 100f)) {
            val v = view()
            v.setRegion(top = top / H, bottom = bottom / H, left = 0.3f, right = 0.4f)
            val hints = v.touchHints(0, H)
            assertEquals(6, hints.size)
            for (hint in hints) {
                for ((x, y) in v.pointsOf(hint)) {
                    val target = v.targetAt(x, y)
                    assertTrue(
                        "${hint.target} at ($x, $y) drags $target",
                        target != DragTarget.NONE && target != DragTarget.MIDDLE,
                    )
                }
            }
        }
    }

    // ── What the view draws ─────────────────────────────────────────────

    /** Records what [RegionDragView.onDraw] fills as paths: each one's
     *  bounds (empty for an empty path) and its paint's alpha. */
    private class PathRecorder : Canvas() {
        val drawn = ArrayList<Pair<RectF, Int>>()
        override fun drawPath(path: Path, paint: Paint) {
            val bounds = RectF()
            path.computeBounds(bounds, true)
            drawn += bounds to paint.alpha
        }
    }

    /** A view in a real window, laid out over its whole screen. */
    private fun onItsScreen(): RegionDragView {
        val activity = Robolectric.buildActivity(Host::class.java).setup().get()
        val v = RegionDragView(activity)
        activity.setContentView(v)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the view covers its screen", activity.displaySizePx().y, v.height)
        return v
    }

    /** The hint shape one draw of the view fills, as its bounds and its
     *  paint's alpha, or null when the draw fills none. */
    private fun RegionDragView.drawnHints(): Pair<RectF, Int>? {
        val drawn = PathRecorder().also { draw(it) }.drawn
        assertEquals("one hint shape a draw", 1, drawn.size)
        return drawn.single().takeUnless { it.first.isEmpty }
    }

    /** One draw of [v] fills exactly the circles of [hints]. */
    private fun assertDraws(what: String, hints: List<RegionDragView.TouchHint>, v: RegionDragView) {
        val expected = RectF()
        for (hint in hints) {
            expected.union(hint.x - hint.radius, hint.y - hint.radius, hint.x + hint.radius, hint.y + hint.radius)
        }
        val bounds = v.drawnHints()?.first ?: throw AssertionError("$what: no hints drawn")
        assertEquals(what, expected.left, bounds.left, 1f)
        assertEquals(what, expected.top, bounds.top, 1f)
        assertEquals(what, expected.right, bounds.right, 1f)
        assertEquals(what, expected.bottom, bounds.bottom, 1f)
    }

    /** One touch event on the view; true when it asked for a redraw. */
    private fun RegionDragView.touch(action: Int, x: Float, y: Float): Boolean {
        shadowOf(this).clearWasInvalidated()
        val event = MotionEvent.obtain(0L, 0L, action, x, y, 0)
        dispatchTouchEvent(event)
        event.recycle()
        return shadowOf(this).wasInvalidated()
    }

    @Test fun `the view draws its hints as one translucent shape, and none for a box clear of the edges`() {
        val v = onItsScreen()
        v.setRegion(top = 0.5f, bottom = 1f)
        val hints = v.touchHints(0, v.height)
        assertEquals(3, hints.size)
        assertDraws("against the bottom", hints, v)
        val alpha = v.drawnHints()!!.second
        assertTrue("translucent: $alpha", alpha in 1..254)

        v.setRegion(top = 0.25f, bottom = 0.75f)
        assertNull(v.drawnHints())
    }

    // ── Only at rest ────────────────────────────────────────────────────

    @Test fun `a drag shows no hint, and its release shows those of where the box was left`() {
        val v = onItsScreen()
        val h = v.height
        v.setRegion(top = 0.25f, bottom = 0.75f)
        assertNull("clear of the edges", v.drawnHints())
        val box = RectF().also(v::boxInView)

        // The bottom edge dragged down onto the screen's bottom: nothing
        // appears under the finger as it arrives.
        v.touch(MotionEvent.ACTION_DOWN, box.centerX(), box.bottom)
        v.touch(MotionEvent.ACTION_MOVE, box.centerX(), h + 40f)
        assertEquals(1f, v.bottomFraction, 0f)
        assertNull("mid-drag", v.drawnHints())

        // Let go: the hints of where the edge was left.
        assertTrue("the release redraws", v.touch(MotionEvent.ACTION_UP, box.centerX(), h + 40f))
        val hints = v.touchHints(0, h)
        assertEquals(BOTTOM_ROW, hints.map { it.target }.toSet())
        assertDraws("let go", hints, v)
    }

    @Test fun `picking a handle up again hides the hints at the touch, before any move`() {
        val v = onItsScreen()
        v.setRegion(top = 0.5f, bottom = 1f)
        val hints = v.touchHints(0, v.height)
        assertDraws("at rest", hints, v)

        // Picked up by its hint, well off its dot.
        val grab = hints.first { it.target == DragTarget.BOTTOM }
        val y = grab.y - grab.radius * 0.8f
        assertTrue("the touch redraws", v.touch(MotionEvent.ACTION_DOWN, grab.x, y))
        assertNull("picked up", v.drawnHints())
        // A drag the system takes away ends as a release does.
        assertTrue("the cancel redraws", v.touch(MotionEvent.ACTION_CANCEL, grab.x, y))
        assertDraws("cancelled", hints, v)
    }

    @Test fun `moving the whole box hides its hints too, and a touch that drags nothing leaves them`() {
        val v = onItsScreen()
        v.setRegion(top = 0.5f, bottom = 1f)
        val hints = v.touchHints(0, v.height)
        val box = RectF().also(v::boxInView)

        // Outside the box and every handle's reach.
        assertEquals(DragTarget.NONE, v.targetAt(10f, 10f))
        v.touch(MotionEvent.ACTION_DOWN, 10f, 10f)
        assertDraws("a touch on nothing", hints, v)
        v.touch(MotionEvent.ACTION_UP, 10f, 10f)

        assertEquals(DragTarget.MIDDLE, v.targetAt(box.centerX(), box.centerY()))
        assertTrue("the touch redraws", v.touch(MotionEvent.ACTION_DOWN, box.centerX(), box.centerY()))
        assertNull("the box held", v.drawnHints())
        v.touch(MotionEvent.ACTION_UP, box.centerX(), box.centerY())
        assertDraws("the box let go", hints, v)
    }

    private companion object {
        const val W = 2400
        const val H = 1080
        /** How near the screen's top or bottom a hinted handle's dot is,
         *  40 dp; the touch zone, 52 dp; a dot's distance outside the box,
         *  3 dp. */
        const val SHOW = 120f
        const val ZONE = 156f
        const val OUT = 9f

        val TOP_ROW = setOf(DragTarget.TOP_LEFT, DragTarget.TOP, DragTarget.TOP_RIGHT)
        val BOTTOM_ROW = setOf(DragTarget.BOTTOM_LEFT, DragTarget.BOTTOM, DragTarget.BOTTOM_RIGHT)
    }
}
