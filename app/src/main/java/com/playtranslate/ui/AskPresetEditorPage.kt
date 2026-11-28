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
 * workspace's, the keyboard for its two fields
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
        val e = AskPresetEditorView(view, ctx, Prefs(ctx), request) {
            // Out of a field first: its keyboard goes with its focus.
            leaveField()
            host.pop()
        }
        editor = e
        if (e.canDelete) {
            host.setHeaderEndView(
                deleteButton(ctx) {
                    // Out of a field first, so the alert is not asked over
                    // a keyboard; then in the workspace's own modal layer,
                    // as its pages' alerts are.
                    leaveField()
                    e.confirmDelete(host.alert()) { it.showInParent(host.modalLayer) }
                },
            )
        }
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
    }
}
