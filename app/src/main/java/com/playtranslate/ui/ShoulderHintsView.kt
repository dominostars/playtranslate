package com.playtranslate.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextPaint
import android.view.Gravity
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.annotation.VisibleForTesting
import androidx.core.graphics.ColorUtils
import com.playtranslate.R
import com.playtranslate.themeColor
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The mode pill's sign that the shoulder buttons step it: one small key
 * reading "L1 / R1", two chips joined on a slanted seam that is the slash,
 * floating off the start tip of the expanded pill, its free side (the host
 * pins the pill to the end edge), and bobbing up and down while it shows.
 * Fills the sheet's root, right above the pill, and takes no touch, so the
 * pill keeps its bounds, its place and its touches: a touch on the key goes
 * wherever it went without one.
 *
 * Placed per frame from the sheet's pre-draw hook ([sync]), as the focus
 * ring is, so the key follows the pill through its morph and its fades with
 * no state of its own to fall behind. The key is a small view of its own,
 * moved by translation: a frame of the bob moves that and draws nothing the
 * size of the sheet again.
 */
internal class ShoulderHintsView(context: Context) : FrameLayout(context) {

    private val dp = resources.displayMetrics.density
    private val gapPx = (GAP_DP * dp).roundToInt()
    private val key = Key(context)

    /** Where the key rests, in this view's coordinates. */
    private val rest = Rect()
    private val expanded = Rect()

    /** How visible the key is, as last synced; 0 shows nothing. */
    private var shown = 0f

    /** The running bob; null while the key does not show, or the system has
     *  animations off. */
    private var bobber: ValueAnimator? = null

    /** How far the bob has the key off its resting place now, in px. */
    private var bob = 0f

