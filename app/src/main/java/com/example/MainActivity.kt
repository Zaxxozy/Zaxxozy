package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.PuzzleInputScreen
import com.example.ui.screens.SolutionPlayerScreen
import com.example.ui.theme.CubeSolveTheme
import com.example.viewmodel.PuzzleViewModel

private object AppRoutes {
    const val CATALOG = "catalog"
    const val INPUT = "input"
    const val CAMERA = "camera"
    const val PLAYER = "player"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CubeSolveTheme {
                CubeSolveApp()
            }
        }
    }
}

@Composable
fun CubeSolveApp(
    viewModel: PuzzleViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = AppRoutes.CATALOG
    ) {
        composable(AppRoutes.CATALOG) {
            CatalogScreen(
                onPuzzleSelected = { type ->
                    viewModel.selectPuzzle(type)
                    navController.navigate(AppRoutes.INPUT)
                },
                onPatternSelected = { pattern ->
                    viewModel.openPatternPlayer(pattern)
                    navController.navigate(AppRoutes.PLAYER)
                }
            )
        }

        composable(AppRoutes.INPUT) {
            PuzzleInputScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSelectColor = viewModel::selectColor,
                onStickerTap = viewModel::paintSticker,
                onScramble = viewModel::scrambleCurrentPuzzle,
                onReset = viewModel::resetToSolved,
                onClear = viewModel::clearToBlank,
                onOpenCamera = { navController.navigate(AppRoutes.CAMERA) },
                onSolve = {
                    viewModel.solveCurrentPuzzle {
                        navController.navigate(AppRoutes.PLAYER)
                    }
                }
            )
        }

        composable(AppRoutes.CAMERA) {
            CameraScannerScreen(
                puzzleType = uiState.selectedType,
                onBack = { navController.popBackStack() },
                onFaceCaptured = viewModel::applyCapturedFace
            )
        }

        composable(AppRoutes.PLAYER) {
            SolutionPlayerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
