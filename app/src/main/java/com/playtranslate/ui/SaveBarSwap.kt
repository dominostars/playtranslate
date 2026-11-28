package com.playtranslate.ui

import android.view.View
import android.view.ViewTreeObserver
import androidx.core.view.isVisible

/**
 * Where Save is on a page that is typed into (the prompt editor, the
 * saved-question editor). With the keyboard down it is a strip across the
 * bottom ([bottomBar]). With the keyboard up that strip would sit right on
 * top of the keyboard and take the room the text needs, most of all in
 * landscape: so it goes, and a small Save (nav_save_button.xml) takes the
 * end of the page's navigation bar, in place of what the bar keeps there
 * (Reset, Delete). When the keyboard goes, both are as they were.
 *
 * This is the rule and what it is read from; the bar is the page's, so
 * [onSwap] is the page showing its small Save for [bottomBar]'s (true) or
 * putting back what its bar had (false). It is called once at the start,
 * for the state the page opens in, and then on each change.
 *
 * The keyboard is read from the window ([keyboardShownOver]) after every
 * layout of it, as the results page reads it for its Anki pill
 * ([TranslationResultContent]): the keyboard coming or going lays the
 * window out again, and one closed by its own button or Back leaves the
 * field focused, so focus would not say. A hardware keyboard that raises
 * none swaps nothing. Nothing is kept: a page rebuilt under a keyboard
 * reads it again. Watched while [anchor], a view of the page, is in a
 * window; the page's views hold this, so it needs no release.
 */
internal class SaveBarSwap(
    private val anchor: View,
    private val bottomBar: View,
    /** Whether the soft keyboard is up. A parameter so a test can raise
     *  one. */
    private val keyboardShown: () -> Boolean = { keyboardShownOver(anchor) },
    private val onSwap: (keyboardUp: Boolean) -> Unit,
) {
    private var keyboardUp = keyboardShown()

    private val watch = ViewTreeObserver.OnGlobalLayoutListener {
        val up = keyboardShown()
        if (up != keyboardUp) {
            keyboardUp = up
            apply()
        }
    }

    init {
        anchor.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.viewTreeObserver.addOnGlobalLayoutListener(watch)
            }

            override fun onViewDetachedFromWindow(v: View) {
                v.viewTreeObserver.removeOnGlobalLayoutListener(watch)
            }
        })
        if (anchor.isAttachedToWindow) anchor.viewTreeObserver.addOnGlobalLayoutListener(watch)
        apply()
    }

    private fun apply() {
        bottomBar.isVisible = !keyboardUp
        onSwap(keyboardUp)
    }
}
