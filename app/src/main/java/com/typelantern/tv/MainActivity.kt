package com.typelantern.tv

import android.os.Bundle
import android.view.KeyEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.typelantern.tv.input.CapsLock
import com.typelantern.tv.ui.TypeLanternApp
import com.typelantern.tv.ui.theme.TypeLanternTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TypeLanternTheme {
                TypeLanternApp()
            }
        }
        // Compose paints a full-screen backdrop; dropping the window background saves a full-screen fill per frame.
        window.setBackgroundDrawable(null)
        // See every key first (including Caps Lock itself) so the Caps Lock chip updates live.
        val callback = window.callback
        window.callback = object : Window.Callback by callback {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                CapsLock.onKeyEvent(event)
                return callback.dispatchKeyEvent(event)
            }
        }
    }
}
