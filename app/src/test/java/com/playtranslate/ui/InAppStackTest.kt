package com.playtranslate.ui

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadows.ShadowAppTask
import java.util.IdentityHashMap

/**
 * [InAppStack]: a screen opened from over a game goes on the app's own
 * stack of screens, so it is still there when the user comes back to
 * PlayTranslate (2026-12-03). With the stack alive the screen is added to
 * it; with none the stack is started with the screen on it. Which task is
 * the stack is told by its first screen's task affinity, so a results or
 * review screen that was started by itself over a game, in a task of its
 * own, is never taken for it.
 *
 * What only a device can show is not here: that the system adds the screen
 * to the stack whatever affinity its activity declares, and brings the
 * stack to the front.
 */
@RunWith(RobolectricTestRunner::class)
@Config(shadows = [InAppStackTest.RecordingAppTask::class])
class InAppStackTest {

    /** The app's tasks as this test sets them: what each is rooted at, and
     *  every start asked of one. The framework's own stand-in starts
     *  through the context, which refuses a start with no new-task flag
     *  from outside an activity; a task's own start has no such rule. */
    @Implements(ActivityManager.AppTask::class)
    class RecordingAppTask {
        @RealObject lateinit var task: ActivityManager.AppTask

        @Implementation
        fun getTaskInfo(): ActivityManager.RecentTaskInfo? {
            // A task that is gone answers null by the platform's
            // documentation, or throws.
            if (task in answeringNull) return null
            return roots[task]?.let { root ->
                ActivityManager.RecentTaskInfo().apply { baseIntent = Intent().setComponent(root) }
            } ?: throw IllegalArgumentException("Unable to find task")
        }

        @Implementation
        fun startActivity(context: Context, intent: Intent, options: Bundle?) {
            if (task in gone) throw IllegalArgumentException("Unable to find task")
            starts += task to intent
        }

