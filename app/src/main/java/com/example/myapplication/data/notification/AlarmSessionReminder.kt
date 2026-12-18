package com.example.myapplication.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.example.myapplication.R
import com.example.myapplication.domain.service.SessionReminder

/** Uses AlarmManager: a coroutine would be frozen together with the app in the background. */
class AlarmSessionReminder(
    private val context: Context,
    private val notifier: FocusNotifier,
) : SessionReminder {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(taskTitle: String, delayMillis: Long) {
        val triggerAt = SystemClock.elapsedRealtime() + delayMillis
        val intent = pendingIntent(taskTitle)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, intent)
        }
    }

    override fun cancel() = alarmManager.cancel(pendingIntent(taskTitle = ""))

    override fun showTest() = notifier.show(
        id = FocusNotifier.ID_TEST,
        title = context.getString(R.string.notification_test_title),
        body = context.getString(R.string.notification_test_body),
    )

    /** Extras are not part of the PendingIntent identity, so cancel() finds the same alarm. */
    private fun pendingIntent(taskTitle: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, SessionEndReceiver::class.java).putExtra(SessionEndReceiver.EXTRA_TITLE, taskTitle),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
