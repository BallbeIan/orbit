package app.orbit.cameraisland.settings

import app.orbit.cameraisland.tr

object AppearanceScreen {
    fun build(ui: UiKit) {
        if (ScreenProfile.foldable(ui.act)) {
            ui.section("Screen")
            ui.note(tr("Editing the %s. On a foldable these settings are saved separately for each screen: fold or unfold the phone and open Orbit there to change the other screen.", tr(ScreenProfile.label(ui.act))))
        }

        ui.section("Shape")
        ui.slider("Pill height", Prefs.PILL_HEIGHT, 36, 28, 56)
        ui.slider("Pill width", Prefs.WIDTH, Prefs.DEFAULT_WIDTH, 100, 320)
        ui.slider("Corner roundness", Prefs.CORNER, 100, 0, 100, "%")
        ui.section("Colour")
        ui.colors("Background", Prefs.BG_COLOR, app.orbit.cameraisland.island.SMOKE, Palette.BG)
        ui.slider("Opacity", Prefs.BG_ALPHA, 100, 30, 100, "%")
        ui.choice("Outline", Prefs.OUTLINE, "none", listOf("none" to "None", "accent" to "Accent colour"))
        ui.toggle("Glow in the accent colour", Prefs.GLOW, false)
        ui.toggle("Match accent colours to the wallpaper", Prefs.WALLPAPER_ACCENT, false,
            "Uses your wallpaper's main colour instead of the album art or app colour.")
        ui.section("Gradient")
        ui.toggle("Gradient on the small pill", Prefs.PILL_GRADIENT, true,
            "Always there, also when nothing is playing. Grey or white activities use Orbit's blue.")
        ui.colors("Colour (the wheel uses each activity's own)", Prefs.PILL_GRADIENT_COLOR, 0, listOf(0) + Palette.ACCENT)
        ui.slider("Strength", Prefs.PILL_GRADIENT_STRENGTH, 50, 5, 100, "%")
        ui.slider("Brightness", Prefs.PILL_GRADIENT_BRIGHTNESS, 100, 40, 160, "%")
        ui.section("Position")
        ui.toggle("Align to the camera automatically", Prefs.AUTO_CAMERA, true,
            "Finds where the front camera is on this screen (punch hole, notch or under-display camera) and centres the island on it.")
        ui.slider("Distance from top", Prefs.OFFSET, Prefs.DEFAULT_OFFSET, 0, 120)
        ui.slider("Alert and notification card height", Prefs.DROP_OFFSET, -6, -30, 30)
        ui.slider("Fine-tune sideways", Prefs.XOFFSET, 0, -150, 150)
        ui.section("Double pill")
        ui.toggle("Split into two pills", Prefs.DOUBLE_PILL, true,
            "When two things are active (e.g. music + a timer) a second small pill splits off. Tap it to make it the main one.")
        ui.choice("Second pill side", Prefs.DOUBLE_SIDE, "right", listOf("right" to "Right", "left" to "Left"))
        ui.slider("Gap between pills", Prefs.DOUBLE_GAP, 6, 0, 24)
    }
}
