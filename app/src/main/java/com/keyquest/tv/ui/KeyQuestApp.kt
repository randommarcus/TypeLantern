package com.keyquest.tv.ui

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
import com.keyquest.tv.input.rememberKeyboardConnected
import com.keyquest.tv.ui.components.Backdrop
import com.keyquest.tv.ui.navigation.AppNavHost

@Composable
fun KeyQuestApp() {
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
