package com.playtranslate.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Looper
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * A page that has done what it was opened for finishes itself
 * ([WorkspaceHost.finish]): a card editor whose card was saved. What was on
 * show before it comes back: the page beneath it, or, where it was the
 * first page, whatever the workspace's close by the user brings back. The
 * page is named, so a page that has already left takes nothing with it.
 */
@RunWith(RobolectricTestRunner::class)
class WorkspaceFinishTest {

    class Host : Activity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PlayTranslate)
            super.onCreate(savedInstanceState)
        }
    }

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private class Page(private val name: String) : WorkspacePage {
        var host: WorkspaceHost? = null
        var destroyed = false
        override fun title(ctx: Context): CharSequence = name
        override fun onCreateView(ctx: Context, parent: ViewGroup, host: WorkspaceHost): View {
            this.host = host
            return View(ctx)
        }
        override fun onDestroy() { destroyed = true }
    }

    private var closedByItself = 0

    /** A workspace showing [first], with [more] pushed over it in order. */
    private fun workspace(first: Page, vararg more: Page): OverlayWorkspace {
        val activity = Robolectric.buildActivity(Host::class.java).setup().get()
        val container = FrameLayout(activity)
        activity.setContentView(container)
        val workspace = OverlayWorkspace(
            activity, activity.getSystemService(WindowManager::class.java), Display.DEFAULT_DISPLAY,
            OverlayHost(ctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY),
            sheetHost = ActivitySheetHost(container),
        )
        workspace.onDismiss = { closedByItself++ }
        workspace.show(1000, 2000) { first }
        more.forEach { first.host!!.push(it) }
        settle()
        return workspace
    }

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))

    private fun OverlayWorkspace.pages(): List<WorkspacePage> {
        val stack = OverlayWorkspace::class.java.getDeclaredField("stack")
            .apply { isAccessible = true }.get(this) as List<*>
        return stack.map { entry ->
            entry!!.javaClass.getDeclaredField("page").apply { isAccessible = true }.get(entry) as WorkspacePage
        }
    }

    // Mutations: the whole workspace closes, the page beneath with it; the
    // finished page is left up.
    @Test fun `a page that finishes over another leaves that one on show, and the workspace up`() {
        val word = Page("word")
        val editor = Page("editor")
        val workspace = workspace(word, editor)

        editor.host!!.finish(editor)
        settle()

        assertEquals(listOf<WorkspacePage>(word), workspace.pages())
        assertTrue(editor.destroyed)
        assertFalse(word.destroyed)
        assertEquals("the workspace did not close", 0, closedByItself)
        workspace.dismiss()
    }

    // A deck picker opened while the card was being sent. Mutations: the
    // picker is what goes, and the editor stays with its card sent; the
    // picker is left over the page beneath.
    @Test fun `a page that finishes under one it pushed takes that one with it`() {
        val word = Page("word")
        val editor = Page("editor")
        val picker = Page("picker")
        val workspace = workspace(word, editor, picker)

        editor.host!!.finish(editor)
        settle()

        assertEquals(listOf<WorkspacePage>(word), workspace.pages())
        assertTrue(editor.destroyed)
        assertTrue(picker.destroyed)
        assertEquals(0, closedByItself)
        workspace.dismiss()
    }

    // Mutation: the first page finishing leaves an empty workspace up, or
    // closes it as a teardown that tells nobody.
    @Test fun `the first page finishing closes the workspace as the user's close does`() {
        val editor = Page("editor")
        workspace(editor)

        editor.host!!.finish(editor)
        settle()

        assertTrue(editor.destroyed)
        assertEquals("closed, and said so once", 1, closedByItself)
    }

    // The page stays on the screen for its exit, off the stack. Mutation:
    // "finish" pops whatever is on top, so the second call takes the page
    // beneath.
    @Test fun `a page that finishes twice takes nothing but itself`() {
        val word = Page("word")
        val editor = Page("editor")
        val workspace = workspace(word, editor)

        editor.host!!.finish(editor)
        editor.host!!.finish(editor)
        settle()

        assertEquals(listOf<WorkspacePage>(word), workspace.pages())
        assertSame(word, workspace.pages().single())
        assertFalse(word.destroyed)
        assertEquals(0, closedByItself)
        workspace.dismiss()
    }
}
