package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.widget.NestedScrollView
import com.playtranslate.AnkiDeckTarget
import com.playtranslate.AnkiManager
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.audio.AudioSelection
import com.playtranslate.capture.CaptureBackendResolver
import com.playtranslate.language.SourceLangId
import com.playtranslate.themeColor
import com.playtranslate.translation.SentenceScreenText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The Anki editors and their pickers as floating-workspace pages — the
 * headline of the overlay rehost: from a capture over the game, the card
 * editor, deck selection, card-type/field-mapping configuration, and the
 * send all run inside the workspace's own back stack, never leaving the
 * game. [AnkiEditorPage] is the word/sentence toggle editor
 * ([WordAnkiReviewBinder]); [AnkiSentenceEditorPage] is the sentence-only
 * editor (the [AnkiReviewBottomSheet] shape, receiving its payload as
 * OBJECTS — the intent-extras transport marshalling is bypassed on this
 * path). The picker pages host the 3a view classes.
 *
 * The audio-source picker is a page too ([AudioPickerPage], hosting
 * [AudioSourcePickerView]); only its RECORD_AUDIO grant still leaves the
 * window — the workspace PARKS while the translucent
 * [RuntimePermissionActivity] runs ([WorkspaceHost.setParkedForActivity],
 * un-parked from the trampoline's one-shot gate).
 *
 * An editor opens only with the chosen Anki app ready. Where it is not,
 * the entry point shows the Anki page in the editor's place
 * ([showAnkiSetup]): [AnkiSettingsPage] here, which asks for the app's
 * permission through the same parked trampoline.
 */

/** Every clickable, visible view under [root] as a controller target, and
 *  the rows and buttons of every definitions document under it
 *  ([DefinitionDocumentView.navActions]: the document's view is one view
 *  holding many targets). [holdFor] marks hold-capable targets (long-press
 *  semantics via [ConfirmKeyPress]). */
internal fun collectWorkspaceNavActions(
    root: View?,
    holdFor: (View) -> Boolean = { false },
): List<NavAction> {
    root ?: return emptyList()
    val out = ArrayList<NavAction>()
    fun walk(v: View) {
        if (v is DefinitionDocumentView) {
            if (v.isShown) out.addAll(v.navActions())
            return
        }
        if (v.isClickable && v.isShown) out.add(NavAction(v, holdActivates = holdFor(v)))
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
    }
    walk(root)
    return out
}

/** First descendant of type [T] (depth-first walk), for layouts whose
 *  scroller carries no id. */
private fun <T : View> View.firstDescendantOf(cls: Class<T>): T? {
    if (cls.isInstance(this)) return cls.cast(this)
    if (this !is ViewGroup) return null
    for (i in 0 until childCount) {
        getChildAt(i).firstDescendantOf(cls)?.let { return it }
    }
    return null
}

private inline fun <reified T : View> View.firstDescendant(): T? =
    firstDescendantOf(T::class.java)

/** The dialogs' scroll chrome: a ScrollView over a vertically-padded
 *  column (pt_section_h_padding horizontal, 4dp top, 20dp bottom). */
private fun pickerScroll(ctx: Context, content: View): ScrollView {
    val density = ctx.resources.displayMetrics.density
    val column = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        val h = ctx.resources.getDimensionPixelSize(R.dimen.pt_section_h_padding)
        setPadding(h, (4 * density).toInt(), h, (20 * density).toInt())
        addView(content)
    }
    return ScrollView(ctx).apply {
        isFillViewport = true
        addView(
            column,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
    }
}

/** Tint the Save button's icon in code — its `app:tint` is AppCompat-only
 *  and the workspace's plain inflater drops it. */
private fun tintSaveIcon(sendBtn: View, ctx: Context) {
    (sendBtn as? ViewGroup)?.firstDescendant<ImageView>()?.imageTintList =
        ColorStateList.valueOf(ctx.themeColor(R.attr.ptAccentOn))
}

/** Window-level focus watcher: any EditText gaining focus flips its host
 *  (the workspace, the detached window) into IME mode through
 *  [setImeMode]; focus landing anywhere else drops it. Attached
 *  per page while its view is up: this is what lets a page's fields (the
 *  Anki editors', the Sentence page's Ask question) raise the keyboard from
 *  a normally non-focusable overlay window without touching the content's
 *  own focus listeners (the Original field's commit-on-focus-loss must
 *  survive). */
internal class ImeFocusWatcher(
    private val pageView: View,
    private val setImeMode: (wantsIme: Boolean) -> Unit,
) : android.view.ViewTreeObserver.OnGlobalFocusChangeListener {
    constructor(pageView: View, host: WorkspaceHost) : this(pageView, host::setImeMode)

    override fun onGlobalFocusChanged(oldFocus: View?, newFocus: View?) {
        setImeMode(newFocus is EditText)
    }

    fun attach() {
        pageView.viewTreeObserver.addOnGlobalFocusChangeListener(this)
    }

    fun detach() {
        runCatching { pageView.viewTreeObserver.removeOnGlobalFocusChangeListener(this) }
    }
}

/** A runtime permission's round trip from a workspace page (RECORD_AUDIO
 *  for a game-audio switch, an Anki app's card permission): park the
 *  workspace under the translucent [RuntimePermissionActivity] while the
 *  system dialog is up, deliver the grant, un-park either way. [onResult]
 *  can come after the page is gone (the workspace was dismissed under the
 *  dialog): it must check that for itself. */
private fun requestPermissionParked(
    host: WorkspaceHost,
    permission: String,
    onResult: (granted: Boolean) -> Unit,
) {
    host.setParkedForActivity(true)
    RuntimePermissionActivity.resultGate = { granted ->
        host.setParkedForActivity(false)
        onResult(granted)
    }
    val target = PlayTranslateApplication.foregroundDisplayId() ?: host.displayId
    val opts = android.app.ActivityOptions.makeBasic()
        .setLaunchDisplayId(target)
        .toBundle()
    host.ctx.startActivity(
        RuntimePermissionActivity.intent(host.ctx, permission)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        opts,
    )
}

/**
 * A copy of a card editor's screenshot for the editor of the app that
 * takes the card over ([WorkspacePage.appScreen]): a pin of its own
 * ([AnkiScreenshotPin]), which that editor adopts as it opens
 * ([AnkiScreenshotState.open] takes a path that is already a pin as its
 * own). A copy and not the page's own pin, because the page lets go of
 * its pin as it closes, as on every close, and it closes before the app's
 * editor has opened. A copy no editor ever adopts is the pin store's
 * stale sweep's.
 */
private fun secondPin(app: Context, path: String): String? = AnkiScreenshotPin.pin(app, path)

// ── The audio-source picker ──────────────────────────────────────────────

/** The Anki cell's audio picker over the game — [AudioSourcePickerView]
 *  (Commons/TTS/game-audio sections + the global speed cell) as a workspace
 *  page with Save as fixed footer chrome, so changing a card's audio no
 *  longer leaves the window. Only the RECORD_AUDIO grant still does (the
 *  enable switch parks under [RuntimePermissionActivity]).
 *
 *  [args] rides the same Intent transport the activity flow uses, decoded
 *  via [AudioSourcePickerActivity.argsFrom]. Delivery keeps the retired
 *  activity gate's discipline — exactly once, on destroy, whatever the
 *  close path: Save marks the pick then pops; a plain pop or workspace
 *  dismissal delivers [onReturned] alone. */
class AudioPickerPage(
    private val args: AudioSourcePickerView.Args,
    private val onReturned: () -> Unit,
    private val onPicked: (AudioSelection) -> Unit,
) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var pageView: View? = null
    private var picker: AudioSourcePickerView? = null
    private var saved: AudioSelection? = null
    private var delivered = false

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.audio_source_picker_title)

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val density = ctx.resources.displayMetrics.density
        // The activity_audio_source_picker shape: scrolling sections over a
        // hairline and a full-width Save — built in code (the workspace's
        // plain inflater drops app: attrs on framework tags; the Material
        // classes the content uses style themselves from the M3 theme).
        val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val sections = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val h = ctx.resources.getDimensionPixelSize(R.dimen.pt_section_h_padding)
            setPadding(h, (4 * density).toInt(), h, (20 * density).toInt())
        }
        val scroll = NestedScrollView(ctx).apply {
            isFillViewport = true
            addView(
                sections,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        root.addView(
            scroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        // Footer — the editor pages' Save bar, in code: ptBg strip over a
        // hairline, the accent pill (bg_anki_save_button) inset 12dp/8dp,
        // and the editors' label typography (16sp bold sans-serif-medium on
        // ptAccentOn), so the picker's Save reads as the same control one
        // page down the stack.
        val footer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ctx.themeColor(R.attr.ptBg))
        }
        footer.addView(
            View(ctx).apply { setBackgroundColor(ctx.themeColor(R.attr.ptDivider)) },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (1 * density).toInt().coerceAtLeast(1),
            ),
        )
        val save = PtAccentButton(ctx, minHeightDp = 52).apply {
            label = ctx.getString(R.string.btn_save)
        }
        footer.addView(
            save,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginStart = (12 * density).toInt()
                marginEnd = (12 * density).toInt()
                topMargin = (8 * density).toInt()
                bottomMargin = (8 * density).toInt()
            },
        )
        root.addView(
            footer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        val p = AudioSourcePickerView(
            ctx, scope, args,
            object : AudioSourcePickerView.Host {
                override fun requestRecordAudio(onResult: (Boolean) -> Unit) =
                    requestPermissionParked(host, android.Manifest.permission.RECORD_AUDIO, onResult)
            },
        )
        picker = p
        p.buildInto(sections)
        save.setOnClickListener {
            saved = p.pickedSelection()
            host.pop()
        }
        pageView = root
        return root
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? =
        pageView?.firstDescendant<NestedScrollView>()

    override fun onDestroy() {
        picker?.release()
        picker = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
        if (!delivered) {
            delivered = true
            onReturned()
            saved?.let(onPicked)
        }
    }
}

