package com.littlemechalabs.vectorframes.feature.home

import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

fun NavGraphBuilder.homeScreen(onOpenDocument: (id: String) -> Unit) {
    composable<HomeRoute> {
        val viewModel: HomeViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        // Reload whenever the screen comes back (after editing, renaming elsewhere, etc.).
        LifecycleResumeEffect(Unit) {
            viewModel.refresh()
            onPauseOrDispose {}
        }
        HomeScreen(
            state = state,
            onNewDocument = { viewModel.createDocument(onCreated = onOpenDocument) },
            onOpenDocument = onOpenDocument,
        )
    }
}
