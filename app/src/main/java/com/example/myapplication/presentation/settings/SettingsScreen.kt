package com.example.myapplication.presentation.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.presentation.components.ConfirmDialog
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.NotificationPermissionCard
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Sizes
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsRoute(snackbar: SnackbarController, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isSignOutDialogOpen by rememberSaveable { mutableStateOf(false) }
    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)

    FocusScaffold(title = stringResource(R.string.nav_settings), snackbar = snackbar) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            SectionTitle(R.string.settings_theme)
            ThemeSelector(state.themeMode, viewModel::onThemeChange)
            SectionTitle(R.string.settings_notifications)
            NotificationPermissionCard { NotificationsEnabledCard(viewModel::onTestNotification) }
            SectionTitle(R.string.settings_account)
            Text(state.email, style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(
                onClick = { isSignOutDialogOpen = true },
                enabled = !state.isSigningOut,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_sign_out)) }
        }
    }

    if (isSignOutDialogOpen) {
        ConfirmDialog(
            title = stringResource(R.string.sign_out_title),
            text = stringResource(R.string.sign_out_text),
            confirmText = stringResource(R.string.settings_sign_out),
            onConfirm = {
                isSignOutDialogOpen = false
                viewModel.onSignOut()
            },
            onDismiss = { isSignOutDialogOpen = false },
        )
    }
}

@Composable
private fun SectionTitle(@StringRes textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun ThemeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.selectableGroup()) {
            ThemeMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouchTarget)
                        .selectable(
                            selected = mode == selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode) },
                        )
                        .padding(horizontal = Spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(mode.iconRes), contentDescription = null)
                    Text(
                        text = stringResource(mode.labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(selected = mode == selected, onClick = null)
                }
            }
        }
    }
}

@Composable
private fun NotificationsEnabledCard(onTest: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_notifications), contentDescription = null)
            Text(
                text = stringResource(R.string.settings_notifications_on),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onTest) { Text(stringResource(R.string.settings_test)) }
        }
    }
}

private val ThemeMode.labelRes: Int
    @StringRes get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

private val ThemeMode.iconRes: Int
    @DrawableRes get() = when (this) {
        ThemeMode.SYSTEM -> R.drawable.ic_theme_auto
        ThemeMode.LIGHT -> R.drawable.ic_light_mode
        ThemeMode.DARK -> R.drawable.ic_dark_mode
    }
