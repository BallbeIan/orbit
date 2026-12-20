package app.orbit.cameraisland.island

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import app.orbit.cameraisland.settings.Prefs
import app.orbit.cameraisland.settings.ScreenPrefs

/**
 * The island's surface treatment. Sits behind all content: a soft glow of the activity's accent colour that spills in
 * from the leading icon, a faint top sheen, and a hairline edge. Because every control is tinted from the same accent,
 * the album art, the progress bar, the buttons and the glow read as one object.
 */
class AuraView(ctx: Context) : View(ctx) {
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ctx.dp(1f); color = Color.argb(52, 170, 225, 245) }
    private val clip = Path()
    private val rect = RectF()
    private var shownColor = Color.WHITE
    private var anim: ValueAnimator? = null

    /** Corner radius of the pill this sits in (px), kept in step with the morphing shape. */
    var radius = 0f
        set(v) { field = v; invalidate() }

    /** Grey / white accents get a weaker glow. Off when the user picked the colour on purpose. */
    var scaleBySaturation = true
        set(v) { if (v != field) { field = v; invalidate() } }

    /**
     * Spreads the glow across the whole width instead of a soft spot behind the leading icon. On the small pill the
     * spot sits under the album art / app icon and is mostly hidden.
     */
    var wide = false
        set(v) { if (v != field) { field = v; invalidate() } }

    /** 0 = plain black. */
    var intensity = 0.3f
        set(v) { if (v != field) { field = v; invalidate() } }
    private var intensityAnim: ValueAnimator? = null

    /** Eases the glow to [target] (e.g. when the pill expands) instead of popping. */
    fun fadeIntensity(target: Float, animate: Boolean) {
        intensityAnim?.cancel()
        if (!animate || !isAttachedToWindow || target == intensity) { intensity = target; return }
        intensityAnim = ValueAnimator.ofFloat(intensity, target).apply {
            duration = 300
            addUpdateListener { intensity = it.animatedValue as Float }
            start()
        }
    }

    fun setAccent(color: Int, animate: Boolean = true) {
        if (color == shownColor) return
        anim?.cancel()
        if (!animate || !isAttachedToWindow) { shownColor = color; invalidate(); return }
        val from = shownColor
        anim = ValueAnimator.ofObject(ArgbEvaluator(), from, color).apply {
            duration = 450
            addUpdateListener { shownColor = it.animatedValue as Int; invalidate() }
            start()
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        rect.set(0f, 0f, w, h)
        clip.reset(); clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        c.save(); c.clipPath(clip)
        if (intensity > 0f) {
            // grey / white accents would only muddy the black, so the glow scales with how colourful the accent is
            val hsv = FloatArray(3); Color.colorToHSV(shownColor, hsv)
            val sat = if (scaleBySaturation) 0.2f + 0.8f * hsv[1].coerceIn(0f, 1f) else 1f
            val a = (255 * intensity * sat).toInt().coerceIn(0, 255)
            val col = Color.argb(a, Color.red(shownColor), Color.green(shownColor), Color.blue(shownColor))
            glow.shader = if (wide) LinearGradient(0f, 0f, w, 0f,
                intArrayOf(col, tint(col, a * 6 / 10), tint(col, a * 3 / 10)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            else RadialGradient(w * 0.14f, h * 0.3f, maxOf(w * 0.55f, h * 1.0f), col, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawRect(rect, glow)
            sheen.shader = LinearGradient(0f, 0f, 0f, h * 0.5f, Color.argb(40, 160, 215, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawRect(rect, sheen)
        }
        c.restore()
        val inset = edge.strokeWidth / 2f
        rect.set(inset, inset, w - inset, h - inset)
        c.drawRoundRect(rect, maxOf(0f, radius - inset), maxOf(0f, radius - inset), edge)
    }
}

/**
 * The small-pill gradient (Appearance → Colour: "Always show the colour gradient on the small pill" and its colour,
 * strength and brightness). One place, used by the real island and by the settings preview, so they always match.
 */
object PillGradient {
    fun enabled(sp: ScreenPrefs) = sp.bool(Prefs.PILL_GRADIENT, true)

    /**
     * Colour on the small pill: the picked colour, or the activity's own. A grey or white accent (the idle pill, some
     * notifications) would give almost no glow, so it becomes Orbit's blue; dark album art is lifted to a visible
     * brightness. Then the brightness setting: below 100% mixes towards black, above towards white.
     */
    fun color(sp: ScreenPrefs, accent: Int): Int {
        val picked = sp.int(Prefs.PILL_GRADIENT_COLOR, 0)
        val base = if (picked != 0) picked else {
            val hsv = FloatArray(3); Color.colorToHSV(accent, hsv)
            if (hsv[1] < 0.25f) Color.rgb(10, 132, 255) else { hsv[2] = maxOf(hsv[2], 0.8f); Color.HSVToColor(hsv) }
        }
        val b = sp.int(Prefs.PILL_GRADIENT_BRIGHTNESS, 100) / 100f
        return if (b < 1f) mix(base, Color.BLACK, 1f - b) else mix(base, Color.WHITE, (b - 1f).coerceAtMost(1f))
    }

    /** Sets [aura] up for a pill showing [accent]: [small] = the collapsed pill, [idle] = nothing is happening. */
    fun apply(aura: AuraView, sp: ScreenPrefs, accent: Int, small: Boolean, idle: Boolean, animate: Boolean) {
        val custom = small && enabled(sp)
        aura.scaleBySaturation = !custom
        aura.wide = custom
        aura.fadeIntensity(when {
            custom -> sp.int(Prefs.PILL_GRADIENT_STRENGTH, 50) / 100f
            idle -> 0f
            small -> 0.16f
            else -> 0.2f
        }, animate)
        aura.setAccent(if (custom) color(sp, accent) else accent, animate)
    }
}

// ---------------- shared look: colours, type scale, shapes ----------------

/** Bone: the island's text colour, a touch warmer than pure white so it sits softly on OLED black. */
val BONE = Color.rgb(232, 243, 248)
val WHITE_70 = Color.argb(178, 232, 243, 248)
val WHITE_50 = Color.argb(128, 232, 243, 248)

/** Smoked glass: the island's default surface, a blue-black. */
val SMOKE = Color.rgb(9, 18, 28)

/** Ice: the one accent for controls and system activities (alerts, volume): a pale cyan. */
val ICE = Color.rgb(125, 226, 240)

/** Mixes [from] towards [to] by [f] (0..1), colour channels only. */
fun mix(from: Int, to: Int, f: Float): Int {
    fun ch(x: Int, y: Int) = (x + (y - x) * f).toInt().coerceIn(0, 255)
    return Color.rgb(ch(Color.red(from), Color.red(to)), ch(Color.green(from), Color.green(to)), ch(Color.blue(from), Color.blue(to)))
}

fun tint(color: Int, alpha: Int) = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

/** Activities whose icon is one of our line glyphs (alerts, charging, volume) rather than an app icon or album art. */
val IslandActivity.isGlyph get() = type in setOf(
    ActivityType.ALERT, ActivityType.BATTERY_ALERT, ActivityType.VOLUME, ActivityType.CHARGING, ActivityType.INDICATOR)

/**
 * The type scale used everywhere inside the island: Instrument Sans (bundled, so the island looks the same on every
 * phone), Regular for details and Medium for names and numbers. Falls back to the system font if it cannot load.
 */
object Type {
    private var regular: Typeface? = null
    private var medium: Typeface? = null

    private fun load(ctx: Context) {
        if (regular != null) return
        fun build(weight: Int, fallback: String): Typeface = try {
            Typeface.Builder(ctx.assets, "fonts/InstrumentSans.ttf").setFontVariationSettings("'wght' $weight, 'wdth' 100").build()
        } catch (_: Throwable) { null } ?: Typeface.create(fallback, Typeface.NORMAL)
        regular = build(400, "sans-serif")
        medium = build(560, "sans-serif-medium")
    }

    private fun TextView.use(bold: Boolean) { load(context); typeface = if (bold) medium else regular }

    fun title(v: TextView, sp: Float = 17f) { styleText(v, sp, BONE); v.use(true); v.letterSpacing = -0.01f }
    fun body(v: TextView, sp: Float = 14f) { styleText(v, sp, WHITE_70); v.use(false); v.letterSpacing = 0f }
    fun caption(v: TextView) { styleText(v, 12f, WHITE_50); v.use(false); v.fontFeatureSettings = "tnum" }
    fun number(v: TextView, sp: Float) { styleText(v, sp, BONE); v.use(true); v.fontFeatureSettings = "tnum"; v.letterSpacing = -0.01f }
}

/**
 * Icon presentation shared by the pill, banner and expanded views: line glyphs sit in a disc tinted with the accent,
 * app icons and album art are rounded squares.
 */
fun styleIconTile(v: android.widget.ImageView, a: IslandActivity, accent: Int, sizeDp: Int) {
    val ctx = v.context
    if (a.isGlyph) {
        v.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(tint(accent, 78)) }
        v.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        val p = ctx.dpi((sizeDp * 0.2f).toInt()); v.setPadding(p, p, p, p)
        v.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
    } else {
        roundClip(v, ctx.dp(sizeDp * 0.28f))
        v.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
        v.setPadding(0, 0, 0, 0)
    }
    v.clipToOutline = true
}

/** Translucent capsule or circle with a hairline edge. */
fun glassShape(ctx: Context, fill: Int, radiusDp: Float = 100f, edge: Boolean = true) = GradientDrawable().apply {
    setColor(fill); cornerRadius = ctx.dp(radiusDp)
    if (edge) setStroke(ctx.dpi(1), Color.argb(40, 170, 225, 245))
}
