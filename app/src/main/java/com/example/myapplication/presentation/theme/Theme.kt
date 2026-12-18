package com.example.myapplication.presentation.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun FocusFlowTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    val window = LocalActivity.current?.window
    if (window != null) {
        // The theme can differ from the system one, so the bar icons follow the app theme.
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FocusTypography,
        content = content,
    )
}
