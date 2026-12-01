package app.orbit.cameraisland

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import app.orbit.cameraisland.island.IslandController

/**
 * Turns the screen on for a new call or notification, shown over the lock screen without unlocking.
 *
 * Two uses:
 * - Fallback for "Whole screen" when the old wake-lock way is ignored (ACQUIRE_CAUSES_WAKEUP is deprecated in favour
 *   of turnScreenOn): invisible, closes itself straight away.
 * - "Notification only": a black cover over the whole screen, so only the island (an accessibility overlay, which
 *   sits above this) and its notification can be seen. Tapping the black area shows the lock screen. After the chosen
 *   time the screen is turned off again.
 */
class WakeActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        val cover = intent.getBooleanExtra(EXTRA_COVER, false)
        if (!cover) { handler.postDelayed({ finish() }, 500); return }

        IslandController.wakeCover = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(View(this).apply {
            setBackgroundColor(Color.BLACK)
            // tap the black area: show the lock screen as normal, and leave the screen on
            setOnClickListener { IslandController.cancelWakeScreenOff(); finish() }
        })
        val ms = intent.getIntExtra(EXTRA_SECONDS, DEFAULT_COVER_SECONDS) * 1000L
        handler.postDelayed({ IslandController.wakeTimeUp(); finish() }, ms)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (intent.getBooleanExtra(EXTRA_COVER, false)) IslandController.wakeCover = false
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }

    companion object {
        private const val EXTRA_COVER = "cover"
        private const val EXTRA_SECONDS = "seconds"
        /** "Notification only" with the time on "System default": the cover still needs an end. */
        const val DEFAULT_COVER_SECONDS = 8

        fun start(ctx: Context, cover: Boolean, seconds: Int = DEFAULT_COVER_SECONDS) {
            ctx.startActivity(Intent(ctx, WakeActivity::class.java)
                .putExtra(EXTRA_COVER, cover).putExtra(EXTRA_SECONDS, seconds)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        }
    }
}
