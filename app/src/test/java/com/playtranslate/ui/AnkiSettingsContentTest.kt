package com.playtranslate.ui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.materialswitch.MaterialSwitch
import com.playtranslate.AnkiApp
import com.playtranslate.AnkiManager
import com.playtranslate.Prefs
import com.playtranslate.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowToast

/**
 * [AnkiSettingsContent], the Anki page both hosts show: what it offers in
 * each state of the chosen Anki app, what its button does, and how a pick
 * and a permission answer change it. The host here records what the page
 * asks of it; the alert the page presents is the real one, in the test's
 * own frame.
 */
@RunWith(RobolectricTestRunner::class)
class AnkiSettingsContentTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val prefs get() = Prefs(app)
    private lateinit var controller: ActivityController<Host>
    private lateinit var activity: Host
    private lateinit var frame: FrameLayout
    private lateinit var content: AnkiSettingsContent
    private lateinit var page: View
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val links = mutableListOf<String>()
    private val asked = mutableListOf<String>()
    private val opened = mutableListOf<String>()

    private val host = object : AnkiSettingsContent.Host {
        override fun present(alert: OverlayAlert.Builder) {
            alert.showInParent(frame)
        }
        override fun openDeckPicker() { opened += "deck" }
        override fun openCardTypePicker() { opened += "card type" }
        override fun openFieldMapping(model: AnkiManager.ModelInfo) { opened += "mapping" }
        override fun requestPermission(permission: String) { asked += permission }
        override fun openLink(url: String) { links += url }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before
    fun setUp() {
        clearPrefs()
        controller = Robolectric.buildActivity(Host::class.java).setup()
        activity = controller.get()
        frame = FrameLayout(activity)
        activity.setContentView(frame)
    }

    @After
    fun tearDown() {
        if (::content.isInitialized) content.release()
        scope.cancel()
        controller.pause().stop().destroy()
        clearPrefs()
    }

    /** The page, built for the world as the test left it. */
    private fun build() {
        content = AnkiSettingsContent(activity, scope, host)
        page = content.build(frame)
        frame.addView(page)
        idle()
    }

    private fun str(id: Int, vararg args: Any): String = activity.getString(id, *args)

    private fun allViews(root: View): List<View> =
        if (root is ViewGroup) listOf(root) + (0 until root.childCount).flatMap { allViews(root.getChildAt(it)) }
        else listOf(root)

    /** Visible, with every view above it up to the frame visible too. */
    private fun shown(v: View): Boolean {
        var c: View? = v
        while (c != null && c !== frame) {
            if (c.visibility != View.VISIBLE) return false
            c = c.parent as? View
        }
        return true
    }

    /** The row titled [title]: the clickable view around that text. */
    private fun row(title: String, root: View = page): View {
        var v: View = allViews(root).filterIsInstance<TextView>().first { it.text.toString() == title }
        while (!v.isClickable) v = v.parent as View
        return v
    }

    private fun rowShown(title: String): Boolean =
        allViews(page).filterIsInstance<TextView>().any { it.text.toString() == title && shown(it) }

    private fun valueOf(title: String): String =
        row(title).findViewById<TextView>(R.id.tvRowValue).text.toString()

    private val button: PtAccentButton get() = allViews(page).filterIsInstance<PtAccentButton>().single()
    private val audioSwitch: MaterialSwitch get() = allViews(page).filterIsInstance<MaterialSwitch>().single()

    private val appRow get() = str(R.string.anki_app_row_label)
    private val deckRow get() = str(R.string.anki_deck_row_label)
    private val cardTypeRow get() = str(R.string.anki_card_type_row_label)
    private val mappingRow get() = str(R.string.anki_card_type_edit_mapping_row_label)

    /** A button of the alert on show, by its label. */
    private fun tapAlertButton(label: String) {
        val alertViews = (0 until frame.childCount).map { frame.getChildAt(it) }.filter { it !== page }
        row(label, alertViews.single()).performClick()
        idle()
    }

    // ── What the page offers ──────────────────────────────────────────────

    // Mutations: the deck and card type rows show before the app is ready;
    // the button is missing, or downloads another app's page.
    @Test
    fun `with the chosen app not installed the page offers the app row and its download`() {
        for (chosen in AnkiApp.entries) {
            clearPrefs()
            prefs.saveAnkiApp(chosen)
            frame.removeAllViews()
            links.clear()
            build()

            assertTrue("${chosen.name}: the description", rowShownText(str(R.string.anki_page_description)))
            assertEquals("${chosen.name}: the app row names it", chosen.label, valueOf(appRow))
            assertFalse("${chosen.name}: no deck row", rowShown(deckRow))
            assertFalse("${chosen.name}: no card type row", rowShown(cardTypeRow))
            assertFalse("${chosen.name}: no mapping row", rowShown(mappingRow))
            assertTrue("${chosen.name}: the button", shown(button))
            assertEquals(str(R.string.anki_download_button, chosen.label), button.label.toString())

            button.performClick()
            assertEquals("${chosen.name}: its own download page", listOf(chosen.downloadUrl), links)
            assertEquals("nothing asked of Android", emptyList<String>(), asked)
            content.release()
        }
    }

    private fun rowShownText(text: String): Boolean =
        allViews(page).filterIsInstance<TextView>().any { it.text.toString() == text && shown(it) }

    // Mutations: the button still downloads once the app is installed; it
    // asks for AnkiDroid's permission whatever app is chosen.
    @Test
    fun `with the chosen app installed and not allowed the page offers the app row and asks for its permission`() {
        for (chosen in AnkiApp.entries) {
            clearPrefs()
            prefs.saveAnkiApp(chosen)
            installAnkiAppForTest(app, chosen)
            frame.removeAllViews()
            asked.clear()
            build()

            assertEquals(chosen.label, valueOf(appRow))
            assertFalse("${chosen.name}: no deck row", rowShown(deckRow))
            assertFalse("${chosen.name}: no card type row", rowShown(cardTypeRow))
            assertTrue("${chosen.name}: the button", shown(button))
            assertEquals(str(R.string.anki_allow_access_button), button.label.toString())

            button.performClick()
            assertEquals("${chosen.name}: its own permission", listOf(chosen.permission), asked)
            assertEquals("no page opened", emptyList<String>(), links)
            content.release()
        }
    }

    // Mutations: the button stays once the app is ready; the mapping row
    // shows for the default card type.
    @Test
    fun `with the chosen app ready the page offers its deck and card type and no button`() {
        makeAnkiReadyForTest(app)
        prefs.apply { ankiDeckName = "Mining" }
        build()

        assertTrue(rowShown(appRow))
        assertTrue(rowShown(deckRow))
        assertEquals("Mining", valueOf(deckRow))
        assertTrue(rowShown(cardTypeRow))
        assertEquals("the default card type", str(R.string.anki_card_type_row_empty), valueOf(cardTypeRow))
        assertFalse("no mapping for the default card type", rowShown(mappingRow))
        assertTrue("the hold tip", rowShownText(str(R.string.anki_long_press_footer)))
        assertFalse("no button", shown(button))

        prefs.apply { ankiModelId = 42L; ankiModelName = "Lapis" }
        idle()
        assertEquals("Lapis", valueOf(cardTypeRow))
        assertTrue("a mapping for a card type of the user's", rowShown(mappingRow))

        row(deckRow).performClick()
        row(cardTypeRow).performClick()
        assertEquals(listOf("deck", "card type"), opened)
    }

    // Mutations: the switch shows on a page that is not ready with
    // recording off (it is no part of the app selection); the ready page
    // has none; it sits outside the card, or under the card's tip.
    @Test
    fun `the recording switch is one of the ready rows, between the card type's and the tip`() {
        build()
        assertFalse("not installed", shown(audioSwitch))
        content.release()

        frame.removeAllViews()
        installAnkiAppForTest(app)
        build()
        assertFalse("not allowed", shown(audioSwitch))
        content.release()

        frame.removeAllViews()
        makeAnkiReadyForTest(app)
        build()
        assertTrue("ready", shown(audioSwitch))
        val card = row(deckRow).parent as ViewGroup
        val audio = row(str(R.string.anki_game_audio_row_title))
        val tip = allViews(page).filterIsInstance<TextView>()
            .single { it.text.toString() == str(R.string.anki_long_press_footer) }
        assertEquals("in the deck's own card", card, audio.parent)
        assertTrue("after the card type", card.indexOfChild(audio) > card.indexOfChild(row(cardTypeRow)))
        assertTrue("before the tip", card.indexOfChild(audio) < card.indexOfChild(tip))
    }

    // The main settings screen's "Recording audio" row opens this page for
    // its off switch. Mutations: the switch follows the app's state alone,
    // and a running recording cannot be stopped from a page that is not
    // ready; the row is taken from under the finger that turned it off.
    @Test
    fun `with recording on, a page that is not ready has the switch, keeps it once it is turned off, and has none the next time`() {
        prefs.recordGameAudio = true
        build()
        assertTrue("the switch, on", shown(audioSwitch) && audioSwitch.isChecked)
        assertFalse("still no deck row", rowShown(deckRow))
        assertTrue("and still the download", shown(button))

        audioSwitch.isChecked = false
        idle()
        assertFalse(prefs.recordGameAudio)
        content.refresh()
        idle()
        assertTrue("kept for this visit", shown(audioSwitch))
        content.release()

        frame.removeAllViews()
        build()
        assertFalse("the next visit has none", shown(audioSwitch))
    }

    // ── A pick in the app row ─────────────────────────────────────────────

    // Mutations: the pick is not saved; the page keeps the old app's state.
    @Test
    fun `a pick in the app row is saved, and the page is the picked app's from then on`() {
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        build()
        assertTrue("AnkiDroid is ready", rowShown(deckRow))

        row(appRow).performClick()
        idle()
        tapAlertButton(AnkiApp.KUMA3.label)

        assertEquals(AnkiApp.KUMA3, prefs.ankiApp)
        assertEquals(AnkiApp.KUMA3.label, valueOf(appRow))
        assertFalse("kuma3 is not installed: no deck row", rowShown(deckRow))
        assertEquals(str(R.string.anki_download_button, AnkiApp.KUMA3.label), button.label.toString())
    }

    // Mutation: a tap on the app already shown is taken for no pick, so an
    // app the user confirmed can still change by itself.
    @Test
    fun `a tap on the app already shown settles it`() {
        build()
        assertEquals("AnkiDroid by default", AnkiApp.ANKIDROID.label, valueOf(appRow))

        row(appRow).performClick()
        idle()
        tapAlertButton(AnkiApp.ANKIDROID.label)

        installAnkiAppForTest(app, AnkiApp.KUMA3)
        assertEquals("kuma3 alone is installed now, and AnkiDroid stays", AnkiApp.ANKIDROID, prefs.ankiApp)
    }

    // ── A permission's answer ─────────────────────────────────────────────

    // Mutations: the allowed app is not saved; the page waits for its next
    // visit to show the deck row.
    @Test
    fun `allowing access saves the app and brings its deck and card type up at once`() {
        // kuma3 alone installed and nothing saved: the page is kuma3's.
        installAnkiAppForTest(app, AnkiApp.KUMA3)
        build()
        assertEquals(AnkiApp.KUMA3.label, valueOf(appRow))
        button.performClick()
        assertEquals(listOf(AnkiApp.KUMA3.permission), asked)

        shadowOf(app).grantPermissions(AnkiApp.KUMA3.permission)
        content.onPermissionResult(AnkiApp.KUMA3.permission, granted = true)
        idle()

        assertTrue("the deck row", rowShown(deckRow))
        assertTrue("the card type row", rowShown(cardTypeRow))
        assertFalse("no button", shown(button))
        installAnkiAppForTest(app, AnkiApp.ANKIDROID)
        assertEquals("saved: AnkiDroid arriving changes nothing", AnkiApp.KUMA3, prefs.ankiApp)
    }

    // Mutations: a refusal saves the app; a refusal says nothing.
    @Test
    fun `a refusal leaves the button, says where to allow it, and saves no app`() {
        installAnkiAppForTest(app, AnkiApp.KUMA3)
        build()
        button.performClick()

        content.onPermissionResult(AnkiApp.KUMA3.permission, granted = false)
        idle()

        assertTrue(shown(button))
        assertEquals(str(R.string.anki_allow_access_button), button.label.toString())
        assertEquals(str(R.string.anki_permission_denied), ShadowToast.getTextOfLatestToast())
        installAnkiAppForTest(app, AnkiApp.ANKIDROID)
        assertEquals("not saved: with both installed it is AnkiDroid", AnkiApp.ANKIDROID, prefs.ankiApp)
    }

    // The floating workspace can be dismissed under the system's prompt.
    // Mutation: the answer redraws a page that is gone.
    @Test
    fun `an answer that comes after the page is gone still saves the app, and touches no view`() {
        installAnkiAppForTest(app, AnkiApp.KUMA3)
        build()
        assertTrue("precondition: the button is up", shown(button))
        content.release()

        shadowOf(app).grantPermissions(AnkiApp.KUMA3.permission)
        content.onPermissionResult(AnkiApp.KUMA3.permission, granted = true)
        idle()

        // Drawn again it would be the ready page: no button, a deck row.
        assertTrue("the released page is as it was: its button", shown(button))
        assertFalse("and no deck row", rowShown(deckRow))
        installAnkiAppForTest(app, AnkiApp.ANKIDROID)
        assertEquals(AnkiApp.KUMA3, prefs.ankiApp)
    }

    // The same for the microphone: the switch was flipped and the
    // microphone allowed, whatever became of the page meanwhile.
    // Mutation: a page that is gone drops the answer, and recording stays
    // off after the user allowed it.
    @Test
    fun `the microphone allowed after the page is gone still turns recording on`() {
        makeAnkiReadyForTest(app)
        build()
        audioSwitch.isChecked = true
        idle()
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), asked)
        content.release()

        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        content.onPermissionResult(Manifest.permission.RECORD_AUDIO, granted = true)
        idle()

        assertTrue(prefs.recordGameAudio)
    }

    // ── Changes from outside the page ─────────────────────────────────────

    // An install writes no pref. Mutation: refresh checks the saved deck
    // without drawing the state again.
    @Test
    fun `back in front, the page shows an install that happened meanwhile`() {
        build()
        assertEquals(str(R.string.anki_download_button, AnkiApp.ANKIDROID.label), button.label.toString())

        installAnkiAppForTest(app)
        content.refresh()
        idle()

        assertEquals(str(R.string.anki_allow_access_button), button.label.toString())
    }

    // The pickers write the pick under the chosen app's own keys.
    // Mutation: the page watches AnkiDroid's keys alone.
    @Test
    fun `a deck picked under kuma3 shows on its row`() {
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        makeAnkiReadyForTest(app, AnkiApp.KUMA3)
        build()
        assertEquals(str(R.string.anki_deck_not_selected_subtitle), valueOf(deckRow))

        prefs.apply { ankiDeckId = 5L; ankiDeckName = "Games" }
        idle()

        assertEquals("Games", valueOf(deckRow))
    }

    // ── Audio ─────────────────────────────────────────────────────────────

    // Mutations: the switch records without the microphone; a refusal
    // leaves it on.
    @Test
    fun `turning recording on without the microphone asks for it, and a refusal turns it back off`() {
        makeAnkiReadyForTest(app)
        build()
        assertFalse(audioSwitch.isChecked)

        audioSwitch.isChecked = true
        idle()
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), asked)
        assertFalse("not on until the answer", prefs.recordGameAudio)

        content.onPermissionResult(Manifest.permission.RECORD_AUDIO, granted = false)
        idle()
        assertFalse(audioSwitch.isChecked)
        assertFalse(prefs.recordGameAudio)
        assertEquals("the refusal asked for nothing more", 1, asked.size)
        assertEquals(str(R.string.anki_game_audio_permission_denied), ShadowToast.getTextOfLatestToast())
    }
}
