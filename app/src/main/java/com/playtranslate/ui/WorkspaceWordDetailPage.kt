package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isGone
import androidx.core.widget.NestedScrollView
import com.playtranslate.AnkiManager
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.R
import com.playtranslate.capture.CaptureBackendResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The word-detail page as a floating-workspace page — the over-game
 * presentation of [WordDetailBinder], so the lens's "open detail" tap no
 * longer leaves the game for [TranslationResultActivity]. Deliberately the
 * WORD page only, not the full sentence screen: the sentence is already on
 * screen in the surface the tap came from (the capture sheet / the lens
 * body), and the sentence context still travels for the Anki card via
 * [sentenceContext].
 *
 * Words and Other matches taps PUSH another instance ([nested]) on this
 * page's sentence — the nested detail becomes a real back stack (the
 * DialogFragment host stacks child fragments instead). A card's editor
 * is pushed in-window ([AnkiEditorPage]), and so is the Anki page while
 * the chosen Anki app is not ready; only a one-tap send that finds its
 * card type unmapped leaves for the review Activity — the workspace
 * dismisses first (programmatically, so no capture sheet that stepped aside
 * for it comes back underneath the launched activity).
 */
class WorkspaceWordDetailPage(
    private val word: String,
    private val reading: String? = null,
    /** The text [word] was found as, for the header's conjugation line
     *  ([WordDetailBinder.Args.surface]); null when the opener has only the
     *  lemma. */
    private val surface: String? = null,
    /** The key the page resolves its entry with
     *  ([WordDetailBinder.Args.lookupForm]); [word] when the opener has no
     *  key of its own. */
    private val lookupForm: String = word,
    /** The reading that narrowed [lookupForm]'s lookup
     *  ([WordDetailBinder.Args.lookupReading]); [reading] when the opener
     *  has no key of its own. */
    private val lookupReading: String? = reading,
    internal val screenshotPath: String? = null,
    /** Game-audio ring anchor for the Anki flow (the capture moment); null
     *  when the launching surface has no capture (drag flow). */
    internal val audioAnchorMs: Long? = null,
    /** Sentence-context snapshot from the launching surface — taken at open
     *  time, which is correct over the game: the capture is frozen. What
     *  the opener's explain question about [word] brought rides in it,
     *  under the word ([SentenceContext.explanations]). */
    internal val sentenceContext: () -> SentenceContext? = { null },
) : WorkspacePage {

    /** The page a Words or Other matches cell opens: a word found inside
     *  this page's word, so in the same sentence, carrying this page's
     *  sentence (its provider, live where this page's is), screenshot and
     *  audio anchor for its Anki card. An explanation in that sentence's
     *  context is under this page's word, so the opened page's card,
     *  which is for another, finds none. */
    internal fun nested(
        word: String,
        reading: String?,
        surface: String?,
        lookupForm: String,
        lookupReading: String?,
    ): WorkspaceWordDetailPage = WorkspaceWordDetailPage(
        word, reading, surface, lookupForm, lookupReading,
        screenshotPath = screenshotPath,
        audioAnchorMs = audioAnchorMs,
        sentenceContext = sentenceContext,
    )

    private var pageScope: CoroutineScope? = null
    private var binder: WordDetailBinder? = null
    private var pageView: View? = null
    private var hostRef: WorkspaceHost? = null

    /** The workspace header must not duplicate the in-content headword —
     *  the in-app dialog's toolbar is likewise empty until the headword
     *  shrinks into it on scroll. The header title appears only once the
     *  headword has scrolled out of view. */
    private var titleRevealed = false

    override fun title(ctx: Context): CharSequence = if (titleRevealed) word else ""

    /** The results screen on this page's word in its sentence
     *  ([TranslationResultActivity], which shows a word beside its
     *  sentence under a Sentence/word switcher), on the app's own stack of
     *  screens ([InAppStack]) and opened on the word: this page shows the
     *  word alone, whatever side the switcher was last left on. None for a word with no sentence (a dictionary word, reached by
     *  a link in a definition): no screen of the app shows a word by
     *  itself. The sentence's translation and words go where the sentence
     *  cache still holds them, and the answer about this word that the
     *  page's sentence holds, and the Ask section's answer about the
     *  sentence itself where its context holds one
     *  ([SentenceContext.asked]), for the screen's Sentence side. */
    override fun appScreen(ctx: Context, displayId: Int): (() -> Unit)? {
        // One read, at the ask: the header asks again at the tap, so the
        // launch is of the sentence as it stands then (the context is live
        // where the opener's is).
        val context = sentenceContext() ?: return null
        val sentence = context.original ?: return null
        return {
            val launch =
                SentenceDetailLaunch(
                    sentence = sentence,
                    sentenceScreenText = context.screenText,
                    screenshotPath = screenshotPath,
                    word = word,
                    reading = reading,
                    surface = surface,
                    lookupForm = lookupForm,
                    lookupReading = lookupReading,
                    explanation = context.explanations[pageCardTarget(surface, lookupForm, lookupReading)],
                    cached = cachedSentence(sentence, context.screenText),
                    initialView = LookupView.WORD,
                    askAnswer = context.asked,
                )
            InAppStack.open(ctx, sentenceDetailIntent(ctx.applicationContext, displayId, launch))
        }
    }

    override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
        hostRef = host
        // Page-scoped, not workspace-scoped: the deck-badge collector and
        // speak jobs must die on POP, not only on workspace dismissal.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        pageScope = scope
        val view = LayoutInflater.from(ctx)
            .inflate(R.layout.bottom_sheet_word_detail, parent, false)
        // The workspace header carries the title + back chevron; the page
        // runs the binder's embedded (toolbar-less) layout.
        view.findViewById<View>(R.id.wordDetailToolbar).isGone = true
        pageView = view
        val b = WordDetailBinder(ctx, scope, WorkspaceUi(ctx, host))
        binder = b
        b.bind(
            view,
            WordDetailBinder.Args(
                word = word,
                reading = reading,
                surface = surface,
                screenshotPath = screenshotPath,
                embedded = true,
                lookupForm = lookupForm,
                lookupReading = lookupReading,
            ),
        )
        // Collapse-into-the-header: the word appears in the workspace header
        // only once the in-content headword (child 0 of detailContent in
        // embedded mode) scrolls off the top — mirroring the in-app dialog,
        // whose toolbar is empty until the headword shrinks into it. Embedded
        // mode sets no scroll listener of its own, so this slot is free.
        val scroll = view.findViewById<NestedScrollView>(R.id.detailScrollView)
        val headword = view.findViewById<View>(R.id.tvDetailHeadword)
        scroll.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, _ ->
                val revealed = headword.bottom > 0 && scrollY > headword.bottom
                if (revealed != titleRevealed) {
                    titleRevealed = revealed
                    host.setTitle(if (revealed) word else "")
                }
            },
        )
        return view
    }

    /** Every clickable view is a controller target (speak chips, readings,
     *  the Anki pill, the Tatoeba row), and so is every row and button of
     *  the page's definitions documents (the Words and Other matches rows):
     *  collected per keypress by the workspace's one walker. The Anki pill
     *  holds (long-press = one-tap). */
    override fun navActions(): List<NavAction> {
        val root = pageView ?: return emptyList()
        val ankiPill = root.findViewById<View>(R.id.btnWordAddToAnki)
        return collectWorkspaceNavActions(root) { it === ankiPill }
    }

    override fun scrollView(): ViewGroup? =
        pageView?.findViewById(R.id.detailScrollView)

    override fun onDestroy() {
        binder?.release()
        binder = null
        pageScope?.cancel()
        pageScope = null
        pageView = null
        hostRef = null
    }

    /** The workspace host's side of the binder seam. */
    private inner class WorkspaceUi(
        private val ctx: Context,
        private val host: WorkspaceHost,
    ) : WordDetailBinder.Ui {
        override val isAlive: Boolean get() = pageView != null

        override suspend fun awaitEnterSettled() = host.awaitEnterSettled()

        override fun sentenceContext(): SentenceContext? =
            this@WorkspaceWordDetailPage.sentenceContext.invoke()

        override fun openWordDetail(
            word: String,
            reading: String?,
            surface: String?,
            lookupForm: String,
            lookupReading: String?,
        ) {
            // A Words / Other matches drill-down as a real back stack, on
            // this page's sentence.
            host.push(nested(word, reading, surface, lookupForm, lookupReading))
        }

        /** The lens stands over the workspace, in its window host. */
        override fun wordLens(): WordLensHost = WordLensHost(
            wm = host.wm,
            displayId = host.displayId,
            overlayHost = host.overlayHost,
            ttsAlertTarget = TtsAlertTarget.Overlay(ctx, host.overlayHost, host.wm, host.displayId),
            screenSize = {
                val dm = ctx.resources.displayMetrics
                android.graphics.Point(dm.widthPixels, dm.heightPixels)
            },
        )

        override fun openDictionaryWord(
            word: String,
            reading: String?,
            surface: String?,
            lookupForm: String,
            lookupReading: String?,
        ) {
            // A dictionary word: its page has no sentence, screenshot or
            // capture moment, and neither has any page opened from it.
            host.push(WorkspaceWordDetailPage(word, reading, surface, lookupForm, lookupReading))
        }

        override fun openAnkiReview(args: WordDetailBinder.WordAnkiArgs) {
            val h = hostRef ?: return
            // The chosen Anki app is not ready: the Anki page, pushed onto
            // this workspace in the editor's place. Back returns here.
            if (!AnkiManager(ctx).isReady) {
                showAnkiSetup(ctx, WorkspaceRoute.PushInto(h), h.displayId, args.screenshotPath)
                return
            }
            // The in-window editor — the headline flow: editor, deck picker,
            // save, all without leaving the game.
            h.push(
                AnkiEditorPage(
                    WordAnkiReviewBinder.buildArgs(
                        word = args.word,
                        reading = args.reading,
                        pos = args.pos,
                        definition = args.definition,
                        screenshotPath = args.screenshotPath,
                        freqScore = args.freqScore,
                        isCommon = args.isCommon,
                        sentenceOriginal = args.sentenceOriginal,
                        sentenceScreenText = args.sentenceScreenText,
                        sentenceTranslation = args.sentenceTranslation,
                        sentenceWordResults = args.sentenceWordResults,
                        sourceLangId = args.sourceLangId,
                        sentencePending = args.sentencePending,
                        audioAnchorMs = audioAnchorMs.takeIf { args.gameAudio },
                        target = args.target,
                        notes = args.notes,
                    ),
                ),
            )
        }

        override fun openFieldMapping(
            result: AnkiSendResult.NeedsMapping,
            mode: CardMode,
            fallback: WordDetailBinder.WordAnkiArgs,
        ) {
            // The lens's NeedsMapping parity: fall back to the editable
            // review (which hosts the mapping dialog itself).
            launchWordAnkiReview(fallback)
        }

        override fun present(builder: OverlayAlert.Builder) {
            builder.showInParent(host.modalLayer)
        }

        /** In the workspace's own modal layer, as the Sentence page's alert
         *  shows. Its button leaves the workspace for the settings page, on
         *  the app's screen, the way this page's Anki launch does. */
        override fun onAskNeedsLlm() {
            present(
                host.alert().askNeedsLlm(ctx) {
                    CaptureBackendResolver.activeOverlayUi?.dismissWorkspace()
                    launchOnForegroundDisplay(
                        ctx, Intent(ctx.applicationContext, TranslationServicesActivity::class.java), host.displayId,
                    )
                },
            )
        }

        // The workspace's cursor is its own: put it where the control says.
        override fun onControlGone(next: View) = host.invalidateNav(prefer = next)

        override fun launchOneTap(
            send: suspend () -> Pair<AnkiSendResult, CardMode>,
            presentResult: (Pair<AnkiSendResult, CardMode>) -> Unit,
        ) {
            // The overlay-caller pattern from AnkiOneTapDispatch: run on the
            // process-lived scope (the card must land even if this page is
            // popped mid-send), present here while the page is live, else
            // degrade to the app-context toast.
            val appCtx = ctx.applicationContext
            ankiOneTapSendScope.launch {
                val payload = try {
                    send()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "one-tap send escaped an exception", e)
                    Toast.makeText(appCtx, R.string.anki_send_failed_message, Toast.LENGTH_LONG).show()
                    return@launch
                }
                if (isAlive) {
                    presentResult(payload)
                } else {
                    oneTapResultToast(appCtx, payload.first, payload.second)
                }
            }
        }
    }

    /** The editable review as an Activity ([WordAnkiReviewActivity], the
     *  one the lens uses): where a one-tap send found the card type
     *  unmapped. The workspace is torn down PROGRAMMATICALLY first
     *  ([com.playtranslate.OverlayUiController.dismissWorkspace]) — its
     *  overlay window would otherwise sit above the launched activity, and
     *  a USER-dismissal path would bring a capture sheet that stepped aside
     *  for the workspace back under it for the same reason. */
    private fun launchWordAnkiReview(args: WordDetailBinder.WordAnkiArgs) {
        val host = hostRef ?: return
        val ctx = host.ctx
        WordAnkiReviewActivity.finishCurrentIfAny()
        val intent = Intent(ctx, WordAnkiReviewActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            putExtra(WordAnkiReviewActivity.EXTRA_WORD, args.word)
            putExtra(WordAnkiReviewActivity.EXTRA_READING, args.reading)
            putExtra(WordAnkiReviewActivity.EXTRA_POS, args.pos)
            putExtra(WordAnkiReviewActivity.EXTRA_DEFINITION, args.definition)
            putExtra(WordAnkiReviewActivity.EXTRA_FREQ_SCORE, args.freqScore)
            args.screenshotPath?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SCREENSHOT_PATH, it)
            }
            args.sentenceOriginal?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_ORIGINAL, it)
            }
            args.sentenceScreenText?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_SCREEN_TEXT, it)
            }
            args.sentenceTranslation?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_TRANSLATION, it)
            }
            putExtra(WordAnkiReviewActivity.EXTRA_SOURCE_LANG, args.sourceLangId.code)
            audioAnchorMs?.takeIf { args.gameAudio }?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_AUDIO_ANCHOR_MS, it)
            }
            // The card's own word and the note it starts with.
            putExtras(Bundle().apply {
                putCardTarget(args.target)
                putAnkiNotes(args.notes)
            })
        }
        val targetDisplay = PlayTranslateApplication.foregroundDisplayId() ?: host.displayId
        val opts = android.app.ActivityOptions.makeBasic()
            .setLaunchDisplayId(targetDisplay)
            .toBundle()
        CaptureBackendResolver.activeOverlayUi?.dismissWorkspace()
        ctx.startActivity(intent, opts)
    }

    private companion object {
        const val TAG = "WorkspaceWordDetail"
    }
}
