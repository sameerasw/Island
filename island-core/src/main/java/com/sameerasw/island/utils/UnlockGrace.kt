package com.sameerasw.island.utils

import android.os.Handler
import android.os.SystemClock

// The lock screen lives in the shade's window, which stays up through the unlock animation, so shade
// detection waits from the moment the keyguard drops until an app takes focus
class UnlockGrace(private val handler: Handler, rescan: () -> Unit) {
    // Kept apart from the callers' own recheck, which every window event pushes back
    private val end = Runnable { rescan() }

    @Volatile
    private var startedAt = 0L

    @Volatile
    private var wasLocked = false

    @Volatile
    private var settled = true

    fun onScreenOn(locked: Boolean) {
        wasLocked = locked
    }

    // USER_PRESENT arrives after the animation, so it only covers a drop that no scan saw
    fun onUserPresent() {
        if (SystemClock.elapsedRealtime() - startedAt > GRACE_MS) start()
    }

    fun isActive(locked: Boolean, appFocused: Boolean): Boolean {
        if (wasLocked && !locked) start()
        wasLocked = locked
        if (!locked && appFocused) settled = true
        return !settled && SystemClock.elapsedRealtime() - startedAt <= GRACE_MS
    }

    private fun start() {
        startedAt = SystemClock.elapsedRealtime()
        settled = false
        handler.removeCallbacks(end)
        handler.postDelayed(end, GRACE_MS + 100)
    }

    private companion object {
        const val GRACE_MS = 1500L
    }
}
