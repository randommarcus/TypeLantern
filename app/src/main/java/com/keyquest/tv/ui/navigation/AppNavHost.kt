package com.keyquest.tv.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.keyquest.tv.ui.screens.HomeScreen
import com.keyquest.tv.ui.screens.PlaceholderScreen

/**
 * Back from [Routes.HOME] (the root) finishes the activity, returning to the Android TV launcher,
 * which is what the Play Store TV guidelines expect.
 */
@Composable
fun AppNavHost(hasKeyboard: Boolean, modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }

    NavHost(navController = nav, startDestination = Routes.HOME, modifier = modifier) {
        composable(Routes.HOME) {
            HomeScreen(hasKeyboard = hasKeyboard, onNavigate = { nav.navigate(it) })
        }
        composable(Routes.LEARN) {
            PlaceholderScreen("Learn", "Courses arrive in Phase 3.", back)
        }
        composable(Routes.REVIEW) {
            PlaceholderScreen("Smart Review", "Adaptive review arrives in Phase 3.", back)
        }
        composable(Routes.TESTS) {
            PlaceholderScreen("Typing Tests", "Timed tests arrive in Phase 4.", back)
        }
        composable(Routes.GAMES) {
            PlaceholderScreen("Games", "Typing games arrive in Phase 5.", back)
        }
        composable(Routes.PROGRESS) {
            PlaceholderScreen("Progress", "Analytics arrive in Phase 4.", back)
        }
        composable(Routes.SETTINGS) {
            PlaceholderScreen(
                title = "Settings",
                note = "Full settings arrive in later phases.",
                onBack = back,
                details = listOf(
                    "Keyboard: " + if (hasKeyboard) "physical keyboard connected" else "no physical keyboard detected",
                    "Layout: US QWERTY",
                ),
            )
        }
    }
}
