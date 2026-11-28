package com.typelantern.tv.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Detects an attached alphabetic (full) keyboard. TV remotes report non-alphabetic, so they don't count. */
object PhysicalKeyboard {
    // Some TV firmwares expose vendor pseudo-devices (remote bridges, IR receivers, "virtual-search")
    // that claim to be alphabetic keyboards. Ignore them by name.
    private val ignoredNames = Regex("virtual|vvkeyboard|vvmouse|keypad|ir receiver|remote|uinput|gpio", RegexOption.IGNORE_CASE)
    private val probeKeys = intArrayOf(KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_F)

    fun isConnected(): Boolean = InputDevice.getDeviceIds().any { id ->
        val device = InputDevice.getDevice(id) ?: return@any false
        !device.isVirtual &&
            !ignoredNames.containsMatchIn(device.name.orEmpty()) &&
            device.supportsSource(InputDevice.SOURCE_KEYBOARD) &&
            device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC &&
            device.hasKeys(*probeKeys).all { it }
    }
}

/** Live "is a physical keyboard connected" state; updates on USB/Bluetooth hot-plug. */
@Composable
fun rememberKeyboardConnected(): State<Boolean> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(PhysicalKeyboard.isConnected()) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { state.value = PhysicalKeyboard.isConnected() }
            override fun onInputDeviceRemoved(deviceId: Int) { state.value = PhysicalKeyboard.isConnected() }
            override fun onInputDeviceChanged(deviceId: Int) { state.value = PhysicalKeyboard.isConnected() }
        }
        manager.registerInputDeviceListener(listener, null)
        state.value = PhysicalKeyboard.isConnected()
        onDispose { manager.unregisterInputDeviceListener(listener) }
    }
    return state
}
