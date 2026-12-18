package com.example.myapplication.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.myapplication.R
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Called by AlarmManager at the end of a focus session. */
class SessionEndReceiver : BroadcastReceiver(), KoinComponent {
    private val notifier: FocusNotifier by inject()

    override fun onReceive(context: Context, intent: Intent) {
        notifier.show(
            id = FocusNotifier.ID_SESSION,
            title = context.getString(R.string.notification_session_title),
            body = context.getString(
                R.string.notification_session_body,
                intent.getStringExtra(EXTRA_TITLE).orEmpty(),
            ),
        )
    }

    companion object {
        const val EXTRA_TITLE = "task_title"
    }
}
