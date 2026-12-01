package com.playtranslate.ui

import android.Manifest
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * [RuntimePermissionActivity], the trampoline a floating-workspace page
 * asks a runtime permission through: it asks for the permission its launch
 * names, and answers the one-shot gate exactly once.
 */
@RunWith(RobolectricTestRunner::class)
class RuntimePermissionActivityTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        RuntimePermissionActivity.resultGate = null
    }

    // Mutation: the trampoline asks for RECORD_AUDIO whatever it was
    // launched for (the class it was made from).
    @Test
    fun `it asks Android for the permission its launch names`() {
        for (permission in listOf(Manifest.permission.RECORD_AUDIO, AnkiApp.KUMA3.permission)) {
            RuntimePermissionActivity.resultGate = {}
            val controller = Robolectric.buildActivity(
                RuntimePermissionActivity::class.java, RuntimePermissionActivity.intent(app, permission),
            ).setup()

            val asked = shadowOf(controller.get()).lastRequestedPermission
            assertEquals(listOf(permission), asked?.requestedPermissions?.toList())
            controller.pause().stop().destroy()
        }
    }

    // Mutations: a held permission is asked for again; the gate is answered
    // twice (finish and destroy both deliver), or not at all.
    @Test
    fun `a permission already held answers the gate once, with yes, and asks nothing`() {
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val answers = mutableListOf<Boolean>()
        RuntimePermissionActivity.resultGate = { answers += it }

        val controller = Robolectric.buildActivity(
            RuntimePermissionActivity::class.java,
            RuntimePermissionActivity.intent(app, Manifest.permission.RECORD_AUDIO),
        ).setup()

        assertTrue(controller.get().isFinishing)
        assertNull("nothing asked", shadowOf(controller.get()).lastRequestedPermission)
        controller.pause().stop().destroy()
        assertEquals(listOf(true), answers)
        assertNull("the gate is spent", RuntimePermissionActivity.resultGate)
    }

    // Mutation: a trampoline closed without an answer leaves its page parked
    // for good (the gate is what un-parks the workspace).
    @Test
    fun `closed with no answer, it answers the gate once, with no`() {
        val answers = mutableListOf<Boolean>()
        RuntimePermissionActivity.resultGate = { answers += it }
        val controller = Robolectric.buildActivity(
            RuntimePermissionActivity::class.java,
            RuntimePermissionActivity.intent(app, AnkiApp.ANKIDROID.permission),
        ).setup()

        controller.get().finish()
        controller.pause().stop().destroy()

        assertEquals(listOf(false), answers)
    }
}
