package com.moonlight.moonai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.moonlight.moonai.ui.chat.ChatScreen
import com.moonlight.moonai.ui.models.ImportModelScreen
import com.moonlight.moonai.ui.models.ModelLibraryScreen

sealed class Screen(val route: String) {
    data object Chat : Screen("chat")
    data object ModelLibrary : Screen("model_library")
    data object ImportModel : Screen("import_model")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Chat.route,
        modifier = modifier
    ) {
        composable(Screen.Chat.route) {
            ChatScreen(
                onNavigateToModels = {
                    navController.navigate(Screen.ModelLibrary.route)
                }
            )
        }

        composable(Screen.ModelLibrary.route) {
            ModelLibraryScreen(
                onNavigateToImport = {
                    navController.navigate(Screen.ImportModel.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.ImportModel.route) {
            ImportModelScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