    init {
        alpha = 0f
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        // The key is placed in this view's coordinates, from its left edge
        // in either direction.
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        addView(key, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START))
    }

    /**
     * Put the key [GAP_DP] off [pill]'s start tip, level with its middle,
     * as visible as its bar is ([OverlayModePill.stepHintAlpha]), while
     * [armed], the host's word that the shoulder buttons step the pill now;
     * nothing otherwise. Nothing either unless the key fits this view
     * beside the expanded bar, so a pill as wide as a narrow screen goes
     * without it. Whether it fits is read off the bar's expanded bounds,
     * not the capsule's width now, so it does not change through a morph.
     * [pill] is a sibling: its bounds are this view's coordinates. Does
     * nothing when nothing changed, so every frame may call it.
     */
    fun sync(pill: OverlayModePill, armed: Boolean) {
        var visible = if (armed) pill.stepHintAlpha else 0f
        // The pill's start side: the left one, and the right one right to
        // left.
        val onRight = pill.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val reach = gapPx + key.widthPx
        if (visible > 0f) {
            pill.expandedBounds(expanded)
            val fits = if (onRight) expanded.right + reach <= width else expanded.left - reach >= 0
            if (!fits) visible = 0f
        }
        if (visible > 0f) {
            val x = if (onRight) pill.right + gapPx else pill.left - reach
            val top = (pill.top + pill.bottom - key.heightPx) / 2
            if (rest.left != x || rest.top != top) {
                rest.set(x, top, x + key.widthPx, top + key.heightPx)
                place()
            }
        }
        show(visible)
    }

    private fun show(visible: Float) {
        if (visible == shown) return
        shown = visible
        alpha = visible
        syncMotion()
    }

    /** The key at its resting place, off it by the bob. */
    private fun place() {
        key.translationX = rest.left.toFloat()
        key.translationY = rest.top + bob
    }

    /** Start or stop the bob to match whether the key shows and the
     *  system's animator scale. Idempotent: a running bob is left running. */
    private fun syncMotion() {
        val bobbing = shown > 0f && ValueAnimator.areAnimatorsEnabled()
        if (bobbing == (bobber != null)) return
        if (bobbing) {
            val reach = BOB_DP * dp
            bobber = ValueAnimator.ofFloat(-reach, reach).apply {
                duration = BOB_HALF_MS
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                interpolator = BOB_EASING
                addUpdateListener {
                    bob = it.animatedValue as Float
                    place()
                }
                start()
            }
        } else {
            bobber?.cancel()
            bobber = null
            bob = 0f
            place()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // No frame syncs a detached view, and the bob would run on without
        // one. What shows ends here; a sync after a re-attach brings it back.
        show(0f)
    }

    /** Where the key rests, as last synced; null while it does not show. */
    @get:VisibleForTesting
    internal val keyForTest: Rect? get() = if (shown > 0f) Rect(rest) else null

    /** The fade is the view's alpha; without a layer, which would be the
     *  size of the screen for one key. */
    override fun hasOverlappingRendering(): Boolean = false

    /**
     * The key: the capsule's own fill and rim, so it is of the pill's
     * material and not of the track's cavity, its top corners the rounder
     * ones as a shoulder button's are; "L1" and "R1" either side of a seam
     * that runs rim to rim and leans as a slash does. Sized in dp, not sp:
     * it is a glyph beside the pill and does not grow with the text. Drawn
     * through a layer of its own, so the bob moves it by parts of a pixel:
     * drawn straight, the labels step a whole pixel at a time while the
     * body glides.
     */
    private class Key(context: Context) : View(context) {
        private val dp = resources.displayMetrics.density
        private val rim = (1 * dp).roundToInt().coerceAtLeast(1)
        private val outerPad = OUTER_PAD_DP * dp
        private val seamPad = SEAM_PAD_DP * dp

        private val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = LABEL_DP * dp
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            color = context.themeColor(R.attr.ptText)
            textAlign = Paint.Align.CENTER
        }
        private val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = SEAM_DP * dp
            color = context.themeColor(R.attr.ptTextMuted)
        }
        private val body = GradientDrawable().apply {
            val fill = context.themeColor(R.attr.ptElevated)
            setColor(fill)
            // The divider over the fill, as the pill strokes its capsule:
            // the same rim whatever the key is over.
            setStroke(rim, ColorUtils.compositeColors(context.themeColor(R.attr.ptDivider), fill))
            val top = TOP_RADIUS_DP * dp
            val bottom = BOTTOM_RADIUS_DP * dp
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        }

        private val leftWidth = label.measureText(LEFT_LABEL)
        private val rightWidth = label.measureText(RIGHT_LABEL)

        /** The seam's middle, from the key's left edge. */
        private val seamX = rim + outerPad + leftWidth + seamPad + seam.strokeWidth / 2f

        val widthPx = ceil(seamX + seam.strokeWidth / 2f + seamPad + rightWidth + outerPad + rim).toInt()
        val heightPx = (HEIGHT_DP * dp).roundToInt()

        init {
            setLayerType(LAYER_TYPE_HARDWARE, null)
            // Draws itself: it has no background to do it.
            setWillNotDraw(false)
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(widthPx, heightPx)
        }

        override fun onDraw(canvas: Canvas) {
            body.setBounds(0, 0, width, height)
            body.draw(canvas)
            val metrics = label.fontMetrics
            val baseline = height / 2f - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(LEFT_LABEL, rim + outerPad + leftWidth / 2f, baseline, label)
            canvas.drawText(RIGHT_LABEL, width - rim - outerPad - rightWidth / 2f, baseline, label)

            // Drawn past both rims and clipped to them, so its ends are cut
            // level with the rim and not square to its own lean.
            val top = rim.toFloat()
            val bottom = (height - rim).toFloat()
            val middle = (top + bottom) / 2f
            val rise = (bottom - top) / 2f * SEAM_OVERDRAW
            val run = rise * SEAM_LEAN
            canvas.save()
            canvas.clipRect(0f, top, width.toFloat(), bottom)
            canvas.drawLine(seamX + run, middle - rise, seamX - run, middle + rise, seam)
            canvas.restore()
        }
    }

    companion object {
        /** The clear space between the key and the pill's tip. */
        const val GAP_DP = 8
        private const val HEIGHT_DP = 20
        private const val LABEL_DP = 10f
        /** A label's clear space on its outer side, and on the seam's. */
        private const val OUTER_PAD_DP = 6f
        private const val SEAM_PAD_DP = 5f
        private const val SEAM_DP = 1f
        /** The seam's run over its rise: a slash's lean, 18 degrees. */
        private const val SEAM_LEAN = 0.325f
        /** How far past the rims the seam is drawn before the clip cuts it. */
        private const val SEAM_OVERDRAW = 1.25f
        private const val TOP_RADIUS_DP = 7f
        private const val BOTTOM_RADIUS_DP = 3f
        /** How far the bob carries the key above and below its place. */
        private const val BOB_DP = 2f
        /** One way of the bob, top to bottom. */
        private const val BOB_HALF_MS = 1400L
        /** Eased in and out, cubic: the key lingers at the top and at the
         *  bottom and crosses its place at its fastest. */
        private val BOB_EASING = PathInterpolator(0.65f, 0f, 0.35f, 1f)

        /** The buttons' names as Android has them (KEYCODE_BUTTON_L1 and
         *  KEYCODE_BUTTON_R1); names of keys, not text to translate. */
        private const val LEFT_LABEL = "L1"
        private const val RIGHT_LABEL = "R1"
    }
}
