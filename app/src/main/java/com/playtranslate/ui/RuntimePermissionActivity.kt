package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/**
 * Translucent trampoline for one runtime permission, launched from overlay
 * surfaces: the floating workspace's audio picker page and Anki page ask
 * RECORD_AUDIO for the game-audio switch, and the Anki page asks the chosen
 * Anki app's card permission. An overlay window can't run a permission
 * request itself (the standing doctrine: a surface must not offer a verb it
 * can't perform — this trampoline IS how the workspace performs it), so the
 * workspace PARKS its window under this activity while the system dialog is
 * up and un-parks from [resultGate] ([requestPermissionParked]).
 *
 * Activity hosts never come here: they run their own permission contract
 * ([AudioSourcePickerActivity]'s and [AnkiSettingsActivity]'s launchers).
 */
class RuntimePermissionActivity : ComponentActivity() {

    private var granted = false

    private val request =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { g ->
            granted = g
            finish()
        }

    /** One-shot [resultGate] delivery — finish() covers every close path;
     *  the onDestroy(isFinishing) call backs up task-swipe kills. NOT fired
     *  on configuration recreations (isFinishing false). */
    private fun deliverGateResult() {
        val gate = resultGate ?: return
        resultGate = null
        gate(granted)
    }

    override fun finish() {
        deliverGateResult()
        super.finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreation while the system dialog is up is recovered by the
        // registered launcher re-delivering its result.
        if (savedInstanceState != null) return
        val permission = intent.getStringExtra(EXTRA_PERMISSION)
        if (permission == null) {
            finish()
            return
        }
        if (ContextCompat.checkSelfPermission(this, permission)
            == PackageManager.PERMISSION_GRANTED
        ) {
            granted = true
            finish()
            return
        }
        request.launch(permission)
    }

    override fun onDestroy() {
        if (isFinishing) deliverGateResult()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_PERMISSION = "permission"

        /** The launch that asks for [permission]. The caller sets
         *  [resultGate] first and adds its own flags and display. */
        fun intent(ctx: Context, permission: String): Intent =
            Intent(ctx, RuntimePermissionActivity::class.java)
                .putExtra(EXTRA_PERMISSION, permission)

        /** One-shot result hook, invoked exactly once on the main thread as
         *  the trampoline finishes. Cleared on delivery AND overwritten by
         *  the next launch, so a stale hook can never receive a later
         *  grant's result. One hook serves every permission: the workspace
         *  is parked for as long as a request is up, so it cannot start a
         *  second one. */
        var resultGate: ((granted: Boolean) -> Unit)? = null
    }
}
