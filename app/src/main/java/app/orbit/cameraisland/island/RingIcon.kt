package app.orbit.cameraisland.island

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView

/** Diameter (dp) of the icon in the collapsed pill and in banners. */
const val ICON_DP = 28

/**
 * The island's signature: the icon sits in a circle (album art, app icon or a line glyph) wrapped in a thin ring, like
 * the barrel of a lens around the camera. The ring doubles as the status display:
 *  - [fraction] < 0: a complete thin ring in the accent colour (nothing to measure)
 *  - [fraction] 0..1: a faint track with the accent arc filling clockwise from the top (volume, track position, progress)
 * [sweepIn] draws the ring on once, as the island opens.
 */
class RingIconView(ctx: Context) : ImageView(ctx) {
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.argb(46, 241, 237, 228) }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()
    private val rect = RectF()
    private var drawn = 1f
    private var sweep: ValueAnimator? = null
    private var ringPx = 0f
    private var gapPx = 0f
    private var glyph = false

    var accent: Int = Color.WHITE
        set(v) { field = v; invalidate() }

    var fraction = -1f
        set(v) { if (v != field) { field = v; invalidate() } }

    /** Image area = the circle inside the ring and its gap; line glyphs get extra padding and a faint accent disc. */
    fun style(a: IslandActivity, accentColor: Int, sizeDp: Int) {
        val ctx = context
        ringPx = ctx.dp(if (sizeDp >= 40) 2f else 1.5f)
        gapPx = ctx.dp(if (sizeDp >= 40) 3f else 2f)
        accent = accentColor
        glyph = a.isGlyph
        background = null
        val inner = (ringPx + gapPx).toInt()
        val extra = if (glyph) ((ctx.dpi(sizeDp) - 2 * inner) * 0.2f).toInt() else 0
        setPadding(inner + extra, inner + extra, inner + extra, inner + extra)
        scaleType = if (glyph) ScaleType.FIT_CENTER else ScaleType.CENTER_CROP
        invalidate()
    }

    /** Draws the ring on from the top, clockwise. */
    fun sweepIn() {
        sweep?.cancel()
        sweep = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 560
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { drawn = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() { sweep?.cancel(); drawn = 1f; super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f; val cy = h / 2f
        val r = minOf(w, h) / 2f
        val inner = r - ringPx - gapPx
        c.save()
        clip.reset(); clip.addCircle(cx, cy, inner, Path.Direction.CW)
        c.clipPath(clip)
        if (glyph) { fillPaint.color = tint(accent, 44); c.drawCircle(cx, cy, inner, fillPaint) }
        super.onDraw(c)
        c.restore()

        val rr = r - ringPx / 2f
        rect.set(cx - rr, cy - rr, cx + rr, cy + rr)
        arcPaint.strokeWidth = ringPx; trackPaint.strokeWidth = ringPx
        if (fraction < 0f) {
            arcPaint.color = tint(accent, 215)
            if (drawn >= 1f) c.drawCircle(cx, cy, rr, arcPaint) else c.drawArc(rect, -90f, 360f * drawn, false, arcPaint)
        } else {
            c.drawCircle(cx, cy, rr, trackPaint)
            arcPaint.color = accent
            val sweepDeg = 360f * fraction.coerceIn(0f, 1f) * drawn
            if (sweepDeg > 0.5f) c.drawArc(rect, -90f, sweepDeg, false, arcPaint)
        }
    }
}

/** What the icon ring should show for [a]: the volume level, the progress if there is one, otherwise a plain ring. */
fun ringFractionOf(a: IslandActivity): Float {
    val v = a.volume
    return when {
        a.kind == Kind.VOLUME && v != null -> if (v.muted) 0f else v.percent / 100f
        a.progress >= 0f -> a.progress.coerceIn(0f, 1f)
        else -> -1f
    }
}
