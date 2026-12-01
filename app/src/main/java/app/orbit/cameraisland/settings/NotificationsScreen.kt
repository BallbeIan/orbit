package app.orbit.cameraisland.settings

import app.orbit.cameraisland.tr

/** Activities → Notifications: new notifications peeking in, per-app rules and the phone's own pop-ups. */
object NotificationsScreen {
    fun build(ui: UiKit) {
        ui.section("New notifications")
        ui.toggle("Show notifications on the island", Prefs.PEEK, true,
            "A short peek for each new notification. Chats show the newest message; expand to scroll through the rest and reply.")
        ui.valueRow("Per app", "Auto, peek only, live activity or off",
            { val n = ui.prefs.all.keys.count { it.startsWith(Prefs.APP_MODE_PREFIX) }; if (n == 0) tr("All auto") else tr("%d changed", n) }) {
            AppListActivity.open(ui.act, "modes", "", "Apps",
                "Auto picks the best fit. Peek shows a short banner. Live keeps it on the island. Off never shows it.")
        }
        ui.section("The phone's own pop-ups")
        ui.button("Open notification settings") { openNotificationSettings(ui.act) }
        ui.note("Android shows its own pop-up for each notification too, so you may see them twice. Apps can't switch that off for you. " +
            "On Samsung, change Notification pop-up style. On Pixel and most other phones, open an app's notifications and turn off \"Pop on screen\".")
        ui.note("Waking the screen for notifications is in Behaviour → Screen off.")
    }

    /** The phone's notification settings page, or the main Settings page if this phone doesn't have that one. */
    private fun openNotificationSettings(act: android.app.Activity) {
        for (action in listOf("android.settings.NOTIFICATION_SETTINGS", android.provider.Settings.ACTION_SETTINGS)) {
            try { act.startActivity(android.content.Intent(action)); return } catch (_: android.content.ActivityNotFoundException) {}
        }
    }
}
