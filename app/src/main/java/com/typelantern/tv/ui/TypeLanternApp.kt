package com.typelantern.tv.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.typelantern.tv.input.rememberKeyboardConnected
import com.typelantern.tv.ui.components.Backdrop
import com.typelantern.tv.ui.navigation.AppNavHost

@Composable
fun TypeLanternApp() {
    val hasKeyboard by rememberKeyboardConnected()
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Physical keyboard: Esc acts as Back. Arrows + Enter already map to D-pad + Select in Android.
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                    backDispatcher?.onBackPressed()
                    true
                } else {
                    false
                }
            },
    ) {
        Backdrop()
        AppNavHost(hasKeyboard = hasKeyboard)
    }
}