/** The floating workspace's presentation of [ScreenshotCropEditor]: a page
 *  pushed over the card editor that fills the card with no workspace
 *  header, the way the region editor sits over the game. The bar's ✕,
 *  back and a controller's B pop (cancel); ✓ and 🗑 write the state, which
 *  the editor's groups follow, and pop. The page sits inside the inset
 *  card, so the chrome needs no inset of its own; the controller reaches
 *  the bar through the page's actions. */
class ScreenshotCropPage(private val state: AnkiScreenshotState) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var editor: ScreenshotCropEditor? = null
    private var pageView: View? = null

    override fun title(ctx: Context): CharSequence = ctx.getString(R.string.anki_screenshot_crop)

    override val hidesHeader: Boolean get() = true

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val e = ScreenshotCropEditor(ctx, scope, state) { host.pop() }
        editor = e
        pageView = e.view
        return e.view
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun onDestroy() {
        editor?.release()
        editor = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
    }
}

// ── The word/sentence editor ─────────────────────────────────────────────

/** The full review editor (Sentence/Word toggle, deck section, curatable
 *  definitions, audio cells, send) over the game. [args] is
 *  [WordAnkiReviewBinder.buildArgs]. */
class AnkiEditorPage(private val args: Bundle) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var binder: WordAnkiReviewBinder? = null
    private var pageView: View? = null
    private var hostRef: WorkspaceHost? = null
    private var imeWatcher: ImeFocusWatcher? = null

    override fun title(ctx: Context): CharSequence =
        args.getString(WordAnkiReviewBinder.ARG_WORD) ?: ctx.getString(R.string.anki_mode_word)

    override val isCardEditor: Boolean get() = true

    /** The word editor of the app ([WordAnkiReviewActivity]), on the app's
     *  own stack of screens ([InAppStack]), on this editor's own
     *  arguments: the one bundle both hosts build
     *  ([WordAnkiReviewBinder.buildArgs]), as it stands at the tap, so with
     *  what the editor wrote back into it (the screenshot's crop or its
     *  removal). Nothing typed or picked here is in those arguments, and
     *  none of it goes: the app's editor opens the card as this one did.
     *  The screenshot goes as a second pin of this editor's
     *  ([secondPin]). */
    override fun appScreen(ctx: Context, displayId: Int): (() -> Unit)? = {
        val app = ctx.applicationContext
        val editorArgs = Bundle(args).apply {
            getString(AnkiScreenshotState.ARG_SCREENSHOT_PATH)?.let {
                putString(AnkiScreenshotState.ARG_SCREENSHOT_PATH, secondPin(app, it))
            }
        }
        InAppStack.open(app, WordAnkiReviewActivity.intent(app, editorArgs))
    }

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        hostRef = host
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val view = LayoutInflater.from(ctx)
            .inflate(R.layout.sheet_word_anki_review, parent, false)
        tintSaveIcon(view.findViewById(R.id.btnWordAnkiSend), ctx)
        pageView = view
        val b = WordAnkiReviewBinder(ctx, scope, args, EditorHost(ctx, host))
        binder = b
        b.bind(view, null)
        // ONE navigation bar: the workspace header hosts what the sheet's
        // toolbar hosted. The binder built the Sentence/Word toggle into the
        // sheet's toolbar slot (visible only with sentence data) — reparent
        // it into the header; word-only editors keep the word title. Then
        // the sheet's whole toolbar row AND its hairline disappear (the
        // header carries its own).
        val toggle = view.findViewById<FrameLayout>(R.id.wordAnkiToolbarToggle)
        val toolbarRow = view.findViewById<View>(R.id.btnBackWordAnki).parent as View
        val sheetRoot = toolbarRow.parent as ViewGroup
        val rowIdx = sheetRoot.indexOfChild(toolbarRow)
        if (toggle.isVisible) {
            (toggle.parent as ViewGroup).removeView(toggle)
            // The toggle's track fills its container — give it the fixed
            // centre slot the sheet's weighted toolbar half approximated.
            toggle.layoutParams = FrameLayout.LayoutParams(
                (220 * ctx.resources.displayMetrics.density).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
            // No track restyle: the workspace header rides the window
            // ground, so the default ptSurface track reads against it the
            // same way every PillToggle does on a ptBg settings page.
            host.setHeaderView(toggle)
        }
        toolbarRow.isGone = true
        sheetRoot.getChildAt(rowIdx + 1)?.isGone = true
        imeWatcher = ImeFocusWatcher(view, host).also { it.attach() }
        return view
    }

    override fun navActions(): List<NavAction> {
        val root = pageView ?: return emptyList()
        return collectWorkspaceNavActions(root)
    }

    override fun scrollView(): ViewGroup? =
        pageView?.firstDescendant<NestedScrollView>()

    override fun onBack(): Boolean {
        val focused = (pageView?.findFocus() as? EditText) ?: return false
        focused.clearFocus()
        return true
    }

    override fun onDestroy() {
        imeWatcher?.detach()
        imeWatcher = null
        // Workspace teardown is always final: no saved state exists that
        // could restore this editor, so the screenshot pin and the
        // game-audio snapshot are reclaimed now.
        binder?.release(releasePin = true)
        binder = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
        hostRef = null
    }

    private inner class EditorHost(
        private val ctx: Context,
        private val host: WorkspaceHost,
    ) : WordAnkiReviewBinder.Host {
        override val isAlive: Boolean get() = pageView != null

        override suspend fun awaitEnterSettled() = host.awaitEnterSettled()

        // The workspace's cursor is its own: put it where the control says.
        override fun onControlGone(next: View) = host.invalidateNav(prefer = next)

        override fun openAudioPicker(intent: Intent, onPicked: (AudioSelection) -> Unit) {
            host.push(
                AudioPickerPage(
                    AudioSourcePickerActivity.argsFrom(intent),
                    onReturned = { binder?.onHostResumed() },
                    onPicked = onPicked,
                ),
            )
        }

        override fun openScreenshotCrop(state: AnkiScreenshotState) = host.push(ScreenshotCropPage(state))

        override fun openDeckPicker(onPicked: (Long, String) -> Unit) {
            host.push(AnkiDeckPickerPage { id, name ->
                onPicked(id, name)
            })
        }

        override fun openCardTypePicker(onPicked: (Long, String) -> Unit) {
            host.push(AnkiCardTypePickerPage(CardMode.WORD, onPicked))
        }

        override fun openFieldMapping(model: AnkiManager.ModelInfo, mode: CardMode) {
            // NeedsMapping after a send: configure the mapping in-window,
            // then land back on the editor for the re-send.
            host.push(
                AnkiFieldMappingPage(model.id, model.name, model.fieldNames, mode) { _, _ ->
                    host.pop()
                },
            )
        }

        override fun presentAlert(builder: OverlayAlert.Builder) {
            builder.showInParent(host.modalLayer)
        }

        // The card was sent: the editor goes, and what it was opened from
        // comes back (the page beneath, or the surface that stepped aside
        // for this workspace).
        override fun dismiss() = host.finish(this@AnkiEditorPage)
    }
}

