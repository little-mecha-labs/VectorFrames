package com.littlemechalabs.vectorframes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.littlemechalabs.vectorframes.core.ui.VectorFramesTheme
import com.littlemechalabs.vectorframes.feature.editor.EditorRoute
import com.littlemechalabs.vectorframes.feature.editor.editorScreen
import com.littlemechalabs.vectorframes.feature.home.HomeRoute
import com.littlemechalabs.vectorframes.feature.home.homeScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VectorFramesTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                ) {
                    homeScreen(onOpenDocument = { id -> navController.navigate(EditorRoute(id)) })
                    editorScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
