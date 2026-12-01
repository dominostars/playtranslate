package com.playtranslate.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.playtranslate.R
import com.playtranslate.themeColor

/**
 * The full-width accent button of a settings-style page: the pickers' Save
 * in the floating workspace, and the Anki page's Download / Allow access.
 * The accent pill ([R.drawable.bg_anki_save_button]) under a centred 16sp
 * label on ptAccentOn.
 *
 * [labelStyle] is the label's weight on the medium face. Bold, the
 * default, is the review sheets' Save look, which the pickers' Save keeps
 * so it reads as the same control one page down the stack. Normal is the
 * app's primary button ([R.style.Widget_PlayTranslate_PrimaryButton]),
 * for a page's own call to action.
 *
 * Code-built, like [PtGroupCard], so it is one implementation for an
 * Activity and for the floating workspace, whose plain inflater drops the
 * `app:` attributes a layout's Material button would need. The host gives
 * it its margins and its click.
 */
class PtAccentButton(
    ctx: Context,
    minHeightDp: Int,
    labelStyle: Int = Typeface.BOLD,
) : FrameLayout(ctx) {

    private val labelView = TextView(ctx).apply {
        textSize = 16f
        typeface = Typeface.create("sans-serif-medium", labelStyle)
        setTextColor(ctx.themeColor(R.attr.ptAccentOn))
    }

    var label: CharSequence
        get() = labelView.text
        set(value) {
            labelView.text = value
        }

    init {
        minimumHeight = (minHeightDp * ctx.resources.displayMetrics.density).toInt()
        setBackgroundResource(R.drawable.bg_anki_save_button)
        isClickable = true
        isFocusable = true
        addView(
            labelView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
    }
}
