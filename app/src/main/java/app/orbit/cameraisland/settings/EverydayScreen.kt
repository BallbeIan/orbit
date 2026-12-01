package app.orbit.cameraisland.settings

object EverydayScreen {
    fun build(ui: UiKit) {
        ui.section("When the island appears")
        ui.choice("Show", Prefs.SHOW_MODE, "activity", listOf(
            "activity" to "Only when there's an activity", "always" to "Always (idle pill when nothing is happening)"))
        ui.toggle("Only during active hours", Prefs.SCHEDULE_ON, false)
        ui.time("From", Prefs.SCHEDULE_START, 7 * 60)
        ui.time("Until", Prefs.SCHEDULE_END, 23 * 60)
        ui.toggle("Hide on the lock screen", Prefs.HIDE_LOCK, false)

        ui.section("Screen off")
        ui.toggle("Wake screen for calls", Prefs.WAKE_CALLS, true, "Turns the screen on when a call comes in so you can answer from the island.")
        ui.choice("Wake screen for notifications", Prefs.WAKE_NOTIF_STYLE, Prefs.wakeStyle(ui.prefs), listOf(
            "off" to "Off", "screen" to "Whole screen", "notification" to "Notification only"))
        ui.choice("Screen stays on for", Prefs.WAKE_SECONDS, "0", listOf(
            "0" to "Phone's default", "5" to "5 seconds", "10" to "10 seconds", "15" to "15 seconds",
            "30" to "30 seconds", "60" to "1 minute"))
        ui.note("Whole screen: the lock screen lights up with the island on top. Notification only: the rest of the screen stays black, so only the notification shows; tap the black area to see the lock screen. If you don't unlock or touch the island, the screen turns off again after the time above (needs the accessibility service; \"Phone's default\" leaves that to the phone, and Notification only then uses ${app.orbit.cameraisland.WakeActivity.DEFAULT_COVER_SECONDS} seconds). Uses a little extra battery.")

        ui.section("Hide automatically")
        ui.toggle("Show in full screen", Prefs.SHOW_IN_FULLSCREEN, false,
            "Off (default): the island hides while an app is full screen, e.g. a video or a game, and returns when you leave it. System alerts, the volume slider, incoming calls and notifications (next option) still appear. Needs the accessibility service.")
        ui.toggle("Show notifications in full screen", Prefs.NOTIFS_IN_FULLSCREEN, true,
            "On (default): a new notification still peeks in over a full-screen app, then the island tucks away again. Turn off to keep full-screen apps completely clear. Needs the accessibility service.")
        ui.toggle("Hide in landscape", Prefs.HIDE_LANDSCAPE, false)
        ui.valueRow("Hide in selected apps", "Video players, games…",
            { val n = ui.prefs.getStringSet(Prefs.HIDE_APPS, emptySet())?.size ?: 0; if (n == 0) "None" else "$n apps" }) {
            AppListActivity.open(ui.act, "multi", Prefs.HIDE_APPS, "Hide island in these apps",
                "Add video players, games and other full-screen apps here. Tap to toggle. Needs the accessibility service to know which app is in front.")
        }

        ui.section("Quick Settings tile")
        ui.note("Add the \"Orbit\" tile from the Quick Settings editor: tap it to switch the island on/off, long-press it to open these settings.")

        ui.section("Always-on display")
        ui.note("Android doesn't let apps draw windows while the screen is in always-on / doze mode, so the island can't appear on the AOD. It does show on the lock screen (unless hidden above) when the accessibility service is on.")
    }
}
