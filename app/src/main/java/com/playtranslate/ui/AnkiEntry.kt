package com.playtranslate.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.Display
import com.playtranslate.PlayTranslateApplication

/**
 * Shows the Anki page where a card editor would have opened: what EVERY
 * add-to-Anki action does while the chosen Anki app is not ready
 * ([com.playtranslate.AnkiManager.isReady]). The page says what is missing
 * and offers the one action that fixes it ([AnkiSettingsContent]), so no
 * surface shows an alert, a rationale or a permission prompt of its own.
 *
 * Presented the way the caller's card editor is. Over a game it is a page
 * of the floating workspace ([route] can present: [AnkiSettingsPage]).
 * Inside the app it is the pushed [AnkiSettingsActivity]: started from the
 * Activity behind [ctx] when there is one, so it lands on that Activity's
 * task and Back returns to the screen the action came from (a sheet or a
 * lens hosted in an Activity hands over a context that wraps it); else as
 * a new task on the display PlayTranslate is in front on, or [displayId],
 * the recipe of the card review activities.
 *
 * Returns what a card editor's present returns: true when a workspace
 * page was presented (the caller's surface stays up under it), false when
 * an Activity was launched, after the route's
 * [WorkspaceRoute.prepareActivityLaunch]. A caller reacts to it exactly as
 * it does for its editor.
 *
 * [screenshotPath] is the workspace's frosted ground, as for the editor.
 */
fun showAnkiSetup(
    ctx: Context,
    route: WorkspaceRoute,
    displayId: Int,
    screenshotPath: String? = null,
): Boolean {
    if (route.present(screenshotPath) { AnkiSettingsPage() }) return true
    route.prepareActivityLaunch()
    val activity = ctx.findActivity()
    if (activity != null) {
        activity.startActivity(Intent(activity, AnkiSettingsActivity::class.java))
    } else {
        val app = ctx.applicationContext
        val targetDisplay = PlayTranslateApplication.foregroundDisplayId() ?: displayId
        app.startActivity(
            Intent(app, AnkiSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplay).toBundle(),
        )
    }
    return false
}

/** [showAnkiSetup] from a screen of the app itself: the pushed page over
 *  [activity], Back returning to it. */
fun showAnkiSetup(activity: Activity) {
    // No workspace from inside the app, and so no display to pick.
    showAnkiSetup(activity, WorkspaceRoute.None, Display.DEFAULT_DISPLAY)
}

/** The Activity this context is, or wraps (a themed wrapper around one);
 *  null for a service's or the application's. */
private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
