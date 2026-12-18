package com.example.myapplication.presentation.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.presentation.navigation.FocusFlowNavHost
import com.example.myapplication.presentation.theme.FocusFlowTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun FocusFlowRoot(viewModel: AppViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    FocusFlowTheme(darkTheme = isDark) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // The saved session and theme are read in a moment; until then only the background is shown.
            if (!state.isLoading) {
                FocusFlowNavHost(isSignedIn = state.isSignedIn, onScreenViewed = viewModel::onScreenViewed)
            }
        }
    }
}
