package com.typelantern.tv.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.typelantern.tv.ui.screens.CustomReviewPickerScreen
import com.typelantern.tv.ui.screens.DiplomaScreen
import com.typelantern.tv.ui.screens.GamePlayScreen
import com.typelantern.tv.ui.screens.GamesScreen
import com.typelantern.tv.ui.screens.ProgressScreen
import com.typelantern.tv.ui.screens.TestPlayScreen
import com.typelantern.tv.ui.screens.TestsScreen
import com.typelantern.tv.ui.screens.HomeScreen
import com.typelantern.tv.ui.screens.LearnScreen
import com.typelantern.tv.ui.screens.LessonListScreen
import com.typelantern.tv.ui.screens.LessonScreen
import com.typelantern.tv.ui.screens.PlaceholderScreen
import com.typelantern.tv.ui.screens.ProfilesScreen
import com.typelantern.tv.ui.screens.RenameProfileScreen
import com.typelantern.tv.ui.screens.ReviewHubScreen
import com.typelantern.tv.ui.screens.ReviewPlayScreen
import com.typelantern.tv.ui.screens.SettingsScreen

private fun NavBackStackEntry.arg(name: String) = arguments?.getString(name).orEmpty()

/**
 * Back from [Routes.HOME] (the root) finishes the activity, returning to the Android TV launcher,
 * which is what the Play Store TV guidelines expect.
 */
@Composable
fun AppNavHost(hasKeyboard: Boolean, modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }

    // Short fades: the default 700 ms cross-fade composites two full screens per frame, which stutters on budget TVs.
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        modifier = modifier,
        enterTransition = { fadeIn(tween(160)) },
        exitTransition = { fadeOut(tween(120)) },
        popEnterTransition = { fadeIn(tween(160)) },
        popExitTransition = { fadeOut(tween(120)) },
    ) {
        composable(Routes.HOME) {
            HomeScreen(hasKeyboard = hasKeyboard, onNavigate = { nav.navigate(it) })
        }
        composable(Routes.LEARN) { LearnScreen(onOpenCourse = { nav.navigate(Routes.course(it)) }) }
        composable(Routes.COURSE) { e ->
            val courseId = e.arg("courseId")
            LessonListScreen(courseId, onOpenLesson = { nav.navigate(Routes.lesson(courseId, it)) })
        }
        composable(Routes.LESSON) { e ->
            val courseId = e.arg("courseId")
            LessonScreen(
                courseId = courseId,
                lessonId = e.arg("lessonId"),
                hasKeyboard = hasKeyboard,
                // Replace the finished lesson so Back returns to the lesson list.
                onNext = { next ->
                    nav.navigate(Routes.lesson(courseId, next)) { popUpTo(Routes.LESSON) { inclusive = true } }
                },
                onBack = back,
            )
        }
        composable(Routes.REVIEW) {
            ReviewHubScreen(
                onSmart = { nav.navigate(Routes.reviewPlay("smart")) },
                onCustom = { nav.navigate(Routes.REVIEW_PICK) },
            )
        }
        composable(Routes.REVIEW_PICK) {
            CustomReviewPickerScreen(onStart = { keys ->
                nav.navigate(Routes.reviewPlay("custom", keys)) { popUpTo(Routes.REVIEW_PICK) { inclusive = true } }
            })
        }
        composable(Routes.REVIEW_PLAY) { e ->
            val keys = e.arg("keys").split(",").mapNotNull { it.toIntOrNull()?.toChar() }
            ReviewPlayScreen(mode = e.arg("mode"), customKeys = keys, hasKeyboard = hasKeyboard, onBack = back)
        }
        composable(Routes.PROFILES) { ProfilesScreen(onRename = { nav.navigate(Routes.rename(it)) }) }
        composable(Routes.RENAME) { e -> RenameProfileScreen(e.arg("id").toLongOrNull() ?: -1L, onDone = back) }
        composable(Routes.SETTINGS) { SettingsScreen(hasKeyboard = hasKeyboard) }
        composable(Routes.TESTS) { TestsScreen(onStart = { nav.navigate(Routes.test(it)) }) }
        composable(Routes.TEST_PLAY) { e ->
            TestPlayScreen(
                minutes = e.arg("minutes").toIntOrNull() ?: 1,
                hasKeyboard = hasKeyboard,
                onCertificate = { nav.navigate(Routes.DIPLOMA) },
                onBack = back,
            )
        }
        composable(Routes.PROGRESS) { ProgressScreen(onCertificate = { nav.navigate(Routes.DIPLOMA) }) }
        composable(Routes.DIPLOMA) { DiplomaScreen() }
        composable(Routes.GAMES) {
            GamesScreen(
                onPlay = { id, all -> nav.navigate(Routes.game(id, all)) },
                onLearn = { nav.navigate(Routes.LEARN) { popUpTo(Routes.GAMES) { inclusive = true } } },
            )
        }
        composable(Routes.GAME_PLAY) { e ->
            GamePlayScreen(gameId = e.arg("gameId"), allKeys = e.arg("all") == "true", hasKeyboard = hasKeyboard, onBack = back)
        }
    }
}
