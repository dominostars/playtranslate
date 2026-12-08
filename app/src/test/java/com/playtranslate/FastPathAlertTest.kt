package com.playtranslate

import android.content.ComponentName
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.capture.CaptureBackendResolver
import com.playtranslate.capture.CaptureLifecycle
import com.playtranslate.capture.FastPathWatch
import com.playtranslate.capture.GameAudioRecorder
import com.playtranslate.ui.OverlayAlert
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import java.time.Duration

/**
 * The fast-path alert on screen ([OverlayUiController.showFastPathAlert],
 * reached through [CaptureService.showFastPathAlert]): it is a window of its
 * own over the game, live mode is paused for exactly as long as it is up,
 * every path that takes its window down clears that pause, and it keeps out
 * of a live start's way. When a reading shows it at all is
 * [com.playtranslate.capture.FastPathWatchTest]'s.
 *
 * The accessibility service is the active backend's host, as in
 * [LiveStartCancelsCaptureTest], whose setup this follows: created, never
 * connected, so a live start in Furigana is up when it returns and captures
 * nothing.
 */
@RunWith(RobolectricTestRunner::class)
class FastPathAlertTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val prefs = Prefs(ctx)
    private var service: ServiceController<CaptureService>? = null
    private lateinit var svc: CaptureService
    private lateinit var controller: OverlayUiController

    private fun clearPrefs() {
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Before fun setUp() {
        clearPrefs()
        CaptureLifecycle.setFloatingIconSuppressed(ctx, false)
        prefs.captureDisplayIds = setOf(Display.DEFAULT_DISPLAY)
        prefs.overlayMode = OverlayMode.FURIGANA

        // The backend is a static of the resolver: say which one, rather
        // than inherit what an earlier test in this JVM left.
        Settings.Secure.putString(
            ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ComponentName(ctx, PlayTranslateAccessibilityService::class.java).flattenToString(),
        )
        CaptureBackendResolver.reresolve(ctx)

        val a11y = Robolectric.buildService(PlayTranslateAccessibilityService::class.java).create()
        PlayTranslateAccessibilityService.instance = a11y.get()
        controller = a11y.get().overlayUiController
        controller.reconcileFloatingIcons(freshAppearance = false)
        settle()

        val built = Robolectric.buildService(CaptureService::class.java).create()
        service = built
        svc = built.get()
        svc.gameDisplayIds = setOf(Display.DEFAULT_DISPLAY)
        assertSame("the accessibility controller is the active one", controller, CaptureBackendResolver.activeOverlayUi)
    }

    @After fun tearDown() {
        pendingLiveStart(null)
        service?.destroy()
        service = null
        controller.hideAll()
        PlayTranslateAccessibilityService.instance = null
        CaptureLifecycle.setFloatingIconSuppressed(ctx, true)
        // Let the churn gate finish every removal inside this test.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        clearPrefs()
    }

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))

    @Suppress("UNCHECKED_CAST")
    private fun <T> Any.member(name: String): T =
        javaClass.getDeclaredField(name).apply { isAccessible = true }.get(this) as T

    /** The alert the controller holds, while it holds one. */
    private fun alert(): OverlayAlert? = controller.member("fastPathAlert")

    private fun OverlayAlert.scrim(): ViewGroup = member("scrim")

    private fun View.withText(text: String): View? {
        if (this is TextView && this.text.toString() == text) return this
        if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).withText(text)?.let { return it }
        return null
    }

    /** One of the alert's windows is registered with the overlay host: the
     *  only Content window any of these tests puts up. */
    private fun alertWindowUp(): Boolean =
        CaptureBackendResolver.active().overlayHost!!.hasContentWindowOn(Display.DEFAULT_DISPLAY)

    /** A live start suspended in its consent dialog or its stream probe,
     *  as SourceLanguageChangeTest stands one in. */
    private fun pendingLiveStart(job: Job?) {
        CaptureService::class.java.getDeclaredField("pendingLiveStart")
            .apply { isAccessible = true }.set(svc, job)
    }

    private fun assertDown() {
        assertFalse(controller.fastPathAlertShowing)
        assertNull("no reference left to a window that is gone", alert())
        assertFalse("its window is gone", alertWindowUp())
        assertFalse("nothing of it holds live mode", svc.livePaused)
    }

    // ── Up, and what it pauses ───────────────────────────────────────────

    @Test fun `it comes up as a window of its own and pauses live mode until OK is tapped`() {
        assertFalse(svc.livePaused)

        assertTrue(svc.showFastPathAlert())
        settle()

        assertTrue(controller.fastPathAlertShowing)
        assertTrue("through the overlay host", alertWindowUp())
        assertTrue(svc.livePaused)
        val card = alert()!!.scrim()
        assertTrue(card.withText(ctx.getString(R.string.fast_path_alert_title)) != null)

        card.withText(ctx.getString(R.string.btn_ok))!!.performClick()
        settle()

        assertDown()
    }

    @Test fun `a tap outside the card closes it the same way`() {
        assertTrue(svc.showFastPathAlert())
        settle()

        alert()!!.scrim().performClick()
        settle()

        assertDown()
    }

    @Test fun `asked for twice it stays the one alert`() {
        assertTrue(svc.showFastPathAlert())
        val first = alert()

        assertTrue("already up counts as on screen", svc.showFastPathAlert())

        assertSame(first, alert())
    }

    // ── Every way its window goes ────────────────────────────────────────

    @Test fun `a dismissal from code clears the pause, and says whether it took one down`() {
        assertFalse("none up", svc.dismissFastPathAlert())
        assertTrue(svc.showFastPathAlert())

        assertTrue(svc.dismissFastPathAlert())

        assertDown()
        assertFalse(svc.dismissFastPathAlert())
    }

    @Test fun `the controller's sweep takes it down`() {
        assertTrue(svc.showFastPathAlert())

        controller.hideAll()

        assertDown()
    }

    @Test fun `the removal of its display takes it down, another display's does not`() {
        assertTrue(svc.showFastPathAlert())
        val displays: DisplayManager.DisplayListener = controller.member("displayListener")

        displays.onDisplayRemoved(Display.DEFAULT_DISPLAY + 7)
        assertTrue(controller.fastPathAlertShowing)

        displays.onDisplayRemoved(Display.DEFAULT_DISPLAY)
        assertDown()
    }

    // ── Live starts ──────────────────────────────────────────────────────

    @Test fun `it does not come up while a live start is in progress`() {
        pendingLiveStart(Job())
        assertTrue(svc.isLiveStartPending)

        assertFalse(svc.showFastPathAlert())

        assertDown()
    }

    @Test fun `what waits for a live start runs when it has settled, and waits for one that replaced it`() {
        var ran = 0
        svc.runWhenNoLiveStartPending { ran++ }
        assertEquals("nothing pending: at once", 1, ran)

        val first = Job()
        pendingLiveStart(first)
        svc.runWhenNoLiveStartPending { ran++ }
        settle()
        assertEquals("held", 1, ran)

        val second = Job() // a newer start took the first one's place
        pendingLiveStart(second)
        first.cancel()
        settle()
        assertEquals("the newer start is waited for in turn", 1, ran)

        second.complete()
        settle()
        assertEquals(2, ran)
    }

    @Test fun `a live start takes it down`() {
        assertTrue(svc.showFastPathAlert())

        svc.startLive()
        settle()

        assertTrue("the start went ahead", svc.isLive)
        assertFalse(controller.fastPathAlertShowing)
        assertNull(alert())
    }

    // An alert the user has closed is not brought back by starting live
    // mode; one that a live start took down is offered again after it. The
    // watch's "may the next held reading show" is the thing that differs.
    @Test fun `a live start offers it again only when it was up`() {
        val recorder: GameAudioRecorder = svc.gameAudioRecorder
        val watch: FastPathWatch = recorder.member("fastPath")
        val armed = FastPathWatch::class.java.getDeclaredField("armed").apply { isAccessible = true }
        armed.setBoolean(watch, false) // told, and closed by the user

        svc.startLive()
        settle()
        assertFalse("not brought back", armed.getBoolean(watch))

        svc.stopLive()
        settle()
        assertTrue(svc.showFastPathAlert())
        svc.startLive()
        settle()
        assertTrue("offered again once the start has settled", armed.getBoolean(watch))
    }
}
