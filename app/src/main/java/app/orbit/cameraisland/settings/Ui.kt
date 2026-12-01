package app.orbit.cameraisland.settings

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.Window
import android.widget.ScrollView
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import app.orbit.cameraisland.island.Icon
import app.orbit.cameraisland.island.IconDrawable
import app.orbit.cameraisland.island.dp
import app.orbit.cameraisland.island.dpi
import app.orbit.cameraisland.tr

/**
 * Design tokens and small view helpers shared by every settings screen, in Samsung One UI style: rounded white
 * (dark: near-black) groups on a light grey (dark: black) background, Samsung blue for values and actions, the
 * phone's own font (SamsungOne on Galaxy phones), and dialogs that sit low on the screen within thumb reach.
 */
object Ui {
    /** Follows the system light / dark setting; call [init] before building any screen. */
    var dark = true
        private set

    fun init(c: Context) {
        dark = when (Prefs.get(c).getString(Prefs.THEME, null)) {
            "light" -> false
            "dark" -> true
            else -> (c.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) !=
                android.content.res.Configuration.UI_MODE_NIGHT_NO
        }
        app.orbit.cameraisland.Lang.init(c)
    }

    private fun pick(d: Int, l: Int) = if (dark) d else l
    val BG get() = pick(Color.BLACK, 0xFFF4F4F4.toInt())
    /** The rounded groups. */
    val SURFACE get() = pick(0xFF171717.toInt(), Color.WHITE)
    /** Raised elements on a group: switch track when off, slider track, the selected tab. */
    val SURFACE2 get() = pick(0xFF3A3A3A.toInt(), 0xFFE3E3E3.toInt())
    val DIVIDER get() = pick(0xFF2A2A2A.toInt(), 0xFFEAEAEA.toInt())
    val TEXT get() = pick(0xFFFAFAFA.toInt(), 0xFF000000.toInt())
    val TEXT2 get() = pick(0xFF8F8F8F.toInt(), 0xFF7A7A7A.toInt())
    /** Samsung blue. */
    val ACCENT get() = pick(0xFF3E91FF.toInt(), 0xFF0381FE.toInt())
    val ON_ACCENT get() = Color.WHITE
    val CONTAINER get() = pick(0xFF262626.toInt(), 0xFFE9E9E9.toInt())
    val ON_CONTAINER get() = TEXT
    val OK get() = pick(0xFF4FC36A.toInt(), 0xFF1F9E45.toInt())
    val WARN get() = pick(0xFFFFA733.toInt(), 0xFFE07800.toInt())
    val BAD get() = pick(0xFFFF5A5A.toInt(), 0xFFE5303B.toInt())
    val SWITCH_OFF_TRACK get() = SURFACE2
    val SLIDER_TRACK get() = SURFACE2

    /** [color] at [alpha] (0..1). */
    fun alpha(color: Int, alpha: Float) =
        Color.argb((255 * alpha).toInt().coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    // ---------------- type ----------------

    private val MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val BOLD: Typeface = Typeface.create("sans-serif", Typeface.BOLD)

    /** Text in the phone's own font; [medium] for titles and labels. */
    fun text(c: Context, sp: Float, color: Int, medium: Boolean = false) = TextView(c).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        includeFontPadding = false
        if (medium) typeface = MEDIUM
    }

    /** Headings: medium from [weight] 500, bold from 700. */
    fun head(c: Context, sp: Float, color: Int, weight: Int = 500) = text(c, sp, color).apply {
        typeface = when { weight >= 700 -> BOLD; weight >= 500 -> MEDIUM; else -> Typeface.DEFAULT }
    }

    // ---------------- system bars ----------------

    /** Dark icons on the system bars when the screen is light. */
    @Suppress("DEPRECATION")
    fun systemBars(act: Activity) {
        val w = act.window
        w.setBackgroundDrawable(ColorDrawable(BG))
        w.statusBarColor = Color.TRANSPARENT; w.navigationBarColor = Color.TRANSPARENT
        var f = w.decorView.systemUiVisibility
        val light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or (if (Build.VERSION.SDK_INT >= 26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
        f = if (dark) f and light.inv() else f or light
        w.decorView.systemUiVisibility = f
    }

    fun round(c: Context, color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color); cornerRadius = c.dp(radiusDp)
    }

    fun ripple(content: Drawable?): Drawable =
        RippleDrawable(ColorStateList.valueOf(alpha(TEXT, if (dark) 0.10f else 0.07f)), content, content ?: ColorDrawable(Color.WHITE))

    fun chevron(c: Context, left: Boolean = false, color: Int = TEXT2) = ImageView(c).apply {
        setImageDrawable(ChevronDrawable(left, color))
        layoutParams = LinearLayout.LayoutParams(c.dpi(16), c.dpi(16))
    }

    fun lighten(color: Int, by: Float) = Color.rgb(
        (Color.red(color) + (255 - Color.red(color)) * by).toInt(),
        (Color.green(color) + (255 - Color.green(color)) * by).toInt(),
        (Color.blue(color) + (255 - Color.blue(color)) * by).toInt())

    /** One UI settings icon: a white glyph on a filled circle of [color]. */
    fun badge(c: Context, icon: Icon, color: Int, sizeDp: Int) = ImageView(c).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
        setImageDrawable(IconDrawable(icon, Color.WHITE))
        val p = c.dpi((sizeDp * 0.24f).toInt())
        setPadding(p, p, p, p)
    }

