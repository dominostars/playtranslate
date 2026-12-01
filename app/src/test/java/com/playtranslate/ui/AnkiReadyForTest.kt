package com.playtranslate.ui

import android.app.Application
import android.content.pm.PackageInfo
import com.playtranslate.AnkiApp
import org.robolectric.Shadows.shadowOf

/** [ankiApp] is on the device (the package manager's shadow), without its
 *  permission: [com.playtranslate.AnkiReadiness.NEEDS_PERMISSION]. */
fun installAnkiAppForTest(app: Application, ankiApp: AnkiApp = AnkiApp.ANKIDROID) {
    shadowOf(app.packageManager).installPackage(PackageInfo().apply { packageName = ankiApp.packageName })
}

/** [ankiApp] installed and its card permission allowed: what
 *  [com.playtranslate.AnkiManager.isReady] asks of the chosen app. A test's
 *  application starts with neither. */
fun makeAnkiReadyForTest(app: Application, ankiApp: AnkiApp = AnkiApp.ANKIDROID) {
    installAnkiAppForTest(app, ankiApp)
    shadowOf(app).grantPermissions(ankiApp.permission)
}
