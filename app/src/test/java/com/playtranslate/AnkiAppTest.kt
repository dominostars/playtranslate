package com.playtranslate

import android.app.Application
import android.content.Context
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

/**
 * [AnkiApp], [AnkiManager.readiness] and the part of [Prefs] that follows
 * the chosen app: which app cards go to, whether they can, and that each
 * app keeps a deck and card type of its own.
 */
@RunWith(RobolectricTestRunner::class)
class AnkiAppTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val ctx: Context = app
    private val prefs get() = Prefs(ctx)

    private fun clearPrefs() {
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before fun setUp() = clearPrefs()

    @After fun tearDown() = clearPrefs()

    private fun install(a: AnkiApp) {
        shadowOf(app.packageManager).installPackage(PackageInfo().apply { packageName = a.packageName })
    }

    private fun allow(a: AnkiApp) = shadowOf(app).grantPermissions(a.permission)

    // ── The apps ──────────────────────────────────────────────────────────

    // The names the two real apps answer to: their manifests' own.
    @Test fun `each app's provider and permission are named after its package`() {
        assertEquals("com.ichi2.anki.flashcards", AnkiApp.ANKIDROID.authority)
        assertEquals("com.ichi2.anki.permission.READ_WRITE_DATABASE", AnkiApp.ANKIDROID.permission)
        assertEquals("io.github.pedrubik2000.kuma3.flashcards", AnkiApp.KUMA3.authority)
        assertEquals("io.github.pedrubik2000.kuma3.permission.READ_WRITE_DATABASE", AnkiApp.KUMA3.permission)
    }

    // Mutation: an app added to the enum without its two manifest lines.
    // Android refuses a request for a permission the manifest does not list,
    // and reports a package it does not query as not installed, so such an
    // app could be picked and never used.
    @Test fun `the manifest lists every app's permission and its package`() {
        // A unit test runs in the module's directory.
        val manifest = File("src/main/AndroidManifest.xml").readText()
        for (a in AnkiApp.entries) {
            assertTrue(
                "${a.name}: <uses-permission> for ${a.permission}",
                manifest.contains("<uses-permission android:name=\"${a.permission}\""),
            )
            assertTrue(
                "${a.name}: <queries><package> for ${a.packageName}",
                manifest.contains("<package android:name=\"${a.packageName}\""),
            )
        }
    }

    // Mutations: kuma3 whenever it is installed; AnkiDroid whenever anything is.
    @Test fun `with no app saved, kuma3 is taken only where it alone is installed`() {
        assertEquals("neither", AnkiApp.ANKIDROID, prefs.ankiApp)
        install(AnkiApp.KUMA3)
        assertEquals("kuma3 alone", AnkiApp.KUMA3, prefs.ankiApp)
        install(AnkiApp.ANKIDROID)
        assertEquals("both", AnkiApp.ANKIDROID, prefs.ankiApp)
    }

    @Test fun `with no app saved and AnkiDroid alone installed, it is AnkiDroid`() {
        install(AnkiApp.ANKIDROID)
        assertEquals(AnkiApp.ANKIDROID, prefs.ankiApp)
    }

    // Mutation: the saved pick is dropped for whatever is installed.
    @Test fun `a saved app stays, whatever is installed`() {
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        install(AnkiApp.ANKIDROID)
        assertEquals("kuma3 saved, AnkiDroid alone installed", AnkiApp.KUMA3, prefs.ankiApp)

        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        shadowOf(app.packageManager).removePackage(AnkiApp.ANKIDROID.packageName)
        install(AnkiApp.KUMA3)
        assertEquals("AnkiDroid saved, kuma3 alone installed", AnkiApp.ANKIDROID, prefs.ankiApp)
    }

    // ── Ready ─────────────────────────────────────────────────────────────

    @Test fun `the chosen app is not installed, then needs its permission, then is ready`() {
        for (a in AnkiApp.entries) {
            clearPrefs()
            prefs.saveAnkiApp(a)
            assertEquals("${a.name}: absent", AnkiReadiness.NOT_INSTALLED, AnkiManager(ctx).readiness())
            install(a)
            assertEquals("${a.name}: installed", AnkiReadiness.NEEDS_PERMISSION, AnkiManager(ctx).readiness())
            assertEquals(false, AnkiManager(ctx).isReady)
            allow(a)
            assertEquals("${a.name}: allowed", AnkiReadiness.READY, AnkiManager(ctx).readiness())
            assertEquals(true, AnkiManager(ctx).isReady)
        }
    }

    // Mutation: a permission held from an earlier install counts while the
    // app is gone.
    @Test fun `a permission held for an app that is not installed is not readiness`() {
        allow(AnkiApp.ANKIDROID)
        assertEquals(AnkiReadiness.NOT_INSTALLED, AnkiManager(ctx).readiness())
    }

    // Mutations: the install, or the permission, of AnkiDroid is asked for
    // whatever app is chosen.
    @Test fun `another app's install and permission count for nothing`() {
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        install(AnkiApp.ANKIDROID)
        allow(AnkiApp.ANKIDROID)
        assertEquals("AnkiDroid ready, kuma3 chosen", AnkiReadiness.NOT_INSTALLED, AnkiManager(ctx).readiness())

        install(AnkiApp.KUMA3)
        assertEquals("kuma3 installed, AnkiDroid's permission", AnkiReadiness.NEEDS_PERMISSION, AnkiManager(ctx).readiness())
    }

    // Mutation: a manager reads the app again on each use, so work that
    // spans a change of app ends on the other one.
    @Test fun `a manager keeps the app it was made for when the choice changes`() {
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        val made = AnkiManager(ctx)
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        assertEquals(AnkiApp.ANKIDROID, made.app)
        assertEquals(AnkiApp.KUMA3, AnkiManager(ctx).app)
    }

    // ── A deck and card type per app ──────────────────────────────────────

    // Mutation: one deck and card type for every app (the keys ignore it).
    @Test fun `each app keeps its own deck and card type, and gets them back`() {
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.apply { ankiDeckId = 11L; ankiDeckName = "Mining"; ankiModelId = 21L; ankiModelName = "Lapis" }
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        assertEquals("kuma3 starts with no deck", -1L, prefs.ankiDeckId)
        assertEquals("", prefs.ankiDeckName)
        assertEquals("and the default card type", -1L, prefs.ankiModelId)
        assertEquals("", prefs.ankiModelName)
        prefs.apply { ankiDeckId = 12L; ankiDeckName = "Games"; ankiModelId = 22L; ankiModelName = "Basic" }

        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        assertEquals(11L, prefs.ankiDeckId)
        assertEquals("Mining", prefs.ankiDeckName)
        assertEquals(21L, prefs.ankiModelId)
        assertEquals("Lapis", prefs.ankiModelName)

        prefs.saveAnkiApp(AnkiApp.KUMA3)
        assertEquals(12L, prefs.ankiDeckId)
        assertEquals("Games", prefs.ankiDeckName)
        assertEquals(22L, prefs.ankiModelId)
        assertEquals("Basic", prefs.ankiModelName)
    }

    // What a send takes at its Save tap. Mutation: the deck is read under
    // another app's key than the app it is handed with.
    @Test fun `the deck target is the chosen app with that app's own deck`() {
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 11L
        prefs.saveAnkiApp(AnkiApp.KUMA3)
        assertEquals("kuma3, no deck picked there", AnkiDeckTarget(AnkiApp.KUMA3, -1L), prefs.ankiDeckTarget)
        assertEquals(false, prefs.ankiDeckTarget.hasDeck)
        prefs.ankiDeckId = 12L
        assertEquals(AnkiDeckTarget(AnkiApp.KUMA3, 12L), prefs.ankiDeckTarget)
        assertEquals(true, prefs.ankiDeckTarget.hasDeck)

        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        assertEquals(AnkiDeckTarget(AnkiApp.ANKIDROID, 11L), prefs.ankiDeckTarget)
    }

    // Mutation: AnkiDroid's keys are renamed, and everyone who picked a deck
    // before this build finds none picked.
    @Test fun `AnkiDroid reads the deck and card type saved before there was a second app`() {
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit()
            .putLong("anki_deck_id", 7L)
            .putString("anki_deck_name", "Old deck")
            .putLong("anki_model_id", 8L)
            .putString("anki_model_name", "Old type")
            .commit()
        install(AnkiApp.ANKIDROID)
        assertEquals(AnkiApp.ANKIDROID, prefs.ankiApp)
        assertEquals(7L, prefs.ankiDeckId)
        assertEquals("Old deck", prefs.ankiDeckName)
        assertEquals(8L, prefs.ankiModelId)
        assertEquals("Old type", prefs.ankiModelName)
    }

    // Mutation: the page watches AnkiDroid's keys alone, and a deck picked
    // under kuma3 never shows on its row.
    @Test fun `the keys to watch are the app's and every app's deck and card type`() {
        val keys = prefs.ankiSelectionKeys().toSet()
        val sp = ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)
        for (a in AnkiApp.entries) {
            sp.edit().clear().commit()
            // Making a Prefs writes its own upgrade flags: not ours.
            val p = prefs
            val before = sp.all.keys.toSet()
            p.saveAnkiApp(a)
            p.apply { ankiDeckId = 1L; ankiDeckName = "d"; ankiModelId = 2L; ankiModelName = "m" }
            val written = sp.all.keys - before
            assertEquals("${a.name}: every key written is one watched", emptySet<String>(), written - keys)
            assertEquals("${a.name}: the app's key and its four", 5, written.size)
        }
    }
}
