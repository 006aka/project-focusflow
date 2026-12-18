package com.example.myapplication.domain.service

/** Reminds the user that a focus session has ended, even when the app is in the background. */
interface SessionReminder {
    fun schedule(taskTitle: String, delayMillis: Long)
    fun cancel()
    fun showTest()
}

/** Contains no personal data: only screen names and durations. */
interface AnalyticsTracker {
    fun screenViewed(name: String)
    fun taskCreated(plannedMinutes: Int)
    fun sessionCompleted(focusedSeconds: Int)
}

interface Clock {
    /** Wall-clock time, used for dates. */
    fun nowMillis(): Long

    /** Time since boot. Does not jump when the user changes the clock, used for the timer. */
    fun elapsedMillis(): Long
}
