package com.typelantern.tv.input

import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Live Caps Lock state, fed from the window key callback in [com.typelantern.tv.MainActivity] so it updates on the Caps Lock
 * key itself (down and up), not only on the next character. Android exposes the state only through key events.
 */
object CapsLock {
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on

    fun onKeyEvent(event: KeyEvent) {
        val state = event.isCapsLockOn
        if (_on.value != state) _on.value = state
    }
}
