package com.playtranslate.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskPresetEdit
import com.playtranslate.ask.AskPresets
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * [AskPresetEditorView] ends its page once. A second press lands easily:
 * the floating page stays on screen, and takes taps, for the length of its
 * exit animation, and an app page can take one more before it closes.
 *  - Save pressed again saves no second question and ends the page no
 *    second time (a second end pops the page underneath);
 *  - Delete pressed again shows no second alert, and once the question is
 *    deleted neither Delete nor Save does anything more.
 *
 * The page body is inflated as the floating page inflates it: by a plain
 * inflater on a plain Activity, no AppCompat. Robolectric for the views,
 * the prefs behind the store, and the alert.
 */
@RunWith(RobolectricTestRunner::class)
class AskPresetEditorViewTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Context = ApplicationProvider.getApplicationContext()
    private lateinit var activity: Host
    private lateinit var prefs: Prefs
    private lateinit var frame: FrameLayout
    private lateinit var body: View

    /** How many times the editor ended its page. */
    private var done = 0

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before fun setUp() {
        clearPrefs()
        AskPresets.resetForTest()
        activity = Robolectric.buildActivity(Host::class.java).setup().get()
        prefs = Prefs(activity)
        frame = FrameLayout(activity)
        activity.setContentView(frame)
        body = LayoutInflater.from(activity).inflate(R.layout.ask_preset_editor, frame, false)
        frame.addView(body)
    }

    @After fun tearDown() {
        clearPrefs()
        AskPresets.resetForTest()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** The shell's two bar controls are bare views here: what the editor
     *  does with them is not what this pins. */
    private fun editor(request: AskPresetEdit) =
        AskPresetEditorView(
            body, activity, prefs, request, barSave = View(activity), barDelete = View(activity),
        ) { done++ }

    private val save: View get() = body.findViewById(R.id.btnAskPresetSave)

    private fun type(title: String, question: String) {
        body.findViewById<EditText>(R.id.etAskPresetTitle).setText(title)
        body.findViewById<EditText>(R.id.etAskPresetQuestion).setText(question)
    }

    private fun titles() = AskPresets.ordered(activity, prefs).map { it.title }

    /** Every button under [root] reading [text]. */
    private fun buttons(root: View, text: String): List<Button> = buildList {
        if (root is Button && root.text.toString() == text) add(root)
        if (root is ViewGroup) for (i in 0 until root.childCount) addAll(buttons(root.getChildAt(i), text))
    }

    @Test fun `Save pressed again saves no second question and ends the page once`() {
        editor(AskPresetEdit(createRequest = "the-askers"))
        type("Nuance", "What is implied?")

        save.performClick()
        save.performClick()
        idle()

        assertEquals(
            listOf(activity.getString(R.string.ask_preset_grammar_breakdown), "Nuance"),
            titles(),
        )
        assertEquals("the page ended once", 1, done)
    }

    @Test fun `Delete pressed again shows no second alert, and the page ends once`() {
        val saved = AskPresets.save(activity, prefs, null, "Nuance", "What is implied?")
        val editor = editor(AskPresetEdit(presetId = saved.id))
        val alerts = mutableListOf<OverlayAlert>()
        fun pressDelete() = editor.confirmDelete(OverlayAlert.Builder(activity)) { builder ->
            builder.showInParent(frame).also(alerts::add)
        }

        pressDelete()
        pressDelete()
        idle()
        assertEquals("one alert for two presses", 1, alerts.size)

        buttons(frame, activity.getString(R.string.ask_question_delete_confirm)).single().performClick()
        idle()
        assertNull("the question went", AskPresets.find(activity, prefs, saved.id))
        assertEquals("the page ended once", 1, done)

        // The page is on its way out and still takes a press: neither of
        // its ways of ending does anything more.
        pressDelete()
        save.performClick()
        idle()
        assertEquals("no alert over a page that is done with", 1, alerts.size)
        assertEquals(1, done)
        assertNull("nothing written back", AskPresets.find(activity, prefs, saved.id))
    }
}
