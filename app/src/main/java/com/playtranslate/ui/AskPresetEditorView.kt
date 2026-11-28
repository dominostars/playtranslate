package com.playtranslate.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskPreset
import com.playtranslate.ask.AskPresetEdit
import com.playtranslate.ask.AskPresets
import com.playtranslate.overlayThemedContext
import com.playtranslate.themeColor

/** The editor's title for [this] request: a new question, or one there
 *  already. Both of its shells name the page by it. */
@StringRes
internal fun AskPresetEdit.editorTitleRes(): Int =
    if (presetId == null) R.string.ask_question_editor_new_title else R.string.ask_question_editor_edit_title

/**
 * The saved-question editor's page body (ask_preset_editor.xml): a title,
 * the question, and Save across the bottom, over [AskPresets]. The one
 * editor of a saved question, shown by two shells: the settings page
 * ([AskPresetEditorActivity]) and the floating page over a game
 * ([AskPresetEditorPage]). Each gives it the body's view and how the page
 * closes ([onDone]), and puts the page's two other ways out in its own
 * navigation bar: back, which leaves with nothing saved, and for a question
 * that exists Delete ([canDelete], [confirmDelete]). Everything they do
 * is here, so the two cannot differ.
 *
 * While the keyboard is up the Save bar goes, and Save is a small button
 * at the end of the shell's bar, where Delete is otherwise ([SaveBarSwap]).
 * The shell makes that button ([barSave], nav_save_button.xml) and its
 * Delete ([barDelete]) and puts both at its bar's end; which of the two
 * shows is decided here, and [barSave] is this page's Save in all it
 * does. Delete's press stays the shell's, which shows the alert.
 *
 * [request] says what is edited: an existing question, whose fields start
 * with its texts, or a new one. Save is offered while both fields hold
 * text, and keeps them trimmed. Delete asks first, in an alert the shell
 * shows where it lives.
 *
 * The page ends ONCE ([finished]). It can be pressed again on its way
 * out: the floating page stays on screen, taking taps, for the length of
 * its exit animation, and an app page can take one more before it closes.
 * A second Save of a new question would be a second question, and a second
 * end pops the page underneath this one. So after the first Save or Delete
 * neither does anything, and Delete shows one alert at a time.
 *
 * A new question saved for an asker ([AskPresetEdit.createRequest]) is
 * asked by that surface, which hears of it from the store; nothing is
 * handed back from here.
 */
internal class AskPresetEditorView(
    root: View,
    private val ctx: Context,
    private val prefs: Prefs,
    private val request: AskPresetEdit,
    /** Save at the end of the shell's bar: shown while the keyboard is up,
     *  for the Save bar that is gone then. */
    private val barSave: View,
    /** Delete at the end of the shell's bar: shown while the keyboard is
     *  down, for a question that exists. */
    private val barDelete: View,
    /** The page is done with: saved or deleted. */
    private val onDone: () -> Unit,
) {
    private val titleField: EditText = root.findViewById(R.id.etAskPresetTitle)
    private val questionField: EditText = root.findViewById(R.id.etAskPresetQuestion)
    private val saveButton: View = root.findViewById(R.id.btnAskPresetSave)

    /** The fields' scroll, over the fixed Save bar: what a host that
     *  scrolls for a controller scrolls. */
    val scroll: ViewGroup = root.findViewById(R.id.askPresetEditorScroll)

    /** The question being edited; null for a new one, and for one that
     *  went while its editor was on its way (it is then written anew). */
    private val editing: AskPreset? = request.presetId?.let { AskPresets.find(ctx, prefs, it) }

    /** Whether there is a question here to delete: the shell shows its
     *  Delete only then. */
    val canDelete: Boolean get() = editing != null

    /** The page is done with: a Save or a Delete went through and
     *  [onDone] was called. Nothing here acts after that (class doc). */
    private var finished = false

    /** The Delete alert while it is up, so a second press of the shell's
     *  Delete adds no second one. */
    private var deleteAlert: OverlayAlert? = null

    init {
        // An activity rebuilt under the editor restores what its fields
        // held after this, by their ids, so typed text outlives a rotation.
        editing?.let {
            titleField.setText(it.title)
            questionField.setText(it.question)
        }
        // A controller's A on a field is a click, which gives a bare
        // EditText nothing to do: focus is what brings the keyboard.
        titleField.setOnClickListener { titleField.requestFocus() }
        questionField.setOnClickListener { questionField.requestFocus() }
        titleField.doAfterTextChanged { syncSave() }
        questionField.doAfterTextChanged { syncSave() }
        saveButton.setOnClickListener { save() }
        barSave.setOnClickListener { save() }
        syncSave()
        SaveBarSwap(root, root.findViewById(R.id.askPresetSaveBar)) { keyboardUp ->
            barSave.isVisible = keyboardUp
            barDelete.isVisible = !keyboardUp && canDelete
        }
    }

    /**
     * The shell's Delete, on [builder]: the alert that asks before the
     * question goes, naming it by its saved title. Its Delete removes the
     * question and closes the page; Cancel leaves both as they are. The
     * shell makes the builder for where it lives and says how it is shown
     * there ([show]: the app's page over its activity, the floating page
     * in the workspace's own modal layer). Nothing with no question to
     * delete, while the alert is already up, or once the page is done
     * with.
     *
     * The button's colours are read on the overlays' themed context, as
     * the alert themes itself ([askNeedsLlm]'s reason).
     */
    fun confirmDelete(builder: OverlayAlert.Builder, show: (OverlayAlert.Builder) -> OverlayAlert) {
        val preset = editing ?: return
        if (finished || deleteAlert?.isShowing == true) return
        val themed = overlayThemedContext(ctx)
        deleteAlert = show(
            builder
                .setTitle(themed.getString(R.string.ask_question_delete_title, preset.title))
                .setMessage(themed.getString(R.string.ask_question_delete_message))
                .addButton(
                    themed.getString(R.string.ask_question_delete_confirm),
                    themed.themeColor(R.attr.ptDanger),
                    themed.themeColor(R.attr.ptAccentOn),
                ) {
                    if (finished) return@addButton
                    finished = true
                    AskPresets.delete(ctx, prefs, preset.id)
                    onDone()
                }
                .addCancelButton(themed.getString(R.string.btn_cancel)),
        )
    }

    private fun save() {
        if (finished) return
        val title = titleField.text.toString().trim()
        val question = questionField.text.toString().trim()
        // A controller's A clicks Save even while it is disabled.
        if (title.isEmpty() || question.isEmpty()) return
        finished = true
        AskPresets.save(
            ctx, prefs, editing?.id, title, question,
            // Only a new question has an asker waiting for it.
            createRequest = request.createRequest.takeIf { editing == null },
        )
        onDone()
    }

    /** Save is offered while there is a question to save: a title and its
     *  wording. Otherwise disabled, in the button's own disabled look, in
     *  both of its places. */
    private fun syncSave() {
        val offered = titleField.text.isNotBlank() && questionField.text.isNotBlank()
        saveButton.isEnabled = offered
        barSave.isEnabled = offered
    }
}