// ── The sentence-only editor ─────────────────────────────────────────────

/** Sentence-card editor over the game — the [AnkiReviewBottomSheet] shape
 *  with the payload passed as objects (no transport marshalling): deck
 *  section, the shared [SentenceAnkiContentView], lazy translation and
 *  words fills (re-run for the new sentence when the user commits an
 *  edited Original), and the send. */
class AnkiSentenceEditorPage(
    private val original: String,
    private val translation: String,
    private val wordResults: Map<String, Triple<String, String, Int>>,
    private val surfaceForms: Map<String, String>,
    private val wordEnrichment: Map<String, WordEnrichment>,
    private val screenshotPath: String?,
    private val sourceLangId: SourceLangId,
    private val pendingTranslation: com.playtranslate.model.PendingTranslation? = null,
    private val audioAnchorMs: Long? = null,
    /** The text the Notes box starts with ([SentenceAnkiArgs.notes]). */
    private val notes: String = "",
    /** The screen text [original] was cut from ([SentenceAnkiArgs.screenText]). */
    private val screenText: String? = null,
) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var pageView: View? = null
    private var hostRef: WorkspaceHost? = null
    private var contentView: SentenceAnkiContentView? = null
    /** The latest words fill (the lazy one at open, or the refill after an
     *  Original edit), while it runs — [sendToAnki] waits for it. */
    private var wordsFillJob: kotlinx.coroutines.Job? = null
    private var sendButton: AnkiSendButton? = null
    private var deckSubtitleView: TextView? = null
    private var screenshot: AnkiScreenshotState? = null
    private var imeWatcher: ImeFocusWatcher? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.anki_sheet_title_new_card)

    override val isCardEditor: Boolean get() = true

    /** The sentence editor of the app ([SentenceAnkiReviewActivity]), on
     *  the app's own stack of screens ([InAppStack]), with the intent every
     *  over-game surface starts it with where the workspace cannot present
     *  ([sentenceAnkiReviewIntent]), on what this editor was opened with. Nothing typed, picked or filled in here goes: the
     *  app's editor opens the card as this one did, and fills a missing
     *  translation and the words as this one did. The screenshot goes as
     *  a second pin of this editor's ([secondPin]): the frame it pinned
     *  as it opened, whole, and none once the user took it off the card
     *  here, the one change made here that does go: left behind, it
     *  would put back on the card what was taken off it. */
    override fun appScreen(ctx: Context, displayId: Int): (() -> Unit)? = {
        val app = ctx.applicationContext
        // The screenshot as it stands: this editor's pin, or none (the
        // file was gone as it opened, or the user removed it).
        val shot = screenshot?.attachment?.path
        val card =
            SentenceAnkiArgs(
                original = original,
                screenText = screenText,
                translation = translation,
                screenshotPath = shot?.let { secondPin(app, it) },
                sourceLangId = sourceLangId,
                pendingTranslation = pendingTranslation,
                audioAnchorMs = audioAnchorMs,
                words = LastSentenceCache.WordsPayload(wordResults, surfaceForms, wordEnrichment)
                    .takeIf { wordResults.isNotEmpty() },
                notes = notes,
            )
        InAppStack.open(app, sentenceAnkiReviewIntent(app, card))
    }

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        hostRef = host
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val view = LayoutInflater.from(ctx)
            .inflate(R.layout.bottom_sheet_anki_review, parent, false)
        // ONE navigation bar: the workspace header carries the sheet
        // toolbar's title ("New Anki card"), so the sheet's own toolbar row
        // and its hairline disappear entirely.
        val toolbarRow = view.findViewById<View>(R.id.btnBackReview).parent as View
        val sheetRoot = toolbarRow.parent as ViewGroup
        sheetRoot.getChildAt(sheetRoot.indexOfChild(toolbarRow) + 1)?.isGone = true
        toolbarRow.isGone = true
        tintSaveIcon(view.findViewById(R.id.btnSendToAnki), ctx)
        pageView = view

        // The screenshot, pinned at open (the incoming path is a fixed cache
        // filename a capture during this editor's lifetime would overwrite)
        // from a bundle no one re-reads: a page has no saved state, and its
        // teardown is always final (released in onDestroy).
        screenshot = AnkiScreenshotState.open(
            ctx,
            Bundle().apply {
                if (screenshotPath != null) putString(AnkiScreenshotState.ARG_SCREENSHOT_PATH, screenshotPath)
            },
        )

        val words = wordResults.map { (w, triple) ->
            SentenceAnkiHtmlBuilder.WordEntry(
                w, triple.first, triple.second, triple.third,
                surfaceForm = surfaceForms[w].orEmpty(),
                pitch = wordEnrichment[w]?.pitch.orEmpty(),
                frequencies = wordEnrichment[w]?.frequencies.orEmpty(),
                isCommon = wordEnrichment[w]?.isCommon ?: false,
                senses = wordEnrichment[w]?.senses.orEmpty(),
            )
        }

        val deckHost = view.findViewById<LinearLayout>(R.id.sentenceAnkiDeckHost)
        deckSubtitleView = view.findViewById(R.id.tvAnkiSendSubtitle)
        addAnkiSection(
            ctx, scope,
            parent = deckHost,
            openDeckPicker = { onPicked -> host.push(AnkiDeckPickerPage(onPicked)) },
            openCardTypePicker = { onPicked ->
                host.push(AnkiCardTypePickerPage(CardMode.SENTENCE, onPicked))
            },
            onDeckChanged = { refreshDeckSubtitle(ctx) },
            onCardTypeChanged = { /* no visible affordance reflects card type */ },
        )
        refreshDeckSubtitle(ctx)

        // Handed no words for a real sentence: the sheet host's lazy words
        // fill, below. No restore guard: a workspace page builds once per
        // push and has no saved state.
        val fillWords = words.isEmpty() && original.isNotBlank()
        val cArgs = SentenceAnkiContentView.buildArgs(
            original, translation, words,
            sourceLangId = sourceLangId,
            wordsLoading = fillWords,
            audioAnchorMs = audioAnchorMs,
            notes = notes,
        )
        val contentHost = view.findViewById<ViewGroup>(R.id.sentenceAnkiFragmentHost)
        val contentRoot = LayoutInflater.from(ctx)
            .inflate(R.layout.fragment_sentence_anki_content, contentHost, false) as LinearLayout
        // initialWords carries the rich entries (surfaces, pitch, senses)
        // past buildArgs' flattening — the build must render THIS page's
        // snapshot, not whatever sentence the global cache holds by now.
        val content = SentenceAnkiContentView(
            ctx, scope, cArgs, ContentHost(host),
            initialWords = words,
            screenshot = screenshot,
        )
        contentView = content
        contentHost.addView(contentRoot)
        content.buildInto(contentRoot, null)
        content.onOriginalCommitted = { newOriginal ->
            // Edited text is NOT the deferred capture's text — never pass
            // the pending here (resolveAnkiTranslation's caller contract).
            launchTranslationFill(newOriginal, pending = null)
            launchWordsFill(ctx, newOriginal)
        }

        val sendBtn = view.findViewById<FrameLayout>(R.id.btnSendToAnki)
        sendButton = AnkiSendButton(sendBtn)
        sendBtn.setOnClickListener {
            // The app and its deck as they are at this tap: what the card
            // goes to, whatever is chosen while it is being made.
            val deck = Prefs(ctx).ankiDeckTarget
            if (!deck.hasDeck) {
                Toast.makeText(ctx, ctx.getString(R.string.anki_no_deck_selected), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendButton?.setLoading(true)
            scope.launch { sendToAnki(ctx, host, deck) }
        }

        // Lazy translation fill — the blank-incoming-translation mirror of
        // the sheet host's, completing a deferred capture's pending when
        // one rides in.
        if (translation.isBlank() && original.isNotBlank()) {
            launchTranslationFill(original, pendingTranslation)
        }
        // Lazy words fill — the sheet host's mirror.
        if (fillWords) launchWordsFill(ctx, original)

        imeWatcher = ImeFocusWatcher(view, host).also { it.attach() }
        return view
    }

    /** Fetch [sentence]'s translation into the content through
     *  [resolveAnkiTranslation] — [pending] only for the launch sentence of
     *  a deferred capture. applyTranslation drops a result for a sentence
     *  the user has since edited. No-op once the page is destroyed. The
     *  sentence is translated within what the card's Original, as it reads
     *  now, was cut from ([SentenceScreenText.ofCardOriginal]). */
    private fun launchTranslationFill(
        sentence: String,
        pending: com.playtranslate.model.PendingTranslation?,
    ) {
        val scope = pageScope ?: return
        scope.launch {
            val outcome = resolveAnkiTranslation(
                pending, sentence, SentenceScreenText.ofCardOriginal(sentence, original, screenText),
            )
            contentView?.applyTranslation(sentence, outcome?.text)
        }
    }

    /** Fetch [sentence]'s words into the content — one payload, joined or
     *  started through the cache. The job replaces [wordsFillJob], so Save
     *  waits for the latest fill; an earlier one is left to finish, and
     *  applyWords, which guards on the visible original, drops its rows.
     *  No-op once the page is destroyed. */
    private fun launchWordsFill(ctx: Context, sentence: String) {
        val scope = pageScope ?: return
        wordsFillJob = scope.launch {
            val payload = LastSentenceCache.awaitOrStartWordLookups(ctx.applicationContext, sentence)
            contentView?.applyWords(sentence, payload.toWordEntries(), targetWord = null)
        }
    }

    private inner class ContentHost(
        private val host: WorkspaceHost,
    ) : SentenceAnkiContentView.Host {
        override val isAlive: Boolean get() = pageView != null

        override suspend fun awaitEnterSettled() = host.awaitEnterSettled()

        // The workspace's cursor is its own: put it where the control says.
        override fun onControlGone(next: View) = host.invalidateNav(prefer = next)

        override fun openAudioPicker(intent: Intent, onPicked: (AudioSelection) -> Unit) {
            host.push(
                AudioPickerPage(
                    AudioSourcePickerActivity.argsFrom(intent),
                    onReturned = { contentView?.onHostResumed() },
                    onPicked = onPicked,
                ),
            )
        }
        override fun openScreenshotCrop(state: AnkiScreenshotState) = host.push(ScreenshotCropPage(state))
    }

    private fun refreshDeckSubtitle(ctx: Context) {
        val sub = deckSubtitleView ?: return
        val deckName = Prefs(ctx).ankiDeckName.ifBlank { ctx.getString(R.string.anki_deck_row_empty) }
        sub.text = ctx.getString(R.string.anki_deck_label_format, deckName)
    }

    private suspend fun sendToAnki(ctx: Context, host: WorkspaceHost, deck: AnkiDeckTarget) {
        val content = contentView ?: run { sendButton?.setLoading(false); return }
        // Untrimmed game audio resolves here (the review nudge fires once);
        // false = the nudge held this Save — abort the send.
        if (!content.resolveGameAudioForSend()) {
            sendButton?.setLoading(false)
            return
        }
        // A card saved mid-fill used to ship without its words table.
        wordsFillJob?.join()
        // Nor without its starting crop: a Save tapped before the screenshot
        // has shown comes while the frame's search still runs.
        screenshot?.awaitStartingCrop()
        val input = content.getCardData().toSendInput(content.sentenceAudioEnabled)
        val result = ctx.sendSentenceCard(
            input, deck,
            oversizePrompt = { awaitOversizeConsent(ctx) { it.showInParent(host.modalLayer) } },
            notesPrompt = { awaitNotesDropConsent(ctx) { it.showInParent(host.modalLayer) } },
        )
        if (result is AnkiSendResult.NeedsMapping) {
            host.push(
                AnkiFieldMappingPage(
                    result.model.id, result.model.name, result.model.fieldNames,
                    CardMode.SENTENCE,
                ) { _, _ -> host.pop() },
            )
        }
        val shortfallRes = (result as? AnkiSendResult.Success)?.shortfallRes()
        applyAnkiSendResult(
            ctx, result,
            presentAlert = { it.showInParent(host.modalLayer) },
            onSuccess = {
                shortfallRes?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
                // The editor goes, and what it was opened from comes back.
                host.finish(this)
            },
            onRestore = { sendButton?.setLoading(false) },
        )
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? =
        pageView?.firstDescendant<NestedScrollView>()

    override fun onBack(): Boolean {
        val focused = (pageView?.findFocus() as? EditText) ?: return false
        focused.clearFocus()
        return true
    }

    override fun onDestroy() {
        imeWatcher?.detach()
        imeWatcher = null
        // Workspace teardown is always final — reclaim both media files.
        hostRef?.ctx?.let { screenshot?.release(it, final = true) }
        screenshot = null
        contentView?.release(deleteSnapshotFile = true)
        contentView = null
        sendButton = null
        deckSubtitleView = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
        hostRef = null
    }
}

// ── The Anki page ────────────────────────────────────────────────────────

/** The Anki Flashcards page over the game: [AnkiSettingsContent] as a
 *  workspace page. It is what an add-to-Anki action opens in an editor's
 *  place while the chosen Anki app is not ready ([showAnkiSetup]); once
 *  the app is, its Deck and Card Type rows push the editors' own picker
 *  pages. The app's permission, and RECORD_AUDIO for the audio switch,
 *  leave the window through the parked trampoline; Download leaves the
 *  game for a store or a release page, so it closes the workspace first,
 *  programmatically: a sheet that stepped aside for this page must not
 *  come back over the store. */
class AnkiSettingsPage : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var pageView: View? = null
    private var content: AnkiSettingsContent? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.settings_cell_anki)

    /** The Anki Flashcards page of the app ([AnkiSettingsActivity]), on
     *  the app's own stack of screens ([InAppStack]): both are
     *  [AnkiSettingsContent] over the saved settings, so the app's page
     *  shows what this one does. */
    override fun appScreen(ctx: Context, displayId: Int): (() -> Unit)? = {
        InAppStack.open(ctx, Intent(ctx.applicationContext, AnkiSettingsActivity::class.java))
    }

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        // The content a permission's answer goes back to: the one that
        // asked, for as long as an answer can come. Not [content], which
        // this page lets go of when it is destroyed, and the workspace can
        // be torn down under the system's prompt (a capture, a turn of the
        // display). The content knows it is gone: it still saves the app
        // that was allowed, or turns on the recording that was asked for,
        // and touches no view.
        lateinit var asking: AnkiSettingsContent
        val c = AnkiSettingsContent(
            ctx, scope,
            object : AnkiSettingsContent.Host {
                override fun present(alert: OverlayAlert.Builder) {
                    alert.showInParent(host.modalLayer)
                }

                // The pickers write the pick; the page follows [Prefs].
                override fun openDeckPicker() = host.push(AnkiDeckPickerPage { _, _ -> })

                // Settings doesn't know the send mode; SENTENCE is the
                // default for Basic-shape detection, as on the Activity.
                override fun openCardTypePicker() =
                    host.push(AnkiCardTypePickerPage(CardMode.SENTENCE) { _, _ -> })

                override fun openFieldMapping(model: AnkiManager.ModelInfo) = host.push(
                    AnkiFieldMappingPage(
                        model.id, model.name, model.fieldNames, CardMode.SENTENCE,
                    ) { _, _ -> host.pop() },
                )

                override fun requestPermission(permission: String) =
                    requestPermissionParked(host, permission) { granted ->
                        asking.onPermissionResult(permission, granted)
                    }

                override fun openLink(url: String) {
                    CaptureBackendResolver.activeOverlayUi?.dismissWorkspace()
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, url.toUri())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
        )
        asking = c
        content = c
        val view = pickerScroll(ctx, c.build(parent))
        pageView = view
        // No lifecycle brings a workspace page "back in front": this is
        // its one check of the saved deck and card type.
        c.refresh()
        return view
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = pageView as? ViewGroup

    override fun onDestroy() {
        content?.release()
        content = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
    }
}