        companion object {
            val roots = IdentityHashMap<ActivityManager.AppTask, ComponentName>()
            val answeringNull = ArrayList<ActivityManager.AppTask>()
            val gone = ArrayList<ActivityManager.AppTask>()
            val starts = ArrayList<Pair<ActivityManager.AppTask, Intent>>()
        }
    }

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        RecordingAppTask.roots.clear()
        RecordingAppTask.answeringNull.clear()
        RecordingAppTask.gone.clear()
        RecordingAppTask.starts.clear()
        while (shadowOf(app).nextStartedActivity != null) Unit
    }

    @After
    fun tearDown() {
        shadowOf(app.getSystemService(ActivityManager::class.java)).setAppTasks(emptyList())
    }

    /** A task of the app's whose first screen is [root]; null for one that
     *  is gone by the time it is asked what it holds. */
    private fun task(root: Class<*>?): ActivityManager.AppTask =
        ShadowAppTask.newInstance().also {
            if (root != null) RecordingAppTask.roots[it] = ComponentName(app, root)
        }

    private fun alive(vararg tasks: ActivityManager.AppTask) =
        shadowOf(app.getSystemService(ActivityManager::class.java)).setAppTasks(tasks.toList())

    private fun screen() = Intent(app, AnkiSettingsActivity::class.java)

    /** Every activity started through the context, oldest first (the
     *  shadow hands back the latest start first). */
    private fun startedFresh(): List<Intent> =
        generateSequence { shadowOf(app).nextStartedActivity }.toList().reversed()

    // Mutations: the stack is started anew whether or not it is alive; the
    // screen is not marked as on the app's stack.
    @Test
    fun `with the app's stack alive the screen is added to it and nothing else is started`() {
        val stack = task(MainActivity::class.java)
        alive(stack)
        val screen = screen()

        InAppStack.open(app, screen)

        assertEquals(1, RecordingAppTask.starts.size)
        assertSame(stack, RecordingAppTask.starts[0].first)
        assertSame(screen, RecordingAppTask.starts[0].second)
        assertTrue("it says it is on the app's stack", InAppStack.holds(RecordingAppTask.starts[0].second))
        assertFalse("a launch from anywhere else does not", InAppStack.holds(screen()))
        assertTrue("no second main screen, no task of the screen's own", startedFresh().isEmpty())
    }

    // Mutations: the first of the app's tasks is taken for the stack; only
    // a task rooted at the main screen is.
    @Test
    fun `the stack is the task whose first screen has the app's affinity, not a results or review screen's own task`() {
        val results = task(TranslationResultActivity::class.java)
        val review = task(WordAnkiReviewActivity::class.java)
        val stack = task(MainActivity::class.java)
        alive(results, review, stack)

        InAppStack.open(app, screen())
        assertSame(stack, RecordingAppTask.starts.single().first)

        // A stack that a settings page roots (it was opened from over a
        // game with the app's main screen gone) is the app's stack too.
        RecordingAppTask.starts.clear()
        val settings = task(TranslationServicesActivity::class.java)
        alive(results, settings)
        InAppStack.open(app, screen())
        assertSame(settings, RecordingAppTask.starts.single().first)
    }

    // Mutations: the screen is started alone, in a task of its own; the
    // main screen is started with an intent the launcher's would not match.
    @Test
    fun `with no stack alive it is started with the screen on it, the main screen under it as the launcher starts it`() {
        // A screen by itself over a game is no stack.
        alive(task(SentenceAnkiReviewActivity::class.java))
        val screen = screen()

        InAppStack.open(app, screen)

        assertTrue(RecordingAppTask.starts.isEmpty())
        val started = startedFresh()
        assertEquals(2, started.size)
        val main = started[0]
        assertEquals(MainActivity::class.java.name, main.component?.className)
        assertEquals(Intent.ACTION_MAIN, main.action)
        assertEquals(setOf(Intent.CATEGORY_LAUNCHER), main.categories)
        assertTrue("it starts the stack", main.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertSame("then the screen, on top of it", screen, started[1])
        assertTrue("which says it is on the app's stack", InAppStack.holds(started[1]))
        assertEquals("which asks for no task of its own", 0, started[1].flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // Mutations: a stack that went between the listing and the start leaves
    // the tap with nothing opened; a task that throws when asked what it
    // holds stops the open; one that answers null does.
    @Test
    fun `a stack that is gone by the start, or by the time it is asked what it holds, is started anew`() {
        val stack = task(MainActivity::class.java)
        RecordingAppTask.gone += stack
        alive(stack)
        InAppStack.open(app, screen())
        assertTrue(RecordingAppTask.starts.isEmpty())
        assertEquals(2, startedFresh().size)

        alive(task(root = null))
        InAppStack.open(app, screen())
        assertTrue(RecordingAppTask.starts.isEmpty())
        assertEquals(2, startedFresh().size)

        // Gone the other way the platform has of saying it: no answer.
        val silent = task(MainActivity::class.java)
        RecordingAppTask.answeringNull += silent
        alive(silent)
        InAppStack.open(app, screen())
        assertTrue(RecordingAppTask.starts.isEmpty())
        assertEquals(2, startedFresh().size)
    }

    // Mutation: the main screen's entry loses alwaysRetainTaskState.
    @Test
    fun `the manifest declares the screens by themselves with no affinity, the app's own with its own, and the stack kept`() {
        val own = app.applicationInfo.taskAffinity
        assertEquals(app.packageName, own)
        fun affinity(c: Class<*>) = app.packageManager.getActivityInfo(ComponentName(app, c), 0).taskAffinity
        assertEquals(own, affinity(MainActivity::class.java))
        assertEquals(own, affinity(AnkiSettingsActivity::class.java))
        assertEquals(own, affinity(LanguageSetupActivity::class.java))
        for (alone in listOf(
            TranslationResultActivity::class.java,
            WordAnkiReviewActivity::class.java,
            SentenceAnkiReviewActivity::class.java,
        )) {
            assertTrue("${alone.simpleName} has no affinity", affinity(alone).isNullOrEmpty())
        }
        // The platform may otherwise clear the stack down to its main
        // screen when the user comes back from the launcher after a long
        // while, taking the screen put on it away.
        val main = app.packageManager.getActivityInfo(ComponentName(app, MainActivity::class.java), 0)
        assertTrue(
            "the main screen keeps its stack",
            main.flags and ActivityInfo.FLAG_ALWAYS_RETAIN_TASK_STATE != 0,
        )
    }
}
