package app.orbit.cameraisland

import android.app.Activity
import android.content.ComponentName
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.view.View
import android.window.OnBackInvokedDispatcher
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import app.orbit.cameraisland.island.Icon
import app.orbit.cameraisland.island.IconDrawable
import app.orbit.cameraisland.island.IslandController
import app.orbit.cameraisland.island.dp
import app.orbit.cameraisland.island.dpi
import android.animation.LayoutTransition
import app.orbit.cameraisland.settings.ActivitiesScreen
import app.orbit.cameraisland.settings.AlertsScreen
import app.orbit.cameraisland.settings.AppearanceScreen
import app.orbit.cameraisland.settings.BatteryScreen
import app.orbit.cameraisland.settings.BehaviourScreen
import app.orbit.cameraisland.settings.CallsScreen
import app.orbit.cameraisland.settings.GesturesScreen
import app.orbit.cameraisland.settings.NotificationsScreen
import app.orbit.cameraisland.settings.IslandPreviewCard
import app.orbit.cameraisland.settings.IslandPreviewCard.Demo
import app.orbit.cameraisland.settings.LiveScreen
import app.orbit.cameraisland.settings.MusicScreen
import app.orbit.cameraisland.settings.SetupChecklist
import app.orbit.cameraisland.settings.SetupScreen
import app.orbit.cameraisland.settings.Ui
import app.orbit.cameraisland.settings.UiKit

/**
 * The settings app. One screen: the live island preview on top (always visible, so every change is seen at once),
 * the page below, and four text tabs at the bottom (One UI style, within thumb reach). Opening an activity such as Music or Battery pushes its
 * settings onto the same screen and puts that situation on the preview.
 */
class MainActivity : Activity() {

    enum class Tab(val label: String, val icon: Icon, val demo: Demo) {
        LOOK("Look", Icon.PALETTE, Demo.MUSIC_PILL),
        ACTIVITIES("Activities", Icon.BOLT, Demo.MESSAGE),
        BEHAVIOUR("Behaviour", Icon.TOUCH, Demo.MUSIC_PILL),
        SETUP("Setup", Icon.GEAR, Demo.MUSIC_PILL),
    }

    /** Pages opened from a tab. [inActivities] = listed on the Activities tab. */
    enum class Section(val title: String, val subtitle: String, val icon: Icon, val color: Int, val demo: Demo,
                       val inActivities: Boolean = true, val build: (UiKit) -> Unit) {
        NOTIFICATIONS("Notifications", "Peeks, chats and per-app rules", Icon.BELL, Color.rgb(124, 140, 255), Demo.MESSAGE,
            build = { NotificationsScreen.build(it) }),
        MUSIC("Music", "When the island closes after you pause", Icon.WAVEFORM, Color.rgb(40, 196, 186), Demo.MUSIC_OPEN,
            build = { MusicScreen.build(it) }),
        CALLS("Calls & alarms", "Answer, speaker, snooze", Icon.ALARM, Color.rgb(255, 99, 140), Demo.MESSAGE,
            build = { CallsScreen.build(it) }),
        LIVE("Live activities", "Timers, navigation, rides and downloads", Icon.BOLT, Color.rgb(255, 150, 50), Demo.TIMER,
            build = { LiveScreen.build(it) }),
        BATTERY("Battery & charging", "Charging animation and battery alerts", Icon.BATTERY, Color.rgb(90, 200, 110), Demo.CHARGING,
            build = { BatteryScreen.build(it) }),
        ALERTS("System alerts", "Wi-Fi, Bluetooth, volume, privacy dots", Icon.WIFI, Color.rgb(70, 160, 255), Demo.VOLUME,
            build = { AlertsScreen.build(it) }),
        GESTURES("Gestures", "", Icon.TOUCH, Color.rgb(124, 140, 255), Demo.MUSIC_PILL, inActivities = false,
            build = { GesturesScreen.build(it) }),
    }

