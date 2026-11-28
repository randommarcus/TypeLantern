package com.typelantern.tv

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import com.typelantern.tv.analytics.TestText
import com.typelantern.tv.audio.SoundFx
import com.typelantern.tv.curriculum.Curriculum
import com.typelantern.tv.curriculum.CurriculumParser
import com.typelantern.tv.data.TypeLanternDatabase
import com.typelantern.tv.data.MIGRATION_1_2
import com.typelantern.tv.data.ProfileRepository
import com.typelantern.tv.data.ProgressRepository
import com.typelantern.tv.data.SettingsRepository
import com.typelantern.tv.data.StatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Hand-rolled DI: one container owned by the Application. */
class AppContainer(context: Context) {
    private val db = Room.databaseBuilder(context, TypeLanternDatabase::class.java, "typelantern.db")
        .addMigrations(MIGRATION_1_2)
        .build()
    private val prefs = context.getSharedPreferences("typelantern", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(prefs)
    val profiles = ProfileRepository(db.profileDao(), prefs, scope)
    val stats = StatsRepository(db)
    val progress = ProgressRepository(db.progressDao())

    /** Opens the database (runs migrations) so the first query doesn't pay for it. Call off the main thread. */
    fun warmUpDb() {
        db.openHelper.writableDatabase
    }

    /** Course JSON + word list, parsed once (small: a few KB). */
    val curriculum: Curriculum by lazy { CurriculumParser.load(context) }

    /** Sound effects; created on first use (synthesizes its WAVs on a background thread). */
    val sound: SoundFx by lazy { SoundFx(context, settings) }

    /** Typing-test passages (assets/curriculum/passages.txt, blank-line separated). */
    val passages: List<String> by lazy {
        TestText.passages(context.assets.open("curriculum/passages.txt").bufferedReader().use { it.readText() })
    }
}

class TypeLanternApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Warm up off the main thread so the first Learn/lesson/game screen doesn't hitch on parsing,
        // opening SQLite or creating SoundPool.
        Thread {
            container.curriculum
            container.sound
            container.passages
            container.warmUpDb()
        }.apply { name = "warm-up"; priority = Thread.MIN_PRIORITY + 1 }.start()
    }
}

@Composable
fun rememberContainer(): AppContainer =
    (LocalContext.current.applicationContext as TypeLanternApplication).container
