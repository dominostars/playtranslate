package com.playtranslate.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.playtranslate.MainActivity

/**
 * Puts a screen on the app's own stack of screens from over a game: where
 * the workspace header's open-in-full button opens a page's screen in the
 * app ([WorkspacePage.appScreen]).
 *
 * The app's stack is the task its main screen roots, the one the launcher
 * icon and Recents bring back. A screen put on top of it is still there
 * when the user comes back to PlayTranslate, however long they were in the
 * game, and Back from it goes to the app's screen beneath it (the main
 * screen, when nothing else was open). That is the ruling this follows
 * (2026-12-03): the page still being there on coming back matters more
 * than Back going straight to the game.
 *
 * It is not what a plain start from over a game gives. The results and
 * card review activities are declared with no task affinity and out of
 * Recents, for the launches that show them as a screen by itself over a
 * game: started that way each sits in a task of its own that nothing leads
 * back to once it is left, neither Recents nor the app's icon. So the
 * screen is started INTO the app's stack, which works whatever affinity
 * its activity declares:
 *  - with the stack alive, [ActivityManager.AppTask.startActivity] adds
 *    the screen to it and brings it to the front, on the display it is on
 *    (the stack is not moved to another one);
 *  - with none (the app was swiped out of Recents while its services run),
 *    the stack is started with the screen on it: the main screen
 *    underneath, which is built only once the user backs into it
 *    ([Context.startActivities]), on the display the system picks.
 *
 * From the platform's documentation and the manifest, not from a device.
 */
internal object InAppStack {
    private const val TAG = "InAppStack"

    /** On the launch intent of every screen [open] starts ([holds]). */
    private const val EXTRA_ON_APP_STACK = "extra_on_app_stack"

    /**
     * True for a screen [open] put on the app's stack, told by its launch
     * intent, which a screen built again still has. The user finds such a
     * screen again and comes back to it, so it is not one a later launch
     * of its kind may finish in its place. The results and card review
     * screens ask this before they register as the current one
     * ([CurrentActivityTracker]): a launch of one as a screen by itself,
     * from over a game or from a lens inside one of the app's screens,
     * finishes the current one first.
     */
    fun holds(launch: Intent): Boolean = launch.getBooleanExtra(EXTRA_ON_APP_STACK, false)

    /** Open [screen] on top of the app's stack. [screen] says what to open
     *  and nothing of where: no new-task flag. */
    fun open(context: Context, screen: Intent) {
        val app = context.applicationContext
        screen.putExtra(EXTRA_ON_APP_STACK, true)
        val stack = stackOf(app)
        if (stack != null) {
            try {
                stack.startActivity(app, screen, null)
                return
            } catch (e: IllegalArgumentException) {
                // The stack went between the listing and the start (its
                // last screen finished): start it anew, below.
                Log.w(TAG, "the app's stack was gone at the start", e)
            }
        }
        // The launcher's own intent for the main screen, so the icon finds
        // this stack as the one it started.
        val main = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClass(app, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivities(arrayOf(main, screen))
    }

    /**
     * The app's own stack, if it is alive: the task whose first screen is
     * declared with the app's task affinity, as the main screen and the
     * settings pages are. Not a task of a screen declared with none (a
     * results or review screen started by itself over a game), which the
     * app's task list holds too. A task that went since the listing is
     * passed over: asked what it holds, it answers null by the platform's
     * documentation, or throws.
     */
    private fun stackOf(app: Context): ActivityManager.AppTask? {
        val own = app.applicationInfo.taskAffinity ?: return null
        val tasks = app.getSystemService(ActivityManager::class.java)?.appTasks ?: return null
        return tasks.firstOrNull { task ->
            try {
                val first = task.taskInfo?.baseIntent?.component ?: return@firstOrNull false
                app.packageManager.getActivityInfo(first, 0).taskAffinity == own
            } catch (e: IllegalArgumentException) {
                false   // the task is gone
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
