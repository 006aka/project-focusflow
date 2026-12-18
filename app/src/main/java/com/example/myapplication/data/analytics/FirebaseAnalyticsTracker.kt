package com.example.myapplication.data.analytics

import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics
import com.example.myapplication.domain.service.AnalyticsTracker

class FirebaseAnalyticsTracker(private val analytics: FirebaseAnalytics) : AnalyticsTracker {

    override fun screenViewed(name: String) = analytics.logEvent(
        FirebaseAnalytics.Event.SCREEN_VIEW,
        bundleOf(FirebaseAnalytics.Param.SCREEN_NAME to name),
    )

    override fun taskCreated(plannedMinutes: Int) = analytics.logEvent(
        "focus_task_created",
        bundleOf("planned_minutes" to plannedMinutes.toLong()),
    )

    override fun sessionCompleted(focusedSeconds: Int) = analytics.logEvent(
        "focus_session_completed",
        bundleOf("focused_seconds" to focusedSeconds.toLong()),
    )
}
