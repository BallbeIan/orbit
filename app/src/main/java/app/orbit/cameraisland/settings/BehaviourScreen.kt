package app.orbit.cameraisland.settings

import app.orbit.cameraisland.tr

/** The Behaviour tab: when the island shows, what it does with the screen off, what hides it, and gestures. */
object BehaviourScreen {
    fun build(ui: UiKit, openGestures: () -> Unit) {
        ui.spacer(4)
        ui.link("Gestures", "Tap, swipe and long-press actions", app.orbit.cameraisland.island.Icon.TOUCH, Ui.ACCENT) { openGestures() }

        ui.section("When it appears")
        ui.choice("Show the island", Prefs.SHOW_MODE, "activity", listOf(
            "activity" to "When something's happening", "always" to "Always (an empty pill when idle)"))
        ui.toggle("Only during active hours", Prefs.SCHEDULE_ON, false)
        ui.time("From", Prefs.SCHEDULE_START, 7 * 60)
        ui.time("Until", Prefs.SCHEDULE_END, 23 * 60)
        ui.toggle("Hide on the lock screen", Prefs.HIDE_LOCK, false)

        ui.section("Screen off")
        ui.toggle("Wake for calls", Prefs.WAKE_CALLS, true, "Turns the screen on for an incoming call so you can answer from the island.")
        ui.choice("Wake for notifications", Prefs.WAKE_NOTIF_STYLE, Prefs.wakeStyle(ui.prefs), listOf(
            "off" to "Off", "screen" to "Whole screen", "notification" to "Notification only"))
        ui.choice("Screen stays on for", Prefs.WAKE_SECONDS, "0", listOf(
            "0" to "Phone's default", "5" to "5 seconds", "10" to "10 seconds", "15" to "15 seconds",
            "30" to "30 seconds", "60" to "1 minute"))
        ui.toggle("Only the notification", Prefs.WAKE_ONLY_NOTIF, true,
            "When the screen wakes, music, timers and other live activities stay hidden until you unlock or touch the island. Calls and alarms still show.")
        ui.note("Notification only keeps the rest of the screen black; tap it to see the lock screen. The screen turns off again after " +
            "the time above unless you unlock or touch the island (needs the accessibility service). The island can't show on the always-on display.")

        ui.section("Hide automatically")
        ui.toggle("Show over full-screen apps", Prefs.SHOW_IN_FULLSCREEN, false,
            "Off: the island steps aside for videos and games. Alerts, the volume slider and calls still show. Needs the accessibility service.")
        ui.toggle("Notifications over full-screen apps", Prefs.NOTIFS_IN_FULLSCREEN, true,
            "A new notification still peeks in, then the island steps aside again.")
        ui.toggle("Hide in landscape", Prefs.HIDE_LANDSCAPE, false)
        ui.valueRow("Hide in these apps", "Video players, games and the like",
            { val n = ui.prefs.getStringSet(Prefs.HIDE_APPS, emptySet())?.size ?: 0; if (n == 0) tr("None") else tr("%d apps", n) }) {
            AppListActivity.open(ui.act, "multi", Prefs.HIDE_APPS, "Hide the island in these apps",
                "Tap an app to add or remove it. Needs the accessibility service to know which app is in front.")
        }
    }
}
