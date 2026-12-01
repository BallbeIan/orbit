package app.orbit.cameraisland.settings

/** Activities → Live activities: ongoing things that stay on the island while they last. */
object LiveScreen {
    fun build(ui: UiKit) {
        ui.note("Ongoing notifications become live activities with working buttons. Tap the island to expand one, tap its header to open the app.")
        ui.section("Show as live activities")
        ui.toggle("Timers and stopwatches", Prefs.LIVE_TIMERS, true, "A live count in the pill, with pause and stop.")
        ui.toggle("Navigation", Prefs.LIVE_NAV, true, "Next turn and distance from Maps and similar apps.")
        ui.toggle("Rides, deliveries and downloads", Prefs.LIVE_PROGRESS, true, "A progress ring in the pill. Uses Android 16 Live Updates when an app has them.")
        ui.toggle("Other ongoing notifications", Prefs.LIVE_OTHER, true, "From apps you set to Live in Notifications → Per app.")
    }
}
