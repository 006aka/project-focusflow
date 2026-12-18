package com.example.myapplication.presentation.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.myapplication.R
import com.example.myapplication.presentation.theme.Spacing

/**
 * Asks for the notification permission. Allow shows [grantedContent];
 * Deny explains why the permission is useful and offers another way to turn it on.
 */
@Composable
fun NotificationPermissionCard(
    modifier: Modifier = Modifier,
    grantedContent: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var isEnabled by remember { mutableStateOf(context.areNotificationsEnabled()) }
    var isDenied by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        isEnabled = granted
        isDenied = !granted
    }
    // The user may come back from the system settings with a different choice.
    LifecycleResumeEffect(Unit) {
        isEnabled = context.areNotificationsEnabled()
        onPauseOrDispose { }
    }

    if (isEnabled) {
        grantedContent()
        return
    }
    val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (!isDenied || activity.shouldExplainNotifications())
    Card(modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_notifications), contentDescription = null)
                Text(
                    text = stringResource(
                        if (isDenied) R.string.permission_denied_title else R.string.permission_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(if (isDenied) R.string.permission_denied_text else R.string.permission_text),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = {
                    if (canAsk) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.openNotificationSettings()
                    }
                },
            ) {
                Text(stringResource(if (canAsk) R.string.action_allow else R.string.action_open_settings))
            }
        }
    }
}

private fun Context.areNotificationsEnabled(): Boolean =
    NotificationManagerCompat.from(this).areNotificationsEnabled()

/** True after the first Deny. After the second one Android does not show the dialog any more. */
private fun Activity?.shouldExplainNotifications(): Boolean = this != null &&
    ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}
