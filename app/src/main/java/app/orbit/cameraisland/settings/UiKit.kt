package app.orbit.cameraisland.settings

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import app.orbit.cameraisland.island.Icon
import app.orbit.cameraisland.island.dp
import app.orbit.cameraisland.island.dpi
import app.orbit.cameraisland.tr

/**
 * Programmatic settings UI in One UI style: a scrolling column of rounded groups. [section] starts a group with a
 * small grey title above it; every row added after it lands in that group, separated by inset dividers. Every text
 * passes through [tr], so screens are written in English and shown in the app's language.
 * Pass a [title] for a page heading; [embedded] = the host supplies bars, insets and back navigation.
 */
class UiKit(val act: Activity, title: String? = null, val embedded: Boolean = false) {
    @Suppress("unused") private val theme = Ui.init(act)   // first, so every colour below is the right one
    val prefs: SharedPreferences = Prefs.get(act)
    /** Per-screen values for the position / look settings (separate on foldables). */
    private val scopeKey: String? by lazy { ScreenProfile.scopeOrNull(act) }
    private val sp = ScreenPrefs(prefs) { scopeKey }

    /** Put this in setContentView. */
    val root = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Ui.BG) }
    val col = LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpi(12), dpi(4), dpi(12), dpi(24))
    }
    val scroll = ScrollView(act).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; addView(col) }

    private var card: LinearLayout? = null
    private val refreshers = ArrayList<() -> Unit>()

    init {
        if (title != null) {
            if (!embedded) root.addView(Ui.topBar(act))
            col.addView(Ui.largeTitle(act, title))
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (!embedded) Ui.padForInsets(act, root)
    }

    fun dpi(v: Int) = act.dpi(v)

    /** Keeps [v] fixed above the scrolling list. */
    fun pinned(v: View) {
        root.addView(v, root.indexOfChild(scroll), LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dpi(12), dpi(2), dpi(12), dpi(6))
        })
    }

    /** Re-reads values shown in value rows (call from onResume). */
    fun refresh() = refreshers.forEach { it() }

    // ---------------- structure ----------------

    private fun hostCard(): LinearLayout = card ?: LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        background = Ui.round(act, Ui.SURFACE, 26f)
        clipToOutline = true
        outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        col.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(if (col.childCount == 0) 8 else 4) })
        card = this
    }

    /** Adds a row to the current group (starting one if needed), with an inset divider above it. */
    fun addRow(v: View, divider: Boolean = true, dividerInset: Int = 24) {
        val c = hostCard()
        if (divider && c.childCount > 0) {
            c.addView(View(act).apply { setBackgroundColor(Ui.DIVIDER) },
                LinearLayout.LayoutParams(-1, 1).apply { marginStart = dpi(dividerInset); marginEnd = dpi(24) })
        }
        c.addView(v, LinearLayout.LayoutParams(-1, -2))
    }

    /** Adds a view outside any group. */
    fun raw(v: View, topDp: Int = 8) {
        card = null
        col.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(topDp) })
    }

    fun add(v: View) = raw(v, 0)

    /** Starts a new group with a small grey title above it. */
    fun section(title: String) {
        card = null
        col.addView(Ui.head(act, 13.5f, Ui.TEXT2, 500).apply {
            text = tr(title)
            setPadding(dpi(24), dpi(if (col.childCount == 0) 14 else 22), dpi(24), dpi(4))
        })
    }

    fun title(text: String) = raw(Ui.largeTitle(act, text), 0)

    /** Explanation under a group (or at the top of a page), in grey. */
    fun note(text: String, color: Int = Ui.TEXT2) {
        card = null
        col.addView(Ui.text(act, 13f, color).apply {
            this.text = tr(text)
            setLineSpacing(0f, 1.2f)
            setPadding(dpi(24), dpi(8), dpi(24), dpi(4))
        })
    }

    fun spacer(dp: Int = 12) { card = null; col.addView(View(act), LinearLayout.LayoutParams(1, dpi(dp))) }

    // ---------------- row building blocks ----------------

    private fun rowBase(clickable: Boolean) = LinearLayout(act).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(60)
        setPadding(dpi(24), dpi(14), dpi(20), dpi(14))
        if (clickable) { isClickable = true; background = Ui.ripple(null) }
    }

    /** Title, then an optional grey description and an optional blue value (the One UI summary). */
    private fun textBlock(title: String, desc: String?, value: TextView? = null): LinearLayout =
        LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            addView(Ui.text(act, 16f, Ui.TEXT).apply { text = tr(title); setLineSpacing(0f, 1.1f) })
            if (value != null) addView(value)
            if (desc != null) addView(Ui.text(act, 13f, Ui.TEXT2).apply {
                text = tr(desc); setPadding(0, dpi(3), 0, 0); setLineSpacing(0f, 1.2f)
            })
        }

    /** A value shown under a row's title, in Samsung blue. */
    private fun blueValue(text: String) = Ui.text(act, 13.5f, Ui.ACCENT).apply { this.text = text; setPadding(0, dpi(3), 0, 0) }

    // ---------------- rows ----------------

    fun toggle(label: String, key: String, def: Boolean, desc: String? = null, onChange: ((Boolean) -> Unit)? = null): OrbitSwitch {
        val sw = OrbitSwitch(act).apply {
            isChecked = sp.bool(key, def)
            this.onChange = { c -> prefs.edit().putBoolean(sp.key(key), c).apply(); onChange?.invoke(c) }
        }
        val row = rowBase(true).apply {
            addView(textBlock(label, desc), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dpi(16) })
            addView(sw)
            setOnClickListener { sw.toggle() }
        }
        addRow(row)
        return sw
    }

    /** One UI seek bar: rounded blue progress on a grey track, a blue thumb with a white ring. */
    private fun styledBar(min: Int, max: Int, value: Int, onChange: (Int, Boolean) -> Unit) = SeekBar(act).apply {
        this.max = max - min
        progress = (value - min).coerceIn(0, max - min)
        val h = dpi(6)
        val track = Ui.round(act, Ui.SURFACE2, 3f)
        val fill = ClipDrawable(Ui.round(act, Ui.ACCENT, 3f), Gravity.START, ClipDrawable.HORIZONTAL)
        progressDrawable = LayerDrawable(arrayOf(track, fill)).apply {
            setId(0, android.R.id.background); setId(1, android.R.id.progress)
            for (i in 0..1) { setLayerHeight(i, h); setLayerGravity(i, Gravity.CENTER_VERTICAL) }
        }
        thumb = GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(Ui.ACCENT); setStroke(dpi(3), Ui.SURFACE); setSize(dpi(22), dpi(22))
        }
        thumbOffset = dpi(11)
        splitTrack = false
        background = null
        setPadding(dpi(11), 0, dpi(11), 0)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) = onChange(p + min, fromUser)
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    /** Title with the value on the right, the seek bar under it. */
    fun slider(label: String, key: String, def: Int, min: Int, max: Int, unit: String = "dp") {
        val value = sp.int(key, def)
        fun fmt(n: Int) = if (unit == "%") "$n%" else "$n"
        val v = Ui.text(act, 14f, Ui.ACCENT).apply { text = fmt(value); fontFeatureSettings = "tnum" }
        val bar = styledBar(min, max, value) { n, fromUser ->
            v.text = fmt(n)
            if (fromUser) prefs.edit().putInt(sp.key(key), n).apply()
        }
        val top = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(Ui.text(act, 16f, Ui.TEXT).apply { text = tr(label) }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(v)
        }
        val row = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(24), dpi(14), dpi(24), dpi(6))
            clipChildren = false
            addView(top)
            addView(bar, LinearLayout.LayoutParams(-1, dpi(36)).apply { topMargin = dpi(2) })
        }
        addRow(row)
    }

    /** Text option stored under [key]. */
    fun choice(label: String, key: String, def: String, options: List<Pair<String, String>>, onChange: ((String) -> Unit)? = null) =
        chooser(label, def, options, { sp.str(key, def) ?: def }, { prefs.edit().putString(sp.key(key), it).apply(); onChange?.invoke(it) })

    /** Number option stored under [key] (e.g. a timeout). */
    fun longChoice(label: String, key: String, def: Long, options: List<Pair<Long, String>>) =
        chooser(label, def, options, { prefs.getLong(key, def) }, { prefs.edit().putLong(key, it).apply() })

    /** One UI list preference: the title, the current option in blue under it; tapping opens a list dialog. */
    private fun <T> chooser(label: String, def: T, options: List<Pair<T, String>>, get: () -> T, set: (T) -> Unit) {
        fun current() = tr((options.firstOrNull { it.first == get() } ?: options.first { it.first == def }).second)
        val value = blueValue(current())
        val row = rowBase(true).apply {
            addView(textBlock(label, null, value), LinearLayout.LayoutParams(0, -2, 1f))
            setOnClickListener {
                Ui.sheet(act, label, options.map { it.second }, options.indexOfFirst { it.first == get() }) { i ->
                    set(options[i].first); value.text = current()
                }
            }
        }
        refreshers += { value.text = current() }
        addRow(row)
    }

    /** Title with a row of colour dots under it. */
    fun colors(label: String, key: String, def: Int, palette: List<Int>) {
        val swatches = ArrayList<Swatch>()
        fun mark() { val cur = sp.int(key, def); swatches.forEach { it.chosen = it.color == cur } }
        val strip = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        palette.forEach { c ->
            val v = Swatch(act, c).apply {
                contentDescription = tr("Colour")
                setOnClickListener { prefs.edit().putInt(sp.key(key), c).apply(); mark() }
            }
            swatches.add(v)
            strip.addView(v, LinearLayout.LayoutParams(0, dpi(38), 1f))
        }
        mark()
        val row = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(24), dpi(14), dpi(18), dpi(10))
            addView(Ui.text(act, 16f, Ui.TEXT).apply { text = tr(label) })
            addView(strip, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpi(8); marginStart = -dpi(6) })
        }
        addRow(row)
    }

    /** One colour dot; the chosen one gets a blue ring. Colour 0 = "automatic", drawn as a colour wheel. */
    private class Swatch(val act: Activity, val color: Int) : View(act) {
        companion object {
            val AUTO_WHEEL = intArrayOf(Color.rgb(255, 69, 58), Color.rgb(255, 214, 10), Color.rgb(48, 209, 88),
                Color.rgb(100, 210, 255), Color.rgb(10, 132, 255), Color.rgb(191, 90, 242), Color.rgb(255, 69, 58))
        }
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        var chosen = false
            set(v) { field = v; invalidate() }
        override fun onDraw(c: Canvas) {
            val cx = width / 2f; val cy = height / 2f
            val r = act.dp(16f)
            val inner = r - act.dp(if (chosen) 5f else 2f)
            p.style = Paint.Style.FILL; p.color = color
            // a shader is drawn with the paint's alpha, so the paint must be opaque (colour 0 is fully transparent)
            if (color == 0) { p.color = Color.BLACK; p.shader = android.graphics.SweepGradient(cx, cy, AUTO_WHEEL, null) }
            c.drawCircle(cx, cy, inner, p); p.shader = null
            // hairline so black / white dots stay visible on either background
            p.style = Paint.Style.STROKE; p.strokeWidth = act.dp(1f); p.color = Color.argb(60, 128, 128, 128); c.drawCircle(cx, cy, inner, p)
            if (chosen) { p.strokeWidth = act.dp(2f); p.color = Ui.ACCENT; c.drawCircle(cx, cy, r - act.dp(1f), p) }
        }
    }

    /** Time of day stored as minutes since midnight; shown in blue under the title. */
    fun time(label: String, key: String, def: Int) {
        fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        val value = blueValue(fmt(sp.int(key, def)))
        val row = rowBase(true).apply {
            addView(textBlock(label, null, value), LinearLayout.LayoutParams(0, -2, 1f))
            setOnClickListener {
                val cur = sp.int(key, def)
                android.app.TimePickerDialog(act, { _, h, m -> prefs.edit().putInt(sp.key(key), h * 60 + m).apply(); value.text = fmt(h * 60 + m) },
                    cur / 60, cur % 60, true).show()
            }
        }
        addRow(row)
    }

    /** A row that opens something, its live value in blue under the title (refreshed on resume). */
    fun valueRow(label: String, desc: String? = null, value: () -> String, onClick: () -> Unit) {
        val v = blueValue(value())
        refreshers += { v.text = value() }
        val row = rowBase(true).apply {
            addView(textBlock(label, desc, v), LinearLayout.LayoutParams(0, -2, 1f))
            setOnClickListener { onClick() }
        }
        addRow(row)
    }

    /** An action row: the label in Samsung blue. */
    fun button(label: String, onClick: () -> Unit): View {
        val row = rowBase(true).apply {
            minimumHeight = dpi(54)
            addView(Ui.text(act, 16f, Ui.ACCENT).apply { text = tr(label) }, LinearLayout.LayoutParams(0, -2, 1f))
            setOnClickListener { onClick() }
        }
        addRow(row)
        return row
    }

    /** One UI settings entry: filled colour icon, title, grey summary. */
    fun link(title: String, subtitle: String, icon: Icon, color: Int, onClick: () -> Unit) {
        val row = rowBase(true).apply {
            minimumHeight = dpi(68)
            setPadding(dpi(18), dpi(12), dpi(20), dpi(12))
            addView(Ui.badge(act, icon, color, 36), LinearLayout.LayoutParams(dpi(36), dpi(36)))
            addView(textBlock(title, subtitle), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dpi(18) })
            setOnClickListener { onClick() }
        }
        addRow(row, dividerInset = 72)
    }
}

/** Small down chevron for a choice chip. */
class ChevronDown(color: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat()
        p.strokeWidth = w * 0.12f
        path.reset()
        path.moveTo(w * 0.25f, h * 0.38f); path.lineTo(w * 0.5f, h * 0.63f); path.lineTo(w * 0.75f, h * 0.38f)
        c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.drawPath(path, p); c.restore()
    }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

object Palette {
    val BG = listOf(app.orbit.cameraisland.island.SMOKE, Color.BLACK, Color.rgb(28, 28, 30), Color.rgb(10, 24, 56), Color.rgb(40, 12, 48), Color.rgb(8, 40, 28), Color.rgb(60, 14, 20), Color.rgb(70, 70, 76))
    val ACCENT = listOf(
        Color.rgb(48, 209, 88), Color.rgb(10, 132, 255), Color.rgb(255, 69, 58), Color.rgb(255, 159, 10),
        Color.rgb(255, 214, 10), Color.rgb(191, 90, 242), Color.rgb(100, 210, 255), Color.rgb(255, 255, 255),
    )
}
