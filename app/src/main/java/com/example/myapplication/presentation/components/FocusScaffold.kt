package com.example.myapplication.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.myapplication.R
import com.example.myapplication.presentation.theme.Sizes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Shared by all screens, so "Task saved" stays visible after the form is closed. */
@Stable
class SnackbarController(val hostState: SnackbarHostState, private val scope: CoroutineScope) {
    fun show(text: String) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(text)
        }
    }
}

/** Shows a one-time message from the UI state and then tells the ViewModel to clear it. */
@Composable
fun MessageEffect(@StringRes messageRes: Int?, snackbar: SnackbarController, onShown: () -> Unit) {
    val text = messageRes?.let { stringResource(it) }
    LaunchedEffect(messageRes) {
        if (text != null) {
            snackbar.show(text)
            onShown()
        }
    }
}

/** The frame of every screen: top bar, snackbars, system insets and the maximum content width. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScaffold(
    title: String,
    snackbar: SnackbarController,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                        }
                    }
                },
                actions = actions,
            )
        },
        snackbarHost = { SnackbarHost(snackbar.hostState) },
        floatingActionButton = floatingActionButton,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = Sizes.maxContentWidth).fillMaxSize()) { content() }
        }
    }
}
