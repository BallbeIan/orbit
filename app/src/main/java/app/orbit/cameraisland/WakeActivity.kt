package app.orbit.cameraisland

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager

/**
 * Invisible activity whose only job is to turn the screen on for a new call or notification, so the island can be
 * seen. Newer Android versions may ignore the old wake-lock way of doing this (ACQUIRE_CAUSES_WAKEUP is deprecated in
 * favour of turnScreenOn), so this is the fallback. It shows over the lock screen without unlocking and closes itself
 * straight away; the screen then stays on for the normal lock-screen timeout.
 */
class WakeActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        Handler(Looper.getMainLooper()).postDelayed({ finish() }, 500)
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }
}