    /** Edge-to-edge: content scrolls under the bars, so pad the screen by the system-bar insets. */
    @Suppress("DEPRECATION")
    fun padForInsets(act: Activity, root: View) {
        if (Build.VERSION.SDK_INT >= 30) act.window.setDecorFitsSystemWindows(false)
        systemBars(act)
        root.setOnApplyWindowInsetsListener { v, ins ->
            v.setPadding(0, ins.systemWindowInsetTop, 0, ins.systemWindowInsetBottom)
            ins
        }
        root.requestApplyInsets()
    }

    /** One UI toolbar: back arrow and the title in bold beside it; theme switch on the right. */
    fun topBar(act: Activity, backLabel: String = "Orbit", onBack: (() -> Unit)? = null, showTheme: Boolean = true, title: String? = null): View {
        val bar = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(act.dpi(8), 0, act.dpi(8), 0)
        }
        val back = FrameLayout(act).apply {
            background = ripple(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT) })
            contentDescription = tr("Back")
            setOnClickListener { if (onBack != null) onBack() else act.finish() }
            addView(chevron(act, left = true, color = TEXT), FrameLayout.LayoutParams(act.dpi(22), act.dpi(22), Gravity.CENTER))
        }
        bar.addView(back, LinearLayout.LayoutParams(act.dpi(44), act.dpi(44)))
        if (title != null) bar.addView(head(act, 19f, TEXT, 700).apply { text = tr(title); isSingleLine = true },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = act.dpi(4) })
        else bar.addView(View(act), LinearLayout.LayoutParams(0, 1, 1f))
        if (showTheme) bar.addView(themeButton(act), LinearLayout.LayoutParams(act.dpi(44), act.dpi(44)))
        return bar.also { it.minimumHeight = act.dpi(56) }
    }

    /** The sun / moon button: switches between light and dark and redraws the screen. */
    fun themeButton(act: Activity) = FrameLayout(act).apply {
        background = ripple(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT) })
        contentDescription = tr(if (dark) "Switch to light mode" else "Switch to dark mode")
        setOnClickListener {
            Prefs.get(act).edit().putString(Prefs.THEME, if (dark) "light" else "dark").apply()
            act.recreate()
        }
        addView(ImageView(act).apply { setImageDrawable(ThemeIcon(dark, TEXT2)) },
            FrameLayout.LayoutParams(act.dpi(20), act.dpi(20), Gravity.CENTER))
    }

    /** Big One UI page title. */
    fun largeTitle(c: Context, title: String) = head(c, 26f, TEXT, 700).apply {
        text = tr(title)
        setPadding(c.dpi(24), c.dpi(16), c.dpi(24), c.dpi(8))
    }

    /** Text button in Samsung blue (dialog actions, "Set up"). */
    fun textButton(c: Context, label: String, color: Int = ACCENT, onClick: () -> Unit) = head(c, 15f, color, 700).apply {
        text = tr(label); gravity = Gravity.CENTER
        setPadding(c.dpi(14), c.dpi(10), c.dpi(14), c.dpi(10))
        background = ripple(round(c, Color.TRANSPARENT, 20f))
        setOnClickListener { onClick() }
    }

    // ---------------- dialogs ----------------

    /** One UI dialogs float low on the screen with side margins, so they are within reach of the thumb. */
    private fun baseDialog(act: Activity, content: View): Dialog {
        val d = Dialog(act)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        d.setContentView(content)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val m = act.resources.displayMetrics
            setLayout(minOf(m.widthPixels - act.dpi(24), act.dpi(420)), -2)
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            attributes = attributes.apply { y = act.dpi(20); dimAmount = 0.4f }
            setWindowAnimations(android.R.style.Animation_InputMethod)
        }
        return d
    }

    private fun dialogBox(act: Activity) = LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        background = round(act, if (dark) 0xFF252525.toInt() else Color.WHITE, 26f)
        setPadding(0, act.dpi(22), 0, act.dpi(10))
    }

    /** Equal-width text buttons with a short divider between them ("Cancel | OK"). */
    private fun buttonRow(act: Activity, vararg buttons: View) = LinearLayout(act).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(act.dpi(12), act.dpi(6), act.dpi(12), 0)
        buttons.forEachIndexed { i, b ->
            if (i > 0) addView(View(act).apply { setBackgroundColor(DIVIDER) }, LinearLayout.LayoutParams(act.dpi(1), act.dpi(18)))
            addView(b, LinearLayout.LayoutParams(0, act.dpi(48), 1f))
        }
    }

    /** List dialog: radio buttons, tap one to choose; Cancel closes. */
    fun sheet(act: Activity, title: String, labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
        lateinit var dialog: Dialog
        val box = dialogBox(act)
        box.addView(head(act, 19f, TEXT, 700).apply { text = tr(title); setPadding(act.dpi(24), 0, act.dpi(24), act.dpi(12)) })
        val list = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        labels.forEachIndexed { i, label ->
            val row = LinearLayout(act).apply {
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = act.dpi(52)
                setPadding(act.dpi(24), 0, act.dpi(24), 0)
                background = ripple(null)
                setOnClickListener { dialog.dismiss(); onPick(i) }
                addView(View(act).apply { background = RadioMark(i == selected) }, LinearLayout.LayoutParams(act.dpi(22), act.dpi(22)))
                addView(text(act, 16f, TEXT).apply { text = tr(label) }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = act.dpi(18) })
            }
            list.addView(row)
        }
        val scroll = object : ScrollView(act) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w,
                View.MeasureSpec.makeMeasureSpec((resources.displayMetrics.heightPixels * 0.55f).toInt(), View.MeasureSpec.AT_MOST))
        }.apply { isVerticalScrollBarEnabled = false; addView(list) }
        box.addView(scroll, LinearLayout.LayoutParams(-1, -2))
        box.addView(buttonRow(act, textButton(act, "Cancel") { dialog.dismiss() }))
        dialog = baseDialog(act, box)
        dialog.show()
    }

    /** Confirmation dialog: bold title, message, then "No | Yes" buttons. */
    fun confirm(act: Activity, title: String, message: String, yes: String, no: String, onYes: () -> Unit) {
        lateinit var dialog: Dialog
        val box = dialogBox(act)
        val body = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(act.dpi(24), 0, act.dpi(24), 0) }
        body.addView(head(act, 19f, TEXT, 700).apply { text = tr(title) })
        body.addView(text(act, 15f, TEXT).apply { text = tr(message); setLineSpacing(0f, 1.2f); setPadding(0, act.dpi(12), 0, 0) })
        val scroll = object : ScrollView(act) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w,
                View.MeasureSpec.makeMeasureSpec((resources.displayMetrics.heightPixels * 0.55f).toInt(), View.MeasureSpec.AT_MOST))
        }.apply { isVerticalScrollBarEnabled = false; addView(body) }
        box.addView(scroll, LinearLayout.LayoutParams(-1, -2))
        box.addView(buttonRow(act,
            textButton(act, no) { dialog.dismiss() },
            textButton(act, yes) { dialog.dismiss(); onYes() }), LinearLayout.LayoutParams(-1, -2).apply { topMargin = act.dpi(14) })
        dialog = baseDialog(act, box)
        dialog.show()
    }
}

