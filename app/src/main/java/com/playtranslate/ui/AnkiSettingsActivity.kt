package com.playtranslate.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.playtranslate.AnkiManager
import com.playtranslate.R

/**
 * Anki Flashcards sub-page: [AnkiSettingsContent] inside the app. Reached
 * from the root Anki cell in every state of the chosen Anki app, and from
 * an add-to-Anki action inside the app while that app is not ready
 * ([showAnkiSetup]); over a game the same content is [AnkiSettingsPage].
 *
 * This host presents the content's pickers as the deck / card-type /
 * field-mapping dialogs (they write prefs, which the content follows),
 * runs its permission requests through one launcher, and tells it when the
 * page is back in front: the user returns here from a store page with the
 * app installed, or from system settings with a permission changed, and
 * neither writes a pref.
 */
class AnkiSettingsActivity : SettingsSubPageActivity() {

    override val layoutResId = R.layout.activity_anki_settings

    private lateinit var content: AnkiSettingsContent

    /** One launcher for both permissions the page asks (an Anki app's, and
     *  RECORD_AUDIO for the game-audio switch). The multiple-permissions
     *  contract because its result names the permission: an Activity
     *  recreated while the system prompt is up gets the answer on a new
     *  instance, which knows nothing of what the old one asked. */
    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            for ((permission, granted) in results) content.onPermissionResult(permission, granted)
        }

    override fun onContentCreated(savedInstanceState: Bundle?) {
        val container = findViewById<LinearLayout>(R.id.ankiSettingsContent)
        content = AnkiSettingsContent(this, lifecycleScope, host)
        container.addView(content.build(container))
    }

    override fun onResume() {
        super.onResume()
        content.refresh()
    }

    override fun onDestroy() {
        content.release()
        super.onDestroy()
    }

    private val host = object : AnkiSettingsContent.Host {
        override fun present(alert: OverlayAlert.Builder) {
            alert.show()
        }

        override fun openDeckPicker() {
            // The picker writes ankiDeckId/Name on selection; the row
            // re-renders through the content's observed prefs.
            AnkiDeckPickerDialog.newInstance()
                .also { it.onDeckSelected = {} }
                .show(supportFragmentManager, AnkiDeckPickerDialog.TAG)
        }

        override fun openCardTypePicker() {
            // Settings doesn't know the send mode; SENTENCE is the default for
            // Basic-shape detection. The mapping dialog lets the user override.
            AnkiCardTypePickerDialog.newInstance(CardMode.SENTENCE)
                .also { it.onCardTypePicked = { _, _ -> } }
                .show(supportFragmentManager, AnkiCardTypePickerDialog.TAG)
        }

        override fun openFieldMapping(model: AnkiManager.ModelInfo) {
            AnkiFieldMappingDialog.newInstance(
                modelId = model.id,
                modelName = model.name,
                fieldNames = model.fieldNames,
                mode = CardMode.SENTENCE,
            ).also { it.onSaved = { _, _ -> } }
                .show(supportFragmentManager, AnkiFieldMappingDialog.TAG)
        }

        override fun requestPermission(permission: String) {
            requestPermission.launch(arrayOf(permission))
        }

        override fun openLink(url: String) {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }
}
