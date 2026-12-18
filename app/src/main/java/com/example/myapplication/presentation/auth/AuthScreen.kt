package com.example.myapplication.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.usecase.AuthMode
import com.example.myapplication.domain.usecase.PasswordError
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.FocusTextField
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Sizes
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun AuthRoute(snackbar: SnackbarController, viewModel: AuthViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    AuthScreen(
        state = state,
        snackbar = snackbar,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::onSubmit,
        onSwitchMode = viewModel::onSwitchMode,
    )
}

@Composable
private fun AuthScreen(
    state: AuthUiState,
    snackbar: SnackbarController,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSwitchMode: () -> Unit,
) {
    val isSignIn = state.mode == AuthMode.SIGN_IN
    val actionText = stringResource(if (isSignIn) R.string.auth_sign_in else R.string.auth_sign_up)
    FocusScaffold(title = actionText, snackbar = snackbar) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.auth_tagline),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = Spacing.m),
            )
            FocusTextField(
                value = state.email,
                onValueChange = onEmailChange,
                labelRes = R.string.auth_email,
                errorRes = state.emailError?.let { R.string.error_email },
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            PasswordField(state, onPasswordChange, onSubmit)
            Button(onClick = onSubmit, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
                if (state.isLoading) {
                    CircularProgressIndicator(Modifier.size(Spacing.l))
                } else {
                    Text(actionText)
                }
            }
            TextButton(onClick = onSwitchMode, enabled = !state.isLoading) {
                Text(stringResource(if (isSignIn) R.string.auth_no_account else R.string.auth_has_account))
            }
        }
    }
}

@Composable
private fun PasswordField(state: AuthUiState, onPasswordChange: (String) -> Unit, onSubmit: () -> Unit) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    FocusTextField(
        value = state.password,
        onValueChange = onPasswordChange,
        labelRes = R.string.auth_password,
        errorRes = when (state.passwordError) {
            PasswordError.EMPTY -> R.string.error_password_empty
            PasswordError.TOO_SHORT -> R.string.error_password_short
            null -> null
        },
        enabled = !state.isLoading,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        trailingIcon = {
            IconButton(onClick = { isVisible = !isVisible }, modifier = Modifier.size(Sizes.minTouchTarget)) {
                Icon(
                    painter = painterResource(
                        if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                    ),
                    contentDescription = stringResource(
                        if (isVisible) R.string.auth_hide_password else R.string.auth_show_password,
                    ),
                )
            }
        },
    )
}
