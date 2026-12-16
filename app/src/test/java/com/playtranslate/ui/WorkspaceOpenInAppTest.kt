package com.playtranslate.ui

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.CaptureService
import com.playtranslate.MainActivity
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.AskQuestion
import com.playtranslate.ask.AskState
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.ask.Explanation
import com.playtranslate.language.SourceLangId
import com.playtranslate.overlay.OverlayHost
import com.playtranslate.vocab.HiddenWordsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.Shadows.shadowOf
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * A page of the floating workspace opened as a screen of the app
 * ([WorkspacePage.appScreen], the header's open-in-full button,
 * 2026-12-01): which screen each page starts and what it hands it, which
 * pages have none, and that every page of the app is one or the other.
 * Each screen goes on the app's own stack of screens, where it is still
 * there when the user comes back to PlayTranslate (2026-12-03;
 * [InAppStackTest] has the stack's own rules).
 *
 * What the user typed or changed on the page is not carried, by ruling:
 * the app's screen opens on what the page was opened with. A card editor's
 * screenshot is the one thing that needs care, because the page deletes
 * its pinned copy as it closes: it hands a second copy on.
 */
@RunWith(RobolectricTestRunner::class)
class WorkspaceOpenInAppTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val sentence = "一番うまく弾けた"
    private val screenText = "彼は言った。一番うまく弾けた"

    @Before
    fun setUp(): Unit = runBlocking {
        HiddenWordsStore.resetForTest(app)
        LastSentenceCache.clear()
        LanguageSetupActivity.selectionDelegate = null
        while (shadowOf(app).nextStartedActivity != null) Unit
    }

    @After
    fun tearDown() {
        settle()
        LastSentenceCache.clear()
        LanguageSetupActivity.selectionDelegate = null
        runBlocking { HiddenWordsStore.resetForTest(app) }
    }

    private fun settle() = shadowOf(Looper.getMainLooper()).idle()

    /** Run [page]'s launch, as the header's button does, and take the
     *  screen it put on the app's own stack ([InAppStack]). No stack is
     *  alive here, so the stack is started with the screen on it: the
     *  app's main screen first, then the screen. */
    private fun open(page: WorkspacePage): Intent {
        val launch = page.appScreen(app, Display.DEFAULT_DISPLAY) ?: error("the page has no screen in the app")
        launch()
        // The shadow hands back the latest start first.
        val started = generateSequence { shadowOf(app).nextStartedActivity }.toList().reversed()
        assertEquals("the app's stack, started with the screen on it", 2, started.size)
        assertEquals(MainActivity::class.java.name, started[0].component?.className)
        return started[1]
    }

    private fun Intent.opens(activity: Class<*>) {
        assertEquals(activity.name, component?.className)
        // A task of its own is where the page could not be found again.
        assertEquals(
            "it asks for no task of its own: the app's stack takes it",
            0, flags and (Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
        )
    }

    private fun lensArgs(explanation: Explanation? = null) = LensDetailArgs(
        word = "弾く",
        reading = "ひく",
        surface = "弾けた",
        lookupForm = "弾く",
        lookupReading = "ひく",
        sentence = sentence,
        screenshotPath = "/shots/drag.jpg",
        audioAnchorMs = null,
        sentenceContext = SentenceContext(
            original = sentence, translation = null, wordResults = null, screenText = screenText,
        ).explaining(pageCardTarget("弾けた", "弾く", "ひく"), explanation),
    )

    /** A capture's frame on disk, where the capture surfaces write theirs. */
    private fun screenshot(): File {
        val f = File(app.cacheDir, "screenshots/capture-d0.png")
        f.parentFile!!.mkdirs()
        ImageIO.write(BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", f)
        return f
    }

    // ── The word's pages: the results screen ─────────────────────────────

    // Mutations: the page hands over no word; it tags the launch as the
    // capture sheet's; it reads the cache for the sentence with no screen
    // text; it leaves the opener's answer behind.
    @Test
    fun `the lookup page opens the results screen on its sentence and word, with what the cache holds of the sentence`() {
        LastSentenceCache.setFromTranslationResult(
            sentence, "I played it best", "DeepL", screenText,
            mapOf("一番" to Triple("いちばん", "most", 5)), null, null,
        )
        val answer = Explanation("Here it is the potential form.", "Claude")

        val intent = open(WorkspaceLookupPage(lensArgs(answer)))

        intent.opens(TranslationResultActivity::class.java)
        assertEquals(sentence, intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
        assertEquals(screenText, intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_SCREEN_TEXT))
        assertEquals("/shots/drag.jpg", intent.getStringExtra(TranslationResultActivity.EXTRA_SCREENSHOT_PATH))
        assertEquals("弾く", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_WORD))
        assertEquals("ひく", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_READING))
        assertEquals("弾けた", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_SURFACE))
        assertEquals("弾く", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_FORM))
        assertEquals("ひく", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_READING))
        assertEquals(answer, intent.extras?.getExplanation(TranslationResultActivity.EXTRA_DRAG_EXPLANATION))
        assertEquals(
            "I played it best",
            intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION),
        )
        assertEquals(
            "DeepL",
            intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION_SOURCE),
        )
        assertArrayEquals(
            arrayOf("一番"),
            intent.getStringArrayExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_WORDS),
        )
        // Back from it returns to the game, not to a sheet.
        assertFalse(intent.hasExtra(TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY))
        // It opens on the saved side, which is the tab the page shows.
        assertFalse(intent.hasExtra(TranslationResultActivity.EXTRA_DRAG_INITIAL_VIEW))
    }

    @Test
    fun `with the cache on another sentence the lookup page hands over no translation`() {
        LastSentenceCache.setFromTranslationResult("別の文", "Another", "DeepL", null, null, null, null)

        val intent = open(WorkspaceLookupPage(lensArgs()))

        assertEquals(sentence, intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
        assertFalse(intent.hasExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION))
        assertFalse(intent.hasExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_WORDS))
    }

    // Mutations: the word page opens on the saved side; it is given a
    // screen with no sentence to show.
    @Test
    fun `a word's page opens the results screen on the word, and has no screen in the app without a sentence`() {
        val answer = Explanation("Here it is the potential form.", "Claude")
        val context = SentenceContext(
            original = sentence, translation = null, wordResults = null, screenText = screenText,
        ).explaining(pageCardTarget("弾けた", "弾く", "ひく"), answer)
        val page = WorkspaceWordDetailPage(
            word = "弾く", reading = "ひく", surface = "弾けた", lookupForm = "弾く", lookupReading = "ひく",
            screenshotPath = "/shots/capture-d0.jpg",
            sentenceContext = { context },
        )

        val intent = open(page)

        intent.opens(TranslationResultActivity::class.java)
        assertEquals(sentence, intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
        assertEquals(screenText, intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_SCREEN_TEXT))
        assertEquals("弾く", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_WORD))
        assertEquals("弾けた", intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_SURFACE))
        assertEquals("/shots/capture-d0.jpg", intent.getStringExtra(TranslationResultActivity.EXTRA_SCREENSHOT_PATH))
        assertEquals(answer, intent.extras?.getExplanation(TranslationResultActivity.EXTRA_DRAG_EXPLANATION))
        assertEquals(
            "the page shows the word alone",
            LookupView.WORD.name, intent.getStringExtra(TranslationResultActivity.EXTRA_DRAG_INITIAL_VIEW),
        )
        assertFalse(intent.hasExtra(TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY))

        // A dictionary word, reached by a link in a definition.
        assertNull(WorkspaceWordDetailPage("弾く", "ひく").appScreen(app, Display.DEFAULT_DISPLAY))
        assertNull(
            "a context with no sentence is none",
            WorkspaceWordDetailPage("弾く", "ひく", sentenceContext = { SentenceContext(null, null, null) })
                .appScreen(app, Display.DEFAULT_DISPLAY),
        )
    }

    // ── The Ask section's answer about the sentence ──────────────────────

    private val marks = AskState.Answered(AskQuestion.Custom("Why 一番?"), "It says which of them.", "Claude")

    private fun Intent.askAnswer(): CarriedAnswer? =
        extras?.getAskAnswer(TranslationResultActivity.EXTRA_ASK_ANSWER)

    // The page's sentence comes from whoever opened it: the capture sheet's
    // snapshot, or a results model read live. Mutations: the page leaves
    // its sentence's answer behind; it hands on one the user had put out of
    // sight as on show; a word opened from inside the page loses it.
    @Test
    fun `a word's page hands the screen the Ask answer its sentence holds, shelved as it was, and none where it holds none`() {
        fun page(asked: CarriedAnswer?) = WorkspaceWordDetailPage(
            word = "弾く", reading = "ひく", surface = "弾けた", lookupForm = "弾く", lookupReading = "ひく",
            sentenceContext = {
                SentenceContext(original = sentence, translation = null, wordResults = null, asked = asked)
            },
        )

        assertEquals(CarriedAnswer(marks, shelved = false), open(page(CarriedAnswer(marks))).askAnswer())
        assertEquals(
            CarriedAnswer(marks, shelved = true),
            open(page(CarriedAnswer(marks, shelved = true))).askAnswer(),
        )
        assertNull(open(page(null)).askAnswer())
        assertEquals(
            "a word opened from inside the page is in the same sentence",
            CarriedAnswer(marks, shelved = false),
            open(page(CarriedAnswer(marks)).nested("一番", "いちばん", null, "一番", "いちばん")).askAnswer(),
        )
    }

    /** A tab of the lookup page that draws nothing: the tabs' own pages
     *  are not what these tests are about. */
    private class BlankTab : WorkspacePage {
        override fun title(ctx: Context): CharSequence = ""
        override fun onCreateView(ctx: Context, parent: android.view.ViewGroup, host: WorkspaceHost): View =
            FrameLayout(ctx)
    }

    // The Sentence tab's Ask section lives in the model both tabs share.
    // Mutations: the page hands over nothing of the model's; it hands the
    // answer over only while the Sentence tab is the one on show; it hands
    // over a question that has no answer yet.
    @Test
    fun `the lookup page hands the screen the answer of its Sentence tab's Ask section, whichever tab shows, and none without a finished one`() {
        Prefs(app).lookupPreferredView = LookupView.WORD
        var model: TranslationResultViewModel? = null
        val page = WorkspaceLookupPage(
            lensArgs(),
            wordPage = { model = it; BlankTab() },
            sentencePage = { model = it; BlankTab() },
        )
        shown(page)
        val vm = model ?: error("the page built no tab")
        assertEquals("precondition: the word's tab shows", LookupView.WORD, page.selected)
        assertNull("nothing asked", open(page).askAnswer())

        // As the Sentence tab's render leaves the session once its sentence
        // is on show and a question about it was answered.
        val about = askSentence(sentence, Prefs(app).langContext())
        vm.ask.restore(about, marks)
        assertEquals(CarriedAnswer(marks, shelved = false), open(page).askAnswer())
        vm.ask.shelve(true)
        assertEquals(CarriedAnswer(marks, shelved = true), open(page).askAnswer())

        // A question still out is no answer to hand over.
        vm.ask.ask(AskQuestion.Custom("And うまく?"))
        assertFalse("precondition: no finished answer", vm.ask.state.value is AskState.Answered)
        assertNull(open(page).askAnswer())
    }

    /** The screen's service connects: the moment it puts its sentence on
     *  show. No test here has the service, so the function its connection
     *  calls for a sentence launch stands in for it. */
    private fun serviceConnects(controller: ActivityController<TranslationResultActivity>) {
        val screen = controller.get()
        TranslationResultActivity::class.java.getDeclaredMethod("handleSentenceMode", String::class.java)
            .apply { isAccessible = true }
            .invoke(screen, screen.intent.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
        settle()
    }

    // The screen itself, on a word page's launch. It shows a status until
    // its service connects, on every build, and a status ends whatever the
    // Ask section holds. Mutations: the answer is given to the model as
    // the screen is made, and is gone before its sentence shows; only a
    // screen built for the first time takes it, so one built again before
    // its service ever connected opens with none; a screen built again
    // with the answer on show comes back without it, or with it on show
    // where the user had put it out of sight; the launch's answer is given
    // again on a later build or a later connection, over one the user put
    // away; an answer about an edit of the sentence comes back beside the
    // launch's sentence.
    @Test
    fun `the results screen opened with an Ask answer shows it with its sentence, keeps it as the user left it through being built again, and is given the launch's once`() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, CaptureService::class.java))
        // A translation the launch hands over, so no service is asked.
        LastSentenceCache.setFromTranslationResult(sentence, "I played it best", "DeepL", null, null, null, null)
        val page = WorkspaceWordDetailPage(
            word = "弾く", reading = "ひく", surface = "弾けた", lookupForm = "弾く", lookupReading = "ひく",
            sentenceContext = {
                SentenceContext(original = sentence, translation = null, wordResults = null, asked = CarriedAnswer(marks))
            },
        )
        val controller = Robolectric.buildActivity(TranslationResultActivity::class.java, open(page)).setup()
        settle()
        fun model() = androidx.lifecycle.ViewModelProvider(controller.get())[TranslationResultViewModel::class.java]
        fun drawn(): String = controller.get().findViewById<View>(R.id.resultFragmentContainer)
            .findViewById<TextView>(R.id.tvAskBody).text.toString()
        assertEquals("precondition: a status, and nothing asked", AskState.Idle, model().ask.state.value)

        // Built again before its service ever connected: no sentence has
        // been on show, and the model is still owed the answer.
        controller.recreate()
        settle()
        serviceConnects(controller)

        assertEquals(marks, model().ask.state.value)
        assertEquals("drawn in the Sentence side's Ask section", marks.text, drawn())

        // Built again with the answer on show (a rotation): the status the
        // new screen opens on ends it, and it is back with the sentence.
        controller.recreate()
        settle()
        assertEquals("precondition: the status ended it", AskState.Idle, model().ask.state.value)
        serviceConnects(controller)
        assertEquals(CarriedAnswer(marks, shelved = false), model().ask.carried())
        assertEquals(marks.text, drawn())

        // Out of sight when the screen is built again, it comes back out
        // of sight.
        model().ask.shelve(true)
        controller.recreate()
        settle()
        serviceConnects(controller)
        assertEquals(CarriedAnswer(marks, shelved = true), model().ask.carried())
        model().ask.shelve(false)

        // The user puts it away. The screen is built again, and its
        // service connects to the new one.
        model().ask.close()
        controller.recreate()
        settle()
        serviceConnects(controller)
        assertEquals("not brought back by a later build", AskState.Idle, model().ask.state.value)

        serviceConnects(controller)
        assertEquals("nor by the service connecting again", AskState.Idle, model().ask.state.value)

        // The sentence is edited here and a question about the edit is
        // answered. A screen built again comes back on its launch's
        // sentence, which that answer is not about.
        val edited = "一番うまく歌えた"
        model().updateOriginalText(edited, app)
        settle()
        val aboutTheEdit = AskState.Answered(AskQuestion.Custom("Why 歌えた?"), "It is the potential form.", "Claude")
        model().ask.restore(askSentence(edited, Prefs(app).langContext()), aboutTheEdit)
        settle()
        assertEquals("precondition: on show over the edit", aboutTheEdit, model().ask.state.value)
        controller.recreate()
        settle()
        serviceConnects(controller)
        assertEquals(
            "precondition: back on the launch's sentence",
            sentence, (model().result.value as ResultState.Ready).result.originalText,
        )
        assertEquals(AskState.Idle, model().ask.state.value)
        controller.pause().stop().destroy()
    }

    // Mutation: the tag is written whatever the launch says.
    @Test
    fun `only a launch that says so is tagged as the capture sheet's`() {
        fun launch(returns: Boolean): Intent {
            launchSentenceDetail(
                app, 3,
                SentenceDetailLaunch(
                    sentence = sentence, sentenceScreenText = null, screenshotPath = null,
                    word = null, reading = null, surface = null, lookupForm = null, lookupReading = null,
                    explanation = null, cached = cachedSentence(sentence, null),
                    returnsToCaptureSheet = returns,
                ),
            )
            return shadowOf(app).nextStartedActivity!!
        }

        val tagged = launch(returns = true)
        // The lens's own launch, over a game: a screen by itself.
        val alone = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        assertEquals("in a task of its own", alone, tagged.flags and alone)
        assertTrue(tagged.getBooleanExtra(TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY, false))
        assertEquals(3, tagged.getIntExtra(TranslationResultActivity.EXTRA_TARGET_DISPLAY_ID, -1))
        // A sentence alone: no switcher.
        assertFalse(tagged.hasExtra(TranslationResultActivity.EXTRA_DRAG_WORD))

        val plain = launch(returns = false)
        assertFalse(plain.hasExtra(TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY))
        assertFalse(plain.hasExtra(TranslationResultActivity.EXTRA_TARGET_DISPLAY_ID))
    }

    // Each screen's intent was split from where it opens, for the app's
    // stack: the launches from over a game must be what they were.
    // Mutation: the sentence card's launch from over a game loses a flag.
    @Test
    fun `a sentence card started from over a game is still a screen by itself, in a task of its own`() {
        launchSentenceAnkiReview(
            app, Display.DEFAULT_DISPLAY,
            SentenceAnkiArgs(
                original = sentence, screenText = null, translation = "I played it best", screenshotPath = null,
                sourceLangId = SourceLangId.JA, pendingTranslation = null, audioAnchorMs = null, words = null,
                notes = "",
            ),
        )
        val started = shadowOf(app).nextStartedActivity!!
        assertEquals(SentenceAnkiReviewActivity::class.java.name, started.component?.className)
        assertEquals(sentence, started.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SENTENCE))
        val alone = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        assertEquals(alone, started.flags and alone)
    }

    // Mutations: the launch's side is ignored; a screen built again follows
    // the saved preference, or the launch over the side it was showing.
    @Test
    fun `the side the results screen opens on is the one it was showing, else the launch's, else the saved one`() {
        val pick = TranslationResultActivity.Companion::initialLookupView
        assertEquals(LookupView.WORD, pick("WORD", null, LookupView.SENTENCE))
        assertEquals(LookupView.SENTENCE, pick("SENTENCE", null, LookupView.WORD))
        assertEquals("no side asked for", LookupView.SENTENCE, pick(null, null, LookupView.SENTENCE))
        assertEquals("a name that is no side", LookupView.SENTENCE, pick("NEITHER", null, LookupView.SENTENCE))
        assertEquals(
            "built again, it is where the launch put it, whatever the saved side",
            LookupView.WORD, pick("WORD", "WORD", LookupView.SENTENCE),
        )
        assertEquals(
            "built again, it is where a tap put it, not where the launch did",
            LookupView.SENTENCE, pick("WORD", "SENTENCE", LookupView.WORD),
        )
        assertEquals("a kept name that is no side", LookupView.WORD, pick("WORD", "NEITHER", LookupView.SENTENCE))
    }

    // The screen itself, through being built again as a rotation builds
    // it. Mutations: the screen keeps no side; the side is not noted as it
    // is shown; the kept side is not read back.
    @Test
    fun `a word's page opened in the app is still on the word after the screen is built again, where Sentence is the saved side`() {
        // No service to connect to: the screen stays as it opened, and
        // translates nothing.
        shadowOf(app).declareComponentUnbindable(ComponentName(app, CaptureService::class.java))
        val prefs = Prefs(app)
        prefs.lookupPreferredView = LookupView.SENTENCE
        val page = WorkspaceWordDetailPage(
            word = "弾く", reading = "ひく", surface = "弾けた", lookupForm = "弾く", lookupReading = "ひく",
            sentenceContext = { SentenceContext(original = sentence, translation = null, wordResults = null) },
        )
        val controller = Robolectric.buildActivity(TranslationResultActivity::class.java, open(page)).setup()
        settle()
        fun showing(): LookupView {
            val word = controller.get().findViewById<View>(R.id.wordDetailContainer).visibility == View.VISIBLE
            val sentenceSide = controller.get().findViewById<View>(R.id.resultFragmentContainer).visibility == View.VISIBLE
            assertNotEquals("one side shows", word, sentenceSide)
            return if (word) LookupView.WORD else LookupView.SENTENCE
        }
        fun segment(label: String): TextView {
            val found = ArrayList<View>()
            controller.get().findViewById<View>(R.id.segmentedTabContainer)
                .findViewsWithText(found, label, View.FIND_VIEWS_WITH_TEXT)
            return found.filterIsInstance<TextView>().single { it.isClickable }
        }
        assertEquals(LookupView.WORD, showing())

        val first = controller.get()
        controller.recreate()
        settle()

        assertNotEquals("the screen was built again", first, controller.get())
        assertEquals("still the word", LookupView.WORD, showing())
        assertEquals("opening it wrote no preference", LookupView.SENTENCE, prefs.lookupPreferredView)

        // A tap moves it, and it stays where the tap put it.
        segment(app.getString(R.string.anki_mode_sentence)).performClick()
        settle()
        prefs.lookupPreferredView = LookupView.WORD   // changed since, on another surface
        controller.recreate()
        settle()

        assertEquals("where the user left it", LookupView.SENTENCE, showing())
        controller.pause().stop().destroy()
    }

    // ── The card editors ─────────────────────────────────────────────────

    // Mutations: the page hands on its own pin, which it deletes as it
    // closes; it hands the app the bundle it keeps, not a copy.
    @Test
    fun `the word editor opens the app's on its own arguments, with a second copy of its screenshot`() {
        val args = WordAnkiReviewBinder.buildArgs(
            "弾く", "ひく", "Godan verb", "to play", screenshot().absolutePath,
            sentenceOriginal = sentence, sentenceTranslation = "I played it best",
            sourceLangId = SourceLangId.JA, notes = "Here it is the potential form.",
        )
        // As an editor that is open: its screenshot pinned, the pin in its
        // arguments.
        val state = AnkiScreenshotState.open(app, args, findPicture = { _, _ -> null })!!
        val own = args.getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH)!!
        assertTrue("precondition: the editor pinned its screenshot", AnkiScreenshotPin.isPin(app, own))

        val intent = open(AnkiEditorPage(args))

        intent.opens(WordAnkiReviewActivity::class.java)
        val sent = intent.getBundleExtra(WordAnkiReviewActivity.EXTRA_EDITOR_ARGS)!!
        assertEquals("弾く", sent.getString(WordAnkiReviewBinder.ARG_WORD))
        assertEquals(sentence, sent.getString(WordAnkiReviewBinder.ARG_SENTENCE_ORIGINAL))
        assertEquals("Here it is the potential form.", sent.getAnkiNotes())
        val copy = sent.getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH)!!
        assertNotEquals("a copy, not the page's own pin", own, copy)
        assertTrue("which the app's editor adopts as a pin", AnkiScreenshotPin.isPin(app, copy))
        assertEquals("the page's own arguments still name its own", own, args.getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH))

        // The page closes, as it does right after the launch.
        state.release(app, final = true)
        assertFalse("precondition: the page let go of its pin", File(own).exists())
        assertTrue("the copy outlives the page", File(copy).isFile)
    }

    // Mutation: the activity reads its single extras where it was handed
    // an editor's arguments.
    @Test
    fun `the app's word editor takes an editor's arguments as its own, and adopts the screenshot handed to it`() {
        val args = WordAnkiReviewBinder.buildArgs(
            "弾く", "ひく", "Godan verb", "to play", screenshot().absolutePath,
            sentenceOriginal = sentence, sentenceTranslation = "I played it best",
            sourceLangId = SourceLangId.JA, notes = "Here it is the potential form.",
        )
        val intent = open(AnkiEditorPage(args))
        val copy = intent.getBundleExtra(WordAnkiReviewActivity.EXTRA_EDITOR_ARGS)!!
            .getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH)!!

        val controller = Robolectric.buildActivity(WordAnkiReviewActivity::class.java, intent).setup()
        settle()

        val sheet = controller.get().supportFragmentManager
            .findFragmentByTag(WordAnkiReviewSheet.TAG) as WordAnkiReviewSheet
        assertEquals("弾く", sheet.requireArguments().getString(WordAnkiReviewBinder.ARG_WORD))
        assertEquals(
            "adopted, not pinned again",
            copy, sheet.requireArguments().getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH),
        )
        val decor = sheet.requireDialog().window!!.decorView
        assertEquals("Here it is the potential form.", decor.findViewById<EditText>(R.id.etAnkiWordNotes).text.toString())
        controller.pause().stop().destroy()
    }

    /** [page] built in a workspace, as over a game: none of the app's own
     *  screens is in front (the activity that stands in for the overlay
     *  window here is paused), so a launch goes to the workspace's own
     *  display. */
    private fun shown(page: WorkspacePage): OverlayWorkspace {
        val host = Robolectric.buildActivity(Host::class.java).setup()
        val activity = host.get()
        val container = FrameLayout(activity)
        activity.setContentView(container)
        val workspace = OverlayWorkspace(
            activity, activity.getSystemService(WindowManager::class.java), Display.DEFAULT_DISPLAY,
            OverlayHost(app, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY),
            sheetHost = ActivitySheetHost(container),
        )
        workspace.show(1000, 2000) { page }
        settle()
        host.pause()
        return workspace
    }

    /** A built sentence editor's screenshot, as the editor holds it. */
    private fun screenshotOf(page: AnkiSentenceEditorPage): AnkiScreenshotState =
        AnkiSentenceEditorPage::class.java.getDeclaredField("screenshot")
            .apply { isAccessible = true }.get(page) as AnkiScreenshotState

    private fun sentenceEditor(screenshotPath: String?) = AnkiSentenceEditorPage(
        original = sentence,
        translation = "I played it best",
        wordResults = mapOf("一番" to Triple("いちばん", "most", 5)),
        surfaceForms = mapOf("一番" to "一番"),
        wordEnrichment = emptyMap(),
        screenshotPath = screenshotPath,
        sourceLangId = SourceLangId.JA,
        audioAnchorMs = 1_234L,
        notes = "一番\nMost of all.",
        screenText = screenText,
    )

    // Mutations: the page hands over the path it was given, or its own
    // pin; it leaves the words or the note behind.
    @Test
    fun `the sentence editor opens the app's on what it was opened with, with a second copy of its screenshot`() {
        val shot = screenshot()
        val page = sentenceEditor(shot.absolutePath)
        val workspace = shown(page)
        val own = screenshotOf(page).attachment!!.path
        assertTrue("precondition: the built editor pinned its screenshot", AnkiScreenshotPin.isPin(app, own))

        val intent = open(page)

        intent.opens(SentenceAnkiReviewActivity::class.java)
        assertEquals(sentence, intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SENTENCE))
        assertEquals(screenText, intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SCREEN_TEXT))
        assertEquals("I played it best", intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_TRANSLATION))
        assertEquals(SourceLangId.JA.code, intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SOURCE_LANG))
        assertEquals(1_234L, intent.getLongExtra(SentenceAnkiReviewActivity.EXTRA_AUDIO_ANCHOR_MS, 0L))
        assertArrayEquals(arrayOf("一番"), intent.getStringArrayExtra(SentenceAnkiReviewActivity.EXTRA_WORDS))
        assertEquals("一番\nMost of all.", intent.extras?.getAnkiNotes())
        val copy = intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SCREENSHOT_PATH)!!
        assertNotEquals("not the capture's own file, which the next capture overwrites", shot.absolutePath, copy)
        assertNotEquals("nor the page's own pin", own, copy)
        assertTrue(AnkiScreenshotPin.isPin(app, copy))

        workspace.dismiss()
        assertFalse("precondition: the page let go of its pin", File(own).exists())
        assertTrue("the copy outlives the page", File(copy).isFile)
    }

    // A Codex adversarial finding, 2026-12-02: the app's editor put back on
    // the card a screenshot the user had taken off it here. Mutation: the
    // page hands on its pin whatever became of the screenshot.
    @Test
    fun `a sentence editor whose screenshot the user removed hands none on`() {
        val page = sentenceEditor(screenshot().absolutePath)
        val workspace = shown(page)
        val state = screenshotOf(page)
        assertTrue("precondition: the editor opened with its screenshot", state.attachment != null)

        state.remove()
        val intent = open(page)

        intent.opens(SentenceAnkiReviewActivity::class.java)
        assertEquals(sentence, intent.getStringExtra(SentenceAnkiReviewActivity.EXTRA_SENTENCE))
        assertFalse(intent.hasExtra(SentenceAnkiReviewActivity.EXTRA_SCREENSHOT_PATH))
        workspace.dismiss()
    }

    // Mutation: with its screenshot's file gone the page hands on the path
    // it was handed.
    @Test
    fun `a sentence editor whose screenshot was gone hands none on`() {
        val page = sentenceEditor(File(app.cacheDir, "screenshots/never-written.png").absolutePath)
        val workspace = shown(page)

        val intent = open(page)

        assertFalse(intent.hasExtra(SentenceAnkiReviewActivity.EXTRA_SCREENSHOT_PATH))
        workspace.dismiss()
    }

    // ── A screen kept in the app is not a replaceable one ────────────────
    //
    // A Codex finding, 2026-12-03. The results and card review screens
    // each track their current instance, and a launch of one as a screen
    // by itself finishes it first: such a screen cannot be found again
    // once left. A screen on the app's stack can, and the user chose to
    // keep it there, so it is not the one a later launch finishes. Each
    // test has the other half too: a screen by itself still gives way.

    /** The screen [intent] starts, built and then left for another, as it
     *  is when a later launch comes. */
    private fun <T : Activity> left(activity: Class<T>, intent: Intent): ActivityController<T> =
        Robolectric.buildActivity(activity, intent).setup().also {
            settle()
            it.pause()
        }

    // Mutations: a screen on the app's stack is not marked; the results
    // screen registers whatever its launch says; it never registers.
    @Test
    fun `a results screen kept in the app is not finished by a later one started by itself, which replaces only its own kind`() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, CaptureService::class.java))
        val later = SentenceDetailLaunch(
            sentence = "別の文", sentenceScreenText = null, screenshotPath = null,
            word = null, reading = null, surface = null, lookupForm = null, lookupReading = null,
            explanation = null, cached = cachedSentence("別の文", null),
        )
        val kept = left(TranslationResultActivity::class.java, open(WorkspaceLookupPage(lensArgs())))

        // As a lens inside one of the app's screens opens a word.
        launchSentenceDetail(app, Display.DEFAULT_DISPLAY, later)

        assertFalse("the page the user kept stays", kept.get().isFinishing)
        val alone = left(TranslationResultActivity::class.java, shadowOf(app).nextStartedActivity!!)
        launchSentenceDetail(app, Display.DEFAULT_DISPLAY, later)
        assertTrue("a screen by itself gives way to the next", alone.get().isFinishing)
        assertFalse(kept.get().isFinishing)
        alone.stop().destroy()
        kept.stop().destroy()
    }

    // Mutations: the word editor registers whatever its launch says; it
    // never registers.
    @Test
    fun `a word editor kept in the app is not finished by a later one started by itself, which replaces only its own kind`() {
        val args = WordAnkiReviewBinder.buildArgs(
            "弾く", "ひく", "Godan verb", "to play", screenshot().absolutePath,
            sentenceOriginal = sentence, sentenceTranslation = "I played it best",
            sourceLangId = SourceLangId.JA, notes = "",
        )
        val kept = left(WordAnkiReviewActivity::class.java, open(AnkiEditorPage(args)))

        // What every launch of this editor as a screen by itself does first.
        WordAnkiReviewActivity.finishCurrentIfAny()

        assertFalse("the editor the user kept stays", kept.get().isFinishing)
        val alone = left(
            WordAnkiReviewActivity::class.java,
            Intent(app, WordAnkiReviewActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                .putExtra(WordAnkiReviewActivity.EXTRA_WORD, "弾く")
                .putExtra(WordAnkiReviewActivity.EXTRA_READING, "ひく")
                .putExtra(WordAnkiReviewActivity.EXTRA_DEFINITION, "to play")
                .putExtra(WordAnkiReviewActivity.EXTRA_SOURCE_LANG, SourceLangId.JA.code),
        )
        WordAnkiReviewActivity.finishCurrentIfAny()
        assertTrue("a screen by itself gives way to the next", alone.get().isFinishing)
        assertFalse(kept.get().isFinishing)
        alone.stop().destroy()
        kept.stop().destroy()
    }

    // Mutations: the sentence editor registers whatever its launch says;
    // it never registers.
    @Test
    fun `a sentence editor kept in the app is not finished by a later one started by itself, which replaces only its own kind`() {
        val later = SentenceAnkiArgs(
            original = "別の文", screenText = null, translation = "Another", screenshotPath = null,
            sourceLangId = SourceLangId.JA, pendingTranslation = null, audioAnchorMs = null, words = null,
            notes = "",
        )
        val page = sentenceEditor(screenshotPath = null)
        val workspace = shown(page)
        val kept = left(SentenceAnkiReviewActivity::class.java, open(page))
        workspace.dismiss()

        // As a sentence card started where the workspace cannot present.
        launchSentenceAnkiReview(app, Display.DEFAULT_DISPLAY, later)

        assertFalse("the editor the user kept stays", kept.get().isFinishing)
        val alone = left(SentenceAnkiReviewActivity::class.java, shadowOf(app).nextStartedActivity!!)
        launchSentenceAnkiReview(app, Display.DEFAULT_DISPLAY, later)
        assertTrue("a screen by itself gives way to the next", alone.get().isFinishing)
        assertFalse(kept.get().isFinishing)
        alone.stop().destroy()
        kept.stop().destroy()
    }

    // ── The settings pages ───────────────────────────────────────────────

    @Test
    fun `the Anki page opens the app's Anki page`() {
        open(AnkiSettingsPage()).opens(AnkiSettingsActivity::class.java)
    }

    // Mutations: both lists open the game-language list; a Settings
    // screen's delegate is left to fire on the pick.
    @Test
    fun `each language list opens the app's in its own mode, with no delegate left to fire`() {
        val stale = object : LanguageSetupActivity.Delegate {
            override fun onSourceSelectionDone(sourceId: SourceLangId) = Unit
            override fun onTargetSelectionDone(targetCode: String) = Unit
        }

        LanguageSetupActivity.selectionDelegate = stale
        val from = open(SourceListPage())
        from.opens(LanguageSetupActivity::class.java)
        assertEquals(LanguageSetupActivity.MODE_SOURCE, from.getStringExtra(LanguageSetupActivity.EXTRA_MODE))
        assertNull(LanguageSetupActivity.selectionDelegate)

        LanguageSetupActivity.selectionDelegate = stale
        val to = open(TargetListPage())
        to.opens(LanguageSetupActivity::class.java)
        assertEquals(LanguageSetupActivity.MODE_TARGET, to.getStringExtra(LanguageSetupActivity.EXTRA_MODE))
        assertNull(LanguageSetupActivity.selectionDelegate)
    }

    // ── Every page is placed ─────────────────────────────────────────────

    /** Every page of the workspace, and where its screen in the app comes
     *  from: its own [WorkspacePage.appScreen], one it inherits, or the
     *  reason it has none. A page added to the app fails
     *  [every page of the workspace says whether it has a screen in the app]
     *  until it is put here. */
    private enum class InApp { OWN, INHERITED, NONE }

    private val pages = mapOf(
        "WorkspaceLookupPage" to InApp.OWN,
        "WorkspaceWordDetailPage" to InApp.OWN,
        "AnkiEditorPage" to InApp.OWN,
        "AnkiSentenceEditorPage" to InApp.OWN,
        "AnkiSettingsPage" to InApp.OWN,
        "LanguageListPage" to InApp.OWN,
        "SourceListPage" to InApp.INHERITED,
        "TargetListPage" to InApp.INHERITED,
        // A tab of the lookup page, never a page of the stack: the lookup
        // page answers for it.
        "WorkspaceSentencePage" to InApp.NONE,
        // Its Delete and Save own the header's end, where the button is.
        "AskPresetEditorPage" to InApp.NONE,
        // Pages that exist only on top of the editor that pushed them.
        "AudioPickerPage" to InApp.NONE,
        "ScreenshotCropPage" to InApp.NONE,
        "AnkiDeckPickerPage" to InApp.NONE,
        "AnkiCardTypePickerPage" to InApp.NONE,
        "AnkiFieldMappingPage" to InApp.NONE,
        "AnkiContentSourcePage" to InApp.NONE,
    )

    @Test
    fun `every page of the workspace says whether it has a screen in the app`() {
        // testDebugUnitTest runs with the module dir as cwd; fall back to the
        // repo-root-relative path just in case.
        val root = listOf(
            File("src/main/java/com/playtranslate"),
            File("app/src/main/java/com/playtranslate"),
        ).firstOrNull { it.isDirectory }
            ?: error("source root not found (cwd=${File(".").absolutePath})")
        val topLevelClass = Regex("""(?m)^(?:(?:sealed|internal|open|abstract|private) )*class (\w+)""")
        // The supertype, on the class's own line or on the line that
        // closes its constructor.
        val isPage = Regex(
            """(?m)^(?:\)|(?:(?:sealed|internal|open|abstract|private) )*class \w+[^\n]*?) ?: (?:WorkspacePage|LanguageListPage)\b""",
        )
        val found = HashMap<String, InApp>()
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            val starts = topLevelClass.findAll(text).toList()
            starts.forEachIndexed { i, match ->
                val end = starts.getOrNull(i + 1)?.range?.first ?: text.length
                val body = text.substring(match.range.first, end)
                // The declaration: up to the line that opens the body, or
                // the one line of a class with none.
                val lines = body.lines()
                val opens = lines.indexOfFirst { it.trimEnd().endsWith("{") }
                val declaration = lines.take(if (opens < 0) 1 else opens + 1).joinToString("\n")
                if (!isPage.containsMatchIn(declaration)) return@forEachIndexed
                val name = match.groupValues[1]
                found[name] = when {
                    "override fun appScreen(" in body -> InApp.OWN
                    ": LanguageListPage" in declaration -> InApp.INHERITED
                    else -> InApp.NONE
                }
            }
        }
        assertTrue("precondition: the scan finds the pages", found.size >= 10)
        assertEquals(pages.toSortedMap(), found.toSortedMap())
    }
}
