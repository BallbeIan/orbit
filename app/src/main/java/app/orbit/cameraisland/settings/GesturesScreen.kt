package app.orbit.cameraisland.settings

import app.orbit.cameraisland.tr

import app.orbit.cameraisland.gestures.Gesture
import app.orbit.cameraisland.gestures.GestureAction

/** Behaviour → Gestures: one row per gesture, its action as a chip. */
object GesturesScreen {
    fun build(ui: UiKit) {
        ui.note("Gestures work on the island itself and never get in the way of the buttons and sliders inside it. Actions marked * need the accessibility service.")
        fun label(a: GestureAction) = a.label + if (a.needsAccessibility) " *" else ""
        ui.section("On the island")
        for (g in Gesture.values().filter { it != Gesture.CAMERA_TAP }) {
            ui.choice(g.label, Prefs.gestureKey(g.key), g.default.id, GestureAction.values().map { it.id to label(it) }) { chosen ->
                if (chosen == GestureAction.LAUNCH_APP.id) {
                    AppListActivity.open(ui.act, "single", Prefs.gestureAppKey(g.key), tr("App for %s", g.label.lowercase()))
                }
            }
        }
        ui.note("Choosing \"Launch an app\" asks which app; choose it again to change the app. A double-tap action makes single taps wait about 0.2 s, so it's off by default.")
        ui.toggle("Expand on touch", Prefs.TAP_ON_TOUCH, false,
            "Expands the moment you touch the island instead of when you let go. Only when Tap is Expand and double tap is off.")

        ui.section("On the camera")
        val g = Gesture.CAMERA_TAP
        ui.choice(g.label, Prefs.gestureKey(g.key), g.default.id,
            GestureAction.values().filter { !it.needsActivity }.map { it.id to label(it) }) { chosen ->
            if (chosen == GestureAction.LAUNCH_APP.id) {
                AppListActivity.open(ui.act, "single", Prefs.gestureAppKey(g.key), tr("App for %s", g.label.lowercase()))
            }
        }
        ui.note("With nothing on the island, an invisible target sits over the camera. While it has an action, touches there don't pass through (a swipe down from that spot, for example).")
    }
}
