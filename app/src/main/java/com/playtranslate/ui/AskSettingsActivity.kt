package com.playtranslate.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskPresetEdit
import com.playtranslate.ask.AskPresets
import com.playtranslate.translation.llm.PromptKind

/**
 * Ask settings sub-page. Saved questions: the questions the results' Ask
 * section offers as buttons, each row opening its editor
 * ([AskPresetEditorActivity]), under a row that adds one. Advanced: the
 * two prompts behind Ask, the system prompt that goes with every question
 * and then a word's question, each row opening the prompt editor the
 * translation prompts use ([LlmPromptEditorActivity]).
 *
 * The list is [AskPresets]' and in its order, the Ask section's own, read
 * afresh at every resume: its editor is another activity, so a save or a
 * delete there is on show when this page is seen again.
 */
class AskSettingsActivity : SettingsSubPageActivity() {

    override val layoutResId = R.layout.activity_ask_settings

    override fun onContentCreated(savedInstanceState: Bundle?) {
        setGroupHeader(R.id.headerAskSaved, R.string.ask_settings_header_saved)
        setGroupHeader(R.id.headerAskAdvanced, R.string.ask_settings_header_advanced)

        val addRow = findViewById<View>(R.id.rowAddAskQuestion)
        addRow.findViewById<TextView>(R.id.tvRowTitle).text = getString(R.string.ask_settings_add_title)
        // The row template's second line is the Translation services
        // page's; this row is its title alone.
        addRow.findViewById<TextView>(R.id.tvRowSubtitle).visibility = View.GONE
        addRow.setOnClickListener { openEditor(AskPresetEdit()) }

        wireNavRow(
            findViewById(R.id.rowAskPromptSystem),
            getString(R.string.ask_prompt_system_row_title),
            getString(R.string.ask_prompt_system_row_subtitle),
        ) { startActivity(LlmPromptEditorActivity.intent(this, PromptKind.ASK_SYSTEM)) }
        wireNavRow(
            findViewById(R.id.rowAskPromptWord),
            getString(R.string.ask_prompt_word_row_title),
            getString(R.string.ask_prompt_word_row_subtitle),
        ) { startActivity(LlmPromptEditorActivity.intent(this, PromptKind.ASK_WORD)) }
    }

    override fun onResume() {
        super.onResume()
        bindSavedQuestions()
    }

    /** The saved questions as rows, each under an inset divider (the add
     *  row is over them): its title, and its question on one line. */
    private fun bindSavedQuestions() {
        val list = findViewById<LinearLayout>(R.id.askSavedQuestions)
        list.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (preset in AskPresets.ordered(this, Prefs(this))) {
            inflater.inflate(R.layout.settings_row_divider, list, true)
            val row = inflater.inflate(R.layout.settings_row_nav, list, false)
            wireNavRow(row, preset.title, preset.question) { openEditor(AskPresetEdit(presetId = preset.id)) }
            row.findViewById<TextView>(R.id.tvRowSubtitle).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            list.addView(row)
        }
    }

    private fun openEditor(request: AskPresetEdit) {
        startActivity(AskPresetEditorActivity.intent(this, request))
    }

    private fun wireNavRow(row: View, title: String, subtitle: String, onClick: () -> Unit) {
        row.findViewById<TextView>(R.id.tvRowTitle).text = title
        row.findViewById<TextView>(R.id.tvRowSubtitle).apply {
            text = subtitle
            visibility = View.VISIBLE
        }
        row.setOnClickListener { onClick() }
    }

    private fun setGroupHeader(id: Int, titleRes: Int) {
        findViewById<View>(id).findViewById<TextView>(R.id.tvGroupTitle).text = getString(titleRes)
    }
}
