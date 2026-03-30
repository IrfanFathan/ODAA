package com.odaa.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.odaa.app.ui.bins.BinConfigScreen
import com.odaa.app.ui.camera.CameraScreen
import com.odaa.app.ui.model.ModelScreen
import com.odaa.app.ui.settings.SettingsScreen

/**
 * Navigation route definitions for the app.
 */
object Routes {
    const val CAMERA = "camera"
    const val SETTINGS = "settings"
    const val BIN_CONFIG = "bin_config"
    const val MODEL_MANAGEMENT = "model_management"
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.CAMERA,
        modifier = modifier
    ) {
        composable(Routes.CAMERA) {
            CameraScreen(
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                onNavigateToBins = { navController.navigate(Routes.BIN_CONFIG) },
                onNavigateToModel = { navController.navigate(Routes.MODEL_MANAGEMENT) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.BIN_CONFIG) {
            BinConfigScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.MODEL_MANAGEMENT) {
            ModelScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
