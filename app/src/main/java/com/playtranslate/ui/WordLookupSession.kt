package com.playtranslate.ui

import android.graphics.Rect
import android.util.Log
import android.view.KeyEvent
import com.playtranslate.OcrManager
import com.playtranslate.language.TextOrientation
import com.playtranslate.language.TokenSpan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Definitions presentation of a capture: a box around every word the
 * lens can look up in the lines the capture read, drawn by [view]; a tap on
 * a box, or within [BUFFER_DP] of one (the closest then), fills it and opens
 * the drag lens's definition card on it ([DragLookupController.lookUpWord]),
 * moving a card that is up for another word; a tap on the word whose card
 * is up closes that card; a tap farther from every word closes the card
 * when one is up and is the host's otherwise ([onTapAt] returns false, and
 * the host closes as the user would). While a card is up, or on its way,
 * its word's outline is the only one drawn ([outlined]); the other words
 * keep their places and their taps, and their outlines are back when the
 * card closes. The controller drives the boxes: the
 * D-pad moves a cursor over them, left and right along the cursor word's
 * row and up and down across rows, and A on the cursor's word opens its
 * card. A card that comes up with a controller attached takes the
 * controller while it is up, as the capture sheet's word lens does
 * ([MagnifierLens.makeInteractive]): the D-pad and A drive its rows, its
 * cursor starting on the first row when A opened it (a tap's card waits
 * for the first press), and B closes the card alone
 * ([MagnifierLens.onBackKey]), handing the controller back to the boxes,
 * their cursor where it was; L1 and R1 on it step the host's mode pill,
 * for a host that has one (the capture sheet), out of Definitions, which
 * releases this session and its card. A card that does not hold the
 * controller leaves the keys to the host: A on the word whose card is up
 * closes it, A on another word moves the card there, and Back with a card
 * up closes the card ([onBack] true); with none Back is the host's.
 *
 * A card that ends by its own means (it opened an Activity, a touch outside
 * its window, a lost window) ends the presentation with it ([onEnded]): the
 * host closes as the user would, so the boxes never sit over what the card
 * opened (what it opened has already cancelled the host's restart through
 * the lens's own rule). The one such end a host may keep the presentation
 * through is a page of the floating workspace the card opened
 * ([onPageOpened]): the host steps aside for the page, boxes and all, and
 * no word is selected when it is back. The card goes before its page is
 * up, so its end waits inside the action that closed it for what the
 * action puts up ([DragLookupController.onLaunching]). Main thread only.
 */
internal class WordLookupSession(
    /** The card's lens and its controller, built for this host: over the
     *  game, or in an activity (the camera and import reviews). The session
     *  owns them from here and takes them down in [release]. */
    kit: LookupLensKit,
    private val density: Float,
    private val view: WordBoxesView,
    private val scope: CoroutineScope,
    /** The source language's tokenization, the drag lens's lookup tokens. */
    private val tokenize: suspend (String) -> List<TokenSpan>,
    private val onEnded: () -> Unit,
    private val onBoxesSettled: (hasBoxes: Boolean) -> Unit,
    /** The card opened a page of the floating workspace, and went for it.
     *  True when the host keeps the presentation, having stepped aside for
     *  the page (the capture sheet over a game); false, the default, ends
     *  it as any other end of the card's own does. */
    private val onPageOpened: () -> Boolean = { false },
    /** L1 or R1 on a card that holds the controller, with the side it
     *  points to: the host's mode pill steps ([MagnifierLens.onShoulderKey])
     *  out of Definitions, which releases this session, its card with it.
     *  Null, for a host with no pill the shoulder buttons drive, leaves
     *  those keys unhandled on the card. */
    onShoulderKey: ((toRight: Boolean) -> Unit)? = null,
) {
    private val magnifier = kit.magnifier
    private val lookup = kit.lookup

    private var lines: List<OcrManager.OcrLine> = emptyList()
    private var lineTokens: List<List<TokenSpan>> = emptyList()
    private var boxes: List<TapLookupGeometry.WordBox> = emptyList()
    private var job: Job? = null
    private var closed = false

    /** An action of the card is closing it to put a page or an Activity up
     *  ([DragLookupController.onLaunching]). */
    private var launching = false

    /** The card went inside that action with its word still selected: what
     *  the presentation does waits for what the action puts up
     *  ([onLaunched]), and for its return at the latest. */
    private var endHeld = false

    /** No boxes have settled yet: the first [load] has not come (its host
     *  boxes the words once it has a size) or a tokenization is in flight.
     *  The boxes land when it is done. */
    var pending = true
        private set

    val hasBoxes: Boolean get() = boxes.isNotEmpty()

    /** The box whose card is up or on its way; null with none. */
    private var selected: Int? = null

    /** The box the controller cursor is on; null before the first press. */
    private var cursor: Int? = null

    val hasCard: Boolean get() = selected != null

    /** The box the spotlight leaves undimmed: the cursor's, else the
     *  selected one. */
    private val highlight: Int? get() = cursor ?: selected

    /** The boxes whose outlines are drawn: every word's (null) until a card
     *  is up or on its way, then only its word's, and the cursor's too
     *  where the controller has moved off that word (a card that does not
     *  hold the controller), so the lit word keeps its edge. */
    private val outlined: Set<Int>? get() = selected?.let { setOfNotNull(it, cursor) }

    /** The view's highlight and outlines, as the selection and the cursor
     *  stand now. */
    private fun showSelection() {
        view.setHighlight(highlight)
        view.setOutlined(outlined)
    }

    init {
        magnifier.onOffCardDown = { x, y -> onTapAt(x, y) }
        magnifier.onBackKey = { closeCard() }
        magnifier.onShoulderKey = onShoulderKey
        lookup.onSettled = { onCardGone() }
        lookup.onLaunching = { starting -> onLaunching(starting) }
        lookup.onLaunched = { kind -> onLaunched(kind) }
    }

    /** Box every token of [lines] (screen coordinates), the frame they were
     *  read from saved at [screenshotPath] at [capturedAtMs] (the card's to
     *  hold, [DragLookupController.setFrame]). A card up for a box that
     *  survives (the same lines read again) stays; one whose box is gone,
     *  or is another word's now, closes. */
    fun load(lines: List<OcrManager.OcrLine>, screenshotPath: String?, capturedAtMs: Long) {
        job?.cancel()
        this.lines = lines
        lookup.setFrame(screenshotPath, capturedAtMs)
        pending = true
        job = scope.launch {
            val tokens = try {
                withContext(Dispatchers.Default) {
                    lines.map { if (it.text.isEmpty()) emptyList() else tokenize(it.text) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "tokenizing the lines failed: ${e.javaClass.simpleName}")
                lines.map { emptyList<TokenSpan>() }
            }
            if (closed) return@launch
            lineTokens = tokens
            // The lines as they stand now: the same texts these tokens are
            // of, where a host has moved them since ([relocate]).
            val cardBox = selected?.let { boxes.getOrNull(it) }
            boxes = boxAll(this@WordLookupSession.lines, tokens)
            if (cursor?.let { it >= boxes.size } == true) cursor = null
            pending = false
            view.setBoxes(boxes)
            // The selection is an index, and it means the card's word only
            // while the box there is the one the card opened on. Another
            // read (the frame read again by another OCR tool, a card opened
            // on the old boxes while it ran) can put another word there, or
            // none: the card closes, as it does when its word moves from
            // under it ([relocate]).
            if (selected?.let { boxes.getOrNull(it) } == cardBox) showSelection() else closeCard()
            onBoxesSettled(boxes.isNotEmpty())
        }
    }

    /** Every word of [lines] boxed, by their tokenizations [tokens]. */
    private fun boxAll(
        lines: List<OcrManager.OcrLine>,
        tokens: List<List<TokenSpan>>,
    ): List<TapLookupGeometry.WordBox> = lines.indices.flatMap { i ->
        TapLookupGeometry.wordBoxes(
            lines[i], i, tokens[i].map { it.surface },
            padPx = BOX_PAD_DP * density, gapPx = BOX_GAP_DP * density,
        )
    }

    /** The same lines, moved on screen (the host's picture was zoomed or
     *  panned under them): box them where they are now, at once, with the
     *  tokens already in hand. While their tokens are still on the way the
     *  tokenization goes on undisturbed and lands on these places, so a
     *  host that moves them every frame of a gesture never starts it over.
     *  A card that is up closes, its word having moved from under it.
     *  False, with nothing done, when [moved] are not the loaded lines'
     *  texts: those are [load]'s. */
    fun relocate(moved: List<OcrManager.OcrLine>): Boolean {
        if (closed || moved.size != lines.size) return false
        if (moved.indices.any { moved[it].text != lines[it].text }) return false
        if (selected != null) closeCard()
        lines = moved
        if (pending) return true
        boxes = boxAll(moved, lineTokens)
        view.setBoxes(boxes)
        showSelection()
        return true
    }

    /** The box of the word [surface] nearest to ([x], [y]), no farther from
     *  it than [radiusPx]; with none, the box a tap there lands on; null
     *  with neither. For a host that knows which word the user picked
     *  before these lines were read: the camera's tap on a live word, whose
     *  snapshot is a frame of its own, read afresh, so the word may sit a
     *  little away from where it was tapped. */
    fun boxFor(surface: String, x: Float, y: Float, radiusPx: Float): Int? =
        TapLookupGeometry.nearest(boxes.size, radiusPx) { i ->
            boxes[i].takeIf { it.surface == surface }?.let { TapLookupGeometry.reach(it, x, y) }
        } ?: TapLookupGeometry.hitTest(boxes, x, y, BUFFER_DP * density)

    /** Open the card on the box at [index] ([boxFor]), as a tap on it does. */
    fun open(index: Int) {
        if (closed) return
        select(index)
    }

    /** The frame's saved path and time arrived after the lines (a capture
     *  whose result lands after its boxes went up): a card already up cites
     *  it from now on, as every later one does. */
    fun setFrame(screenshotPath: String?, capturedAtMs: Long) {
        lookup.setFrame(screenshotPath, capturedAtMs)
    }

    /** The footprints of the boxes, in screen coordinates: every word's,
     *  those whose outlines a card has hidden ([outlined]) included. */
    fun drawnRects(): List<Rect> = boxes.map { b -> Rect().also { b.screenBounds().roundOut(it) } }

    /** True when a word, or its buffer, lies under ([rawX], [rawY]). */
    fun wordAt(rawX: Float, rawY: Float): Boolean =
        TapLookupGeometry.hitTest(boxes, rawX, rawY, BUFFER_DP * density) != null

    /** Every tap, from the host or from the card's off-card hook. True when
     *  the session acted on it (a word, or a card to close); false when
     *  nothing was hit and no card was up, which is the host's. */
    fun onTapAt(rawX: Float, rawY: Float): Boolean {
        if (closed) return false
        val hit = TapLookupGeometry.hitTest(boxes, rawX, rawY, BUFFER_DP * density)
        when {
            hit == null && selected == null -> return false
            hit == null || hit == selected -> closeCard()
            else -> select(hit)
        }
        return true
    }

    /** Highlight the box at [index] and open its card there, moving a card
     *  that is up for another box. [fromController]: the cursor's A, whose
     *  card starts its own cursor on its first row. */
    private fun select(index: Int, fromController: Boolean = false) {
        val box = boxes.getOrNull(index) ?: return
        val line = lines.getOrNull(box.lineIndex) ?: return
        val token = lineTokens.getOrNull(box.lineIndex)?.getOrNull(box.tokenIndex) ?: return
        selected = index
        if (cursor != null) cursor = index
        showSelection()
        val anchor = Rect().also { box.screenBounds().roundOut(it) }
        lookup.lookUpWord(
            lines,
            DragLookupController.TokenAt(line, token, box.charOffset, box.surface),
            anchor,
            fromController,
        )
    }

    /** Close the card ourselves (a tap off it, A on its word, Back, B on the
     *  card): the selection goes first, so the card's end ([onCardGone])
     *  leaves the boxes up. */
    fun closeCard() {
        deselect()
        lookup.dismiss()
    }

    /** No word is selected any more, its card being gone already: for a
     *  host that keeps the boxes up when a card ends by its own means
     *  ([onEnded]), where an over-game host closes instead. */
    fun deselect() {
        selected = null
        showSelection()
    }

    /** The card ended. With the selection still set it ended by its own
     *  means, and the presentation ends too; an end inside an action of the
     *  card's that is putting something up waits for what that is. */
    private fun onCardGone() {
        if (closed || selected == null) return
        if (launching) {
            endHeld = true
            return
        }
        onEnded()
    }

    /** An action that closes the card for a page or an Activity starts, or
     *  has returned. Returned with the card's end still held, nothing the
     *  host keeps the presentation through took the screen (an Activity, a
     *  page no host steps aside for, nothing at all): it ends. */
    private fun onLaunching(starting: Boolean) {
        launching = starting
        if (starting || !endHeld) return
        endHeld = false
        onEnded()
    }

    /** The card's action put [kind] up. A page of the workspace the card
     *  went for is the host's to keep the presentation through
     *  ([onPageOpened]): the card's word is no longer selected, and the
     *  boxes are as they were for when the host is back. Anything else is
     *  left to the action's return. A report with no end held (a held
     *  one-tap's late editor, the card long gone) is not this card's. A
     *  released session hears neither this nor the bracket: its release
     *  clears them ([DragLookupController.destroy]). */
    private fun onLaunched(kind: SourceLensActions.LaunchKind) {
        if (!endHeld || kind != SourceLensActions.LaunchKind.Page) return
        if (!onPageOpened()) return
        endHeld = false
        deselect()
    }

    /** Back: a card up, or on its way, closes (true); with none, the
     *  host's (false). */
    fun onBack(): Boolean {
        if (closed || selected == null) return false
        closeCard()
        return true
    }

    /**
     * The controller cursor: the first D-pad or A press puts it on the
     * highlighted box, or the first box (topmost, then leftmost) with none,
     * and does nothing else. The D-pad then moves it, the spotlight with
     * it: along the cursor word's row to the next word that way, staying
     * put at the row's end ([TapLookupGeometry.nextInRow]: left and right
     * on a horizontal line, up and down on a vertical column), and across
     * rows to the nearest box that way ([SheetNavGeometry.nextInDirection]).
     * A on the cursor's box opens its card, which takes the keys from here
     * once it is up when a controller is attached, until B closes it; on a
     * card that leaves them here, A closes it when it is that box's card
     * that is up. Acts on the DOWN and consumes the UP; keys it does not
     * drive pass on.
     */
    fun onKey(ev: KeyEvent): Boolean {
        val dir = ControllerKeys.direction(ev.keyCode)
        val activate = ControllerKeys.isActivate(ev.keyCode)
        if (dir == null && !activate) return false
        if (ev.action != KeyEvent.ACTION_DOWN || closed || boxes.isEmpty()) return true
        val rects = boxes.map { b ->
            val r = b.screenBounds()
            SheetNavGeometry.NavRect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
        }
        val current = cursor
        if (current == null) {
            moveCursor(selected ?: SheetNavGeometry.firstItem(rects))
            return true
        }
        if (dir != null) {
            val vertical = lines.getOrNull(boxes[current].lineIndex)?.orientation == TextOrientation.VERTICAL
            val alongRow = if (vertical) {
                dir == SheetNavGeometry.Dir.UP || dir == SheetNavGeometry.Dir.DOWN
            } else {
                dir == SheetNavGeometry.Dir.LEFT || dir == SheetNavGeometry.Dir.RIGHT
            }
            val next = if (alongRow) {
                TapLookupGeometry.nextInRow(boxes.map { it.screenBounds() }, current, dir)
            } else {
                SheetNavGeometry.nextInDirection(rects[current], rects, dir)
            }
            next?.let { moveCursor(it) }
            return true
        }
        if (ev.repeatCount == 0) {
            if (current == selected) closeCard() else select(current, fromController = true)
        }
        return true
    }

    /** Put the controller cursor on the box at [index] (in [drawnRects]'
     *  order), the spotlight with it, as a D-pad move does: the sheet's own
     *  cursor handing the controller to the words. The D-pad moves it on
     *  from there. */
    fun focus(index: Int) {
        if (closed || index !in boxes.indices) return
        moveCursor(index)
    }

    private fun moveCursor(index: Int?) {
        cursor = index
        showSelection()
    }

    /** The presentation is over: the tokenization, the card and its windows go. */
    fun release() {
        if (closed) return
        closed = true
        job?.cancel()
        pending = false
        lookup.destroy()
    }

    companion object {
        private const val TAG = "WordLookup"
        /** A box's growth past the word's extent on every side. */
        const val BOX_PAD_DP = 3f
        /** The least gap between neighbouring boxes along a line. */
        const val BOX_GAP_DP = 2f
        /** How far from a box a tap still picks it, the closest when several. */
        const val BUFFER_DP = 24f
    }
}
