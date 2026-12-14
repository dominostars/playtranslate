package com.playtranslate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.hardware.input.InputManager
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.CaptureSession
import com.playtranslate.CaptureState
import com.playtranslate.OcrManager
import com.playtranslate.OneShotOverlayData
import com.playtranslate.OverlayMode
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.displaySizePx
import com.playtranslate.language.TokenSpan
import com.playtranslate.model.TextSegment
import com.playtranslate.model.TranslationResult
import com.playtranslate.overlay.OverlayHost
import com.playtranslate.overlay.OwnWindows
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowInputDevice
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.time.Duration

/**
 * The over-game capture sheet in Definitions: where its touches and keys go.
 * A tap on a word opens its card, parked or expanded, and a word inside the
 * band that grabs the sheet past its edge is the word's in either posture;
 * a tap on nothing is the sheet's
 * (the band's tap-to-expand inside it, the user's close above it); the
 * D-pad and A drive the words while the sheet is parked and are the panel's
 * when it is up; Back closes a card before the sheet; a card that ends by
 * its own means closes the sheet as the user would; the window holds key
 * focus in Definitions alone; the dimming stays beneath the panel while the
 * boxes rise over a parked strip. A capture that tap-to-lookup opened (the mode
 * override) starts parked whatever the remembered posture, and leaves the
 * remembered mode and posture as they were.
 *
 * The sheet is laid out by hand at the test display's size before each
 * touch, so the panel's edge (which the touch rules read) is where a device
 * would put it; the words sit at the crop's own coordinates (no crop, a
 * frame the display's size).
 */
