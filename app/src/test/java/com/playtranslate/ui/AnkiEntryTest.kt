package com.playtranslate.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.AnkiDeckTarget
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.language.SourceLangId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.lang.reflect.Proxy

/**
 * What an add-to-Anki action shows while the chosen Anki app is not ready
 * ([showAnkiSetup]): the Anki page, as a page of the floating workspace
 * where the action's route can present one, else as the pushed
 * [AnkiSettingsActivity], on the task of the Activity the action came from
 * when there is one.
 */
@RunWith(RobolectricTestRunner::class)
class AnkiEntryTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Application = ApplicationProvider.getApplicationContext()
    private lateinit var controller: ActivityController<Host>
    private lateinit var activity: Host

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before
    fun setUp() {
        clearPrefs()
        controller = Robolectric.buildActivity(Host::class.java).setup()
        activity = controller.get()
        // A launch from no Activity lands on the display of a resumed
        // activity of the app, and this environment's activity has no
        // display (reading it throws): none of ours is in front here, as
        // over a game.
        PlayTranslateApplication::class.java.getDeclaredField("resumedActivity")
            .apply { isAccessible = true }.set(null, null)
    }

    @After
    fun tearDown() {
        controller.pause().stop().destroy()
        clearPrefs()
    }

    private fun pushingHost(pushed: MutableList<WorkspacePage>): WorkspaceHost =
        Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost

    private fun sentenceArgs() = SentenceAnkiArgs(
        original = "一番うまく弾けた", screenText = null, translation = "I played it best", screenshotPath = null,
        sourceLangId = SourceLangId.JA, pendingTranslation = null, audioAnchorMs = null, words = null,
        notes = "",
    )

    // ── showAnkiSetup ─────────────────────────────────────────────────────

    // Mutation: the page is launched as a new task, onto the app's main
    // screen, and Back from it does not return to the screen it came from.
    @Test
    fun `from a screen of the app the page is pushed over that screen`() {
        showAnkiSetup(activity)

        val launched = shadowOf(activity).nextStartedActivity
        assertEquals(AnkiSettingsActivity::class.java.name, launched?.component?.className)
        assertEquals("on the screen's own task", 0, launched!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // A sheet or a lens hosted in an Activity (Camera, Import file, selected
    // text) holds a themed wrapper around it. Mutation: only a bare Activity
    // is recognised, and the page lands on the app's main task.
    @Test
    fun `a context that wraps an Activity pushes the page over that Activity`() {
        val wrapped = ContextThemeWrapper(ContextThemeWrapper(activity, R.style.Theme_PlayTranslate), 0)

        val asPage = showAnkiSetup(wrapped, WorkspaceRoute.None, 0)

        assertEquals(false, asPage)
        val launched = shadowOf(activity).nextStartedActivity
        assertEquals(AnkiSettingsActivity::class.java.name, launched?.component?.className)
        assertEquals(0, launched!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun `from no Activity, where no workspace can open, the page is launched as a new task`() {
        val asPage = showAnkiSetup(app, WorkspaceRoute.None, 0)

        assertEquals(false, asPage)
        val launched = shadowOf(app).nextStartedActivity
        assertEquals(AnkiSettingsActivity::class.java.name, launched?.component?.className)
        assertTrue(launched!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    // Mutation: the Activity is launched although the workspace took the page.
    @Test
    fun `where the route presents, the page is a workspace page and no Activity is launched`() {
        val pushed = mutableListOf<WorkspacePage>()

        val asPage = showAnkiSetup(app, WorkspaceRoute.PushInto(pushingHost(pushed)), 0)

        assertEquals(true, asPage)
        assertTrue(pushed.single() is AnkiSettingsPage)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    // ── The sentence card's entry ─────────────────────────────────────────

    // Mutations: the editor opens on an app that is not ready (the gate
    // asks the permission alone, or nothing); the caller is told a card's
    // editor opened.
    @Test
    fun `a sentence card asked for with the app not ready gets the Anki page, by the editor's route`() {
        for (state in listOf("not installed", "installed, not allowed")) {
            if (state != "not installed") installAnkiAppForTest(app)
            val pushed = mutableListOf<WorkspacePage>()

            val shown = presentSentenceAnkiReview(
                app, 0, WorkspaceRoute.PushInto(pushingHost(pushed)), sentenceArgs(),
            )

            assertEquals(state, SentenceAnkiShown.SETUP_PAGE, shown)
            assertTrue(state, pushed.single() is AnkiSettingsPage)
        }
    }

    @Test
    fun `a sentence card asked for with the app not ready, where no workspace can open, gets the Anki page's Activity`() {
        val shown = presentSentenceAnkiReview(activity, 0, WorkspaceRoute.None, sentenceArgs())

        assertEquals(SentenceAnkiShown.ACTIVITY, shown)
        assertEquals(
            AnkiSettingsActivity::class.java.name,
            shadowOf(activity).nextStartedActivity?.component?.className,
        )
    }

    // A send is seconds of audio and screenshot work after its Save tap,
    // where its app and deck were read. Mutation: the card is added to
    // whatever app is chosen when the work ends, into a deck id that names
    // nothing there.
    @Test
    fun `a send whose app is no longer the chosen one adds nothing`() {
        val asked = bothAppsReadyAndListening()
        Prefs(app).saveAnkiApp(AnkiApp.KUMA3)

        val result = kotlinx.coroutines.runBlocking {
            app.dispatchSendToAnki(
                // Read at the Save tap, before the user chose kuma3.
                deck = AnkiDeckTarget(AnkiApp.ANKIDROID, deckId = 1L),
                mode = CardMode.SENTENCE,
                screenshotPath = null,
                audioPath = null,
                ptNote = { _, _, _, _, _ -> error("no card is assembled") },
                structured = { _, _, _, _, _ -> error("no card is assembled") },
            )
        }

        assertEquals(AnkiSendResult.Failed(R.string.anki_send_failed_message), result)
        assertEquals("neither app was asked for anything", emptyList<String>(), asked)
    }

    // The whole of a word card's send, from what its Save tap read: the
    // app is changed, and a deck picked in the new one, while the card is
    // being made. Mutation: the pipeline reads the app or the deck again
    // when its preparation ends, and the card goes to the new app.
    @Test
    fun `a word card whose app was changed after its Save tap goes to neither app`() {
        val asked = bothAppsReadyAndListening()
        val prefs = Prefs(app)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        val atTheTap = prefs.ankiDeckTarget
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        prefs.ankiDeckId = 2L

        val result = kotlinx.coroutines.runBlocking {
            app.sendWordCard(
                WordSendInput(
                    word = "猫", reading = "ねこ", pos = "", freqScore = 0,
                    pitch = emptyList(), frequencies = emptyList(), sourceLangId = SourceLangId.JA,
                    screenshot = null, includeWordAudio = false, notes = "",
                    definition = WordCardDefinition("cat"),
                    examples = emptyList(),
                ),
                atTheTap,
            )
        }

        assertEquals(AnkiDeckTarget(AnkiApp.ANKIDROID, 1L), atTheTap)
        assertEquals(AnkiSendResult.Failed(R.string.anki_send_failed_message), result)
        assertEquals("neither app was asked for anything", emptyList<String>(), asked)
    }

    // A send that finds its saved card type deleted resets it to the
    // default one. The saved card type is the chosen app's, and the send
    // learns of the deletion only after asking its own app, which takes a
    // moment. Mutation: the reset is written under whichever app is chosen
    // when the answer comes back, taking that app's card type away.
    @Test
    fun `a send that finds its card type deleted resets nothing of an app chosen while it asked`() {
        for (a in AnkiApp.entries) makeAnkiReadyForTest(app, a)
        val prefs = Prefs(app)
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        prefs.ankiModelId = 77L
        prefs.ankiModelName = "The other app's type"
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        prefs.ankiModelId = 42L
        prefs.ankiModelName = "Deleted since"
        // AnkiDroid answers with its card types, the saved one not among
        // them; the user chooses kuma3 while it does.
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(
            AnkiApp.ANKIDROID.authority,
            object : android.content.ContentProvider() {
                override fun onCreate() = true
                override fun query(
                    uri: android.net.Uri, projection: Array<out String>?, selection: String?,
                    selectionArgs: Array<out String>?, sortOrder: String?,
                ): android.database.Cursor {
                    Prefs(app).saveAnkiApp(AnkiApp.KUMA3)
                    return android.database.MatrixCursor(arrayOf("_id", "name", "field_names", "type")).apply {
                        addRow(arrayOf<Any>(5L, "Another type", "Front\u001fBack", 0))
                    }
                }
                override fun getType(uri: android.net.Uri): String? = null
                override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? = null
                override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?) = 0
                override fun update(
                    uri: android.net.Uri, values: android.content.ContentValues?, selection: String?,
                    selectionArgs: Array<out String>?,
                ) = 0
            },
        )
        val atTheTap = prefs.ankiDeckTarget

        kotlinx.coroutines.runBlocking {
            app.dispatchSendToAnki(
                deck = atTheTap,
                mode = CardMode.SENTENCE,
                screenshotPath = null,
                audioPath = null,
                ptNote = { _, _, _, _, _ -> error("no card is assembled: the default type cannot be made here") },
                structured = { _, _, _, _, _ -> error("no card is assembled") },
            )
        }

        assertEquals("precondition: the app was changed while the send asked", AnkiApp.KUMA3, prefs.ankiApp)
        assertEquals("kuma3's card type is as it was", 77L, prefs.ankiModelId)
        assertEquals("The other app's type", prefs.ankiModelName)
    }

    // Mutation: a deleted card type is never reset, and every later send
    // asks for it again.
    @Test
    fun `a send that finds its card type deleted resets it to the default one`() {
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        val prefs = Prefs(app)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        prefs.ankiModelId = 42L
        prefs.ankiModelName = "Deleted since"
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(
            AnkiApp.ANKIDROID.authority,
            object : android.content.ContentProvider() {
                override fun onCreate() = true
                override fun query(
                    uri: android.net.Uri, projection: Array<out String>?, selection: String?,
                    selectionArgs: Array<out String>?, sortOrder: String?,
                ): android.database.Cursor =
                    android.database.MatrixCursor(arrayOf("_id", "name", "field_names", "type")).apply {
                        addRow(arrayOf<Any>(5L, "Another type", "Front\u001fBack", 0))
                    }
                override fun getType(uri: android.net.Uri): String? = null
                override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? = null
                override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?) = 0
                override fun update(
                    uri: android.net.Uri, values: android.content.ContentValues?, selection: String?,
                    selectionArgs: Array<out String>?,
                ) = 0
            },
        )

        kotlinx.coroutines.runBlocking {
            app.dispatchSendToAnki(
                deck = prefs.ankiDeckTarget,
                mode = CardMode.SENTENCE,
                screenshotPath = null,
                audioPath = null,
                ptNote = { _, _, _, _, _ -> error("no card is assembled: the default type cannot be made here") },
                structured = { _, _, _, _, _ -> error("no card is assembled") },
            )
        }

        assertEquals(-1L, prefs.ankiModelId)
        assertEquals("", prefs.ankiModelName)
    }

    /** Both Anki apps installed and allowed, each with a provider that
     *  answers nothing and says what it was asked. */
    private fun bothAppsReadyAndListening(): List<String> {
        val asked = mutableListOf<String>()
        for (a in AnkiApp.entries) {
            makeAnkiReadyForTest(app, a)
            org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(
                a.authority,
                object : android.content.ContentProvider() {
                    override fun onCreate() = true
                    override fun query(
                        uri: android.net.Uri, projection: Array<out String>?, selection: String?,
                        selectionArgs: Array<out String>?, sortOrder: String?,
                    ): android.database.Cursor? { asked += "query $uri"; return null }
                    override fun getType(uri: android.net.Uri): String? = null
                    override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? {
                        asked += "insert $uri"; return null
                    }
                    override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?) = 0
                    override fun update(
                        uri: android.net.Uri, values: android.content.ContentValues?, selection: String?,
                        selectionArgs: Array<out String>?,
                    ): Int { asked += "update $uri"; return 0 }
                },
            )
        }
        return asked
    }

    // Mutation: readiness is asked of AnkiDroid whatever app is chosen.
    @Test
    fun `the app asked about is the chosen one`() {
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        Prefs(app).saveAnkiApp(AnkiApp.KUMA3)
        val pushed = mutableListOf<WorkspacePage>()

        val shown = presentSentenceAnkiReview(
            app, 0, WorkspaceRoute.PushInto(pushingHost(pushed)), sentenceArgs(),
        )

        assertEquals("AnkiDroid is ready, kuma3 is chosen", SentenceAnkiShown.SETUP_PAGE, shown)

        makeAnkiReadyForTest(app, AnkiApp.KUMA3)
        pushed.clear()
        assertEquals(
            SentenceAnkiShown.EDITOR_PAGE,
            presentSentenceAnkiReview(app, 0, WorkspaceRoute.PushInto(pushingHost(pushed)), sentenceArgs()),
        )
        assertTrue(pushed.single() is AnkiSentenceEditorPage)
    }
}
