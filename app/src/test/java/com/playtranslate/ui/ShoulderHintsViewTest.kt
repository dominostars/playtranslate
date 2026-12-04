package com.playtranslate.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.os.Looper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.OverlayMode
import com.playtranslate.R
import com.playtranslate.overlayThemedContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * [ShoulderHintsView]: the "L1 / R1" key floating a gap off the start tip
 * of the expanded pill, the left one, and the right one right to left,
 * level with the pill's middle, with the pill left where its host pins it;
 * as visible as the pill's bar, so none on the disc, while the capture
 * reads, on the way out or with one mode; none unless the host arms it; and
 * none on a screen the expanded bar leaves no room on, the morph through a
 * narrower capsule included. While it shows it bobs about its place, and
 * the bob ends when it goes or the view leaves its window.
 */
@RunWith(RobolectricTestRunner::class)
class ShoulderHintsViewTest {

    private val ctx: Context = overlayThemedContext(ApplicationProvider.getApplicationContext())
    private val density = ctx.resources.displayMetrics.density
    private val gap = Math.round(ShoulderHintsView.GAP_DP * density)
    private val options = listOf(
        "Translation" to OverlayMode.TRANSLATION,
        "Furigana" to OverlayMode.FURIGANA,
        "None" to OverlayMode.NONE,
    )

    private fun idle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

    /** The pill as the sheet hosts it, its hints over it, in a root [width]
     *  wide. */
    private inner class Hosted(val width: Int = 1000, rtl: Boolean = false) {
        val pill = OverlayModePill(ctx)
        val hints = ShoulderHintsView(ctx)
        val root = FrameLayout(ctx).apply {
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            addView(pill, OverlayModePill.hostLayoutParams(ctx))
            addView(hints, FrameLayout.LayoutParams(MATCH, MATCH))
        }

        /** One frame: the layout a traversal runs, then the sync the
         *  sheet's pre-draw hook makes. Where the key rests, or null with
         *  none. */
        fun frame(armed: Boolean = true): Rect? {
            root.measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(400, MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, width, 400)
            hints.sync(pill, armed)
            return hints.keyForTest
        }

        fun expanded(): Hosted {
            pill.render(options, OverlayMode.TRANSLATION, collapsed = false)
            idle()
            return this
        }
    }

    private fun descendants(v: View): List<View> =
        if (v is ViewGroup) listOf(v) + (0 until v.childCount).flatMap { descendants(v.getChildAt(it)) } else listOf(v)

    private fun closeButton(p: OverlayModePill): ImageView =
        descendants(p).filterIsInstance<ImageView>()
            .single { it.contentDescription == ctx.getString(R.string.capture_overlay_pill_collapse_cd) }

    private fun seekMorph(p: OverlayModePill, fraction: Float) {
        val morph = OverlayModePill::class.java.getDeclaredField("morph")
            .apply { isAccessible = true }.get(p) as ValueAnimator
        assertTrue("a morph is running", morph.isStarted)
        morph.setCurrentFraction(fraction)
    }

    @Test fun `the key floats a gap off the expanded pill's left tip, level with its middle, and the pill keeps its place`() {
        val bare = Hosted().expanded().also { it.frame(armed = false) }.pill
        val h = Hosted().expanded()
        val key = h.frame()!!
        val p = h.pill
        assertEquals("the pill is where it is without it", Rect(bare.left, bare.top, bare.right, bare.bottom), Rect(p.left, p.top, p.right, p.bottom))
        assertEquals("a gap off the left tip", p.left - gap, key.right)
        assertEquals("level with the pill's middle", (p.top + p.bottom) / 2, (key.top + key.bottom) / 2)
        assertTrue("shorter than the pill, and wide enough for two names: $key", key.height() < p.height && key.width() > key.height())
        assertTrue("on the screen", key.left >= 0)
        assertEquals("as visible as the bar", 1f, h.hints.alpha, 0f)
    }

    @Test fun `right to left, the key is off the pill's right tip, its free side there`() {
        val h = Hosted(rtl = true).expanded()
        val key = h.frame()!!
        assertTrue("precondition: the pill is pinned to the left edge", h.pill.left < h.width - h.pill.right)
        assertEquals(h.pill.right + gap, key.left)
        assertTrue("on the screen", key.right <= h.width)
    }

    @Test fun `the key follows the pill down when the host places it under an inset`() {
        val h = Hosted().expanded()
        val before = h.frame()!!
        val pillTop = h.pill.top
        h.pill.placeUnder(40)
        val after = h.frame()!!
        assertTrue("precondition: the pill moved down, and only down", h.pill.top > pillTop)
        assertEquals("level with the pill's middle still", (h.pill.top + h.pill.bottom) / 2, (after.top + after.bottom) / 2)
        assertEquals("and no further left or right", before.left, after.left)
    }

