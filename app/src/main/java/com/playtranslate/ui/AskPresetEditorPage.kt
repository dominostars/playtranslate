package com.playtranslate.ui

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskPresetEdit
import com.playtranslate.themeColor

/**
 * The saved-question editor as a page of the floating workspace: from the
 * Ask section on the surfaces over a game (the capture sheet, the detached
 * window, the workspace's own Sentence tab). The page's body and all it
 * does are [AskPresetEditorView]'s, as on the app's page
 * ([AskPresetEditorActivity]); this is the workspace's side of it: the
 * header's title, Delete at the header's end for a question that exists
 * ([WorkspaceHost.setHeaderEndView]), which asks first in an alert of the
 * workspace's, the small Save that takes Delete's place while the keyboard
 * is up ([endBox]), the keyboard for its two fields
 * ([ImeFocusWatcher]), the controller's targets, and Back, which leaves a
 * field before it leaves the page.
 *
 * Save and Delete pop the page, as the header's own back does: back to the
 * Sentence tab it was pushed on, or closing a workspace opened for it,
 * which brings a sheet that stepped aside for it back.
 */
class AskPresetEditorPage(private val request: AskPresetEdit) : WorkspacePage {

    private var pageView: View? = null
    private var editor: AskPresetEditorView? = null
    private var imeWatcher: ImeFocusWatcher? = null

    override fun title(ctx: Context): CharSequence = ctx.getString(request.editorTitleRes())

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val view = LayoutInflater.from(ctx).inflate(R.layout.ask_preset_editor, parent, false)
        pageView = view
        val delete = deleteButton(ctx) {
            // Out of a field first, so the alert is not asked over a
            // keyboard; then in the workspace's own modal layer, as its
            // pages' alerts are.
            leaveField()
            editor?.confirmDelete(host.alert()) { it.showInParent(host.modalLayer) }
        }
        val end = endBox(ctx, delete)
        editor = AskPresetEditorView(
            view, ctx, Prefs(ctx), request,
            barSave = end.findViewById(R.id.btnNavSave), barDelete = delete,
        ) {
            // Out of a field first: its keyboard goes with its focus.
            leaveField()
            host.pop()
        }
        host.setHeaderEndView(end)
        imeWatcher = ImeFocusWatcher(view, host).also { it.attach() }
        return view
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = editor?.scroll

    override fun onBack(): Boolean = leaveField()

    override fun onDestroy() {
        imeWatcher?.detach()
        imeWatcher = null
        editor = null
        pageView = null
    }

    /** Drop the focus of the field being typed in; false when none is. */
    private fun leaveField(): Boolean {
        val focused = pageView?.findFocus() as? EditText ?: return false
        focused.clearFocus()
        return true
    }

    /**
     * What this page keeps at the header's end: [delete], and the small
     * Save of every bar (nav_save_button.xml). The editor shows one of the
     * two, or neither, and the workspace lays the box out at whatever
     * width that is.
     *
     * One box, handed to the header ONCE, and the two swapped inside it:
     * never a second [WorkspaceHost.setHeaderEndView] per swap. The
     * keyboard closes as this page pops itself on Save, and the header
     * gives a late call to the page on top, which by then is the one
     * underneath.
     */
    private fun endBox(ctx: Context, delete: View): View {
        val density = ctx.resources.displayMetrics.density
        val square = (HEADER_BUTTON_DP * density).toInt()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(delete, LinearLayout.LayoutParams(square, square))
            val save = LayoutInflater.from(ctx).inflate(R.layout.nav_save_button, this, false)
            // The header sets its end control 4dp in, for a button whose
            // glyph has room around it. Save is filled to its edge: this
            // puts that edge on the field card's below.
            (save.layoutParams as LinearLayout.LayoutParams).rightMargin =
                ctx.resources.getDimensionPixelSize(R.dimen.pt_section_h_padding) -
                    (HEADER_END_INSET_DP * density).toInt()
            addView(save)
        }
    }

    /** The header's Delete: a trash can in the danger colour, the size and
     *  ripple of the header's own back button. Built in code, as the
     *  header's controls are: the plain inflater here drops app:tint. */
    private fun deleteButton(ctx: Context, onClick: () -> Unit): View {
        val density = ctx.resources.displayMetrics.density
        val icon = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_delete)
            imageTintList = ColorStateList.valueOf(ctx.themeColor(R.attr.ptDanger))
            scaleType = ImageView.ScaleType.FIT_CENTER
            val inset = (ICON_INSET_DP * density).toInt()
            setPadding(inset, inset, inset, inset)
        }
        return FrameLayout(ctx).apply {
            addView(
                icon,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER,
                ),
            )
            contentDescription = ctx.getString(R.string.ask_question_editor_delete)
            val ripple = TypedValue()
            ctx.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
            if (ripple.resourceId != 0) foreground = ContextCompat.getDrawable(ctx, ripple.resourceId)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    private companion object {
        /** Around the 24dp glyph in the header's 48dp button. */
        const val ICON_INSET_DP = 12f

        /** A header button's square, the workspace's own back button's. */
        const val HEADER_BUTTON_DP = 48f

        /** How far in from the card's edge the workspace sets a header's
         *  end control ([WorkspaceHost.setHeaderEndView]). */
        const val HEADER_END_INSET_DP = 4f
    }
}
