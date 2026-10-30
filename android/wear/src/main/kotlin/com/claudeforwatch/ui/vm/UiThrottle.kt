package com.claudeforwatch.ui.vm

import android.os.SystemClock

/**
 * Limits how often a streaming reply is pushed to the UI. Tokens can arrive dozens of times a
 * second; redrawing the watch screen for each one costs CPU and battery for no visible gain.
 * The final text is always published by the caller after the stream ends.
 */
class UiThrottle(private val intervalMillis: Long = 120, private val clock: () -> Long = SystemClock::uptimeMillis) {
    private var last = Long.MIN_VALUE / 2

    fun ready(): Boolean {
        val now = clock()
        if (now - last < intervalMillis) return false
        last = now
        return true
    }
}
