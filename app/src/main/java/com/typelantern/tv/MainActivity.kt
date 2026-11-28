package com.typelantern.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
    }
}