    @Test fun `none unless the host arms it, and it goes when it stops`() {
        val h = Hosted().expanded()
        assertNull(h.frame(armed = false))
        assertEquals(0f, h.hints.alpha, 0f)
        assertNotNull(h.frame(armed = true))
        assertNull(h.frame(armed = false))
        assertEquals(0f, h.hints.alpha, 0f)
    }

    @Test fun `none on the disc, while the capture reads, with one mode, or before the pill is up`() {
        val h = Hosted()
        assertNull("nothing rendered", h.frame())
        h.pill.render(options, OverlayMode.TRANSLATION, collapsed = true)
        idle()
        assertNull("the disc", h.frame())
        h.pill.render(options, OverlayMode.TRANSLATION, collapsed = false, loading = true)
        idle()
        assertNull("reading", h.frame())
        h.pill.render(options, OverlayMode.TRANSLATION, collapsed = false)
        idle()
        assertNotNull("the read over, the bar the user left expanded", h.frame())

        val single = Hosted()
        single.pill.render(listOf("Translation" to OverlayMode.TRANSLATION), OverlayMode.TRANSLATION, collapsed = false)
        idle()
        assertNull("one mode", single.frame())
    }

    @Test fun `it fades with the bar through the morph, beside the capsule's tip, and is gone on the disc`() {
        val h = Hosted().expanded()
        h.frame()
        closeButton(h.pill).performClick()
        seekMorph(h.pill, 0.3f)
        val key = h.frame()!!
        assertTrue("fading with the bar: ${h.hints.alpha}", h.hints.alpha > 0f && h.hints.alpha < 1f)
        assertEquals("it follows the tip as the capsule closes", h.pill.left - gap, key.right)
        idle()
        assertNull("the disc carries none", h.frame())
        assertEquals(0f, h.hints.alpha, 0f)
    }

    @Test fun `it goes with the pill on its way out`() {
        val h = Hosted().expanded()
        assertNotNull(h.frame())
        h.pill.leave()
        idle()
        assertNull(h.frame())
    }

    @Test fun `none on a screen the expanded bar leaves no room on, the morph through a narrower capsule included`() {
        val wide = Hosted().expanded()
        val reach = gap + wide.frame()!!.width()
        val bar = wide.pill.width
        val endMargin = wide.width - wide.pill.right

        // Room for the bar and its end margin, and a pixel short of the gap
        // and the key on the other side.
        val h = Hosted(width = bar + endMargin + reach - 1).expanded()
        assertNull("a pixel short of room", h.frame())
        assertEquals("precondition: the bar is whole", bar, h.pill.width)
        closeButton(h.pill).performClick()
        seekMorph(h.pill, 0.3f)
        assertNull("a narrower capsule mid-morph changes nothing", h.frame())
        assertTrue("precondition: the bar still shows there", h.pill.stepHintAlpha > 0f)

        val fits = Hosted(width = bar + endMargin + reach).expanded()
        assertNotNull("one pixel more and it fits", fits.frame())

        val narrow = Hosted(width = 240).expanded()
        assertNull("a bar as wide as the screen", narrow.frame())
    }

    /** How far the key is drawn off its resting place. Robolectric does not
     *  run a looping animation on, so a bob that has started holds its
     *  first position, the top of its travel. */
    private fun offBy(h: Hosted, rest: Rect): Float = h.hints.getChildAt(0).translationY - rest.top

    @Test fun `the key bobs about its place while it shows, and rests once it goes`() {
        val h = Hosted().expanded()
        val rest = h.frame()!!
        assertTrue("the bob has it off its place: ${offBy(h, rest)}", offBy(h, rest) < 0f)
        assertEquals("the place it rests at does not move", rest, h.frame()!!)

        h.frame(armed = false)
        assertEquals("back at rest, the bob over", 0f, offBy(h, rest), 0f)
    }

    @Test fun `the bob ends when the view leaves its window with the key up`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val h = Hosted().expanded()
        activity.setContentView(h.root)
        idle()
        assertTrue("precondition: in a window", h.hints.isAttachedToWindow)
        val rest = h.frame()!!
        assertTrue("precondition: bobbing", offBy(h, rest) < 0f)

        (h.root.parent as ViewGroup).removeView(h.root)
        assertNull("nothing shows on a view no frame will sync", h.hints.keyForTest)
        assertEquals(0f, offBy(h, rest), 0f)
    }

    private companion object {
        const val MATCH = FrameLayout.LayoutParams.MATCH_PARENT
    }
}