@RunWith(RobolectricTestRunner::class)
class CaptureDefinitionsRoutingTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val host = OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    private val wm = OwnWindows.manager(ctx)!!
    private val prefs = Prefs(ctx)
    private val screen = ctx.displaySizePx()
    private val density = ctx.resources.displayMetrics.density
    private var sheet: CaptureResultOverlay? = null
    private val dismissals = mutableListOf<CaptureResultOverlay.DismissReason>()
    private var flow: MutableStateFlow<CaptureState>? = null

    /** "hello world" at y 100..120, 20 px a character from x = 20: "hello"
     *  20..120, "world" 140..240. */
    private val top = group("hello world", top = 100, left = 20)

    private fun sp() = ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)

    @Before fun setUp() {
        sp().edit().clear().commit()
        // The pill as its disc in the top corner, clear of every word here.
        prefs.captureOverlayPillCollapsed = true
    }

    @After fun tearDown() {
        sheet?.dismiss()
        host.removeAll()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        sp().edit().clear().commit()
    }

    // ── harness ──────────────────────────────────────────────────────────

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Let the sheet's animations run out. */
    private fun idleLong() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

    private fun <T> Any.field(name: String): T {
        @Suppress("UNCHECKED_CAST")
        return javaClass.getDeclaredField(name).apply { isAccessible = true }.get(this) as T
    }

    private fun layerOf(o: CaptureResultOverlay): CaptureOverlayLayer = o.field("layer")
    private fun words(o: CaptureResultOverlay): WordLookupSession = layerOf(o).field("words")
    private fun selected(o: CaptureResultOverlay): Int? = words(o).field("selected")
    private fun cursor(o: CaptureResultOverlay): Int? = words(o).field("cursor")
    private fun parked(o: CaptureResultOverlay): Boolean = o.field("sliverMode")
    private fun pillOf(o: CaptureResultOverlay): OverlayModePill = o.field("modePill")

    /** The sheet's window holds key focus. */
    private fun focusable(o: CaptureResultOverlay): Boolean {
        val params: WindowManager.LayoutParams = o.field<Any>("sheetHost").field("params")
        return (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) == 0
    }

    private fun group(text: String, top: Int, left: Int): OcrManager.OcrGroup {
        val bounds = Rect(left, top, left + text.length * 20, top + 20)
        val symbols = text.mapIndexedNotNull { i, ch ->
            if (ch == ' ') null
            else OcrManager.SymbolBox(ch.toString(), Rect(left + i * 20, top, left + (i + 1) * 20, top + 20), i)
        }
        return OcrManager.OcrGroup(
            text, bounds,
            lines = listOf(OcrManager.LineBox(text, bounds, groupIndex = 0, symbols = symbols)),
        )
    }

    private fun data(groups: List<OcrManager.OcrGroup>) = OneShotOverlayData(
        boxes = groups.map { TextBox("", it.bounds) },
        cropLeft = 0, cropTop = 0, screenshotW = screen.x, screenshotH = screen.y,
        cropWidth = screen.x, cropHeight = screen.y,
        text = groups.map { it.bounds },
        groups = groups,
    )

    /** A sheet up, before its capture reads anything; [override] is the mode
     *  tap-to-lookup asks for. With [controller] a gamepad is attached and
     *  the sheet's controller nav is live, as over the game. */
    private fun create(override: OverlayMode? = null, controller: Boolean = false): CaptureResultOverlay {
        if (controller) attachPad()
        val o = CaptureResultOverlay(ctx, wm, Display.DEFAULT_DISPLAY, host)
        sheet = o
        o.onDismiss = { dismissals += it }
        o.overlayModeOverride = override
        o.controllerNavEnabled = controller
        layerOf(o).tokenizeLine = { text, _ ->
            text.split(' ').filter { it.isNotEmpty() }.map { TokenSpan(it, it) }
        }
        o.show(screen.x, screen.y)
        idleLong()
        return o
    }

    /** The capture's read lands with [groups]; the words are boxed. */
    private fun bind(o: CaptureResultOverlay, vararg groups: OcrManager.OcrGroup) {
        val f = MutableStateFlow<CaptureState>(CaptureState.InProgress("Capturing"))
        flow = f
        o.observe(CaptureSession(f, Job()))
        idle()
        f.value = CaptureState.Translating(
            "hello world", listOf(TextSegment("hello world")), null, data(groups.toList()),
        )
        idle()
        settleWords(o)
    }

    /** Wait out a word build on the background dispatcher. */
    private fun settleWords(o: CaptureResultOverlay) {
        val layer = layerOf(o)
        val deadline = System.currentTimeMillis() + 3000
        while (layer.pending && System.currentTimeMillis() < deadline) {
            idle()
            Thread.sleep(5)
        }
        idleLong()
    }

    /** How far below the top line a tap still picks one of its words: the
     *  box's pad and the tap buffer past its bottom. */
    private val wordsReach get() = 120 + (WordLookupSession.BOX_PAD_DP + WordLookupSession.BUFFER_DP) * density

    /** A y between the top line's reach and [limit], clear of both. */
    private fun gapAbove(limit: Float): Float {
        val y = (wordsReach + limit) / 2
        assertTrue("a gap between the words and $limit", y > wordsReach + 1 && y < limit - 1)
        return y
    }

    private fun done(o: CaptureResultOverlay, vararg groups: OcrManager.OcrGroup) {
        flow!!.value = CaptureState.Done(
            TranslationResult(
                originalText = "hello world",
                segments = listOf(TextSegment("hello world")),
                translatedText = "hi",
                timestamp = "",
                langContext = prefs.langContext(),
            ),
            data(groups.toList()),
        )
        idleLong()
    }

    private fun layout(o: CaptureResultOverlay) {
        val root: ViewGroup = o.field("root")
        root.measure(
            View.MeasureSpec.makeMeasureSpec(screen.x, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(screen.y, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, screen.x, screen.y)
    }

    /** Where the panel's edge sits once laid out. */
    private fun panelTop(o: CaptureResultOverlay): Float {
        layout(o)
        val panel: View = o.field("panel")
        return panel.top + panel.translationY
    }

    /** The top of the band above the panel's edge that grabs the sheet. */
    private fun bandTop(o: CaptureResultOverlay): Float {
        val grab = CaptureResultOverlay::class.java.getDeclaredField("EXTRA_GRAB_PAST_EDGE_DP")
            .apply { isAccessible = true }.getInt(null)
        return panelTop(o) - grab * density
    }

    private fun tap(o: CaptureResultOverlay, x: Float, y: Float) {
        layout(o)
        val root: ViewGroup = o.field("root")
        val now = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val ev = MotionEvent.obtain(now, now, action, x, y, 0)
            root.dispatchTouchEvent(ev)
            ev.recycle()
        }
        idle()
    }

    private fun attachPad() {
        val pad = ShadowInputDevice.makeInputDeviceNamed("pad")
        ReflectionHelpers.setField(pad, "mId", 42)
        ReflectionHelpers.setField(pad, "mSources", InputDevice.SOURCE_GAMEPAD)
        shadowOf(ctx.getSystemService(InputManager::class.java)).addInputDevice(pad)
    }

    /** D-pad UP, laid out as on a device before each press, until the
     *  sheet parks or [max] presses have gone. */
    private fun upUntilParked(o: CaptureResultOverlay, max: Int = 12) {
        repeat(max) {
            if (parked(o)) return
            layout(o)
            key(o, KeyEvent.KEYCODE_DPAD_UP)
        }
    }

    private fun key(o: CaptureResultOverlay, code: Int) {
        val root: ViewGroup = o.field("root")
        root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        idle()
    }

    // ── the override ─────────────────────────────────────────────────────

    @Test fun `a tap-to-lookup capture opens parked over its words whatever the remembered posture`() {
        prefs.capturePanelPosture = 0.4f
        val o = create(override = OverlayMode.DEFINITIONS)
        assertTrue("so its translation waits", o.willOpenParked())
        assertTrue(parked(o))

        bind(o, top)

        assertTrue(parked(o))
        assertEquals(OverlayMode.DEFINITIONS, o.overlayMode)
        assertEquals(listOf("hello", "world"), words(o).field<WordBoxesView>("view").shownBoxes.map { it.surface })
    }

    @Test fun `closing a tap-to-lookup capture leaves the remembered mode and posture as they were`() {
        prefs.capturePanelPosture = 0.4f
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        done(o, top)

        o.animateOutAndDismiss()
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
        assertFalse("no mode remembered", sp().contains(Prefs.KEY_CAPTURE_OVERLAY_MODE))
        assertEquals("no posture remembered", 0.4f, prefs.capturePanelPosture, 0f)
    }

    @Test fun `the override over a Translations sheet paints its words in place, takes key focus, and remembers nothing`() {
        prefs.captureOverlayMode = OverlayMode.TRANSLATION
        val o = create()
        bind(o, top)
        assertFalse(focusable(o))

        o.applyOverlayModeOverride(OverlayMode.DEFINITIONS)
        settleWords(o)

        assertEquals(OverlayMode.DEFINITIONS, o.overlayMode)
        assertTrue(layerOf(o).hasBoxes)
        assertTrue(focusable(o))
        assertEquals(OverlayMode.TRANSLATION, prefs.captureOverlayMode)
    }

    @Test fun `a tap-to-lookup capture lets its translation wait while it is parked`() {
        prefs.capturePanelPosture = 0.4f
        val o = create(override = OverlayMode.DEFINITIONS)
        assertEquals(CaptureResultOverlay.CaptureDeferral(allow = true, whileParked = true), o.captureDeferral())
    }

    @Test fun `a Translations capture defers nothing, and an expanded Definitions one only with the section hidden`() {
        prefs.captureOverlayMode = OverlayMode.TRANSLATION
        assertEquals(CaptureResultOverlay.CaptureDeferral(allow = false, whileParked = false), create().captureDeferral())
        sheet?.dismiss()

        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        assertEquals(CaptureResultOverlay.CaptureDeferral(allow = true, whileParked = false), create().captureDeferral())
    }

    @Test fun `a pick on the pill ends the override, is remembered, and gives key focus back`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        assertTrue(focusable(o))

        pillOf(o).onSelect!!.invoke(OverlayMode.TRANSLATION)
        idle()

        assertEquals(OverlayMode.TRANSLATION, o.overlayMode)
        assertNull(o.overlayModeOverride)
        assertEquals(OverlayMode.TRANSLATION, prefs.captureOverlayMode)
        assertFalse(focusable(o))
    }

    @Test fun `a tap-to-lookup sheet holds the keys while its read runs, and Back then closes it`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        assertTrue("from the first frame", focusable(o))

        key(o, KeyEvent.KEYCODE_BACK)
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    /** On a screen with room beside the expanded bar: the default one here
     *  is as wide as the bar, which goes without hints. */
    @Config(qualifiers = "w1280dp-h720dp")
    @Test fun `Definitions holds the keys with no controller nav, so its pill carries the shoulder hints, and the next mode takes them`() {
        prefs.captureOverlayPillCollapsed = false
        attachPad()
        shadowOf(ctx.getSystemService(InputManager::class.java))
            .addInputDeviceKeys(42, intArrayOf(KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1))
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create(controller = false)
        bind(o, top)
        val root: ViewGroup = o.field("root")
        val hints: ShoulderHintsView = o.field("shoulderHints")
        fun hint(): Rect? {
            idleLong()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(screen.x, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(screen.y, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, screen.x, screen.y)
            root.viewTreeObserver.dispatchOnPreDraw()
            return hints.keyForTest
        }
        assertTrue("precondition: the keys are the sheet's", focusable(o))
        assertTrue("precondition: no controller nav", o.field<Any?>("nav") == null)
        val shown = hint()
        val pill = pillOf(o)
        assertTrue(
            "the buttons step it here, so it says so: screen=$screen pill=${pill.left}..${pill.right} bar=${pill.stepHintAlpha}",
            shown != null,
        )

        key(o, KeyEvent.KEYCODE_BUTTON_R1)
        assertTrue("precondition: the step left Definitions", o.overlayMode != OverlayMode.DEFINITIONS)
        assertFalse("precondition: the keys went back to the game", focusable(o))
        assertTrue("and the hints with them", hint() == null)
    }

    @Test fun `a pick before the read lands gives the keys back`() {
        val o = create(override = OverlayMode.DEFINITIONS)

        pillOf(o).onSelect!!.invoke(OverlayMode.TRANSLATION)
        idle()

        assertFalse(focusable(o))
    }

    // ── touches, parked ──────────────────────────────────────────────────

    @Test fun `parked, a tap on a word opens its card and the sheet stays parked`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)

        tap(o, 70f, 110f)

        assertEquals(0, selected(o))
        assertTrue(parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `parked, a tap a little off a word picks it`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)

        // 20dp below "hello"'s grown box: inside the tap buffer.
        tap(o, 70f, 120 + (WordLookupSession.BOX_PAD_DP + 20) * density)

        assertEquals(0, selected(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `parked, a word inside the grab band is the word's, and the band keeps the rest`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        val band = bandTop(o)
        bind(o, top, group("low", top = (band + 2).toInt(), left = 20))
        assertTrue(parked(o))

        tap(o, 50f, band + 12)
        assertEquals("the band's word, not the band", 2, selected(o))
        assertTrue(parked(o))

        words(o).closeCard()
        tap(o, screen.x - 20f, band + 12)
        idleLong()
        assertFalse("a band tap off every word expands the sheet", parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `parked, a tap above the band on nothing is the user's close`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        val band = bandTop(o)
        bind(o, top)

        tap(o, screen.x / 2f, gapAbove(band))
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `with a card up, a tap on nothing closes only the card`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        val band = bandTop(o)
        bind(o, top)
        tap(o, 70f, 110f)

        // The card's full-screen window takes that tap and hands it here.
        words(o).field<MagnifierLens>("magnifier").onOffCardDown!!.invoke(screen.x / 2f, gapAbove(band))
        idle()

        assertNull(selected(o))
        assertTrue(parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `parked, the dimming stays beneath the sheet while the words sit above it`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        tap(o, 70f, 110f)
        assertEquals(0, selected(o))

        val root: ViewGroup = o.field("root")
        val panel: View = o.field("panel")
        val holder = words(o).field<WordBoxesView>("view").spotlight.parent as View
        assertTrue("the dimming beneath the panel", root.indexOfChild(holder) in 0 until root.indexOfChild(panel))
        assertTrue("the words above it", root.indexOfChild(layerOf(o)) > root.indexOfChild(panel))
    }

    // ── touches, expanded ────────────────────────────────────────────────

    @Test fun `expanded, the words sit above the dimming and the panel above both`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, top)
        tap(o, 70f, 110f)
        assertEquals(0, selected(o))

        val root: ViewGroup = o.field("root")
        val panel: View = o.field("panel")
        val holder = words(o).field<WordBoxesView>("view").spotlight.parent as View
        val words = root.indexOfChild(layerOf(o))
        assertTrue("the dimming beneath the words", root.indexOfChild(holder) in 0 until words)
        assertTrue("the panel over the words", words < root.indexOfChild(panel))
    }

    @Test fun `expanded, a word just above the sheet's edge is the word's, inside the grab band`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, top)
        assertFalse(parked(o))
        val edge = panelTop(o)

        // The same text read again with a word just above the edge: the sheet
        // fits the same text, so its edge stays.
        bind(o, top, group("edge", top = (edge - 22).toInt(), left = 20))
        assertEquals(edge, panelTop(o), 0.5f)
        tap(o, 50f, edge - 12)

        assertEquals("the word, not the grab band", 2, selected(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `expanded, a tap above the panel on a word opens its card, and one on nothing is the user's close`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, top)
        assertFalse(parked(o))
        val y = gapAbove(bandTop(o))

        tap(o, 70f, 110f)
        assertEquals(0, selected(o))
        assertTrue(dismissals.isEmpty())

        words(o).closeCard()
        tap(o, screen.x / 2f, y)
        idleLong()
        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `expanded, a word the panel covers is the panel's`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, top)
        val edge = panelTop(o)
        val under = (edge + 60).toInt()
        assertTrue("room for a line under the panel's edge", under + 40 < screen.y)

        bind(o, top, group("under", top = under, left = 20))
        assertEquals(edge, panelTop(o), 0.5f)
        tap(o, 50f, under + 10f)

        assertNull("no card for a word the panel hides", selected(o))
        assertTrue(dismissals.isEmpty())
    }

    // ── keys ─────────────────────────────────────────────────────────────

    @Test fun `parked, the D-pad and A drive the words`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)

        key(o, KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(0, cursor(o))
        key(o, KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(0, selected(o))
        assertTrue(parked(o))
    }

    @Test fun `parked in another mode the D-pad rings the strip and leaves it parked, and the ring goes once Definitions gives the words the controller`() {
        val o = create(controller = true)
        bind(o, top)
        assertFalse(parked(o))
        CaptureResultOverlay::class.java.getDeclaredMethod("collapseToSliver")
            .apply { isAccessible = true }.invoke(o)
        idleLong()
        assertTrue("precondition: the Translations sheet parks", parked(o))
        val nav: CaptureSheetControllerNav = o.field("nav")

        for (code in listOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        )) {
            key(o, code)
            idleLong()
            assertTrue("key $code leaves the sheet parked", parked(o))
            assertEquals(
                "key $code: the cursor is on the strip",
                CaptureSheetControllerNav.Item.Sliver, nav.field<Any?>("cursor"),
            )
        }

        // The pill's step into Definitions, still parked: the words box,
        // and the next press is theirs.
        o.selectOverlayMode(OverlayMode.DEFINITIONS)
        settleWords(o)
        assertTrue(parked(o))
        key(o, KeyEvent.KEYCODE_DPAD_RIGHT)

        assertEquals("the words took the press", 0, cursor(o))
        assertNull("so the strip's ring, which says A opens the sheet, is gone", nav.field<Any?>("cursor"))
        assertTrue(parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `expanded, the D-pad is not the words'`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, top)
        assertFalse(parked(o))

        key(o, KeyEvent.KEYCODE_DPAD_RIGHT)

        assertNull(cursor(o))
    }

    @Test fun `expanded with a controller, UP off the sheet's top parks it on the word nearest above`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create(controller = true)
        bind(o, top)
        assertFalse(parked(o))
        val edge = panelTop(o)
        val near = (edge - 60).toInt()
        val under = (edge + 60).toInt()
        assertTrue("room for a line between the top line and the edge", near > 140)
        assertTrue("room for a line under the panel's edge", under + 40 < screen.y)

        // The same text read again with a word just above the edge and one
        // the panel covers, both in the middle column the pill sits in: the
        // sheet fits the same text, so its edge stays.
        bind(
            o, top,
            group("near", top = near, left = screen.x / 2 - 40),
            group("under", top = under, left = screen.x / 2 - 50),
        )
        assertEquals(edge, panelTop(o), 0.5f)
        upUntilParked(o)

        assertTrue("the sheet parks", parked(o))
        assertEquals("the words' cursor on the word nearest above the sheet", 2, cursor(o))
        assertNull("no card opens", selected(o))
        assertTrue(dismissals.isEmpty())

        // The D-pad drives the words from there.
        key(o, KeyEvent.KEYCODE_DPAD_UP)
        assertTrue("onto the top line", cursor(o) in setOf(0, 1))
    }

    @Test fun `expanded with a controller and no word above, UP off the sheet's top leaves it up`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create(controller = true)
        val edge = run { bind(o, top); panelTop(o) }
        // Only a word the panel covers.
        bind(o, group("under", top = (edge + 60).toInt(), left = screen.x / 2 - 50))
        assertEquals(edge, panelTop(o), 0.5f)
        upUntilParked(o)

        assertFalse(parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `a Translations sheet with a controller stays up on UP off its top`() {
        val o = create(controller = true)
        bind(o, top)
        assertFalse(parked(o))

        upUntilParked(o)

        assertFalse(parked(o))
        assertTrue(dismissals.isEmpty())
    }

    @Test fun `Back closes a card first, then the sheet`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        tap(o, 70f, 110f)
        assertEquals(0, selected(o))

        key(o, KeyEvent.KEYCODE_BACK)
        assertNull(selected(o))
        assertTrue(dismissals.isEmpty())

        key(o, KeyEvent.KEYCODE_BACK)
        idleLong()
        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `parked with a controller, the card A opens takes the controller, B closes the card alone and the next B the sheet`() {
        prefs.sourceLang = "en"
        val o = create(override = OverlayMode.DEFINITIONS, controller = true)
        bind(o, top)

        key(o, KeyEvent.KEYCODE_DPAD_RIGHT)
        key(o, KeyEvent.KEYCODE_BUTTON_A)
        val card: MagnifierLens = words(o).field("magnifier")
        val deadline = System.currentTimeMillis() + 3000
        while (!card.isInteractive && System.currentTimeMillis() < deadline) {
            idle()
            Thread.sleep(5)
        }
        assertTrue("precondition: the real lookup put the card up", card.isInteractive)
        assertTrue("the card holds the controller", card.isConsumingController)

        // B where the keys now go: the card's own window.
        val window = requireNotNull(card.rootViewForTest())
        window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_B))
        window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_B))
        idleLong()

        assertFalse("the card is gone", card.isInteractive)
        assertNull(selected(o))
        assertEquals("the words keep the cursor on its word", 0, cursor(o))
        assertTrue("the sheet stays, parked", parked(o))
        assertTrue(dismissals.isEmpty())

        key(o, KeyEvent.KEYCODE_BUTTON_B)
        idleLong()
        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `with a controller, R1 on the card A opened closes the card and steps the mode`() {
        prefs.sourceLang = "en"
        val o = create(override = OverlayMode.DEFINITIONS, controller = true)
        bind(o, top)

        key(o, KeyEvent.KEYCODE_DPAD_RIGHT)
        key(o, KeyEvent.KEYCODE_BUTTON_A)
        val card: MagnifierLens = words(o).field("magnifier")
        val deadline = System.currentTimeMillis() + 3000
        while (!card.isInteractive && System.currentTimeMillis() < deadline) {
            idle()
            Thread.sleep(5)
        }
        assertTrue("precondition: the real lookup put the card up", card.isInteractive)
        assertTrue("the card holds the controller", card.isConsumingController)

        // R1 where the keys now go: the card's own window.
        val window = requireNotNull(card.rootViewForTest())
        assertTrue(window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R1)))
        assertTrue(window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_R1)))
        idleLong()

        assertFalse("the card is gone", card.isInteractive)
        assertEquals("R1 from Definitions: None (English offers no furigana)", OverlayMode.NONE, o.overlayMode)
        assertEquals("a step is a pick: remembered, the override over", OverlayMode.NONE, prefs.captureOverlayMode)
        assertTrue("None leaves the parked sheet parked", parked(o))
        assertTrue(dismissals.isEmpty())
    }

    /** Back as the platform's callback delivers it (target 36 on Android
     *  16), where the key never arrives. */
    private fun systemBack(o: CaptureResultOverlay) {
        val root: ViewGroup = o.field("root")
        val callback: android.window.OnBackInvokedCallback = root.field("backCallback")
        callback.onBackInvoked()
        idle()
    }

    @Test fun `the platform's Back closes a card first, then the sheet, as the key does`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        tap(o, 70f, 110f)
        assertEquals(0, selected(o))

        systemBack(o)
        assertNull(selected(o))
        assertTrue(dismissals.isEmpty())

        systemBack(o)
        idleLong()
        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `the platform's Back leaves a Translations sheet without a controller to the game`() {
        val o = create()
        bind(o, top)

        systemBack(o)
        idleLong()

        assertTrue("nothing of the sheet's to close", dismissals.isEmpty())
    }

    @Test fun `with a controller attached, the platform's Back runs the sheet's own ladder in any mode`() {
        attachPad()
        val o = CaptureResultOverlay(ctx, wm, Display.DEFAULT_DISPLAY, host)
        sheet = o
        o.onDismiss = { dismissals += it }
        o.controllerNavEnabled = true
        o.show(screen.x, screen.y)
        idleLong()
        assertNotNull("the controller nav is live", o.field<Any?>("nav"))

        systemBack(o)
        idleLong()

        assertEquals("B's rung: the sheet closes", listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `a Back release whose press the sheet never saw does nothing`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        val root: ViewGroup = o.field("root")

        root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        idleLong()

        assertTrue(dismissals.isEmpty())
    }

    // ── the card's end ───────────────────────────────────────────────────

    @Test fun `a card that ends by its own means closes the sheet as the user would`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, top)
        tap(o, 70f, 110f)

        words(o).field<DragLookupController>("lookup").onSettled!!.invoke()
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    /** The card's own action closes it and puts [kind] up, as the lens's
     *  actions report it ([DragLookupController.onLaunching]). */
    private fun cardLaunches(o: CaptureResultOverlay, kind: SourceLensActions.LaunchKind) {
        val lookup = words(o).field<DragLookupController>("lookup")
        lookup.onLaunching!!.invoke(true)
        lookup.onSettled!!.invoke()
        lookup.onLaunched!!.invoke(kind)
        lookup.onLaunching!!.invoke(false)
        idleLong()
    }

    // The request this serves: a card saved from a word's card over a game
    // returns to the boxes it was opened from. Mutations: the sheet closes
    // as the card goes for its page; it stays up over the page; it comes
    // back with the card's word still lit, or without its words.
    @Test fun `a card that goes for a page of the workspace steps the sheet aside, and it comes back parked with its words and none selected`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        // The host's part: it steps the sheet aside under its workspace.
        o.onStepAsideForPage = { o.stepAside() }
        bind(o, top)
        tap(o, 70f, 110f)
        assertEquals(0, selected(o))

        cardLaunches(o, SourceLensActions.LaunchKind.Page)

        assertTrue("nothing closed it", dismissals.isEmpty())
        assertTrue("it is aside under the page", o.steppedAside)
        assertNull("no word is selected", selected(o))

        o.comeBack()
        idleLong()

        assertTrue(dismissals.isEmpty())
        assertTrue("parked as it was", parked(o))
        assertTrue("its words are there", layerOf(o).wordAt(70f, 110f))
        tap(o, 190f, 110f)
        assertEquals("and take the next tap", 1, selected(o))
    }

    // Mutation: an Activity the card opened is taken for a page, and the
    // sheet waits aside for a screen that never brings it back.
    @Test fun `a card that goes for an Activity closes the sheet as the user would`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        o.onStepAsideForPage = { o.stepAside() }
        bind(o, top)
        tap(o, 70f, 110f)

        cardLaunches(o, SourceLensActions.LaunchKind.Anki)

        assertFalse(o.steppedAside)
        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    // ── the parked strip beside the read text ────────────────────────────
    // Text the capture read on the bottom edge shrinks the strip to the
    // widest stretch beside it, wherever on the edge it is, and whatever
    // mode paints it: the strip is placed by the text, not by the boxes, so
    // a change of mode never moves it. Its span is read as the sheet draws
    // it; a look is not: what is pinned is where the strip is and what a
    // touch on and beside it does.

    /** "hello" on the bottom edge, 60..160 across: left of the centre, with
     *  too little room to its left for a strip. */
    private fun low() = group("hello", top = screen.y - 22, left = 60)

    /** The sheet's two ends as drawn, as insets from the screen's edges. */
    private fun shownInsets(o: CaptureResultOverlay): Pair<Int, Int> =
        o.field<Int>("shownInsetStart") to o.field<Int>("shownInsetEnd")

    /** The gap a shrunken strip keeps from a box. */
    private val stripGap: Int
        get() = (CaptureResultOverlay::class.java.getDeclaredField("STRIP_BOX_GAP_DP")
            .apply { isAccessible = true }.getInt(null) * density).toInt()

    /** A y on the parked strip itself. */
    private val onStripY get() = screen.y - 5f

    /** A Definitions sheet parked over [low], its strip placed. */
    private fun parkedBesideAWord(): CaptureResultOverlay {
        val o = create(override = OverlayMode.DEFINITIONS)
        bind(o, low())
        assertTrue("precondition: parked", parked(o))
        return o
    }

    @Test fun `text on the bottom edge shrinks the parked strip to the stretch beside it`() {
        val o = parkedBesideAWord()
        val text = low().bounds
        assertEquals(
            "from the gap past the text to the screen's edge",
            (text.right + stripGap) to 0, shownInsets(o),
        )
        // Its hint rides in its middle, off the screen's centre it is laid out on.
        val hint: TextView = o.field("sliverHint")
        assertEquals(
            "the hint is centred in the strip",
            (text.right + stripGap + screen.x) / 2f - screen.x / 2f, hint.translationX, 0.5f,
        )
    }

    @Test fun `a strip with no room for the hint's text keeps the tap icon alone`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        // One long word, 12..252 across: the stretch it leaves seats a strip
        // just past the least there is, less than any text and its pads.
        val long = group("abcdefghijkl", top = screen.y - 22, left = 12)
        bind(o, long)
        assertTrue(parked(o))
        val (start, end) = shownInsets(o)
        assertEquals((long.bounds.right + stripGap) to 0, start to end)
        val hint: TextView = o.field("sliverHint")
        assertEquals("the glyph alone", "", hint.text.toString())
        assertEquals("centred in the strip", (start + screen.x) / 2f - screen.x / 2f, hint.translationX, 0.5f)
    }

    /** The parked strip's own top edge: the panel's, below the clear band
     *  the sheet keeps over it. */
    private fun stripTop(o: CaptureResultOverlay): Int {
        val handle = CaptureResultOverlay::class.java.getDeclaredField("HANDLE_HEIGHT_DP")
            .apply { isAccessible = true }.getInt(null)
        return (panelTop(o) + handle * density).toInt()
    }

    @Test fun `a word over the hint's place but up the screen leaves the strip the full width`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        // The top line spans the screen's centre, 20..240 across, far above
        // the strip.
        bind(o, top)
        assertTrue(parked(o))
        assertEquals(0 to 0, shownInsets(o))
    }

    @Test fun `text that stops on the strip's top edge leaves it the full width, and text a pixel into it shrinks it`() {
        // The text's own edge, not its word box's, which is drawn a pad lower.
        val onTheEdge = create(override = OverlayMode.DEFINITIONS)
        val edge = stripTop(onTheEdge)
        bind(onTheEdge, group("hello", top = edge - 20, left = 60))
        assertTrue(
            "precondition: its word box does reach into the strip",
            layerOf(onTheEdge).drawnBoxRects().single().bottom > edge,
        )
        assertEquals(0 to 0, shownInsets(onTheEdge))
        onTheEdge.dismiss()

        val pastIt = create(override = OverlayMode.DEFINITIONS)
        bind(pastIt, group("hello", top = edge - 19, left = 60))
        assertTrue("shrunk", shownInsets(pastIt).first > 0)
    }

    /** Records where a view draws: the destination of every bitmap blit,
     *  and the two rects of every ring. */
    private class SpanCanvas : Canvas() {
        val blits = mutableListOf<Rect>()
        val rings = mutableListOf<Pair<RectF, RectF>>()
        override fun drawBitmap(bitmap: Bitmap, src: Rect?, dst: Rect, paint: Paint?) {
            blits += Rect(dst)
        }
        override fun drawDoubleRoundRect(
            outer: RectF, outerRx: Float, outerRy: Float,
            inner: RectF, innerRx: Float, innerRy: Float, paint: Paint,
        ) {
            rings += RectF(outer) to RectF(inner)
        }
    }

    private fun drawnBy(view: View): SpanCanvas {
        val canvas = SpanCanvas()
        ReflectionHelpers.callInstanceMethod<Unit>(view, "onDraw", ClassParameter.from(Canvas::class.java, canvas))
        return canvas
    }

    @Test fun `the fill, its clip, the edge shadow and the rail are all drawn at the shrunken strip's span`() {
        val o = parkedBesideAWord()
        layout(o)
        val (start, end) = shownInsets(o)
        val left = start
        val right = screen.x - end
        assertTrue("precondition: shrunk", left > 0)

        // The clip: the body's outline.
        val body: View = o.field("body")
        val clip = Rect()
        assertTrue(Outline().also { body.outlineProvider.getOutline(body, it) }.getRect(clip))
        assertEquals("the clip", left to right, clip.left to clip.right)

        // The fill: where the body's own draw puts it.
        body.draw(Canvas())
        val fill: Drawable = o.field("sheetFill")
        assertEquals("the fill", left to right, fill.bounds.left to fill.bounds.right)

        // The edge shadow: its blits run from its reach outside one end to
        // its reach outside the other.
        val shadowReach: Int = o.field("shadowReachPx")
        val shadow = drawnBy(o.field("edgeShadow")).blits
        assertEquals("the shadow", (left - shadowReach) to (right + shadowReach), shadow.minOf { it.left } to shadow.maxOf { it.right })

        // The rail: its line's inner rect is the sheet's own contour.
        val rail: EdgeRailView = o.field<EdgeIndicator>("edgeIndicator").rail
        val line = drawnBy(rail).rings.single().second
        assertEquals("the rail's line", left.toFloat() to right.toFloat(), line.left to line.right)
    }

    @Test fun `open, the fill, its clip, the edge shadow and the rail are the sheet's full width`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        val o = create()
        bind(o, low())
        assertFalse("precondition: open", parked(o))
        layout(o)
        val body: View = o.field("body")
        val clip = Rect()
        assertTrue(Outline().also { body.outlineProvider.getOutline(body, it) }.getRect(clip))
        assertEquals(0 to screen.x, clip.left to clip.right)
        val line = drawnBy(o.field<EdgeIndicator>("edgeIndicator").rail).rings.single().second
        assertEquals(0f to screen.x.toFloat(), line.left to line.right)
        val shadowReach: Int = o.field("shadowReachPx")
        val shadow = drawnBy(o.field("edgeShadow")).blits
        assertEquals((-shadowReach) to (screen.x + shadowReach), shadow.minOf { it.left } to shadow.maxOf { it.right })
    }

    @Test fun `text in a bottom corner, away from the strip's centred hint, shrinks the strip all the same`() {
        val o = create(override = OverlayMode.DEFINITIONS)
        // "hi" in the bottom corner, 4..44 across: on the strip's band, far
        // from where its centred hint would sit.
        val corner = group("hi", top = screen.y - 22, left = 4)
        bind(o, corner)
        assertTrue(parked(o))
        val start = corner.bounds.right + stripGap
        assertEquals("the strip stops the gap short of the corner's text", start to 0, shownInsets(o))
        val hint: TextView = o.field("sliverHint")
        assertEquals("its hint keeps its text", ctx.getString(R.string.capture_sliver_expand_hint), hint.text.toString())
        assertEquals("centred in the strip", (start + screen.x) / 2f - screen.x / 2f, hint.translationX, 0.5f)
    }

    @Test fun `a tap on the shrunken strip opens the panel, its end inside a word's tap margin included, and the open sheet is the full width`() {
        val o = parkedBesideAWord()
        val (start, _) = shownInsets(o)
        // The strip's first pixels are nearer the word than its tap margin
        // reaches: a word's, but for the strip standing there.
        assertTrue("precondition: inside the word's tap margin", layerOf(o).wordAt(start + 1f, onStripY))

        tap(o, start + 1f, onStripY)
        idleLong()

        assertNull("no card: the strip is the strip's", selected(o))
        assertFalse("the panel is up", parked(o))
        assertTrue(dismissals.isEmpty())
        assertEquals("open, the sheet is the full width", 0 to 0, shownInsets(o))
    }

    @Test fun `in the band above the shrunken strip a word's tap margin is still the word's`() {
        val o = parkedBesideAWord()
        val (start, _) = shownInsets(o)
        // Above the strip's own top edge, in the clear band the sheet keeps
        // over it, at the same x.
        val above = panelTop(o) + 5f
        assertTrue("precondition: inside the word's tap margin", layerOf(o).wordAt(start + 1f, above))

        tap(o, start + 1f, above)

        assertEquals("the word's card", 0, selected(o))
        assertTrue("the sheet stays parked", parked(o))
    }

    @Test fun `a tap on the bottom edge beside the shrunken strip closes the capture, the strip keeping its shape on the way out`() {
        val o = parkedBesideAWord()
        val before = shownInsets(o)
        // Left of the word, past its tap margin: the bottom edge, and no
        // longer the strip.
        val word = layerOf(o).drawnBoxRects().single()
        val x = (word.left - WordLookupSession.BUFFER_DP * density - 4f).coerceAtLeast(1f)
        assertFalse("precondition: no word's tap margin there", layerOf(o).wordAt(x, onStripY))
        assertTrue("precondition: a strip of the full width would have taken it", x < before.first)

        tap(o, x, onStripY)
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
        assertEquals("the boxes going did not widen the strip as it left", before, shownInsets(o))
    }

    /** Pick [mode] on the pill and let its boxes land and lay out. */
    private fun pick(o: CaptureResultOverlay, mode: OverlayMode) {
        pillOf(o).onSelect!!.invoke(mode)
        settleWords(o)
        layout(o)
        idleLong()
    }

    @Test fun `the strip keeps its place through every mode, None and a reading mode with nothing to draw included`() {
        val o = parkedBesideAWord()
        val shrunk = shownInsets(o)
        assertEquals("precondition: shrunk beside the text", (low().bounds.right + stripGap) to 0, shrunk)
        // A reading over the word, above the strip.
        var readings = listOf(TextBox("へろ", Rect(60, screen.y - 37, 160, screen.y - 27), isFurigana = true))
        layerOf(o).readingBoxes = { _, _ -> readings }

        pick(o, OverlayMode.TRANSLATION)
        assertTrue("precondition: the chip is up", layerOf(o).hasBoxes)
        assertEquals("Translation", shrunk, shownInsets(o))

        pick(o, OverlayMode.FURIGANA)
        assertTrue("precondition: the reading is up", layerOf(o).hasBoxes)
        assertEquals("the reading hint", shrunk, shownInsets(o))

        pick(o, OverlayMode.NONE)
        assertFalse("precondition: nothing is drawn", layerOf(o).hasBoxes)
        assertEquals("None", shrunk, shownInsets(o))

        readings = emptyList()
        pick(o, OverlayMode.FURIGANA)
        assertFalse("precondition: text with no readings, nothing drawn", layerOf(o).hasBoxes)
        assertEquals("the reading hint with nothing to draw", shrunk, shownInsets(o))

        pick(o, OverlayMode.DEFINITIONS)
        assertTrue("precondition: the words are up", layerOf(o).hasBoxes)
        assertEquals("Definitions", shrunk, shownInsets(o))
        assertTrue("and the sheet stayed parked through every pick", parked(o))
    }

    @Test fun `a line on the strip whose readings sit above it keeps the strip clear of the line in the reading mode`() {
        prefs.captureOverlayMode = OverlayMode.FURIGANA
        prefs.capturePanelPosture = CaptureResultGeometry.COLLAPSED_POSTURE
        val o = create()
        val edge = stripTop(o)
        // The line reaches into the strip; its reading ends above the strip's
        // top edge, so nothing that is drawn reaches the strip at all.
        val line = group("hello", top = edge - 10, left = 60)
        layerOf(o).readingBoxes = { _, _ ->
            listOf(TextBox("へろ", Rect(60, edge - 25, 160, edge - 10), isFurigana = true))
        }
        bind(o, line)
        assertTrue("precondition: parked on its reading", parked(o) && layerOf(o).hasBoxes)
        assertEquals(
            "the strip keeps off the words the reading is for",
            (line.bounds.right + stripGap) to 0, shownInsets(o),
        )
    }

    @Test fun `in None a tap on the bottom edge beside the narrowed strip closes the capture`() {
        val o = parkedBesideAWord()
        pick(o, OverlayMode.NONE)
        val (start, _) = shownInsets(o)
        assertTrue("precondition: still narrowed, with nothing drawn", start > 0 && !layerOf(o).hasBoxes)

        // Left of the read text: the bottom edge, and not the strip's.
        tap(o, 20f, onStripY)
        idleLong()

        assertEquals(listOf(CaptureResultOverlay.DismissReason.USER), dismissals)
    }

    @Test fun `parked in None, a result that lands with no boxes' data gives the strip its full width back`() {
        val o = parkedBesideAWord()
        pick(o, OverlayMode.NONE)
        assertTrue("precondition: narrowed", shownInsets(o).first > 0)

        flow!!.value = CaptureState.Done(
            TranslationResult(
                originalText = "hello world",
                segments = listOf(TextSegment("hello world")),
                translatedText = "hi",
                timestamp = "",
                langContext = prefs.langContext(),
            ),
            null,
        )
        idleLong()

        assertTrue("None keeps its park", parked(o))
        assertEquals("no text is held to keep clear of", 0 to 0, shownInsets(o))
    }

    @Test fun `a Definitions read that finds no words leaves a parked sheet parked, through the result's landing too`() {
        prefs.captureOverlayMode = OverlayMode.DEFINITIONS
        prefs.capturePanelPosture = CaptureResultGeometry.COLLAPSED_POSTURE
        val o = create()
        layerOf(o).tokenizeLine = { _, _ -> emptyList() }
        bind(o, top)
        assertFalse("precondition: no word was boxed", layerOf(o).hasBoxes)
        assertTrue("a line with no words is no reason to come up", parked(o))

        done(o, top)
        settleWords(o)
        assertFalse(layerOf(o).hasBoxes)
        assertTrue(parked(o))
    }

    @Test fun `under a chip the strip is where the chip's text puts it, and the gap beside it still opens the panel`() {
        prefs.captureOverlayMode = OverlayMode.TRANSLATION
        prefs.capturePanelPosture = CaptureResultGeometry.COLLAPSED_POSTURE
        val o = create()
        bind(o, low())
        // The chips are placed by a layout pass, which reports them.
        layout(o)
        idleLong()
        assertTrue("precondition: parked on the chip", parked(o) && layerOf(o).hasBoxes)
        val (start, end) = shownInsets(o)
        assertEquals(
            "from the gap past the chip's text to the screen's edge",
            (low().bounds.right + stripGap) to 0, start to end,
        )

        // The gap between the chip and the strip: bare game, and the strip's to take.
        tap(o, start - stripGap / 2f, onStripY)
        idleLong()

        assertFalse("the panel is up", parked(o))
        assertTrue(dismissals.isEmpty())
    }
}