/** Radio mark for option lists: a ring, filled with a dot when chosen. */
class RadioMark(private val on: Boolean) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c: Canvas) {
        val cx = bounds.exactCenterX(); val cy = bounds.exactCenterY(); val r = bounds.width() / 2f
        val sw = r * 0.16f
        p.style = Paint.Style.STROKE; p.strokeWidth = sw; p.color = if (on) Ui.ACCENT else Ui.TEXT2
        c.drawCircle(cx, cy, r - sw / 2, p)
        if (on) { p.style = Paint.Style.FILL; c.drawCircle(cx, cy, r * 0.5f, p) }
    }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/**
 * One UI switch (46 x 26 dp): Samsung blue track when on, grey when off, a white thumb with a soft shadow that
 * slides across. Animated, with a tick of haptic feedback.
 */
class OrbitSwitch(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var f = 0f
    private var anim: ValueAnimator? = null
    var onChange: ((Boolean) -> Unit)? = null

    private var checked = false
    var isChecked: Boolean
        get() = checked
        set(v) { checked = v; anim?.cancel(); f = if (v) 1f else 0f; invalidate() }

    init { isClickable = true; setOnClickListener { toggle() } }

    fun toggle() {
        checked = !checked
        anim?.cancel()
        anim = ValueAnimator.ofFloat(f, if (checked) 1f else 0f).apply {
            duration = 200; interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { f = it.animatedValue as Float; invalidate() }; start()
        }
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        onChange?.invoke(checked)
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dpi(46), context.dpi(26))

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        paint.style = Paint.Style.FILL
        val off = if (Ui.dark) 0xFF4A4A4A.toInt() else 0xFFCFCFCF.toInt()
        paint.color = ArgbEvaluator().evaluate(f, off, Ui.ACCENT) as Int
        rect.set(0f, 0f, w, h); c.drawRoundRect(rect, h / 2, h / 2, paint)
        val pad = context.dp(3f); val r = h / 2 - pad
        val cx = pad + r + f * (w - 2 * (pad + r))
        paint.color = Color.argb(40, 0, 0, 0); c.drawCircle(cx, h / 2 + context.dp(0.8f), r, paint)
        paint.color = Color.WHITE; c.drawCircle(cx, h / 2, r, paint)
    }
}

