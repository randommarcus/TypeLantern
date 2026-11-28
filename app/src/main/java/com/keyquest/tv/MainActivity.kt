package com.keyquest.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.keyquest.tv.ui.KeyQuestApp
import com.keyquest.tv.ui.theme.KeyQuestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeyQuestTheme {
                KeyQuestApp()
            }
        }
        // Compose paints a full-screen backdrop; dropping the window background saves a full-screen fill per frame.
        window.setBackgroundDrawable(null)
    }
}
