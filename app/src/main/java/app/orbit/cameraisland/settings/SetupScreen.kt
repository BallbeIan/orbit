package app.orbit.cameraisland.settings

import app.orbit.cameraisland.tr

/** The Setup tab: one-time things. Permissions, the app's theme, the Quick Settings tile, and about. */
object SetupScreen {
    fun build(ui: UiKit): SetupChecklist {
        ui.section("Permissions")
        val checklist = SetupChecklist(ui)
        checklist.build()

        ui.section("App")
        ui.choice("Theme", Prefs.THEME, "system", listOf("system" to "Match the phone", "light" to "Light", "dark" to "Dark")) {
            ui.act.recreate()
        }
        // each language is named in itself, so it can be found whatever language is showing
        ui.choice("Language", Prefs.LANGUAGE, "system", listOf("system" to "Match the phone", "en" to "English", "es" to "Español")) {
            app.orbit.cameraisland.Lang.set(ui.act, it)
            app.orbit.cameraisland.island.IslandController.recompute()
            ui.act.recreate()
        }
        ui.note("Quick Settings tile: add \"Orbit\" from the Quick Settings editor. Tap it to turn the island on or off, long-press it to open Orbit.")

        val version = try { ui.act.packageManager.getPackageInfo(ui.act.packageName, 0).versionName } catch (_: Exception) { "" }
        ui.section("About")
        ui.note(tr("Orbit %s. Everything stays on your device: Orbit has no internet access.", version))
        return checklist
    }
}
