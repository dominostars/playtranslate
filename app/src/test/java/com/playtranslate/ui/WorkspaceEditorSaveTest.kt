package com.playtranslate.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.language.PreloadResult
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageEngine
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.language.SourceLanguageProfiles
import com.playtranslate.language.TokenSpan
import com.playtranslate.model.DictionaryResponse
import com.playtranslate.overlay.OverlayHost
import com.playtranslate.vocab.HiddenWordsStore
import kotlinx.coroutines.runBlocking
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
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.util.ReflectionHelpers
import java.util.concurrent.ConcurrentHashMap

/**
 * A card saved from an editor over a game: the editor's own Save, pressed,
 * against an Anki app that keeps the note. The editor goes and what it was
 * opened from stays: here the page beneath it in the workspace, a word's
 * page or the sentence's ([WorkspaceHost.finish]; the first page's case, the
 * capture sheet coming back, is the controller's, in
 * `CapturePauseFunnelsTest`). Before, a saved card closed the whole
 * workspace, the page beneath with it.
 */
@RunWith(RobolectricTestRunner::class)
class WorkspaceEditorSaveTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private class FakeEngine : SourceLanguageEngine {
        override val profile = SourceLanguageProfiles[SourceLangId.JA]
        override suspend fun preload(): PreloadResult = PreloadResult.Success
        override suspend fun tokenize(text: String): List<TokenSpan> = emptyList()
        override suspend fun lookup(word: String, reading: String?): DictionaryResponse? = null
        override fun close() {}
    }

    /** The page the editor is opened from. */
    private class Beneath : WorkspacePage {
        var host: WorkspaceHost? = null
        var destroyed = false
        override fun title(ctx: Context): CharSequence = "beneath"
        override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
            this.host = host
            return View(ctx)
        }
        override fun onDestroy() { destroyed = true }
    }

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private var activity: ActivityController<Host>? = null
    private var workspace: OverlayWorkspace? = null
    private var closed = 0

    @Suppress("UNCHECKED_CAST")
    private val engines: ConcurrentHashMap<SourceLangId, SourceLanguageEngine>
        get() = ReflectionHelpers.getStaticField(SourceLanguageEngines::class.java, "cache")

    private fun sp() = ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)

    @Before
    fun setUp(): Unit = runBlocking {
        sp().edit().clear().commit()
        Prefs(ctx).sourceLang = "ja"
        Prefs(ctx).setTarget("en")
        engines[SourceLangId.JA] = FakeEngine()
        HiddenWordsStore.resetForTest(ctx)
        LastSentenceCache.clear()
    }

    @After
    fun tearDown() {
        workspace?.dismiss()
        activity?.pause()?.stop()?.destroy()
        shadowOf(Looper.getMainLooper()).idle()
        LastSentenceCache.clear()
        runBlocking { HiddenWordsStore.resetForTest(ctx) }
        SourceLanguageEngines.release(SourceLangId.JA)
        sp().edit().clear().commit()
    }

    /** An Anki app that keeps the notes it is handed, with a deck picked. */
    private fun ankiSide(): WordExamplesAnkiSide {
        makeAnkiReadyForTest(ctx as Application, AnkiApp.ANKIDROID)
        val anki = WordExamplesAnkiSide()
        ShadowContentResolver.registerProviderInternal(AnkiApp.ANKIDROID.authority, anki)
        val prefs = Prefs(ctx)
        prefs.saveAnkiApp(AnkiApp.ANKIDROID)
        prefs.ankiDeckId = 1L
        prefs.ankiModelId = -1L
        prefs.ankiWordAudioEnabled = false
        prefs.ankiSentenceAudioEnabled = false
        return anki
    }

    /** A card type of the user's for a sentence card, which the Anki side
     *  here knows the fields of. */
    private fun sentenceCardType() {
        val prefs = Prefs(ctx)
        prefs.ankiModelId = 42L
        prefs.ankiModelName = "Mining"
        prefs.setAnkiFieldMapping(
            42L,
            mapOf(
                "Expression" to ContentSource.EXPRESSION,
                "Sentence" to ContentSource.SENTENCE,
            ),
        )
    }

    /** A workspace on [beneath] with [editor] pushed over it. */
    private fun editorOver(beneath: Beneath, editor: WorkspacePage): View {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        activity = controller
        val container = FrameLayout(controller.get())
        controller.get().setContentView(container)
        val ws = OverlayWorkspace(
            controller.get(), controller.get().getSystemService(WindowManager::class.java), Display.DEFAULT_DISPLAY,
            OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY),
            sheetHost = ActivitySheetHost(container),
        )
        ws.onDismiss = { closed++ }
        workspace = ws
        ws.show(1000, 2000) { beneath }
        beneath.host!!.push(editor)
        settle()
        return container
    }

    private fun pages(): List<WorkspacePage> {
        val stack = OverlayWorkspace::class.java.getDeclaredField("stack")
            .apply { isAccessible = true }.get(workspace) as List<*>
        return stack.map { entry ->
            entry!!.javaClass.getDeclaredField("page").apply { isAccessible = true }.get(entry) as WorkspacePage
        }
    }

    private fun settle() {
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idle()
            runBlocking { HiddenWordsStore.loaded(ctx, SourceLangId.JA) }
        }
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400))
    }

    /** [settle] until [done], for a send that runs off the main thread;
     *  bounded, so one that never lands fails the assertion after it. */
    private fun settleUntil(done: () -> Boolean) {
        repeat(80) {
            settle()
            if (done()) return
            Thread.sleep(25)
        }
    }

    // Mutations: the saved card closes the whole workspace, the word's page
    // with it; the editor stays up over its sent card.
    @Test
    fun `a word card saved over a word's page leaves that page on show`() {
        val anki = ankiSide()
        Prefs(ctx).ankiPreferredCardMode = CardMode.WORD
        val beneath = Beneath()
        val editor = AnkiEditorPage(
            WordAnkiReviewBinder.buildArgs(
                word = "弾く", reading = "ひく", pos = "Godan verb", definition = "to play",
                screenshotPath = null, sourceLangId = SourceLangId.JA,
            ),
        )
        val root = editorOver(beneath, editor)

        root.findViewById<View>(R.id.btnWordAnkiSend).performClick()
        settleUntil { anki.notes.isNotEmpty() && pages().size == 1 }

        assertEquals("the card was sent", 1, anki.notes.size)
        assertEquals(listOf<WorkspacePage>(beneath), pages())
        assertFalse(beneath.destroyed)
        assertEquals("the workspace is still up", 0, closed)
    }

    @Test
    fun `a sentence card saved over the sentence's page leaves that page on show`() {
        val anki = ankiSide()
        sentenceCardType()
        val beneath = Beneath()
        val editor = AnkiSentenceEditorPage(
            original = "一番うまく弾けた！",
            translation = "I played it the best!",
            wordResults = mapOf("一番" to Triple("いちばん", "most", 5)),
            surfaceForms = mapOf("一番" to "一番"),
            wordEnrichment = emptyMap(),
            screenshotPath = null,
            sourceLangId = SourceLangId.JA,
        )
        val root = editorOver(beneath, editor)

        root.findViewById<View>(R.id.btnSendToAnki).performClick()
        settleUntil { anki.notes.isNotEmpty() && pages().size == 1 }

        assertEquals("the card was sent", 1, anki.notes.size)
        assertEquals(listOf<WorkspacePage>(beneath), pages())
        assertFalse(beneath.destroyed)
        assertEquals("the workspace is still up", 0, closed)
    }

    // The editor as the workspace's first page: nothing beneath it, so the
    // workspace closes, as the user's close of it, which is what brings a
    // capture sheet back. Mutation: the first page's save leaves an empty
    // workspace up.
    @Test
    fun `a card saved from an editor that is the first page closes the workspace as the user would`() {
        val anki = ankiSide()
        sentenceCardType()
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        activity = controller
        val container = FrameLayout(controller.get())
        controller.get().setContentView(container)
        val ws = OverlayWorkspace(
            controller.get(), controller.get().getSystemService(WindowManager::class.java), Display.DEFAULT_DISPLAY,
            OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY),
            sheetHost = ActivitySheetHost(container),
        )
        ws.onDismiss = { closed++ }
        workspace = ws
        ws.show(1000, 2000) {
            AnkiSentenceEditorPage(
                original = "一番うまく弾けた！", translation = "I played it the best!",
                wordResults = emptyMap(), surfaceForms = emptyMap(), wordEnrichment = emptyMap(),
                screenshotPath = null, sourceLangId = SourceLangId.JA,
            )
        }
        settle()

        container.findViewById<View>(R.id.btnSendToAnki).performClick()
        settleUntil { closed > 0 }

        assertEquals(1, anki.notes.size)
        assertTrue("closed, and said so once", closed == 1)
    }
}
