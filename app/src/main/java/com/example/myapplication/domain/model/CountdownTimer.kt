package com.example.myapplication.domain.model

/**
 * Immutable countdown. It stores the moment when the timer must end instead of counting ticks,
 * so the value stays correct after rotation, in the background and after process recreation.
 * [nowMillis] always comes from a monotonic clock.
 */
data class CountdownTimer(
    val totalSeconds: Int,
    val remainingMillis: Long = totalSeconds * MILLIS_IN_SECOND,
    val endsAtMillis: Long? = null,
) {
    val isRunning: Boolean get() = endsAtMillis != null
    val isFinished: Boolean get() = remainingMillis == 0L

    /** Rounded up, so a new 25-minute timer shows 25:00 and reaches 00:00 only at the end. */
    val remainingSeconds: Int
        get() = ((remainingMillis + MILLIS_IN_SECOND - 1) / MILLIS_IN_SECOND).toInt()
    val elapsedSeconds: Int get() = totalSeconds - remainingSeconds
    val isStarted: Boolean get() = isRunning || remainingMillis < totalSeconds * MILLIS_IN_SECOND
    val progress: Float
        get() = if (totalSeconds == 0) 0f else 1f - remainingMillis / (totalSeconds * MILLIS_IN_SECOND).toFloat()

    fun start(nowMillis: Long): CountdownTimer =
        if (isRunning || isFinished) this else copy(endsAtMillis = nowMillis + remainingMillis)

    fun tick(nowMillis: Long): CountdownTimer {
        val end = endsAtMillis ?: return this
        val left = (end - nowMillis).coerceIn(0L, totalSeconds * MILLIS_IN_SECOND)
        return copy(remainingMillis = left, endsAtMillis = end.takeIf { left > 0 })
    }

    fun pause(nowMillis: Long): CountdownTimer = tick(nowMillis).copy(endsAtMillis = null)

    private companion object {
        const val MILLIS_IN_SECOND = 1_000L
    }
}
