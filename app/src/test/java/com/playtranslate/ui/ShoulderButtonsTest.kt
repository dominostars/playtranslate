package com.playtranslate.ui

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowInputDevice
import org.robolectric.util.ReflectionHelpers

/**
 * [hasShoulderButtons]: a connected game controller that declares both L1
 * and R1, and nothing less: no device, a controller that declares neither
 * or one of them, or a device that declares both and is no game controller.
 */
@RunWith(RobolectricTestRunner::class)
class ShoulderButtonsTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val input get() = shadowOf(ctx.getSystemService(InputManager::class.java))

    private fun attach(id: Int, sources: Int, vararg keys: Int) {
        val device = ShadowInputDevice.makeInputDeviceNamed("device $id")
        ReflectionHelpers.setField(device, "mId", id)
        ReflectionHelpers.setField(device, "mSources", sources)
        input.addInputDevice(device)
        input.addInputDeviceKeys(id, keys)
    }

    private val l1 = KeyEvent.KEYCODE_BUTTON_L1
    private val r1 = KeyEvent.KEYCODE_BUTTON_R1

    @Test fun `no device has none`() {
        assertEquals(false, hasShoulderButtons(ctx))
    }

    @Test fun `a controller that declares L1 and R1 has them`() {
        attach(42, InputDevice.SOURCE_GAMEPAD, KeyEvent.KEYCODE_BUTTON_A, l1, r1)
        assertEquals(true, hasShoulderButtons(ctx))
    }

    @Test fun `a controller with other sources beside the gamepad's counts`() {
        attach(42, InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK or InputDevice.SOURCE_KEYBOARD, l1, r1)
        assertEquals(true, hasShoulderButtons(ctx))
    }

    @Test fun `a controller that declares neither, or one of the two, has none`() {
        attach(42, InputDevice.SOURCE_GAMEPAD, KeyEvent.KEYCODE_BUTTON_A)
        attach(43, InputDevice.SOURCE_GAMEPAD, l1)
        attach(44, InputDevice.SOURCE_GAMEPAD, r1)
        assertEquals("one button on each of two controllers is no pair", false, hasShoulderButtons(ctx))
    }

    @Test fun `a device that is no game controller has none, whatever it declares`() {
        attach(42, InputDevice.SOURCE_KEYBOARD, l1, r1)
        assertEquals(false, hasShoulderButtons(ctx))
    }

    @Test fun `one controller with the pair is enough among others without`() {
        attach(42, InputDevice.SOURCE_KEYBOARD)
        attach(43, InputDevice.SOURCE_GAMEPAD, KeyEvent.KEYCODE_BUTTON_A)
        attach(44, InputDevice.SOURCE_GAMEPAD, l1, r1)
        assertEquals(true, hasShoulderButtons(ctx))
    }
}
