package com.playtranslate.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.playtranslate.CaptureService
import com.playtranslate.applyEdgeToEdge
import com.playtranslate.ask.AskSentence
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.ask.Explanation
import com.playtranslate.capture.CaptureBackendResolver
import com.playtranslate.OverlayMode
import com.playtranslate.Prefs
import com.playtranslate.RegionEntry
import com.playtranslate.R
import kotlinx.coroutines.launch

/**
 * Standalone activity that hosts [TranslationResultFragment] for showing
 * translation results when the main activity is not in the foreground
 * (single-screen mode or app backgrounded on dual-screen).
 *
 * When launched with [EXTRA_DRAG_WORD] (single-screen drag-flow lens
 * "Open" tap), the toolbar swaps the top Anki button for a Sentence/Word
 * pill toggle and a second container hosts an embedded [WordDetailBottomSheet]
 * for the looked-up word.
 */
class TranslationResultActivity :
    AppCompatActivity(),
    TranslationResultFragment.TranslationResultHost,
    SentenceContextProvider {

    private var captureService: CaptureService? = null

    /** Capture-overlay return wiring: when this screen was opened from the over-game
     *  capture panel, a user-initiated back (system back OR the toolbar button)
     *  signals the controller to re-show that panel. A programmatic finish (e.g.
     *  superseded by a newer detail launch via finishCurrentIfAny) does NOT signal,
     *  so the overlay never re-shows unexpectedly. */
    private val fromCaptureOverlay: Boolean by lazy {
        intent.getBooleanExtra(EXTRA_FROM_CAPTURE_OVERLAY, false)
    }
    private var captureReturnSignalled = false

    /** Edit-original overlay views (parity with MainActivity's edit
     *  overlay). The standalone result screen now supports editing the
     *  original text just like the in-app dual-screen path. */
    private lateinit var editOverlay: LinearLayout
    private lateinit var etEditOriginal: android.widget.EditText

    /** In-flight re-translate after an edit. Cancelled before launching a
     *  fresh one so a slow backend reply can't overwrite a newer edit.
     *  Unlike MainActivity, there's no live-capture pipeline here to also
     *  cancel it — this is a one-shot screen. */
    private var editTranslationJob: kotlinx.coroutines.Job? = null

    /** This page's capture: its session followed into [vm], the deferred
     *  translation and the OCR-tool switch ([CapturePageDriver]). The
     *  collector repeats over STARTED, so the session outlives STOP→START and
     *  the observer reattaches to whatever terminal state has been reached
     *  (no replay of any other capture's output). An edit abandons a
     *  still-running capture (it's translating the pre-edit source), so a
     *  late Done can't overwrite the edit and its Cancelled can't finish()
     *  us. A capture cancelled from outside (the user started live mode,
     *  replaced the capture, or the service is tearing down) leaves no
     *  useful terminal UI, so the page closes rather than staying stuck on
     *  "Translating…". */
    private val captureDriver by lazy {
        CapturePageDriver(
            vm, applicationContext, lifecycleScope,
            service = { captureService },
            collectWhileShown = { collect ->
                lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { collect() } }
            },
            pinnedScreenshotPath = { intent.getStringExtra(EXTRA_SCREENSHOT_PATH) },
            onSentencePending = { sentenceFlow.completeDeferred() },
            modeOverride = intent.getStringExtra(EXTRA_OVERLAY_MODE_OVERRIDE)
                ?.let { name -> OverlayMode.entries.firstOrNull { it.name == name } },
            onOriginalToRead = { resultFragment?.autoPlayOriginal(it) },
            onCancelled = { finish() },
        )
    }

    /** Tracks keyboard visibility so dismissing the IME commits the edit,
     *  matching MainActivity's commit-on-keyboard-hide behavior. */
    private var wasKeyboardVisible = false

    /** True once [onServiceConnected] has fired — gates reads of
     *  [captureService] for any caller that needs an active binder. */
    private var serviceConnected = false

    /** True once [bindService] returned true in [onCreate]. Separate
     *  from [serviceConnected] so [onDestroy] can unbind even when
     *  [finishCurrentIfAny] tears us down before the connection
     *  callback arrives — otherwise the ServiceConnection leaks and
     *  Android logs a "leaked ServiceConnection" warning. */
    private var serviceBindRequested = false

    /** Activity-scoped state mirror of the result/lookups pipeline.
     *  Filled by [TranslationResultFragment] as it produces results;
     *  read by [currentSentenceContext] to feed the embedded
     *  [WordDetailBottomSheet]'s Anki export on demand. Replaces the
     *  earlier push pipeline (`pushSentenceContextToWordTab`). */
    private val vm: TranslationResultViewModel by viewModels()

    /** Launch-time fallbacks for the embedded sheet's sentence context,
     *  used when the VM hasn't yet observed a settled result. Captured
     *  from the intent extras at [setupDragWordTabs] time. */
    private var intentSeededTranslation: String? = null
    private var intentSeededWordResults: Map<String, Triple<String, String, Int>>? = null

    /** The side of the Sentence/Word switcher that is showing; null outside
     *  the word tabs. Kept in the screen's saved state
     *  ([STATE_LOOKUP_VIEW]), so a screen built again comes back on it. */
    private var shownLookupView: LookupView? = null

    /** Whether the Ask answer the launch handed this screen
     *  ([EXTRA_ASK_ANSWER]) has been given to the model, which happens as
     *  its sentence is first put on show ([handleSentenceMode]). It is
     *  given once: that path runs again when the service connects again
     *  and on every screen built again, by when the answer is the user's
     *  to have put away or asked over, and the launch's must not come
     *  back in its place. Kept in the screen's saved state
     *  ([STATE_ASK_ANSWER_TAKEN]) and not read off "this is a first
     *  build": a screen built again before its service ever connected has
     *  shown no sentence yet, and still owes its model the answer. */
    private var askAnswerTaken = false

    /** The finished Ask answer the model held as this screen was built,
     *  with the sentence it is about; null with none (a first build, an
     *  answer put away, a question still out). A screen built again shows
     *  a status until its service connects, and a status ends whatever the
     *  Ask section holds, so the answer is held here over the status and
     *  goes back on show with the sentence ([handleSentenceMode]), which
     *  drops it here. Only beside the sentence it was asked about: the
     *  screen comes back on its launch's sentence, and an answer about an
     *  edit of it made here is no answer about that one. */
    private var heldAnswer: Pair<AskSentence, CarriedAnswer>? = null

    /** The sentence mode's translation: the shared deliberate-sentence flow
     *  over [vm]. A History row tap pins the attach to EXACTLY that row
     *  (pair-matched); a lookup attaches by key. The service binding is read
     *  per call — [onServiceReady] is the first caller, so the pre-bind
     *  window never reaches the backend. */
    private val sentenceFlow by lazy {
        SentenceTranslationFlow(
            applicationContext, vm, lifecycleScope,
            backend = { captureService?.sentenceTranslationBackend() },
            historyRow = intent.getLongExtra(EXTRA_HISTORY_ENTRY_ID, -1L)
                .takeIf { it >= 0 }
                ?.let { id ->
                    SentenceTranslationFlow.HistoryRow(
                        id,
                        intent.getStringExtra(EXTRA_HISTORY_SOURCE_LANG),
                        com.playtranslate.language.SourceLangId.fromCode(
                            intent.getStringExtra(EXTRA_HISTORY_SOURCE_LANG_ID),
                        ),
                        intent.getStringExtra(EXTRA_HISTORY_TARGET_LANG),
                    )
                },
        )
    }

    private val resultFragment: TranslationResultFragment?
        get() = supportFragmentManager.findFragmentById(R.id.resultFragmentContainer) as? TranslationResultFragment

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            // Always record the binding so [onDestroy]'s
            // unbindService can clean it up, even when we're skipping
            // the actual translation work below. If [finishCurrentIfAny]
            // finished us while the bind was in flight, kicking off a
            // translation cycle on the corpse would burn a capture slot
            // and surface a result no one would see.
            captureService = (binder as CaptureService.LocalBinder).getService()
            serviceConnected = true
            if (isFinishing || isDestroyed) return
            onServiceReady()
        }
        override fun onServiceDisconnected(name: ComponentName) {
            serviceConnected = false
            captureService = null
        }
    }

    /** True when this activity was launched from the drag-flow lens "Open"
     *  tap with a specific word context — drives the Sentence/Word pill
     *  toggle in the toolbar. */
    private val isDragWordMode: Boolean
        get() = intent.hasExtra(EXTRA_DRAG_WORD)

    // ── TranslationResultHost ─────────────────────────────────────────────

    override fun getCaptureService(): CaptureService? = captureService

    /** Pre-bind window (this activity fully recreates on rotation): with no
     *  service yet the pending is kept, and the Ready re-render after
     *  onServiceReady retries. */
    override fun completeDeferredTranslation() = captureDriver.completeDeferred()

    override fun onWordTapped(
        word: String,
        reading: String?,
        surface: String?,
        screenshotPath: String?,
        sentenceOriginal: String?,
        sentenceTranslation: String?,
        wordResults: Map<String, Triple<String, String, Int>>,
        lookupForm: String,
        lookupReading: String?,
        explanation: Explanation?,
    ) {
        WordDetailBottomSheet.newInstance(
            word,
            reading = reading,
            surface = surface,
            screenshotPath = screenshotPath,
            sentenceOriginal = sentenceOriginal,
            // The result on show's, when the sentence passed is its own
            // (this activity's live context answers first all the same:
            // [currentSentenceContext]).
            sentenceScreenText = (vm.result.value as? ResultState.Ready)
                ?.result?.takeIf { it.originalText == sentenceOriginal }?.screenText,
            sentenceTranslation = sentenceTranslation,
            sentenceWordResults = wordResults,
            lookupForm = lookupForm,
            lookupReading = lookupReading,
            explanation = explanation,
        ).show(supportFragmentManager, WordDetailBottomSheet.TAG)
    }

    override fun onInteraction() {
        // No-op — no live mode here
    }

    override fun onEditOriginalRequested() {
        showEditOverlay()
    }

    override fun onReOcrRequested(deviceOnly: Boolean) = captureDriver.reOcr(deviceOnly)

    /** No live mode here — the pinned frame is the only thing a switch can act on. */
    override fun canReOcr(): Boolean = captureDriver.reOcrTarget() != null

    override fun onChangeLanguageRequested(isSource: Boolean) {
        // Changing a language ends this standalone result (we deliberately don't re-run
        // it). Open the language picker (the same flow as Settings) and finish; on return
        // the user re-captures to see it in the new language. Null the process-global
        // delegate so a stale Settings callback can't fire on our selection.
        LanguageSetupActivity.selectionDelegate = null
        LanguageSetupActivity.launch(
            this,
            if (isSource) LanguageSetupActivity.MODE_SOURCE else LanguageSetupActivity.MODE_TARGET,
        )
        finish()
    }

    override fun onUserScrolled() {
        // No-op — no live mode in this activity.
    }

    // Launched outside the app (single-screen, or backgrounded dual-screen):
    // there's no persistent in-app session to clear, so hide the Clear action.
    override fun showsClearAction(): Boolean = false

    // "Show on screen" is the dual-screen MainActivity host's affordance; this
    // standalone activity covers the screen the game is on, so painting boxes
    // behind itself is meaningless. This host's VM writes also never carry
    // [OnScreenBoxes], so the toggle stays GONE by both gates.
    override fun supportsShowOnScreen(): Boolean = false
    override fun isResultBoxesShownOnScreen(): Boolean = false
    override fun showResultBoxesOnScreen(boxes: OnScreenBoxes) {}
    override fun updateResultBoxesOnScreen(boxes: OnScreenBoxes) {}
    override fun hideResultBoxesOnScreen() {}
    override fun captureModeOnScreen(): com.playtranslate.OverlayMode? = null
    override fun liveShowOnScreenState(): Boolean? = null
    override fun isLiveModeRunning() = false
    override fun setLiveShowOnScreen(on: Boolean) {}

    // ── SentenceContextProvider ───────────────────────────────────────────

    /** Embedded [WordDetailBottomSheet] reads this at Anki-button tap
     *  time. Prefer the VM's settled values; fall back to launch-time
     *  intent extras during the loading window so a fast Anki tap still
     *  carries the prefetched sentence-word context. The answer the
     *  opener's row held about the opened word is one of the launch
     *  sentence's values ([launchSentenceContext]): the model keeps it
     *  only while the sentence is still that one, so after an edit of the
     *  sentence the word's card starts with no note. */
    override fun currentSentenceContext(): SentenceContext =
        // VM first, launch-time extras second (symmetric across the text
        // fields — see TranslationResultViewModel.sentenceContext).
        vm.sentenceContext(launchSentenceContext(intent, intentSeededTranslation, intentSeededWordResults))

    // ── Lifecycle ─────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        applyTheme()
        applyEdgeToEdge(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_translation_result)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(sys.left, sys.top, sys.right, maxOf(sys.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }

        // Register before any other onCreate work so [finishCurrentIfAny]
        // can reach this instance. Not a screen on the app's own stack:
        // the user comes back to that one, so a later launch does not
        // finish it ([InAppStack.holds]).
        if (!InAppStack.holds(intent)) tracker.bind(this)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            signalCaptureOverlayReturnIfNeeded()
            finish()
        }
        // Optional toolbar title (History entries pass their date/time).
        intent.getStringExtra(EXTRA_TOOLBAR_TITLE)?.takeIf { it.isNotEmpty() }?.let { title ->
            findViewById<TextView>(R.id.tvResultToolbarTitle).apply {
                text = title
                isVisible = true
            }
        }
        // A user-initiated system back also counts as "returning" to the overlay.
        // Registered before any fragment's callback, so it's lowest priority — an
        // internal back (e.g. the word↔sentence toggle) is consumed first and this
        // fires only on the back that would finish the screen.
        if (fromCaptureOverlay) {
            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    signalCaptureOverlayReturnIfNeeded()
                    finish()
                }
            })
        }

        editOverlay = findViewById(R.id.editOverlay)
        etEditOriginal = findViewById(R.id.etEditOriginal)
        setupEditOverlay()

        if (isDragWordMode) setupDragWordTabs(savedInstanceState)
        askAnswerTaken = savedInstanceState?.getBoolean(STATE_ASK_ANSWER_TAKEN) == true
        // Before the status below, which ends it.
        heldAnswer = vm.ask.sentence?.let { about -> vm.ask.carried()?.let { about to it } }

        val hasSentence = intent.hasExtra(EXTRA_SENTENCE_TEXT)
        vm.showStatus(getString(
            if (hasSentence) R.string.status_translating else R.string.status_capturing
        ))

        // Start and bind CaptureService
        val svcIntent = Intent(this, CaptureService::class.java)
        ContextCompat.startForegroundService(this, svcIntent)
        serviceBindRequested = bindService(svcIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        shownLookupView?.let { outState.putString(STATE_LOOKUP_VIEW, it.name) }
        outState.putBoolean(STATE_ASK_ANSWER_TAKEN, askAnswerTaken)
    }

    /** Signals the capture overlay's controller to re-show on a user-initiated
     *  return. Idempotent — the toolbar back and a system back can't double-fire it. */
    private fun signalCaptureOverlayReturnIfNeeded() {
        if (!fromCaptureOverlay || captureReturnSignalled) return
        captureReturnSignalled = true
        val displayId = intent.getIntExtra(EXTRA_TARGET_DISPLAY_ID, -1)
        if (displayId >= 0) {
            CaptureBackendResolver.activeOverlayUi?.onCaptureDetailBackPressed(displayId)
        }
    }

    override fun onDestroy() {
        // Service event subscriptions are scoped to lifecycleScope, so
        // they're cancelled automatically when the activity is destroyed.
        // No callback nulling — the service no longer exposes mutable
        // callback slots that one activity could clobber for another.
        // Unbind whenever the bind was *requested*, not whenever it
        // completed. A rapid replace-and-finish via [finishCurrentIfAny]
        // can destroy us before onServiceConnected fires; gating on
        // serviceConnected would leak the ServiceConnection in that
        // window.
        if (serviceBindRequested) {
            unbindService(serviceConnection)
            serviceBindRequested = false
        }
        tracker.unbind(this)
        super.onDestroy()
    }

    /** Drag-flow Sentence/Word tab UI: shows a centered pill toggle in
     *  the toolbar, mounts the embedded word detail fragment, and wires
     *  segment selection to container visibility. Called from [onCreate]
     *  only when [isDragWordMode] is true. */
    private fun setupDragWordTabs(savedInstanceState: Bundle?) {
        val word = intent.getStringExtra(EXTRA_DRAG_WORD) ?: return
        val reading = intent.getStringExtra(EXTRA_DRAG_READING)
        val surface = intent.getStringExtra(EXTRA_DRAG_SURFACE)
        // Absent on a launch from before the key existed; the sheet then
        // resolves under the display, as it does for any opener with no key.
        val lookupForm = intent.getStringExtra(EXTRA_DRAG_LOOKUP_FORM)
        val lookupReading = intent.getStringExtra(EXTRA_DRAG_LOOKUP_READING)
        val screenshotPath = intent.getStringExtra(EXTRA_SCREENSHOT_PATH)
        // Capture launch-time fallbacks for [currentSentenceContext]. The
        // VM is initially Idle and populates only as the fragment's
        // pipeline produces results — until then, a fast Anki tap on the
        // embedded sheet would otherwise see no sentence context. Intent
        // extras are launch-scoped, so nothing else in the process can
        // overwrite them after this point.
        intentSeededTranslation = intent.getStringExtra(EXTRA_DRAG_SENTENCE_TRANSLATION)
            ?.takeIf { it.isNotEmpty() }
        intentSeededWordResults =
            intent.getStringArrayExtra(EXTRA_DRAG_SENTENCE_WORDS)?.let { words ->
                val readings = intent.getStringArrayExtra(EXTRA_DRAG_SENTENCE_READINGS)
                    ?: emptyArray()
                val meanings = intent.getStringArrayExtra(EXTRA_DRAG_SENTENCE_MEANINGS)
                    ?: emptyArray()
                val freqScores = intent.getIntArrayExtra(EXTRA_DRAG_SENTENCE_FREQ_SCORES)
                    ?: IntArray(0)
                words.mapIndexed { i, w ->
                    w to Triple(
                        readings.getOrElse(i) { "" },
                        meanings.getOrElse(i) { "" },
                        freqScores.getOrElse(i) { 0 },
                    )
                }.toMap()
            }

        val sentenceContainer = findViewById<View>(R.id.resultFragmentContainer)
        val wordContainer = findViewById<FrameLayout>(R.id.wordDetailContainer)

        // The Anki editors' pill in the toolbar's centre slot, seeded from the
        // persisted last choice (first-ever default: the word — the user
        // tapped a specific word in the lens to get here) and writing every
        // tap back; the floating workspace's lookup page shares the pref.
        val prefs = Prefs(this)
        fun show(view: LookupView) {
            shownLookupView = view
            val showSentence = view == LookupView.SENTENCE
            sentenceContainer.visibility = if (showSentence) View.VISIBLE else View.GONE
            wordContainer.visibility = if (showSentence) View.GONE else View.VISIBLE
        }
        val initial = initialLookupView(
            requested = intent.getStringExtra(EXTRA_DRAG_INITIAL_VIEW),
            shown = savedInstanceState?.getString(STATE_LOOKUP_VIEW),
            saved = prefs.lookupPreferredView,
        )
        show(initial)
        buildAnkiModeToggle(
            container = findViewById(R.id.segmentedTabContainer),
            leftLabel = getString(R.string.anki_mode_sentence),
            rightLabel = word,
            leftActive = initial == LookupView.SENTENCE,
        ) { leftSelected ->
            val view = if (leftSelected) LookupView.SENTENCE else LookupView.WORD
            prefs.lookupPreferredView = view
            show(view)
        }

        // Mount the embedded word detail fragment once. Sentence context
        // (original / translation / wordResults, and the opener's answer
        // about the word) is supplied by this activity via
        // [SentenceContextProvider] at Anki-tap time, so those args are
        // intentionally omitted — the embedded sheet queries
        // [currentSentenceContext] which prefers VM state and falls back
        // to launch-time intent extras. On config change,
        // FragmentManager restores it automatically — guard the add()
        // so we don't double-add.
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .add(
                    R.id.wordDetailContainer,
                    WordDetailBottomSheet.newInstance(
                        word = word,
                        reading = reading,
                        surface = surface,
                        screenshotPath = screenshotPath,
                        embedded = true,
                        lookupForm = lookupForm,
                        lookupReading = lookupReading,
                    ),
                    TAG_EMBEDDED_WORD_DETAIL,
                )
                .commit()
        }
    }

    private fun onServiceReady() {
        val svc = captureService ?: return
        val prefs = Prefs(this)

        // Sentence mode: text passed directly from drag-to-lookup popup
        val sentenceText = intent.getStringExtra(EXTRA_SENTENCE_TEXT)
        if (sentenceText != null) {
            handleSentenceMode(sentenceText)
            return
        }

        // Region capture mode
        val topFrac    = intent.getFloatExtra(EXTRA_TOP_FRAC, 0f)
        val bottomFrac = intent.getFloatExtra(EXTRA_BOTTOM_FRAC, 1f)
        val leftFrac   = intent.getFloatExtra(EXTRA_LEFT_FRAC, 0f)
        val rightFrac  = intent.getFloatExtra(EXTRA_RIGHT_FRAC, 1f)

        // Route everything (override target, screenshot OCR, status-bar /
        // icon-blackout sizing) to the display the drag originated on.
        // Falling back to primaryGameDisplayId() would land on the first
        // selected display, which on multi-display setups is not the
        // display the pre-captured bitmap actually came from.
        val targetDisplayId = intent.getIntExtra(EXTRA_TARGET_DISPLAY_ID, -1)
            .takeIf { it != -1 } ?: svc.primaryGameDisplayId()

        // Apply the drawn region as a runtime override on the originating
        // display so this one-shot uses the user's chosen frame, then
        // re-configure with the persisted display selection. configureSaved
        // no longer takes a region — region is per-display from Prefs +
        // overrides. Pass the originating display as primaryDisplayId so
        // lastInteractedDisplayId tracks the user's actual drag target.
        svc.configureSaved(
            displayIds = prefs.captureDisplayIds,
            primaryDisplayId = targetDisplayId,
        )
        svc.configureOverride(
            targetDisplayId,
            // Unnamed: RegionEntry.displayName resolves the empty label to the
            // generic "Capture region".
            RegionEntry("", topFrac, bottomFrac, leftFrac, rightFrac),
        )

        // Start the one-shot capture and observe its session state.
        // Each session has its own StateFlow scoped to this cycle, so a
        // prior capture's output can never leak in here. Pre-captured
        // screenshot path (single-screen: shot taken before this
        // activity appeared so it shows the game) processes directly;
        // dual-screen path captures fresh.
        val screenshotPath = intent.getStringExtra(EXTRA_SCREENSHOT_PATH)
        val session = if (screenshotPath != null) {
            val bitmap = BitmapFactory.decodeFile(screenshotPath)
            // The capturing side sends the frame's geometry fact alongside
            // the path; senders without it (shared-in images) default to
            // full-display, the safe legacy assumption.
            if (bitmap != null) svc.processScreenshot(
                com.playtranslate.capture.CapturedFrame(
                    bitmap,
                    includesSystemUi = intent.getBooleanExtra(
                        EXTRA_SCREENSHOT_INCLUDES_SYSTEM_UI, true,
                    ),
                    // The pre-shot is a clean capture (our windows blanked
                    // pre-grab), and shared-in images carry no icon either.
                    includesOwnOverlays = false,
                ),
                targetDisplayId,
                // This page paints no boxes on its own (dual-screen
                // show-on-screen is an explicit tap, routed through the
                // deferred-completion funnel), so a hidden translation
                // section can always defer the backend call.
                allowDeferTranslation = true,
            )
            else svc.captureOnce(targetDisplayId, allowDeferTranslation = true)
        } else {
            svc.captureOnce(targetDisplayId, allowDeferTranslation = true)
        }

        captureDriver.follow(session)
    }

    private fun handleSentenceMode(sentenceText: String) {
        val screenshotPath = intent.getStringExtra(EXTRA_SCREENSHOT_PATH)
        // Drag flow already produced this translation in the lens: bind it
        // directly (no redundant backend call, no "Translating…" flash).
        val cached = intent.getStringExtra(EXTRA_DRAG_SENTENCE_TRANSLATION)
            ?.takeIf { it.isNotEmpty() }
            ?.let { text ->
                SentenceTranslationFlow.Cached(
                    text,
                    intent.getStringExtra(EXTRA_DRAG_SENTENCE_TRANSLATION_SOURCE)?.takeIf { it.isNotEmpty() },
                )
            }
        // The Ask answer that goes on show with the sentence: the opener's
        // the first time, and on a screen built again the one its model
        // held, where that is about this sentence.
        val asked = if (!askAnswerTaken) {
            intent.extras?.getAskAnswer(EXTRA_ASK_ANSWER)
        } else {
            heldAnswer?.takeIf { it.first == askSentence(sentenceText, Prefs(this).langContext()) }?.second
        }
        askAnswerTaken = true
        heldAnswer = null
        sentenceFlow.show(
            sentenceText, screenshotPath, intent.getStringExtra(EXTRA_SENTENCE_SCREEN_TEXT), cached, asked,
        )
    }

    private fun applyTheme() {
        com.playtranslate.applyTheme(this)
    }

    // ── Edit original overlay (parity with MainActivity) ──────────────────

    /** Prefer the fragment's on-screen text (preserves OCR line breaks)
     *  and fall back to the VM's settled result. Bails if neither is
     *  available — nothing to edit yet. */
    private fun showEditOverlay() {
        val displayed = resultFragment?.getDisplayedOriginalText()?.takeIf { it.isNotBlank() }
        val currentText = displayed
            ?: (vm.result.value as? ResultState.Ready)?.result?.originalText
            ?: return
        etEditOriginal.setText(currentText)
        etEditOriginal.setSelection(currentText.length)
        editOverlay.visibility = View.VISIBLE
        etEditOriginal.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(etEditOriginal, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun commitEdit() {
        if (editOverlay.visibility != View.VISIBLE) return
        editOverlay.visibility = View.GONE
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(etEditOriginal.windowToken, 0)
        val newText = etEditOriginal.text?.toString()?.trim() ?: return
        if (newText.isBlank()) return

        vm.updateOriginalText(newText, applicationContext)

        // The edit supersedes the in-flight capture (it's translating the OLD
        // source) — stop collecting + cancel it so a late Done can't overwrite the
        // edit and its Cancelled doesn't finish() us.
        captureDriver.abandon()

        editTranslationJob?.cancel()
        editTranslationJob = lifecycleScope.launch {
            try {
                // Route through the service so edit re-translations pick up the
                // current language pair via translateOnce's self-heal and inherit
                // the full backend waterfall (mirrors MainActivity.commitEdit).
                val svc = captureService
                if (svc == null) {
                    vm.updateTranslation("—", appCtx = applicationContext)
                    return@launch
                }
                val groupTranslation = svc.translateOnce(newText)
                vm.updateTranslation(groupTranslation.text, groupTranslation.backendDisplayName, applicationContext)
            } catch (_: Exception) {
                vm.updateTranslation("—", appCtx = applicationContext)
            }
        }
    }

    private fun setupEditOverlay() {
        etEditOriginal.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                commitEdit()
                true
            } else false
        }

        window.decorView.viewTreeObserver.addOnGlobalLayoutListener {
            val rect = android.graphics.Rect()
            window.decorView.getWindowVisibleDisplayFrame(rect)
            val screenHeight = window.decorView.height
            val keyboardVisible = (screenHeight - rect.bottom) > screenHeight * 0.15f
            if (wasKeyboardVisible && !keyboardVisible && editOverlay.isVisible) {
                commitEdit()
            }
            wasKeyboardVisible = keyboardVisible
        }
    }


    companion object {
        /** See [CurrentActivityTracker]. [DragLookupController.openSentenceInApp]
         *  calls [finishCurrentIfAny] before launching a new instance so
         *  MULTIPLE_TASK doesn't leave the old one orphaned in a hidden task. */
        private val tracker = CurrentActivityTracker<TranslationResultActivity>()
        fun finishCurrentIfAny() = tracker.finishCurrent()

        const val EXTRA_TOP_FRAC = "extra_top_frac"
        const val EXTRA_BOTTOM_FRAC = "extra_bottom_frac"
        const val EXTRA_LEFT_FRAC = "extra_left_frac"
        const val EXTRA_RIGHT_FRAC = "extra_right_frac"
        const val EXTRA_SCREENSHOT_PATH = "extra_screenshot_path"

            /** Geometry fact for [EXTRA_SCREENSHOT_PATH]'s frame — whether it
             *  contains system UI (drives the status-bar crop). Absent = true:
             *  legacy/full-display, the safe default for shared-in images. */
            const val EXTRA_SCREENSHOT_INCLUDES_SYSTEM_UI = "screenshot_includes_system_ui"
        const val EXTRA_SENTENCE_TEXT = "extra_sentence_text"
        /** The screen text [EXTRA_SENTENCE_TEXT] was cut from
         *  ([com.playtranslate.translation.SentenceScreenText]): what the
         *  sentence is translated within, here and on a card made from
         *  here. Written by the lens's open ([SentenceDetailOpener]);
         *  absent for a History row and for a sentence that was all its
         *  screen held. */
        const val EXTRA_SENTENCE_SCREEN_TEXT = "extra_sentence_screen_text"
        /** Display the drag originated on. Routes the override + screenshot
         *  processing back to the same display the icon (and pre-captured
         *  bitmap) live on, instead of the multi-display "primary" which
         *  could be a different screen. */
        const val EXTRA_TARGET_DISPLAY_ID = "extra_target_display_id"
        /** The mode the capture this page is opened for asked for itself
         *  (an [OverlayMode] name: tap-to-lookup's Definitions), sent when
         *  that capture was meant for the sheet over the game and no sheet
         *  could go up (OverlayUiController's launchResultActivity). The
         *  page shows it as any capture; its original is neither read
         *  aloud nor copied by itself ([CapturePageDriver]). */
        const val EXTRA_OVERLAY_MODE_OVERRIDE = "extra_overlay_mode_override"
        /** Set by the capture overlay's open-detail launch so this screen can
         *  signal a return (back / toolbar-back) to re-show the overlay. */
        const val EXTRA_FROM_CAPTURE_OVERLAY = "extra_from_capture_overlay"
        /** Drag-flow lens "Open" tap: the looked-up word from the magnifier
         *  becomes the right segment label of the Sentence/Word pill toggle
         *  in the toolbar. When absent, the activity stays in plain
         *  region-capture mode (no pill, top Anki button stays). */
        const val EXTRA_DRAG_WORD = "extra_drag_word"
        const val EXTRA_DRAG_READING = "extra_drag_reading"
        /** The text the lens's word was found as, for the embedded word
         *  page's conjugation line; absent when the lens had only a lemma. */
        const val EXTRA_DRAG_SURFACE = "extra_drag_surface"
        /** What the lens's explain question about its word brought, for the
         *  embedded word page, which shows it under the word's definitions
         *  and starts its Anki card's note with its text; absent with no
         *  answer. Written with who gave it and whether it was cut
         *  ([putExplanation]). Read into the launch sentence's context
         *  ([launchSentenceContext]), never handed to the page by itself. */
        const val EXTRA_DRAG_EXPLANATION = "extra_drag_explanation"

        /**
         * The sentence a launch [intent] opens this screen with, as a
         * context: its text ([EXTRA_SENTENCE_TEXT]), the screen text it was
         * cut from ([EXTRA_SENTENCE_SCREEN_TEXT]), the [translation] and
         * [wordResults] the launch seeded, and the answer the opener's row
         * held about the launch word ([EXTRA_DRAG_EXPLANATION]), under
         * that word as the embedded page names its own ([pageCardTarget],
         * from the three extras the page is opened with). What stands
         * under the model's live values ([currentSentenceContext]). An
         * answer with no key beside it is none: one is written only with
         * its word's key.
         */
        internal fun launchSentenceContext(
            intent: Intent,
            translation: String?,
            wordResults: Map<String, Triple<String, String, Int>>?,
        ): SentenceContext {
            val launch = SentenceContext(
                original = intent.getStringExtra(EXTRA_SENTENCE_TEXT),
                translation = translation,
                wordResults = wordResults,
                screenText = intent.getStringExtra(EXTRA_SENTENCE_SCREEN_TEXT),
            )
            val lookupForm = intent.getStringExtra(EXTRA_DRAG_LOOKUP_FORM) ?: return launch
            return launch.explaining(
                pageCardTarget(
                    intent.getStringExtra(EXTRA_DRAG_SURFACE), lookupForm,
                    intent.getStringExtra(EXTRA_DRAG_LOOKUP_READING),
                ),
                intent.extras?.getExplanation(EXTRA_DRAG_EXPLANATION),
            )
        }
        /** The key the embedded word page resolves its entry with
         *  ([WordDetailBinder.Args.lookupForm]); written with
         *  [EXTRA_DRAG_WORD], which is its display. */
        const val EXTRA_DRAG_LOOKUP_FORM = "extra_drag_lookup_form"
        /** The reading that narrowed [EXTRA_DRAG_LOOKUP_FORM]'s lookup
         *  ([WordDetailBinder.Args.lookupReading]); absent when none. */
        const val EXTRA_DRAG_LOOKUP_READING = "extra_drag_lookup_reading"
        /** The side of the Sentence/Word switcher this launch opens on, a
         *  [LookupView] name: written where the opener was showing one side
         *  alone (a word's page of the floating workspace, opened in the
         *  app, asks for the word). Absent, the screen opens on the saved
         *  side ([initialLookupView]). */
        const val EXTRA_DRAG_INITIAL_VIEW = "extra_drag_initial_view"

        /** Saved state: the [LookupView] name of the side that was showing
         *  ([shownLookupView]). */
        private const val STATE_LOOKUP_VIEW = "state_lookup_view"

        /**
         * The side of the Sentence/Word switcher to show first.
         * [shown] is the side the screen was showing when it was put away
         * ([STATE_LOOKUP_VIEW]): a screen built again (a rotation, or the
         * system bringing it back) comes back on that side, whether the
         * launch or a tap put it there. The saved preference does not
         * decide this: a screen opened on the word's side while the
         * preference says Sentence would turn to Sentence on a rotation.
         * With none, a fresh launch, [requested]
         * ([EXTRA_DRAG_INITIAL_VIEW]) decides, and with neither [saved],
         * the preference every tap on the switcher writes. A name that is
         * no [LookupView] is as none.
         */
        internal fun initialLookupView(requested: String?, shown: String?, saved: LookupView): LookupView {
            fun named(name: String?) = LookupView.entries.firstOrNull { it.name == name }
            return named(shown) ?: named(requested) ?: saved
        }

        /** The finished answer the opener's Ask section held about the
         *  launch's sentence ([putAskAnswer]), which this screen's own Ask
         *  section shows in its place: written by a page opened in the app,
         *  which closes as it opens this screen
         *  ([SentenceDetailLaunch.askAnswer]). Given to the model once
         *  ([askAnswerTaken]); a screen built again brings back the answer
         *  its model held, not this one ([heldAnswer]). */
        const val EXTRA_ASK_ANSWER = "extra_ask_answer"

        /** Saved state: whether the launch's Ask answer was given to the
         *  model ([askAnswerTaken]). A screen brought back after the app
         *  was ended has a new model and this still true, so it comes back
         *  with no answer, as one asked on this screen is gone then too. */
        private const val STATE_ASK_ANSWER_TAKEN = "state_ask_answer_taken"
        const val EXTRA_DRAG_SENTENCE_TRANSLATION = "extra_drag_sentence_translation"
        /** Display name of the backend that produced [EXTRA_DRAG_SENTENCE_TRANSLATION]
         *  in the lens. Surfaces as "Translated by …" below the cached translation
         *  in the sentence tab so the cached path matches the regular translate
         *  path's bottom label. Null when the source wasn't captured at lens time. */
        const val EXTRA_DRAG_SENTENCE_TRANSLATION_SOURCE = "extra_drag_sentence_translation_source"

        /** Optional toolbar title (centered) — History entry launches pass
         *  the entry's date/time. Absent for every other launch path. */
        const val EXTRA_TOOLBAR_TITLE = "extra_toolbar_title"

        /** History-tap identity: the tapped row's id plus its STORED
         *  language pair, so a late translation attaches to exactly that
         *  row and only under a matching pair (see handleSentenceMode). */
        const val EXTRA_HISTORY_ENTRY_ID = "extra_history_entry_id"
        const val EXTRA_HISTORY_SOURCE_LANG = "extra_history_source_lang"
        /** The row's exact source language ([SourceLangId.code]); absent for a
         *  row stored before History schema v2. */
        const val EXTRA_HISTORY_SOURCE_LANG_ID = "extra_history_source_lang_id"
        const val EXTRA_HISTORY_TARGET_LANG = "extra_history_target_lang"
        /** The tapped row's at_ms (epoch): the sentence's capture moment,
         *  passed on to the Anki flow as its game-audio ring anchor — the
         *  result object this page constructs is stamped at page-open, which
         *  says nothing about when the ROW's line was heard. */
        const val EXTRA_HISTORY_AT_MS = "extra_history_at_ms"
        /** Sentence's tokenized word lookups, serialized as four parallel
         *  arrays (mirrors [WordDetailBottomSheet]'s args bundle layout).
         *  Captured by the drag controller at lens-dismiss time so the
         *  Word tab's Anki export carries the full sentence-word context
         *  without depending on the process-global [LastSentenceCache],
         *  which live mode can stomp during the dismiss → onCreate gap. */
        const val EXTRA_DRAG_SENTENCE_WORDS = "extra_drag_sentence_words"
        const val EXTRA_DRAG_SENTENCE_READINGS = "extra_drag_sentence_readings"
        const val EXTRA_DRAG_SENTENCE_MEANINGS = "extra_drag_sentence_meanings"
        const val EXTRA_DRAG_SENTENCE_FREQ_SCORES = "extra_drag_sentence_freq_scores"

        private const val TAG_EMBEDDED_WORD_DETAIL = "WordDetail.embedded"
    }
}
