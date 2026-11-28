package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.google.android.material.appbar.MaterialToolbar
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskPresetEdit

/**
 * The saved-question editor as a page of the app: from the Ask settings
 * page's rows, and from the Ask section wherever it lives in an activity
 * (the results page, and the sheet on the camera, import and
 * select-to-translate screens). The page's body and all it does are
 * [AskPresetEditorView]'s; this is the toolbar over it: the title, the back
 * arrow, which leaves without saving, and for a question that exists the
 * Delete at the toolbar's end, which asks first in an alert over this
 * page. The small Save that takes Delete's place while the keyboard is up
 * is in the toolbar too; the editor shows one of the two.
 *
 * What is edited travels in the intent as plain strings ([intent]), so an
 * activity rebuilt under the editor (a rotation) still knows.
 */
class AskPresetEditorActivity : SettingsSubPageActivity() {

    override val layoutResId = R.layout.activity_ask_preset_editor

    override fun onContentCreated(savedInstanceState: Bundle?) {
        val request = AskPresetEdit(
            presetId = intent.getStringExtra(EXTRA_PRESET_ID),
            createRequest = intent.getStringExtra(EXTRA_CREATE_REQUEST),
        )
        findViewById<MaterialToolbar>(R.id.toolbar).title = getString(request.editorTitleRes())
        val delete = findViewById<View>(R.id.btnAskPresetDelete)
        val editor = AskPresetEditorView(
            findViewById(R.id.askPresetEditor), this, Prefs(this), request,
            barSave = findViewById(R.id.btnNavSave), barDelete = delete,
        ) { finish() }
        delete.setOnClickListener {
            editor.confirmDelete(OverlayAlert.Builder(this)) { it.show() }
        }
    }

    companion object {
        private const val EXTRA_PRESET_ID = "preset_id"
        private const val EXTRA_CREATE_REQUEST = "create_request"

        fun intent(context: Context, request: AskPresetEdit): Intent =
            Intent(context, AskPresetEditorActivity::class.java)
                .putExtra(EXTRA_PRESET_ID, request.presetId)
                .putExtra(EXTRA_CREATE_REQUEST, request.createRequest)
    }
}
