package com.example.myapplication.domain

import com.example.myapplication.domain.model.CountdownTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountdownTimerTest {
    private val timer = CountdownTimer(totalSeconds = 60)

    @Test
    fun newTimerIsNotStarted() {
        assertEquals(60, timer.remainingSeconds)
        assertFalse(timer.isStarted)
        assertEquals(0f, timer.progress, 0f)
    }

    @Test
    fun remainingTimeIsCalculatedFromTheClock() {
        val ticked = timer.start(nowMillis = 5_000).tick(nowMillis = 25_000)
        assertEquals(40, ticked.remainingSeconds)
        assertEquals(20, ticked.elapsedSeconds)
        assertTrue(ticked.isRunning)
    }

    @Test
    fun pausedTimeIsNotCounted() {
        val paused = timer.start(0).pause(10_000)
        val resumed = paused.start(100_000).tick(105_000)
        assertFalse(paused.isRunning)
        assertEquals(45, resumed.remainingSeconds)
    }

    @Test
    fun timerStopsAtZeroEvenAfterALongBreak() {
        val finished = timer.start(0).tick(nowMillis = 999_000)
        assertTrue(finished.isFinished)
        assertFalse(finished.isRunning)
        assertEquals(60, finished.elapsedSeconds)
        assertEquals(1f, finished.progress, 0f)
        assertFalse(finished.start(1_000_000).isRunning)
    }
}
