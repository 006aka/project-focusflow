package com.example.myapplication.data.common

import android.os.SystemClock
import com.example.myapplication.domain.service.Clock

class SystemClockAdapter : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()
}
