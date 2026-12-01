package app.orbit.cameraisland.settings

/** Activities → Calls & alarms: the two things that ring. */
object CallsScreen {
    fun build(ui: UiKit) {
        ui.section("Calls")
        ui.toggle("Calls on the island", Prefs.LIVE_CALLS, true, "Caller, answer and decline, then the call timer with mute, speaker and hang up.")
        lateinit var speakerSwitch: OrbitSwitch
        speakerSwitch = ui.toggle("Speaker button for app calls", Prefs.APP_CALL_SPEAKER, false,
            "For WhatsApp, Telegram and Signal calls. Android doesn't let other apps change their audio, so Speaker briefly " +
                "opens the call screen, presses the app's own speaker button and brings you back. Needs the accessibility service.") { on ->
            if (!on) return@toggle
            // Prominent disclosure (Play policy): it stays off unless the user agrees.
            speakerSwitch.isChecked = false
            ui.prefs.edit().putBoolean(Prefs.APP_CALL_SPEAKER, false).apply()
            Ui.confirm(ui.act, "Speaker button for app calls",
                "When you tap Speaker on a call from an app such as WhatsApp, Telegram or Signal, Orbit uses the Accessibility " +
                    "service to open that app's call screen, find its speaker button, press it, and take you back.\n\n" +
                    "Orbit looks inside the call app's window only for that button, only at the moment you tap Speaker. " +
                    "It reads nothing else, stores nothing, and nothing leaves your device.",
                "Agree and turn on", "Not now") {
                ui.prefs.edit().putBoolean(Prefs.APP_CALL_SPEAKER, true).apply()
                speakerSwitch.isChecked = true
            }
        }
        ui.section("Alarms")
        ui.toggle("Ringing alarms on the island", Prefs.LIVE_ALARM, true, "Snooze and dismiss straight from the island.")
    }
}
