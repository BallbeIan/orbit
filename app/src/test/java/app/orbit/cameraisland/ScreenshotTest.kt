package app.orbit.cameraisland

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import app.orbit.cameraisland.settings.Prefs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Renders the settings app to PNGs (build/shots) so the design can be reviewed without a phone:
 * for each tab and theme, the screen as it appears, plus the tab's whole scrolling page.
 * Run: ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    private val out = File(System.getProperty("user.dir"), "build/shots").apply { mkdirs() }

    @Test
    fun shots() {
        for ((theme, lang) in listOf("dark" to "en", "light" to "en", "light" to "es")) {
            Prefs.get(RuntimeEnvironment.getApplication()).edit().putString(Prefs.THEME, theme).putString(Prefs.LANGUAGE, lang).commit()
            val tag = if (lang == "en") theme else "$theme-$lang"
            val ctl = Robolectric.buildActivity(MainActivity::class.java).setup()
            val act = ctl.get()
            val tabs = MainActivity.Tab.values()
            val select = MainActivity::class.java.getDeclaredMethod("select", MainActivity.Tab::class.java, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }
            for (t in tabs) {
                select.invoke(act, t, true)
                settle()
                val root = act.window.decorView
                save(root, root.width, root.height, "${tag}-${t.name.lowercase()}")
                // the whole page, not just what fits on screen
                findScroll(root)?.let { sv ->
                    val col = sv.getChildAt(0)
                    col.measure(View.MeasureSpec.makeMeasureSpec(sv.width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                    col.layout(0, 0, col.measuredWidth, col.measuredHeight)
                    save(col, col.measuredWidth, col.measuredHeight, "${tag}-${t.name.lowercase()}-full", Prefs.THEME.let { if (theme == "dark") 0xFF000000.toInt() else 0xFFF2F2F7.toInt() })
                }
            }
            // pages opened from a tab, on top of the Activities tab
            val open = MainActivity::class.java.getDeclaredMethod("openSection", MainActivity.Section::class.java).apply { isAccessible = true }
            val pop = MainActivity::class.java.getDeclaredMethod("popPage").apply { isAccessible = true }
            select.invoke(act, MainActivity.Tab.ACTIVITIES, true)
            for (sec in MainActivity.Section.values()) {
                open.invoke(act, sec)
                settle()
                val root = act.window.decorView
                save(root, root.width, root.height, "${tag}-page-${sec.name.lowercase()}")
                pop.invoke(act); settle()
            }
            ctl.pause().stop().destroy()
        }
    }

    private fun settle() {
        repeat(30) { ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS) }
    }

    private fun findScroll(v: View): ScrollView? {
        if (v is ScrollView && v.isShown && v.height > 0) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun save(v: View, w: Int, h: Int, name: String, bg: Int? = null) {
        if (w <= 0 || h <= 0) return
        val bmp = Bitmap.createBitmap(w, minOf(h, 12000), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bg?.let { c.drawColor(it) }
        v.draw(c)
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
