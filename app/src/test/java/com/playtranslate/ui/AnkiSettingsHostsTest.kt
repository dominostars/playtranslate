package com.playtranslate.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.lang.reflect.Proxy

/**
 * The two hosts of [AnkiSettingsContent]: [AnkiSettingsActivity] inside the
 * app and [AnkiSettingsPage] in the floating workspace. Each builds the
 * page in every state of the chosen Anki app, and carries its button's
 * request to where that host can perform it.
 */
@RunWith(RobolectricTestRunner::class)
class AnkiSettingsHostsTest {

    class Themed : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Application = ApplicationProvider.getApplicationContext()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun clearPrefs() {
        app.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before fun setUp() = clearPrefs()

    @After
    fun tearDown() {
        RuntimePermissionActivity.resultGate = null
        clearPrefs()
    }

    private fun allViews(root: View): List<View> =
        if (root is ViewGroup) listOf(root) + (0 until root.childCount).flatMap { allViews(root.getChildAt(it)) }
        else listOf(root)

    private fun button(root: View): PtAccentButton = allViews(root).filterIsInstance<PtAccentButton>().single()

    private fun hasText(root: View, text: String): Boolean =
        allViews(root).filterIsInstance<TextView>().any { it.text.toString() == text }

    // ── The Activity ──────────────────────────────────────────────────────

    // The page used to close itself without the permission. Mutation: it
    // still does, and an add-to-Anki action that opens it shows nothing.
    @Test
    fun `the Activity stays up and shows the page while the app is not ready`() {
        val controller = Robolectric.buildActivity(AnkiSettingsActivity::class.java).setup()
        idle()
        val activity = controller.get()
        val root = activity.findViewById<View>(R.id.ankiSettingsContent)

        assertEquals(false, activity.isFinishing)
        assertTrue(hasText(root, activity.getString(R.string.anki_app_row_label)))
        assertEquals(
            activity.getString(R.string.anki_download_button, AnkiApp.ANKIDROID.label),
            button(root).label.toString(),
        )

        // Download leaves for the app's page.
        button(root).performClick()
        val left = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, left?.action)
        assertEquals(AnkiApp.ANKIDROID.downloadUrl, left?.dataString)
        controller.pause().stop().destroy()
    }

    // An install writes no pref: the page learns of it when it is back in
    // front. Mutation: the Activity does not tell its content it resumed.
    @Test
    fun `back from installing the app, the Activity's page asks for its permission, through the Activity`() {
        val controller = Robolectric.buildActivity(AnkiSettingsActivity::class.java).setup()
        idle()
        val activity = controller.get()
        val root = activity.findViewById<View>(R.id.ankiSettingsContent)

        controller.pause()
        installAnkiAppForTest(app)
        controller.resume()
        idle()

        assertEquals(activity.getString(R.string.anki_allow_access_button), button(root).label.toString())
        button(root).performClick()
        assertEquals(
            listOf(AnkiApp.ANKIDROID.permission),
            shadowOf(activity).lastRequestedPermission?.requestedPermissions?.toList(),
        )
        controller.pause().stop().destroy()
    }

    // ── The workspace page ────────────────────────────────────────────────

    /** A workspace host that answers what the page reads of it and records
     *  the calls it makes. */
    private fun host(ctx: Context, calls: MutableList<String>): WorkspaceHost =
        Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getCtx" -> ctx
                "getDisplayId" -> 0
                "setParkedForActivity" -> { calls += "parked=${args[0]}"; null }
                "push" -> { calls += "push ${args[0].javaClass.simpleName}"; null }
                else -> null
            }
        } as WorkspaceHost

    // An overlay window cannot ask for a permission. Mutations: the page
    // asks from its own window; it asks for another permission than the
    // chosen app's; the workspace is left parked after the answer.
    @Test
    fun `the workspace page asks for the app's permission through the parked trampoline, and comes back with the answer`() {
        val themed = Robolectric.buildActivity(Themed::class.java).setup()
        val activity = themed.get()
        // No activity of ours counts as in front, as over a game.
        PlayTranslateApplication::class.java.getDeclaredField("resumedActivity")
            .apply { isAccessible = true }.set(null, null)
        installAnkiAppForTest(app, AnkiApp.KUMA3)
        val calls = mutableListOf<String>()
        val page = AnkiSettingsPage()
        val view = page.onCreateView(activity, FrameLayout(activity), host(activity, calls))
        idle()
        assertEquals(activity.getString(R.string.settings_cell_anki), page.title(activity).toString())
        assertEquals(activity.getString(R.string.anki_allow_access_button), button(view).label.toString())

        button(view).performClick()

        assertEquals(listOf("parked=true"), calls)
        val launched = shadowOf(activity).nextStartedActivity
        assertEquals(RuntimePermissionActivity::class.java.name, launched?.component?.className)
        // The trampoline is the one that reads this; what it asks for is
        // pinned by its own test, from the same launch.
        val asked = Robolectric.buildActivity(RuntimePermissionActivity::class.java, launched).setup()
        assertEquals(
            listOf(AnkiApp.KUMA3.permission),
            shadowOf(asked.get()).lastRequestedPermission?.requestedPermissions?.toList(),
        )

        // The user allows it.
        shadowOf(app).grantPermissions(AnkiApp.KUMA3.permission)
        RuntimePermissionActivity.resultGate!!(true)
        idle()

        assertEquals(listOf("parked=true", "parked=false"), calls)
        assertTrue("the deck row is up", hasText(view, activity.getString(R.string.anki_deck_row_label)))
        assertEquals(View.GONE, button(view).visibility)

        // Its Deck row opens the editors' own picker page.
        var deckRow: View = allViews(view).filterIsInstance<TextView>()
            .first { it.text.toString() == activity.getString(R.string.anki_deck_row_label) }
        while (!deckRow.isClickable) deckRow = deckRow.parent as View
        deckRow.performClick()
        assertEquals("push AnkiDeckPickerPage", calls.last())

        page.onDestroy()
        asked.pause().stop().destroy()
        themed.pause().stop().destroy()
    }

    // The workspace can be torn down under the system's prompt (a capture,
    // a turn of the display), and the user's answer is still their answer.
    // Mutation: the answer goes through the page, which has let go of its
    // content by then, and is dropped.
    @Test
    fun `an answer that comes after the workspace page was destroyed still does what was allowed`() {
        val themed = Robolectric.buildActivity(Themed::class.java).setup()
        val activity = themed.get()
        PlayTranslateApplication::class.java.getDeclaredField("resumedActivity")
            .apply { isAccessible = true }.set(null, null)
        // kuma3 alone installed and nothing saved: the page is kuma3's.
        installAnkiAppForTest(app, AnkiApp.KUMA3)
        val calls = mutableListOf<String>()
        val page = AnkiSettingsPage()
        val view = page.onCreateView(activity, FrameLayout(activity), host(activity, calls))
        idle()

        button(view).performClick()
        assertEquals(listOf("parked=true"), calls)
        page.onDestroy()

        shadowOf(app).grantPermissions(AnkiApp.KUMA3.permission)
        RuntimePermissionActivity.resultGate!!(true)
        idle()

        // Saved: AnkiDroid arriving later does not take the choice.
        installAnkiAppForTest(app, AnkiApp.ANKIDROID)
        assertEquals(AnkiApp.KUMA3, com.playtranslate.Prefs(app).ankiApp)
        assertEquals("the page that is gone was not redrawn", View.VISIBLE, button(view).visibility)
        themed.pause().stop().destroy()
    }
}