// ── Picker pages ─────────────────────────────────────────────────────────

/** Deck list, pushed from an editor's Deck row. Pops itself on pick. */
class AnkiDeckPickerPage(
    private val onPicked: (deckId: Long, deckName: String) -> Unit,
) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var pageView: View? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.anki_deck_picker_title)

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val content = AnkiDeckPickerView(
            ctx, scope,
            isAlive = { pageView != null },
            onDeckSelected = { id, name ->
                onPicked(id, name)
                host.pop()
            },
        ).build(parent)
        return pickerScroll(ctx, content).also { pageView = it }
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = pageView as? ViewGroup

    override fun onDestroy() {
        pageScope?.cancel()
        pageScope = null
        pageView = null
    }
}

/** Card-type list, pushed from an editor's Card Type row. A direct commit
 *  (Default / basic-shape) pops back; a non-basic model pushes the
 *  field-mapping page, whose Save pops both. */
class AnkiCardTypePickerPage(
    private val mode: CardMode,
    private val onPicked: (modelId: Long, modelName: String) -> Unit,
) : WorkspacePage {

    private var pageScope: CoroutineScope? = null
    private var pageView: View? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.anki_card_type_pick_title)

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val content = AnkiCardTypePickerView(
            ctx, scope,
            isAlive = { pageView != null },
            onCardTypePicked = { id, name ->
                onPicked(id, name)
                host.pop()
            },
            openFieldMapping = { model ->
                host.push(
                    AnkiFieldMappingPage(model.id, model.name, model.fieldNames, mode) { id, name ->
                        onPicked(id, name)
                        host.pop()   // the mapping page
                        host.pop()   // this picker — back to the editor
                    },
                )
            },
        ).build(parent)
        return pickerScroll(ctx, content).also { pageView = it }
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = pageView as? ViewGroup

    override fun onDestroy() {
        pageScope?.cancel()
        pageScope = null
        pageView = null
    }
}