/** iOS-style switch: 51 x 31 dp, green when on, white thumb that slides. Only used by the live preview card. */
class IosSwitch(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var f = 0f
    private var anim: ValueAnimator? = null
    var onChange: ((Boolean) -> Unit)? = null

    private var checked = false
    var isChecked: Boolean
        get() = checked
        set(v) { checked = v; anim?.cancel(); f = if (v) 1f else 0f; invalidate() }

    init { isClickable = true; setOnClickListener { toggle() } }

    fun toggle() {
        checked = !checked
        anim?.cancel()
        anim = ValueAnimator.ofFloat(f, if (checked) 1f else 0f).apply {
            duration = 200; addUpdateListener { f = it.animatedValue as Float; invalidate() }; start()
        }
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        onChange?.invoke(checked)
    }

    /** Size multiplier (1 = 51 x 31 dp). */
    var scale = 1f

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dpi((51 * scale).toInt()), context.dpi((31 * scale).toInt()))

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        // fixed colours: this switch belongs to the live preview card, which keeps its own look
        val offTrack = if (Ui.dark) Color.rgb(57, 57, 61) else Color.rgb(233, 233, 234)
        val onTrack = if (Ui.dark) Color.rgb(48, 209, 88) else Color.rgb(52, 199, 89)
        paint.color = ArgbEvaluator().evaluate(f, offTrack, onTrack) as Int
        rect.set(0f, 0f, w, h); c.drawRoundRect(rect, h / 2, h / 2, paint)
        val pad = context.dp(2f); val r = h / 2 - pad
        val cx = pad + r + f * (w - 2 * (pad + r))
        paint.color = Color.argb(48, 0, 0, 0); c.drawCircle(cx, h / 2 + context.dp(1.2f), r + context.dp(0.4f), paint)
        paint.color = Color.WHITE; c.drawCircle(cx, h / 2, r, paint)
    }
}

class ChevronDrawable(private val left: Boolean, color: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat()
        p.strokeWidth = w * 0.12f
        path.reset()
        if (left) { path.moveTo(w * 0.62f, h * 0.2f); path.lineTo(w * 0.34f, h * 0.5f); path.lineTo(w * 0.62f, h * 0.8f) }
        else { path.moveTo(w * 0.38f, h * 0.2f); path.lineTo(w * 0.66f, h * 0.5f); path.lineTo(w * 0.38f, h * 0.8f) }
        c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.drawPath(path, p); c.restore()
    }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Sun (shown in dark mode: tap for light) or moon (shown in light mode: tap for dark). */
class ThemeIcon(private val dark: Boolean, color: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeCap = Paint.Cap.ROUND }
    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val cx = bounds.exactCenterX(); val cy = bounds.exactCenterY()
        if (dark) {
            p.style = Paint.Style.FILL
            c.drawCircle(cx, cy, w * 0.2f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.08f
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val (x, y) = Math.cos(a).toFloat() to Math.sin(a).toFloat()
                c.drawLine(cx + x * w * 0.32f, cy + y * w * 0.32f, cx + x * w * 0.45f, cy + y * w * 0.45f, p)
            }
        } else {
            p.style = Paint.Style.FILL
            val moon = Path().apply { addCircle(cx, cy, w * 0.4f, Path.Direction.CW) }
            val bite = Path().apply { addCircle(cx + w * 0.22f, cy - w * 0.16f, w * 0.34f, Path.Direction.CW) }
            moon.op(bite, Path.Op.DIFFERENCE)
            c.drawPath(moon, p)
        }
    }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Small stacked up / down chevrons that mark a row which opens a picker. */
class UpDownDrawable(color: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat()
        p.strokeWidth = w * 0.11f
        path.reset()
        path.moveTo(w * 0.32f, h * 0.38f); path.lineTo(w * 0.5f, h * 0.2f); path.lineTo(w * 0.68f, h * 0.38f)
        path.moveTo(w * 0.32f, h * 0.62f); path.lineTo(w * 0.5f, h * 0.8f); path.lineTo(w * 0.68f, h * 0.62f)
        c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.drawPath(path, p); c.restore()
    }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
