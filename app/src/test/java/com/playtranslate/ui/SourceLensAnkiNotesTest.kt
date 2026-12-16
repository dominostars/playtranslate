package com.playtranslate.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.Display
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.R
import com.playtranslate.ask.AskQuestion
import com.playtranslate.ask.AskSentence
import com.playtranslate.ask.AskState
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.ask.Explanation
import com.playtranslate.ask.WordInSentence
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.Headword
import com.playtranslate.model.Sense
import com.playtranslate.translation.FakeCompleterBackend
import com.playtranslate.translation.TranslationBackendRegistry
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowSystemClock
import java.lang.reflect.Proxy
import java.time.Duration

/**
 * A lens row's Anki button, through the actions the drag lens, the capture
 * sheet and the workspace's pages share ([SourceLensActions]): the review
 * it opens starts its note with the answer standing in that row, read at
 * the tap, before the lens is dismissed. Both of its ways in: the review
 * Activity's launch extras, and the workspace's editor page. And a row's open
 * tap: the word page it presents is handed the row's answer inside its
 * sentence's context ([SentenceContext.explanations]), which is where the
 * page's card reads its note.
 */
@RunWith(RobolectricTestRunner::class)
class SourceLensAnkiNotesTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val app: Context = ApplicationProvider.getApplicationContext()
    private lateinit var controller: ActivityController<Host>
    private lateinit var lens: MagnifierLens

    private val sentence = AskSentence("猫が魚を食べた", sourceLang = "ja", targetLang = "en")

    private fun entry(word: String, reading: String, meaning: String) = DictionaryEntry(
        slug = word, isCommon = true, tags = emptyList(), jlpt = emptyList(),
        headwords = listOf(Headword(word, reading)),
        senses = listOf(Sense(listOf(meaning), listOf("noun"), emptyList(), emptyList(), emptyList())),
    )

    private val catEntry = entry("猫", "ねこ", "cat")
    private val eatEntry = entry("食べる", "たべる", "to eat")

    private fun section(word: String, reading: String) = LensSection(
        WordDefinitionData(word, reading, emptyList(), freqScore = 0, isCommon = false),
        label = null, opens = true, anki = true,
        explain = WordInSentence(sentence, word, reading),
    )

    private fun context(word: String, e: DictionaryEntry) = LensActionContext(
        word, null, null, e,
        sentence = sentence.text, sentenceScreenText = null, screenshotPath = null,
        lookupForm = word, lookupReading = null,
    )

    private var reply = CompletableDeferred<String>()
    private val llm = FakeCompleterBackend(
        id = "lens-anki-test-llm", priority = 0, displayName = "Test LLM",
        answer = { _, _ -> reply.await() },
    )

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun answer(text: String) {
        val r = reply
        reply = CompletableDeferred()
        r.complete(text)
        idle()
    }

    private fun rowId(word: String): String =
        lens.shownRowsForTest().filterIsInstance<DefRow.Word>().first { it.data.word == word }.id

    private fun tap(word: String, act: String) {
        lens.tapRowForTest(rowId(word), act)
        idle()
    }

    @Before
    fun setUp() {
        DefinitionShells.reset()
        TranslationBackendRegistry.addOnlineBackend(llm)
        makeAnkiReadyForTest(app as Application)
        controller = Robolectric.buildActivity(Host::class.java).setup()
        val activity = controller.get()
        lens = MagnifierLens(activity, activity.windowManager, Display.DEFAULT_DISPLAY)
    }

    @After
    fun tearDown() {
        TranslationBackendRegistry.removeOnlineBackend(llm.id)
        lens.dismiss()
        controller.pause().stop().destroy()
        DefinitionShells.reset()
    }

    /** The lens up with the tapped unit 猫 and one secondary, 食べる (what
     *  its owner says of it is [eat]), its actions wired by [route]. */
    private fun show(
        route: WorkspaceRoute,
        eat: LensActionContext = context("食べる", eatEntry),
        launched: (SourceLensActions.LaunchKind) -> Unit = {},
        launching: (Boolean) -> Unit = {},
        sentenceAnswer: () -> CarriedAnswer? = { null },
    ) {
        SourceLensActions(
            app, Display.DEFAULT_DISPLAY, lens,
            onLaunchedActivity = launched,
            onLaunching = launching,
            route = route,
            sentenceAnswer = sentenceAnswer,
            currentSecondary = { i -> if (i == 0) eat else null },
        ) { context("猫", catEntry) }
        val dm = controller.get().resources.displayMetrics
        lens.show(dm.widthPixels / 2, dm.heightPixels * 3 / 4, dm.widthPixels, dm.heightPixels)
        lens.makeInteractive()
        lens.setSplitDefinitions(section("猫", "ねこ"), listOf(section("食べる", "たべる")))
        idle()
        // The launch lands on the display of a resumed activity of the
        // app, and this environment's activity has no display (reading it
        // throws): no activity of ours is in front here, as over a game
        // ([PtCloudPillGearTest] clears the same registry).
        com.playtranslate.PlayTranslateApplication::class.java.getDeclaredField("resumedActivity")
            .apply { isAccessible = true }.set(null, null)
    }

    // Mutations: read the answer after the lens is dismissed; read the
    // tapped unit's row for a secondary; leave the extras without it.
    @Test
    fun `the review a row's Anki button opens starts with that row's answer, by its launch's extras`() {
        show(WorkspaceRoute.None)
        tap("食べる", DefAction.EXPLAIN)
        answer("It is the plain past of to eat.")

        tap("食べる", DefAction.TRAILING)

        val review = shadowOf(app as Application).nextStartedActivity
        assertEquals(WordAnkiReviewActivity::class.java.name, review?.component?.className)
        assertEquals("食べる", review?.getStringExtra(WordAnkiReviewActivity.EXTRA_WORD))
        assertEquals("It is the plain past of to eat.", review!!.extras!!.getAnkiNotes())
    }

    // Mutation: a row with no answer takes its neighbour's.
    @Test
    fun `a row with no answer opens its review with no note, whatever its neighbour holds`() {
        show(WorkspaceRoute.None)
        tap("食べる", DefAction.EXPLAIN)
        answer("It is the plain past of to eat.")

        tap("猫", DefAction.TRAILING)

        val review = shadowOf(app as Application).nextStartedActivity
        assertEquals("猫", review?.getStringExtra(WordAnkiReviewActivity.EXTRA_WORD))
        assertEquals("", review!!.extras!!.getAnkiNotes())
    }

    // Mutation: the held button's fall-back to the review loses the answer.
    @Test
    fun `a held Anki button that falls back to the review opens it with the row's answer`() {
        show(WorkspaceRoute.None)
        tap("猫", DefAction.EXPLAIN)
        answer("The one doing the eating.")

        // No deck is picked here: the headless send is not possible.
        tap("猫", DefAction.hold(DefAction.TRAILING))

        val review = shadowOf(app as Application).nextStartedActivity
        assertEquals(WordAnkiReviewActivity::class.java.name, review?.component?.className)
        assertEquals("The one doing the eating.", review!!.extras!!.getAnkiNotes())
    }

    // ── What took the screen, said to the lens's owner ────────────────────

    // A capture sheet steps aside for a page of the workspace and comes
    // back when it closes, a saved card included; for an Activity it is
    // stashed (a word's detail) or closed (a card). Mutations: the editor's
    // page is reported as a card's Activity, and the sheet goes for good;
    // the detail's page is reported as its Activity, and the sheet is taken
    // down and rebuilt; an Activity is reported as a page, and a sheet
    // steps aside for a screen that never tells it to come back.
    @Test
    fun `a row's Anki button reports a page where the workspace presents`() {
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.PushInto(pushingHost(mutableListOf())), launched = { kinds += it })

        tap("猫", DefAction.TRAILING)

        assertEquals(listOf(SourceLensActions.LaunchKind.Page), kinds)
    }

    @Test
    fun `a row's open reports a page where the workspace presents`() {
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.PushInto(pushingHost(mutableListOf())), launched = { kinds += it })

        pastDebounce()
        tap("猫", DefAction.OPEN)

        assertEquals(listOf(SourceLensActions.LaunchKind.Page), kinds)
    }

    @Test
    fun `a row's Anki button reports a card's Activity where no workspace presents`() {
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.None, launched = { kinds += it })

        tap("猫", DefAction.TRAILING)

        assertEquals(listOf(SourceLensActions.LaunchKind.Anki), kinds)
    }

    @Test
    fun `a row's open reports the detail's Activity where no workspace presents`() {
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.None, launched = { kinds += it })

        pastDebounce()
        tap("猫", DefAction.OPEN)

        assertEquals(listOf(SourceLensActions.LaunchKind.Detail), kinds)
    }

    // ── The bracket around an action that closes the lens ────────────────
    //
    // The lens goes before what replaces it is up, so an owner whose
    // presentation ends with its lens (the Definitions card's) reads the
    // bracket: the lens's going, and the report of what was put up, both
    // fall inside it.

    /** The lens's events in order: the bracket, and the report with
     *  whether the lens was still up when it came. */
    private fun bracketed(route: WorkspaceRoute): MutableList<String> {
        val events = mutableListOf<String>()
        show(
            route,
            launched = { events += "put up $it, lens up ${lens.isInteractive}" },
            launching = { events += if (it) "starts, lens up ${lens.isInteractive}" else "returned" },
        )
        return events
    }

    // Mutations: the Anki button's action is not bracketed; the bracket
    // closes before the report; it opens after the lens has gone.
    @Test
    fun `a row's Anki button closes the lens and reports its page inside the bracket`() {
        val events = bracketed(WorkspaceRoute.PushInto(pushingHost(mutableListOf())))

        tap("猫", DefAction.TRAILING)

        assertEquals(listOf("starts, lens up true", "put up Page, lens up false", "returned"), events)
    }

    // Mutation: the open tap's action is not bracketed.
    @Test
    fun `a row's open closes the lens and reports its page inside the bracket`() {
        val events = bracketed(WorkspaceRoute.PushInto(pushingHost(mutableListOf())))

        pastDebounce()
        tap("猫", DefAction.OPEN)

        assertEquals(listOf("starts, lens up true", "put up Page, lens up false", "returned"), events)
    }

    // Mutation: an Activity's launch leaves the bracket open, and its
    // owner's presentation never ends.
    @Test
    fun `a card's Activity a row's Anki button launches is reported inside the bracket too`() {
        val events = bracketed(WorkspaceRoute.None)

        tap("猫", DefAction.TRAILING)

        assertEquals(listOf("starts, lens up true", "put up Anki, lens up false", "returned"), events)
    }

    @Test
    fun `the detail's Activity a row's open launches is reported inside the bracket too`() {
        val events = bracketed(WorkspaceRoute.None)

        pastDebounce()
        tap("猫", DefAction.OPEN)

        assertEquals(listOf("starts, lens up true", "put up Detail, lens up false", "returned"), events)
    }

    // ── The chosen Anki app not ready ─────────────────────────────────────

    // Mutations: the lens stays up beside the page; the host is told a
    // card's editor opened, and lets its sheet go for good.
    @Test
    fun `with the Anki app not ready a row's Anki button closes the lens for the Anki page and says so`() {
        shadowOf(app as Application).denyPermissions(com.playtranslate.AnkiApp.ANKIDROID.permission)
        val pushed = mutableListOf<WorkspacePage>()
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.PushInto(pushingHost(pushed)), launched = { kinds += it })

        tap("猫", DefAction.TRAILING)

        assertEquals(true, pushed.single() is AnkiSettingsPage)
        assertEquals(listOf(SourceLensActions.LaunchKind.Page), kinds)
        assertEquals("the lens stepped aside", false, lens.isInteractive)
        assertNull("no Activity beside the page", shadowOf(app as Application).nextStartedActivity)
    }

    // An in-activity host's lens: the page is pushed over the host's
    // Activity, which the lens's own context is. Mutation: the page is
    // launched from the application, onto the app's main task.
    @Test
    fun `with the Anki app not ready and no workspace, the Anki page is pushed over the lens's Activity`() {
        shadowOf(app as Application).denyPermissions(com.playtranslate.AnkiApp.ANKIDROID.permission)
        val kinds = mutableListOf<SourceLensActions.LaunchKind>()
        show(WorkspaceRoute.None, launched = { kinds += it })

        tap("猫", DefAction.TRAILING)

        val page = shadowOf(controller.get()).nextStartedActivity
        assertEquals(AnkiSettingsActivity::class.java.name, page?.component?.className)
        // A start from the application has to be a new task, and so lands
        // on the app's main one; the lens's Activity starts it on its own.
        assertEquals("on the lens's Activity's task", 0, page!!.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        assertEquals("an Activity took the screen, as a card's review does", listOf(SourceLensActions.LaunchKind.Anki), kinds)
        assertEquals(false, lens.isInteractive)
    }

    // Mutation: the held button sends a card, or opens its review, on an
    // app that is not ready.
    @Test
    fun `with the Anki app not ready a held Anki button gets the Anki page too`() {
        shadowOf(app as Application).denyPermissions(com.playtranslate.AnkiApp.ANKIDROID.permission)
        val pushed = mutableListOf<WorkspacePage>()
        show(WorkspaceRoute.PushInto(pushingHost(pushed)))

        tap("猫", DefAction.hold(DefAction.TRAILING))

        assertEquals(true, pushed.single() is AnkiSettingsPage)
    }

    // Mutation: the workspace's editor page is built without the note.
    @Test
    fun `where the route presents, the workspace's editor page is opened with the row's answer`() {
        val pushed = mutableListOf<WorkspacePage>()
        val host = Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost
        show(WorkspaceRoute.PushInto(host))
        tap("猫", DefAction.EXPLAIN)
        answer("The one doing the eating.")

        tap("猫", DefAction.TRAILING)

        val editor = pushed.single() as AnkiEditorPage
        val args = AnkiEditorPage::class.java.getDeclaredField("args").apply { isAccessible = true }
            .get(editor) as Bundle
        assertEquals("猫", args.getString(WordAnkiReviewBinder.ARG_WORD))
        assertEquals("The one doing the eating.", args.getAnkiNotes())
        assertNull("the lens went with the tap", lens.rootViewForTest())
    }

    // ── A row's open tap ────────────────────────────────────────────────

    /** The lens holds an open tap back for 300ms after the one before it,
     *  counted from zero on a lens that has had none. */
    private fun pastDebounce() = ShadowSystemClock.advanceBy(Duration.ofMillis(400))

    // Mutations: the opener's snapshot leaves the row's answer out; puts
    // it under another word than the page's; reads the tapped unit's row
    // for a secondary.
    @Test
    fun `the page a row's open tap presents holds the row's answer in its sentence's context, under its own word`() {
        val pushed = mutableListOf<WorkspacePage>()
        val host = Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost
        // Every part of the word's name differs from the others, so that
        // a key built from the wrong one is another key: found as 食べた,
        // resolved under たべる read たべ, shown as 食べる read たべる.
        show(
            WorkspaceRoute.PushInto(host),
            eat = LensActionContext(
                "食べる", reading = "たべる", surface = "食べた", entry = eatEntry,
                sentence = sentence.text, sentenceScreenText = null, screenshotPath = null,
                lookupForm = "たべる", lookupReading = "たべ",
            ),
        )
        tap("食べる", DefAction.EXPLAIN)
        answer("It is the plain past of to eat.")

        pastDebounce()
        tap("食べる", DefAction.OPEN)

        val page = pushed.single() as WorkspaceWordDetailPage
        val context = page.sentenceContext()!!
        assertEquals("the sentence the answer is about", sentence.text, context.original)
        assertEquals(
            mapOf(CardTarget("食べた", "たべる", "たべ") to Explanation("It is the plain past of to eat.", "Test LLM")),
            context.explanations,
        )
    }

    // Mutation: a row with no answer opens its page with its neighbour's.
    @Test
    fun `a row with no answer opens its page with none in its sentence's context`() {
        val pushed = mutableListOf<WorkspacePage>()
        val host = Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost
        show(WorkspaceRoute.PushInto(host))
        tap("食べる", DefAction.EXPLAIN)
        answer("It is the plain past of to eat.")

        pastDebounce()
        tap("猫", DefAction.OPEN)

        val page = pushed.single() as WorkspaceWordDetailPage
        assertEquals(emptyMap<CardTarget, Explanation>(), page.sentenceContext()!!.explanations)
    }

    // ── A link in a row's definitions to another word ───────────────────

    private fun WorkspaceWordDetailPage.named(field: String): Any? =
        WorkspaceWordDetailPage::class.java.getDeclaredField(field).apply { isAccessible = true }.get(this)

    // Mutations: the link opens the row's own word; the tapped unit's
    // context is read for a secondary's link; the row's answer or its
    // surface rides to the linked word's page; the row's sentence or its
    // capture moment does not.
    @Test
    fun `a link in a row's definitions opens the linked word's page in that row's sentence, with none of the row's answer`() {
        val pushed = mutableListOf<WorkspacePage>()
        val host = Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost
        show(
            WorkspaceRoute.PushInto(host),
            eat = LensActionContext(
                "食べる", reading = "たべる", surface = "食べた", entry = eatEntry,
                sentence = sentence.text, sentenceScreenText = null, screenshotPath = null, audioAnchorMs = 42L,
                lookupForm = "たべる", lookupReading = "たべ",
            ),
        )
        tap("食べる", DefAction.EXPLAIN)
        answer("It is the plain past of to eat.")

        pastDebounce()
        tap("食べる", DefAction.reference(0, "食う", "くう"))

        val page = pushed.single() as WorkspaceWordDetailPage
        assertEquals(
            listOf<Any?>("食う", "くう", null, "食う", "くう"),
            listOf("word", "reading", "surface", "lookupForm", "lookupReading").map { page.named(it) },
        )
        val context = page.sentenceContext()!!
        assertEquals("the row's own sentence", sentence.text, context.original)
        assertEquals(emptyMap<CardTarget, Explanation>(), context.explanations)
        assertEquals("the row's own capture moment", 42L, page.audioAnchorMs)
        assertNull("the lens went with the tap", lens.rootViewForTest())
    }

    // Mutation: a link in the tapped unit's row reads no context at all.
    @Test
    fun `a link in the tapped unit's row opens the linked word in the tapped unit's sentence`() {
        val pushed = mutableListOf<WorkspacePage>()
        val host = Proxy.newProxyInstance(
            WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
        ) { _, method, args ->
            if (method.name == "push") pushed += args[0] as WorkspacePage
            null
        } as WorkspaceHost
        show(WorkspaceRoute.PushInto(host))

        pastDebounce()
        tap("猫", DefAction.reference(0, "子猫", null))

        val page = pushed.single() as WorkspaceWordDetailPage
        assertEquals(listOf<Any?>("子猫", null, "子猫", null), listOf("word", "reading", "lookupForm", "lookupReading").map { page.named(it) })
        assertEquals(sentence.text, page.sentenceContext()!!.original)
    }

    // Mutations: the secondary's index is dropped; a link is an open of
    // its own, outside the opens' debounce, in either order.
    @Test
    fun `the lens tells its owner of a link with the row it is in, and one gesture is one open`() {
        val links = mutableListOf<Triple<Int?, String, String?>>()
        var opens = 0
        lens.onReferenceTap = { secondary, term, reading -> links += Triple(secondary, term, reading) }
        lens.onOpenTap = { opens++ }
        val dm = controller.get().resources.displayMetrics
        lens.show(dm.widthPixels / 2, dm.heightPixels * 3 / 4, dm.widthPixels, dm.heightPixels)
        lens.makeInteractive()
        lens.setSplitDefinitions(section("猫", "ねこ"), listOf(section("食べる", "たべる")))
        idle()

        pastDebounce()
        tap("食べる", DefAction.reference(0, "食う", "くう"))
        // The same gesture reaching the row as well is not a second open.
        tap("猫", DefAction.OPEN)
        pastDebounce()
        tap("猫", DefAction.reference(1, "子猫", null))

        assertEquals(listOf<Triple<Int?, String, String?>>(Triple(0, "食う", "くう"), Triple(null, "子猫", null)), links)
        assertEquals(0, opens)

        // Nor is a link the gesture reaches after the row's own open.
        pastDebounce()
        tap("猫", DefAction.OPEN)
        tap("猫", DefAction.reference(1, "子猫", null))
        assertEquals(1, opens)
        assertEquals(2, links.size)
    }

    // ── The screen text a row's sentence was cut from ───────────────────
    //
    // Whatever a row's actions open translates the row's sentence within
    // the screen text the lens's owner put in the row's context: it rides
    // every route beside the sentence, and a row with none hands none on.

    private val screen = "名前\n昨日のこと。猫が魚を食べた。また明日。"

    /** 食べる as the lens's owner says it was cut: with [screenText]. */
    private fun eatCut(screenText: String?) = LensActionContext(
        "食べる", reading = "たべる", surface = "食べた", entry = eatEntry,
        sentence = sentence.text, sentenceScreenText = screenText, screenshotPath = null,
        lookupForm = "たべる", lookupReading = "たべ",
    )

    private fun pushingHost(pushed: MutableList<WorkspacePage>) = Proxy.newProxyInstance(
        WorkspaceHost::class.java.classLoader, arrayOf(WorkspaceHost::class.java),
    ) { _, method, args ->
        if (method.name == "push") pushed += args[0] as WorkspacePage
        null
    } as WorkspaceHost

    @Test
    fun `the review a row's Anki button opens is handed the row's sentence and its screen text, by its launch's extras`() {
        show(WorkspaceRoute.None, eat = eatCut(screen))

        tap("食べる", DefAction.TRAILING)
        val review = shadowOf(app as Application).nextStartedActivity
        assertEquals(sentence.text, review?.getStringExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_ORIGINAL))
        assertEquals(screen, review?.getStringExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_SCREEN_TEXT))
    }

    @Test
    fun `a row whose sentence has no screen text opens its review with none, whatever its neighbour holds`() {
        show(WorkspaceRoute.None, eat = eatCut(screen))

        tap("猫", DefAction.TRAILING)
        val review = shadowOf(app as Application).nextStartedActivity
        assertEquals(sentence.text, review?.getStringExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_ORIGINAL))
        assertEquals(false, review!!.hasExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_SCREEN_TEXT))
    }

    @Test
    fun `where the route presents, the workspace's editor page is opened with the screen text`() {
        val pushed = mutableListOf<WorkspacePage>()
        show(WorkspaceRoute.PushInto(pushingHost(pushed)), eat = eatCut(screen))

        tap("食べる", DefAction.TRAILING)

        val editor = pushed.single() as AnkiEditorPage
        val args = AnkiEditorPage::class.java.getDeclaredField("args").apply { isAccessible = true }
            .get(editor) as Bundle
        assertEquals(sentence.text, args.getString(WordAnkiReviewBinder.ARG_SENTENCE_ORIGINAL))
        assertEquals(screen, args.getString(WordAnkiReviewBinder.ARG_SENTENCE_SCREEN_TEXT))
    }

    @Test
    fun `the page a row's open tap presents holds the screen text in its sentence's context`() {
        val pushed = mutableListOf<WorkspacePage>()
        show(WorkspaceRoute.PushInto(pushingHost(pushed)), eat = eatCut(screen))

        pastDebounce()
        tap("食べる", DefAction.OPEN)

        val context = (pushed.single() as WorkspaceWordDetailPage).sentenceContext()!!
        assertEquals(sentence.text, context.original)
        assertEquals(screen, context.screenText)
    }

    // ── The host's Ask answer about the sentence ─────────────────────────

    private val asked = CarriedAnswer(
        AskState.Answered(AskQuestion.Custom("Why が?"), "It marks the subject.", "Test LLM"), shelved = true,
    )

    // The page hands it on to the screen it opens in the app. Mutations:
    // the opener takes no answer from its host; it drops the shelving; it
    // reads the host again later, when the host may hold another, or none.
    @Test
    fun `the page a row's open tap presents holds its host's Ask answer about the sentence, as it stood at the tap`() {
        val pushed = mutableListOf<WorkspacePage>()
        var held: CarriedAnswer? = asked
        show(WorkspaceRoute.PushInto(pushingHost(pushed)), sentenceAnswer = { held })

        pastDebounce()
        tap("食べる", DefAction.OPEN)
        held = null

        val context = (pushed.single() as WorkspaceWordDetailPage).sentenceContext()!!
        assertEquals(sentence.text, context.original)
        assertEquals(asked, context.asked)
    }

    // A host whose Ask section holds no finished answer: nothing asked, or
    // a question still out.
    @Test
    fun `a host with no Ask answer opens a page with none`() {
        val pushed = mutableListOf<WorkspacePage>()
        show(WorkspaceRoute.PushInto(pushingHost(pushed)))

        pastDebounce()
        tap("食べる", DefAction.OPEN)

        assertNull((pushed.single() as WorkspaceWordDetailPage).sentenceContext()!!.asked)
    }

    // The screen opened where the workspace cannot present returns to the
    // surface it was opened from, which keeps its own answer. Mutation: the
    // answer is copied onto that screen too, where the two could come to
    // differ.
    @Test
    fun `the results screen a row's open tap launches by itself is handed no Ask answer`() {
        show(WorkspaceRoute.None, sentenceAnswer = { asked })

        pastDebounce()
        tap("食べる", DefAction.OPEN)

        val launched = shadowOf(app as Application).nextStartedActivity
        assertEquals(TranslationResultActivity::class.java.name, launched?.component?.className)
        assertNull(launched?.extras?.getAskAnswer(TranslationResultActivity.EXTRA_ASK_ANSWER))
    }

    @Test
    fun `the results screen a row's open tap launches is handed the screen text`() {
        show(WorkspaceRoute.None, eat = eatCut(screen))

        pastDebounce()
        tap("食べる", DefAction.OPEN)

        val launched = shadowOf(app as Application).nextStartedActivity
        assertEquals(TranslationResultActivity::class.java.name, launched?.component?.className)
        assertEquals(sentence.text, launched?.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
        assertEquals(screen, launched?.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_SCREEN_TEXT))
    }

    // ── A translation the cache holds, as a row's own or not ────────────
    //
    // A row's actions seed what they open with the cached translation only
    // when it is the row's sentence's own: made within the screen text
    // the row's sentence was cut from, not the same words' from elsewhere.

    @Test
    fun `a row's review starts with a cached translation made within the row's screen text`() {
        LastSentenceCache.setTranslation(sentence.text, "The cat ate the fish.", "Test", screen)
        try {
            show(WorkspaceRoute.None, eat = eatCut(screen))

            tap("食べる", DefAction.TRAILING)

            val review = shadowOf(app as Application).nextStartedActivity
            assertEquals("The cat ate the fish.", review?.getStringExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_TRANSLATION))
        } finally {
            LastSentenceCache.clear()
        }
    }

    @Test
    fun `a cached translation of the same words made alone is not the row's, for its review or for its page`() {
        LastSentenceCache.setTranslation(sentence.text, "made of the words alone", "Test", null)
        try {
            show(WorkspaceRoute.None, eat = eatCut(screen))

            tap("食べる", DefAction.TRAILING)
            val review = shadowOf(app as Application).nextStartedActivity
            assertEquals(sentence.text, review?.getStringExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_ORIGINAL))
            assertEquals(false, review!!.hasExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_TRANSLATION))
        } finally {
            LastSentenceCache.clear()
        }
    }

    @Test
    fun `the results screen a row's open tap launches is seeded with the cached translation only when it is the row's own`() {
        try {
            LastSentenceCache.setTranslation(sentence.text, "made on another screen", "Test", "別の画面。猫が魚を食べた")
            show(WorkspaceRoute.None, eat = eatCut(screen))
            pastDebounce()
            tap("食べる", DefAction.OPEN)
            val other = shadowOf(app as Application).nextStartedActivity
            assertEquals(sentence.text, other?.getStringExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT))
            assertEquals(false, other!!.hasExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION))
        } finally {
            LastSentenceCache.clear()
        }
    }

    @Test
    fun `the results screen is seeded with a cached translation made within the row's screen text`() {
        try {
            LastSentenceCache.setTranslation(sentence.text, "The cat ate the fish.", "Test", screen)
            show(WorkspaceRoute.None, eat = eatCut(screen))
            pastDebounce()
            tap("食べる", DefAction.OPEN)
            val launched = shadowOf(app as Application).nextStartedActivity
            assertEquals(
                "The cat ate the fish.",
                launched?.getStringExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION),
            )
        } finally {
            LastSentenceCache.clear()
        }
    }
}