/** Per-field mapping editor with its Save footer. [onSaved] fires after
 *  the prefs commit; the PUSHER owns the pops (one for the NeedsMapping
 *  flow, two for the card-type flow). Back without Save commits nothing. */
class AnkiFieldMappingPage(
    private val modelId: Long,
    private val modelName: String,
    private val fieldNames: List<String>,
    private val mode: CardMode,
    private val onSaved: (modelId: Long, modelName: String) -> Unit,
) : WorkspacePage {

    private var pageView: View? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.anki_field_mapping_title, modelName)

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val density = ctx.resources.displayMetrics.density
        val mappingView = AnkiFieldMappingView(
            ctx, modelId, modelName, fieldNames, mode,
            openSourcePicker = { fieldName, current, onFieldPicked ->
                host.push(
                    AnkiContentSourcePage(fieldName, current) { picked ->
                        onFieldPicked(picked)
                        host.pop()
                    },
                )
            },
            onSaved = onSaved,
        )
        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
        }
        column.addView(
            pickerScroll(ctx, mappingView.build(column)),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        // Save footer — the mapping dialog's CTA chrome, code-built.
        column.addView(
            View(ctx).apply { setBackgroundColor(ctx.themeColor(R.attr.ptDivider)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (1 * density).toInt()),
        )
        val save = PtAccentButton(ctx, minHeightDp = 60).apply {
            label = ctx.getString(R.string.anki_field_mapping_save)
            setOnClickListener { mappingView.save() }
        }
        column.addView(
            save,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                leftMargin = (12 * density).toInt()
                rightMargin = (12 * density).toInt()
                topMargin = (8 * density).toInt()
                bottomMargin = (8 * density).toInt()
            },
        )
        pageView = column
        return column
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = pageView?.firstDescendant<ScrollView>()

    override fun onDestroy() {
        pageView = null
    }
}

/** Content-source list for a single field. Pops itself on pick via the
 *  caller's closure. */
class AnkiContentSourcePage(
    private val fieldName: String,
    private val current: ContentSource,
    private val onPicked: (ContentSource) -> Unit,
) : WorkspacePage {

    private var pageView: View? = null

    override fun title(ctx: Context): CharSequence =
        ctx.getString(R.string.anki_content_source_pick_title, fieldName)

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        val content = AnkiContentSourcePickerView(ctx, current, onPicked).build(parent)
        return pickerScroll(ctx, content).also { pageView = it }
    }

    override fun navActions(): List<NavAction> = collectWorkspaceNavActions(pageView)

    override fun scrollView(): ViewGroup? = pageView as? ViewGroup

    override fun onDestroy() {
        pageView = null
    }
}