    private lateinit var preview: IslandPreviewCard
    private lateinit var content: FrameLayout
    private lateinit var tabBar: FrameLayout
    private lateinit var tabRow: LinearLayout
    private lateinit var indicator: View
    private lateinit var strip: View
    private class TabButton(val item: LinearLayout, val label: TextView)
    private val tabButtons = HashMap<Tab, TabButton>()
    private lateinit var setupBadge: View

    private val uis = ArrayList<UiKit>()
    private val pages = HashMap<Tab, View>()
    private var checklist: SetupChecklist? = null
    private val pushed = ArrayList<Pair<View, Section>>()
    private var tab = Tab.LOOK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        tab = Tab.values().getOrNull(savedInstanceState?.getInt("tab", 0) ?: 0) ?: Tab.LOOK

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Ui.BG) }
        preview = IslandPreviewCard(this)
        root.addView(preview, LinearLayout.LayoutParams(-1, -2))

        strip = buildStrip()
        root.addView(strip, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dpi(12), dpi(10), dpi(12), 0) })

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        tabBar = buildTabBar()
        root.addView(tabBar, LinearLayout.LayoutParams(-1, -2))

        setupInsets(root)
        setContentView(root)
        select(tab, firstTime = true)

        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) {
                if (!popPage()) finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab.ordinal)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT >= 33) return   // handled by the back callback
        if (!popPage()) @Suppress("DEPRECATION") super.onBackPressed()
    }

    // ---------------- window ----------------

    @Suppress("DEPRECATION")
    private fun setupInsets(root: View) {
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        Ui.systemBars(this)
        // the wallpaper under the status bar is always dark, so the status bar icons are always light
        window.decorView.systemUiVisibility = window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        if (Build.VERSION.SDK_INT >= 30) window.insetsController?.setSystemBarsAppearance(0, android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
        root.setOnApplyWindowInsetsListener { _, ins ->
            preview.setTopInset(ins.systemWindowInsetTop)
            tabBar.setPadding(0, 0, 0, ins.systemWindowInsetBottom)
            ins
        }
        root.requestApplyInsets()
    }

    // ---------------- chrome ----------------

    /** One UI bottom tabs: text only; the current one bold on a soft rounded highlight. */
    private fun buildTabBar(): FrameLayout {
        tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpi(10), dpi(6), dpi(10), dpi(8))
        }
        for (t in Tab.values()) {
            val label = Ui.text(this, 15f, Ui.TEXT2).apply {
                text = tr(t.label); isSingleLine = true
                // a long word in another language shrinks a little rather than being cut off
                setAutoSizeTextTypeUniformWithConfiguration(11, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            }
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                isClickable = true
                contentDescription = tr(t.label)
                addView(label, LinearLayout.LayoutParams(0, -2, 1f).apply { gravity = Gravity.CENTER_VERTICAL })
                label.gravity = Gravity.CENTER
                if (t == Tab.SETUP) {
                    setupBadge = View(context).apply {
                        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.BAD) }
                        visibility = View.GONE
                    }
                    addView(setupBadge, LinearLayout.LayoutParams(dpi(6), dpi(6)).apply { marginStart = dpi(4); bottomMargin = dpi(10) })
                }
                setOnClickListener { select(t) }
            }
            tabButtons[t] = TabButton(item, label)
            tabRow.addView(item, LinearLayout.LayoutParams(0, dpi(44), 1f).apply { marginStart = dpi(2); marginEnd = dpi(2) })
        }
        indicator = View(this)   // unused in this style; kept so the tab code stays simple
        return FrameLayout(this).apply {
            setBackgroundColor(Ui.BG)
            addView(tabRow, FrameLayout.LayoutParams(-1, -2))
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun styleTabs(animate: Boolean = true) {
        for ((t, b) in tabButtons) {
            val on = t == tab
            b.label.setTextColor(if (on) Ui.TEXT else Ui.TEXT2)
            b.label.typeface = if (on) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) else android.graphics.Typeface.DEFAULT
            b.item.background = Ui.ripple(Ui.round(this, if (on) Ui.CONTAINER else Color.TRANSPARENT, 22f))
        }
    }

    /** A One UI suggestion card above the page while Orbit is still missing a permission it needs. */
    private fun buildStrip(): View = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dpi(20), dpi(6), dpi(8), dpi(6))
        background = Ui.round(context, Ui.SURFACE, 26f)
        visibility = View.GONE
        isClickable = true
        addView(View(context).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ui.BAD) } },
            LinearLayout.LayoutParams(dpi(8), dpi(8)))
        addView(Ui.text(context, 14.5f, Ui.TEXT).apply { text = tr("Orbit needs a permission to work") },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dpi(12) })
        addView(Ui.textButton(context, "Set up") { select(Tab.SETUP) })
        setOnClickListener { select(Tab.SETUP) }
    }

    private fun updateAttention() {
        val needs = SetupChecklist.needsAttention(this)
        setupBadge.visibility = if (needs) View.VISIBLE else View.GONE
        strip.visibility = if (needs && tab != Tab.SETUP && pushed.isEmpty()) View.VISIBLE else View.GONE
    }

    // ---------------- pages ----------------

    private fun pageFor(t: Tab): View = pages.getOrPut(t) {
        val ui = when (t) {
            // no page title: the selected tab in the bar already names the page, and the space goes to the settings
            Tab.LOOK -> UiKit(this, null, embedded = true).also { AppearanceScreen.build(it) }
            Tab.ACTIVITIES -> UiKit(this, null, embedded = true).also { ActivitiesScreen.build(it) { s -> openSection(s) } }
            Tab.BEHAVIOUR -> UiKit(this, null, embedded = true).also { BehaviourScreen.build(it) { openSection(Section.GESTURES) } }
            Tab.SETUP -> UiKit(this, null, embedded = true).also { checklist = SetupScreen.build(it); checklist?.refresh() }
        }
        uis.add(ui)
        ui.root
    }

    private fun select(t: Tab, firstTime: Boolean = false) {
        if (!firstTime && t == tab && pushed.isEmpty()) return
        tab = t
        pushed.clear()
        content.removeAllViews()
        val page = pageFor(t)
        (page.parent as? FrameLayout)?.removeView(page)
        content.addView(page, FrameLayout.LayoutParams(-1, -1))
        if (!firstTime) { page.alpha = 0f; page.animate().alpha(1f).setDuration(160).start() }
        styleTabs(animate = !firstTime)
        preview.setDemo(t.demo, animate = !firstTime)
        updateAttention()
    }

    private fun openSection(s: Section) {
        val ui = UiKit(this, null, embedded = true).also { s.build(it) }
        uis.add(ui)
        val back = Ui.topBar(this, backLabel = tab.label, onBack = { popPage() }, showTheme = false, title = s.title)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.BG)
            addView(back)
            addView(ui.root, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        pushed.add(page to s)
        content.addView(page, FrameLayout.LayoutParams(-1, -1))
        page.translationX = content.width.toFloat().coerceAtLeast(dp(400f))
        page.animate().translationX(0f).setDuration(260).start()
        preview.setDemo(s.demo)
        updateAttention()
    }

    private fun popPage(): Boolean {
        val top = pushed.removeLastOrNull() ?: return false
        top.first.animate().translationX(content.width.toFloat()).setDuration(220).withEndAction {
            content.removeView(top.first)
        }.start()
        preview.setDemo(pushed.lastOrNull()?.second?.demo ?: tab.demo)
        updateAttention()
        return true
    }

    // ---------------- lifecycle ----------------

    override fun onResume() {
        super.onResume()
        checklist?.refresh()
        uis.forEach { it.refresh() }
        updateAttention()
        if (SetupChecklist.listenerEnabled(this)) {
            val svc = IslandService.instance
            if (svc != null) svc.refresh()
            else NotificationListenerService.requestRebind(ComponentName(this, IslandService::class.java))
        }
        IslandController.recompute()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        checklist?.refresh()
        updateAttention()
    }
}
