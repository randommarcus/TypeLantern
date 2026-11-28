package com.keyquest.tv

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import com.keyquest.tv.data.KeyQuestDatabase
import com.keyquest.tv.data.ProfileRepository
import com.keyquest.tv.data.SettingsRepository
import com.keyquest.tv.data.StatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Hand-rolled DI: one container owned by the Application. */
class AppContainer(context: Context) {
    private val db = Room.databaseBuilder(context, KeyQuestDatabase::class.java, "keyquest.db").build()
    private val prefs = context.getSharedPreferences("keyquest", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(prefs)
    val profiles = ProfileRepository(db.profileDao(), prefs, scope)
    val stats = StatsRepository(db)
}

class KeyQuestApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

@Composable
fun rememberContainer(): AppContainer =
    (LocalContext.current.applicationContext as KeyQuestApplication).container
