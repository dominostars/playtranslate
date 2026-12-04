package com.playtranslate.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.R
import com.playtranslate.overlay.OverlayHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * The workspace header (title, back chevron, hairline) is the page's
 * navigation bar, and a page that fills the card on its own
 * ([WorkspacePage.hidesHeader]) takes it down while it is on top: the
 * screenshot crop editor, whose bar and pill are its chrome as in the region
 * editor over the game. The header returns with the page beneath.
 */
@RunWith(RobolectricTestRunner::class)
class WorkspaceHeaderTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    /** A bare page; [hidesHeader] as given, its host captured at creation. */
    private class Page(override val hidesHeader: Boolean) : WorkspacePage {
        var host: WorkspaceHost? = null
        override fun title(ctx: Context): CharSequence = "page"
        override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
            this.host = host
            return View(ctx)
        }
    }

    private fun OverlayWorkspace.view(name: String): View =
        OverlayWorkspace::class.java.getDeclaredField(name)
            .apply { isAccessible = true }.get(this) as View

    private fun OverlayWorkspace.assertHeader(visible: Boolean) {
        val want = if (visible) View.VISIBLE else View.GONE
        assertEquals("header", want, view("headerFrame").visibility)
        assertEquals("hairline", want, view("headerHairline").visibility)
    }

    @Test fun `a page that hides the header takes it and its hairline down while on top, and the page beneath gets them back`() {
        val activity = Robolectric.buildActivity(Host::class.java).setup().get()
        val container = FrameLayout(activity)
        activity.setContentView(container)
        val wm = activity.getSystemService(WindowManager::class.java)
        val overlayHost = OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        val workspace = OverlayWorkspace(
            activity, wm, Display.DEFAULT_DISPLAY, overlayHost,
            sheetHost = ActivitySheetHost(container),
        )
        val base = Page(hidesHeader = false)
        workspace.show(1000, 2000) { base }
        workspace.assertHeader(visible = true)

        val host = base.host!!
        host.push(Page(hidesHeader = true))
        workspace.assertHeader(visible = false)

        host.pop()
        workspace.assertHeader(visible = true)
        workspace.dismiss()
    }

    // ── The open-in-full button (2026-12-01) ─────────────────────────────

    /** A bare page with a screen of its own in the app, or none, and with
     *  a control of its own at the header's end, or none. [launched]
     *  counts its launches; [aliveAtLaunch] says whether the page was
     *  still up when one ran. */
    private class AppPage(
        private val appScreen: Boolean = true,
        private val endControl: Boolean = false,
        private val headerWidth: Int = 0,
        private val title: String = "page",
    ) : WorkspacePage {
        var host: WorkspaceHost? = null
        var headerView: View? = null
        var launched = 0
        var destroyed = false
        var aliveAtLaunch: Boolean? = null

        override fun title(ctx: Context): CharSequence = title
        override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
            this.host = host
            if (endControl) host.setHeaderEndView(View(ctx))
            if (headerWidth > 0) {
                headerView = View(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(headerWidth, 20, android.view.Gravity.CENTER)
                }
                host.setHeaderView(headerView)
            }
            return View(ctx)
        }

        override fun appScreen(ctx: Context, displayId: Int): (() -> Unit)? =
            if (!appScreen) {
                null
            } else {
                {
                    launched++
                    aliveAtLaunch = !destroyed
                }
            }

        override fun onDestroy() {
            destroyed = true
        }
    }

    private lateinit var hostActivity: Activity
    private lateinit var container: FrameLayout

    private fun workspace(): OverlayWorkspace {
        hostActivity = Robolectric.buildActivity(Host::class.java).setup().get()
        container = FrameLayout(hostActivity)
        hostActivity.setContentView(container)
        return OverlayWorkspace(
            hostActivity, hostActivity.getSystemService(WindowManager::class.java), Display.DEFAULT_DISPLAY,
            OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY),
            sheetHost = ActivitySheetHost(container),
        )
    }

    private fun OverlayWorkspace.openInApp(): View = view("openInAppBtn")

    private fun OverlayWorkspace.assertButton(shown: Boolean, why: String) =
        assertEquals(why, if (shown) View.VISIBLE else View.GONE, openInApp().visibility)

    // Mutations: the button follows the root page instead of the top one;
    // it shows beside a page's own end control; it shows for every page.
    @Test fun `the button shows for a top page with a screen in the app, at any depth, and never beside a page's own end control`() {
        val workspace = workspace()
        val root = AppPage(appScreen = true)
        workspace.show(1000, 2000) { root }
        workspace.assertButton(shown = true, "a root page with a screen in the app")

        val host = root.host!!
        host.push(AppPage(appScreen = false))
        workspace.assertButton(shown = false, "a pushed page with none, over a root that has one")
        host.pop()
        workspace.assertButton(shown = true, "back on the root")

        host.push(AppPage(appScreen = true))
        workspace.assertButton(shown = true, "a pushed page with one")
        host.pop()

        host.push(AppPage(appScreen = true, endControl = true))
        workspace.assertButton(shown = false, "the header's end is the page's own control's")
        host.pop()
        workspace.assertButton(shown = true, "and the button's again under it")
        workspace.dismiss()

        val bare = workspace()
        bare.show(1000, 2000) { AppPage(appScreen = false) }
        bare.assertButton(shown = false, "a root page with none")
        bare.dismiss()
    }

    // Mutations: the workspace closes before the page's launch runs; the
    // root page's launch runs for a pushed page; the workspace stays up.
    @Test fun `a tap starts the top page's screen while the page is still up, once, then every page goes`() {
        val workspace = workspace()
        var dismissals = 0
        workspace.onDismiss = { dismissals++ }
        val root = AppPage()
        workspace.show(1000, 2000) { root }
        val top = AppPage()
        root.host!!.push(top)

        workspace.openInApp().performClick()

        assertEquals("the top page's own launch", 1, top.launched)
        assertEquals("not the page's beneath", 0, root.launched)
        assertEquals("read while the page was up", true, top.aliveAtLaunch)
        assertTrue("the pages are gone", top.destroyed && root.destroyed)
        assertEquals(1, dismissals)

        // A second tap, on a button of a workspace that is gone.
        workspace.openInApp().performClick()
        assertEquals(1, top.launched)
    }

    // Mutation: the workspace closes itself where it has an owner.
    @Test fun `with an owner the close is the owner's, after the launch`() {
        val workspace = workspace()
        val page = AppPage()
        val order = mutableListOf<String>()
        workspace.onOpenedInApp = { order += "owner (launched=${page.launched})" }
        workspace.onDismiss = { order += "dismissed" }
        workspace.show(1000, 2000) { page }

        workspace.openInApp().performClick()

        assertEquals(listOf("owner (launched=1)"), order)
        assertFalse("left to the owner", page.destroyed)
        workspace.dismiss()
    }

    // Mutation: the tap is not held while a modal is up.
    @Test fun `under an alert a tap does nothing`() {
        val workspace = workspace()
        val page = AppPage()
        workspace.show(1000, 2000) { page }
        val host = page.host!!
        host.alert().setTitle("Alert").addCancelButton("OK").showInParent(host.modalLayer)

        workspace.openInApp().performClick()

        assertEquals(0, page.launched)
        assertFalse(page.destroyed)
        workspace.dismiss()
    }

    // Mutation: the button is left out of the header's controller targets.
    @Test fun `a controller reaches the button while it shows, and not while it is hidden`() {
        val workspace = workspace()
        val root = AppPage(appScreen = true)
        workspace.show(1000, 2000) { root }
        val nav = OverlayWorkspace::class.java.getDeclaredField("navHost")
            .apply { isAccessible = true }.get(workspace) as WorkspaceNavHost
        fun targets() = nav.headerNavActions().map { it.view }

        assertTrue("precondition: the header is on screen", workspace.view("headerFrame").isShown)
        assertTrue(workspace.openInApp() in targets())

        root.host!!.push(AppPage(appScreen = false))
        assertFalse(workspace.openInApp() in targets())
        workspace.dismiss()
    }

    /** Lay the hosting activity's content out at [w] x [h]. */
    private fun layout(w: Int, h: Int) {
        container.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        container.layout(0, 0, w, h)
    }

    // The narrow case: a 360dp-wide screen, the card 12dp in from each
    // side, the Sentence/word switcher's 220dp in the header's middle.
    // Mutations: the button is set further in, or made wider, than the
    // back button on the other side.
    @Test
    @org.robolectric.annotation.Config(qualifiers = "w360dp-h640dp-mdpi")
    fun `on a 360dp screen the button sits clear of a 220dp switcher, as far from it as the back button is`() {
        val workspace = workspace()
        val page = AppPage(headerWidth = 220)
        workspace.show(360, 640) { page }
        layout(360, 640)

        val header = workspace.view("headerFrame")
        val button = workspace.openInApp()
        val back = workspace.view("backBtn")
        val switcher = page.headerView!!
        assertEquals("precondition: the card is the screen less its inset on each side", 336, header.width)
        assertEquals("precondition: the switcher is laid out", 220, switcher.width)
        assertTrue("clear of the switcher: ${switcher.right} to ${button.left}", switcher.right <= button.left)
        assertTrue("inside the card", button.right <= header.width)
        assertEquals(
            "the same room on each side of the switcher",
            switcher.left - back.right, button.left - switcher.right,
        )
        workspace.dismiss()
    }

    // Mutation: the title's room on the button's side is narrower than the
    // button's well.
    @Test
    @org.robolectric.annotation.Config(qualifiers = "w360dp-h640dp-mdpi")
    fun `a long title ends before the button`() {
        val workspace = workspace()
        workspace.show(360, 640) { AppPage(title = "A title far too long for the room a header has ".repeat(4)) }
        layout(360, 640)

        val title = workspace.view("titleView")
        val button = workspace.openInApp()
        assertTrue("precondition: the title fills its room", title.width > 100)
        assertTrue("the title ends before the button: ${title.right} to ${button.left}", title.right <= button.left)
        workspace.dismiss()
    }

    @Test fun `the screenshot crop page hides the header`() {
        val f = File(ctx.cacheDir, "screenshots/capture-d0.png")
        f.parentFile!!.mkdirs()
        ImageIO.write(BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", f)
        val args = Bundle().apply { putString(AnkiScreenshotState.ARG_SCREENSHOT_PATH, f.absolutePath) }
        val state = AnkiScreenshotState.open(ctx, args)!!
        assertTrue(ScreenshotCropPage(state).hidesHeader)
        state.release(ctx, final = true)
    }
}
