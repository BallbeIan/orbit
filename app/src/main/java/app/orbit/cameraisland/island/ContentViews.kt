package app.orbit.cameraisland.island

import app.orbit.cameraisland.tr
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import kotlin.math.abs
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.max

internal fun iconOf(a: IslandActivity): Drawable =
    a.icon?.invoke() ?: ColorDrawable(Color.DKGRAY)

/** Small 6dp coloured dots (privacy / recording indicators) drawn inside the collapsed pill. */
class DotsView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var colors: List<Int> = emptyList()
        set(v) { field = v; requestLayout(); invalidate() }

    override fun onMeasure(w: Int, h: Int) {
        val d = context.dpi(7)
        setMeasuredDimension(if (colors.isEmpty()) 0 else colors.size * d + (colors.size - 1) * context.dpi(3), d)
    }

    override fun onDraw(c: Canvas) {
        val d = context.dp(7f)
        colors.forEachIndexed { i, col ->
            paint.color = col
            c.drawCircle(d / 2 + i * (d + context.dp(3f)), height / 2f, d / 2, paint)
        }
    }
}

/** Tallest the scrollable message list in the expanded view gets (dp). */
private const val HISTORY_MAX_DP = 168

/** The small pill: [icon] ........ [trailing]. */
class CollapsedView(ctx: Context) : LinearLayout(ctx) {
    val lead = RingIconView(ctx)
    val wave = WaveView(ctx)
    val ring = RingView(ctx)
    val timer = TextView(ctx)
    val label = TextView(ctx)
    val dot = View(ctx)
    val dots = DotsView(ctx)
    private val trailingHost = FrameLayout(ctx)
    private var timerSpec: Trailing.Timer? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(lead, LayoutParams(ctx.dpi(ICON_DP), ctx.dpi(ICON_DP)))
        addView(View(ctx), LayoutParams(0, 1, 1f))
        Type.number(timer, 14f)
        Type.title(label, 13f)
        label.maxWidth = ctx.dpi(64)
        dot.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        trailingHost.addView(wave, FrameLayout.LayoutParams(ctx.dpi(20), ctx.dpi(14), Gravity.CENTER))
        trailingHost.addView(ring, FrameLayout.LayoutParams(ctx.dpi(20), ctx.dpi(20), Gravity.CENTER))
        trailingHost.addView(timer, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        trailingHost.addView(label, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        trailingHost.addView(dot, FrameLayout.LayoutParams(ctx.dpi(10), ctx.dpi(10), Gravity.CENTER))
        addView(dots, LayoutParams(-2, -2).apply { marginEnd = ctx.dpi(6) })
        addView(trailingHost, LayoutParams(-2, -2))
    }

    /**
     * The icon circle sits the same distance from the left end as from the top and bottom, so it is concentric with the
     * rounded end of the pill (the pill's height can be changed in settings, so this is not a fixed number).
     */
    fun setPillHeight(h: Int) {
        val inset = ((h - context.dpi(ICON_DP)) / 2).coerceAtLeast(0)
        if (paddingLeft != inset) setPadding(inset, 0, paddingRight, 0)
    }

    fun bind(a: IslandActivity, accent: Int, indicatorDots: List<Int>) {
        // album art, app icon or line glyph in a circle, wrapped in the accent ring
        lead.style(a, accent, ICON_DP)
        lead.fraction = ringFractionOf(a)
        lead.setImageDrawable(iconOf(a))
        lead.visibility = if (a.type == ActivityType.IDLE) INVISIBLE else VISIBLE
        bindTrailing(a, accent, indicatorDots)
    }

    /** Only the right-hand side (no icon load): enough to measure how wide the pill needs to be. */
    fun bindTrailing(a: IslandActivity, accent: Int, indicatorDots: List<Int>) {
        for (v in listOf<View>(wave, ring, timer, label, dot)) v.visibility = GONE
        timerSpec = null
        when (val t = a.trailing) {
            Trailing.None -> {}
            Trailing.Wave -> { wave.visibility = VISIBLE; wave.barColor = accent; wave.playing = a.media?.playing == true }
            is Trailing.Timer -> { timer.visibility = VISIBLE; timerSpec = t; timer.text = timerText(t) }
            is Trailing.Ring -> { ring.visibility = VISIBLE; ring.color = accent; ring.fraction = t.fraction }
            is Trailing.Label -> { label.visibility = VISIBLE; label.text = t.text }
            is Trailing.Dot -> {
                dot.visibility = VISIBLE
                (dot.background as GradientDrawable).setColor(t.color)
            }
        }
        dots.colors = indicatorDots
    }

    val hasTimer get() = timerSpec != null
    fun tick() { timerSpec?.let { timer.text = timerText(it) } }

    /** Natural width of everything right of the centre, so the pill can keep the camera cutout clear. */
    fun trailingWidthPx(): Int {
        val spec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        trailingHost.measure(spec, spec)
        var w = trailingHost.measuredWidth
        if (dots.colors.isNotEmpty()) { dots.measure(spec, spec); w += dots.measuredWidth + context.dpi(6) }
        return w
    }
}

/**
 * Banner (alerts, peeks, volume). One layout for all of them, built around the camera:
 *   (icon)  [camera]  main line
 *   details underneath
 * The icon is a ring-wrapped circle in the top-left corner, the same distance from the left and top edges as in the
 * collapsed pill (so it lines up with the camera and nests into the rounded corner). The main line (sender, alert name,
 * volume number) sits just right of the camera; the details go below, clear of the camera.
 * Volume is only the strip: the ring around the icon is the level, and dragging sideways across the island changes it.
 */
class BannerView(ctx: Context) : LinearLayout(ctx) {
    private val top = LinearLayout(ctx)
    private val topLeft = FrameLayout(ctx)
    private val topGap = View(ctx)
    private val topRight = FrameLayout(ctx)
    private val below = FrameLayout(ctx)
    val icon = RingIconView(ctx)
    private val title = TextView(ctx)
    private val sub = TextView(ctx)
    private val value = TextView(ctx)
    private var volume: VolumeInfo? = null
    private var camHalf = 0
    private var camH = 0
    private var pillH = 0
    private var isVol = false
    private var pct = 0
    private var downX = 0f
    private var startPct = 0
    private val icon2 = RingIconView(ctx)
    private val card = LinearLayout(ctx).apply { orientation = VERTICAL }
    private var pillW = 0
    private var cardNow = false
    /** Set by the real island: alerts and notifications drop as a camera pill plus a separate card of rows (the settings preview keeps the plain banner). */
    var cardStyle = false

    /** Width of the collapsed pill, which the top pill of a drop keeps. */
    fun setPillWidth(w: Int) { if (w != pillW) { pillW = w; requestLayout() } }

    init {
        orientation = VERTICAL
        setPadding(0, 0, 0, ctx.dpi(10))
        top.orientation = HORIZONTAL
        top.addView(topLeft, LayoutParams(0, -1, 1f))
        top.addView(topGap, LayoutParams(ctx.dpi(28), 1))
        top.addView(topRight, LayoutParams(0, -1, 1f))
        addView(top, LayoutParams(-1, ctx.dpi(30)))
        addView(below, LayoutParams(-1, -2).apply { marginStart = ctx.dpi(18); marginEnd = ctx.dpi(18) })

        topLeft.addView(icon, FrameLayout.LayoutParams(ctx.dpi(ICON_DP), ctx.dpi(ICON_DP), Gravity.START or Gravity.TOP))

        Type.title(title, 15f)
        title.isSingleLine = true
        title.ellipsize = TextUtils.TruncateAt.END
        // both fill a pill-height strip and centre their text in it, so they share the icon's centre line
        title.gravity = Gravity.CENTER_VERTICAL
        topRight.addView(title, FrameLayout.LayoutParams(-2, ctx.dpi(36), Gravity.START or Gravity.TOP))
        Type.number(value, 15f)
        value.gravity = Gravity.CENTER_VERTICAL
        // the number mirrors the icon: it ends the same 12dp from the right end as the pill's label and timer do
        topRight.addView(value, FrameLayout.LayoutParams(-2, ctx.dpi(36), Gravity.END or Gravity.TOP).apply { marginEnd = ctx.dpi(12) })

        Type.body(sub)
        sub.maxLines = 2
        sub.ellipsize = TextUtils.TruncateAt.END
        below.addView(sub, FrameLayout.LayoutParams(-1, -2).apply { topMargin = ctx.dpi(2) })
        topRight.addView(icon2, FrameLayout.LayoutParams(ctx.dpi(ICON_DP), ctx.dpi(ICON_DP), Gravity.END or Gravity.TOP))
        icon2.visibility = GONE
        addView(card, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(8); marginStart = ctx.dpi(6); marginEnd = ctx.dpi(6) })
        card.visibility = GONE
    }

    private fun minTopPill(): Int {
        val ph = if (pillH > 0) pillH else context.dpi(36)
        return gapPx() + 2 * (((ph - context.dpi(ICON_DP)) / 2).coerceAtLeast(0) + context.dpi(ICON_DP) + context.dpi(8))
    }

    private fun tile(o: IslandActivity): ImageView = ImageView(context).apply {
        setImageDrawable(iconOf(o))
        if (o.isGlyph) {
            scaleType = ImageView.ScaleType.FIT_CENTER
            val p = context.dpi(9); setPadding(p, p, p, p)
            background = glassShape(context, Color.argb(30, 170, 215, 240), 12f)
        } else { scaleType = ImageView.ScaleType.CENTER_CROP; roundClip(this, context.dp(12f)) }
    }

    private fun cardRow(o: IslandActivity): View {
        val ctx = context
        val row = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(ctx.dpi(12), ctx.dpi(10), ctx.dpi(12), ctx.dpi(10)) }
        row.addView(tile(o), LayoutParams(ctx.dpi(40), ctx.dpi(40)))
        val t = LinearLayout(ctx).apply { orientation = VERTICAL }
        t.addView(TextView(ctx).apply { Type.title(this, 16f); text = o.title; isSingleLine = true; ellipsize = TextUtils.TruncateAt.END })
        if (o.subtitle.isNotEmpty()) t.addView(TextView(ctx).apply { Type.body(this, 13f); text = o.subtitle; maxLines = 2; ellipsize = TextUtils.TruncateAt.END })
        row.addView(t, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12); marginEnd = ctx.dpi(8) })
        row.addView(ImageView(ctx).apply { setImageDrawable(IconDrawable(Icon.CHEVRON, WHITE_70)) }, LayoutParams(ctx.dpi(20), ctx.dpi(20)))
        return row
    }

    private fun bindCard(a: IslandActivity, accent: Int) {
        card.removeAllViews()
        val extras = if (a.type == ActivityType.ALERT) IslandController.others { it.type == ActivityType.ALERT && it.isTransient }.take(2) else emptyList()
        card.addView(cardRow(a))
        for (o in extras) {
            card.addView(View(context).apply { setBackgroundColor(Color.argb(28, 170, 225, 245)) }, LayoutParams(-1, 1).apply { marginStart = context.dpi(12); marginEnd = context.dpi(12) })
            card.addView(cardRow(o))
        }
        card.background = glassShape(context, Color.argb(232, 12, 24, 36), 24f)
        val first = extras.firstOrNull()
        if (first != null) { icon2.style(first, ICE, ICON_DP); icon2.fraction = -1f; icon2.setImageDrawable(iconOf(first)); icon2.visibility = VISIBLE }
        else icon2.visibility = GONE
        (icon2.layoutParams as FrameLayout.LayoutParams).also {
            val inset = (((if (pillH > 0) pillH else context.dpi(36)) - context.dpi(ICON_DP)) / 2).coerceAtLeast(0)
            it.marginEnd = inset; it.topMargin = inset
        }
    }

    private fun gapPx() = if (camHalf > 0) camHalf * 2 + context.dpi(12) else context.dpi(28)

    private fun applyTop() {
        val topLp = top.layoutParams as LayoutParams
        val wantW = if (cardNow) maxOf(pillW, minTopPill()) else -1
        if (topLp.width != wantW || (cardNow && topLp.gravity != Gravity.CENTER_HORIZONTAL)) {
            topLp.width = wantW; topLp.gravity = if (cardNow) Gravity.CENTER_HORIZONTAL else Gravity.NO_GRAVITY
            top.layoutParams = topLp
        }
        top.background = if (cardNow) glassShape(context, Color.argb(245, 9, 18, 28), 100f) else null
        val ph = if (pillH > 0) pillH else context.dpi(36)
        val h = ph                       // the strip is exactly the collapsed pill's height, whatever the camera
        val g = gapPx()
        val inset = ((ph - context.dpi(ICON_DP)) / 2).coerceAtLeast(0)
        val lp = top.layoutParams as LayoutParams
        if (lp.height != h || topGap.layoutParams.width != g) {
            lp.height = h; topGap.layoutParams = LayoutParams(g, 1); top.layoutParams = lp; requestLayout()
        }
        (icon.layoutParams as FrameLayout.LayoutParams).also { it.marginStart = inset; it.topMargin = inset }
        for (t in listOf(title, value)) (t.layoutParams as FrameLayout.LayoutParams).height = ph
        // details start below the camera even when it reaches lower than the pill
        (sub.layoutParams as FrameLayout.LayoutParams).topMargin = maxOf(0, camH - ph) + context.dpi(2)
        sub.requestLayout(); title.requestLayout(); value.requestLayout()
    }

    /** [inset] = space down to below the camera; [pillHeight] = the collapsed pill's height, the icon's reference. */
    fun setCamera(half: Int, inset: Int, pillHeight: Int = 0) {
        camHalf = half
        camH = maxOf(inset - context.dpi(6), context.dpi(12))
        pillH = pillHeight
        applyTop()
    }

    /** Natural width: the camera gap plus room for the icon / the main line on each side, or the message, if wider. */
    override fun onMeasure(w: Int, h: Int) {
        if (MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED) {
            val ph = if (pillH > 0) pillH else context.dpi(36)
            val main = if (isVol) value.paint.measureText(value.text.toString()).toInt() + context.dpi(12 + 8)
                       else title.paint.measureText(title.text.toString()).toInt() + context.dpi(6)
            val side = maxOf(((ph - context.dpi(ICON_DP)) / 2).coerceAtLeast(0) + context.dpi(ICON_DP) + context.dpi(8),
                main).coerceAtMost(context.dpi(170))
            val strip = gapPx() + 2 * side
            val msg = if (sub.visibility == VISIBLE) minOf(sub.paint.measureText(sub.text.toString()).toInt() + context.dpi(6), context.dpi(230)) else 0
            var want = maxOf(strip, msg + context.dpi(36))
            if (cardNow) {
                val t = maxOf(title.paint.measureText(title.text.toString()), minOf(sub.paint.measureText(sub.text.toString()), context.dp(210f))).toInt()
                want = maxOf(minTopPill(), pillW, (t + context.dpi(12 + 40 + 12 + 8 + 20 + 12 + 12)).coerceIn(context.dpi(270), context.dpi(340)))
            }
            super.onMeasure(MeasureSpec.makeMeasureSpec(want, MeasureSpec.EXACTLY), h)
        } else super.onMeasure(w, h)
    }

    /** Volume only: drag sideways anywhere on the island. A full island width is the whole 0-100% range. */
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!isVol) return super.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; startPct = pct; moved = false
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val range = (width * 0.9f).coerceAtLeast(1f)
                val p = (Math.round((startPct + (e.x - downX) / range * 100f) / 5f) * 5).coerceIn(0, 100)
                if (abs(e.x - downX) > context.dp(8f)) moved = true
                if (p != pct) {
                    pct = p
                    volume?.setPercent(p)
                    value.text = "$p%"
                    icon.fraction = p / 100f
                    IslandController.touchTransient()
                }
            }
            MotionEvent.ACTION_UP -> if (!moved) onTap?.invoke()
        }
        return true
    }

    /** A tap (no drag) on the volume banner opens the full volume panel. */
    var onTap: (() -> Unit)? = null
    private var moved = false

    fun bind(a: IslandActivity, accent: Int) {
        val v = a.volume
        isVol = a.kind == Kind.VOLUME && v != null
        volume = v
        cardNow = cardStyle && !isVol && (a.type == ActivityType.ALERT || a.type == ActivityType.NOTIFICATION)
        icon.style(a, accent, ICON_DP)
        icon.fraction = ringFractionOf(a)
        icon.setImageDrawable(iconOf(a))
        title.text = a.title
        sub.text = a.subtitle
        applyTop()
        if (isVol && v != null) {
            pct = v.percent
            title.visibility = GONE
            sub.visibility = GONE
            below.visibility = GONE
            value.visibility = VISIBLE
            value.text = if (v.muted) tr("Muted") else "${v.percent}%"
            setPadding(0, 0, 0, 0)
        } else {
            title.visibility = VISIBLE
            value.visibility = GONE
            below.visibility = VISIBLE
            sub.visibility = if (a.subtitle.isEmpty()) GONE else VISIBLE
            setPadding(0, 0, 0, context.dpi(10))
        }
        if (cardNow) {
            title.visibility = GONE; value.visibility = GONE; below.visibility = GONE
            card.visibility = VISIBLE
            bindCard(a, accent)
            setPadding(0, 0, 0, context.dpi(6))
        } else { card.visibility = GONE; icon2.visibility = GONE }
    }
}

/**
 * Expanded player. Art-forward: a large rounded cover whose colour also tints the island, title / artist beside it,
 * a thin progress bar with elapsed and remaining time underneath, and bare transport glyphs with a soft disc on play.
 */
class MediaExpandedView(ctx: Context) : LinearLayout(ctx) {
    val header = LinearLayout(ctx)
    private val art = RingIconView(ctx)
    private val title = TextView(ctx)
    private val artist = TextView(ctx)
    private val wave = WaveView(ctx)
    private val elapsed = TextView(ctx)
    private val remaining = TextView(ctx)
    private val seek = SeekBar(ctx)
    private val progressBox = LinearLayout(ctx)
    private val prev = ImageButton(ctx)
    private val play = ImageButton(ctx)
    private val next = ImageButton(ctx)
    private val callCard = LinearLayout(ctx)
    private val callName = TextView(ctx)
    private val callTime = TextView(ctx)
    private val callMute = ImageButton(ctx)
    private val callEnd = ImageButton(ctx)
    private var callTimer: Trailing.Timer? = null
    private var info: MediaInfo? = null
    private var dragging = false
    private var shownPlaying: Boolean? = null
    private var accentNow = Color.WHITE

    init {
        orientation = VERTICAL
        setPadding(ctx.dpi(20), ctx.dpi(16), ctx.dpi(20), ctx.dpi(10))
        header.orientation = HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(art, LayoutParams(ctx.dpi(72), ctx.dpi(72)))
        val texts = LinearLayout(ctx).apply { orientation = VERTICAL }
        Type.title(title, 18f)
        title.ellipsize = TextUtils.TruncateAt.MARQUEE
        title.marqueeRepeatLimit = -1
        title.isSelected = true
        Type.body(artist, 15f)
        texts.addView(title); texts.addView(artist, LayoutParams(-2, -2).apply { topMargin = ctx.dpi(2) })
        header.addView(texts, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(14); marginEnd = ctx.dpi(10) })
        header.addView(wave, LayoutParams(ctx.dpi(26), ctx.dpi(20)))
        addView(header)

        progressBox.orientation = VERTICAL
        Type.caption(elapsed); Type.caption(remaining)
        slimBar(ctx, seek, 5f, 12f)
        seek.max = 1000
        seek.progressBackgroundTintList = ColorStateList.valueOf(Color.argb(56, 255, 255, 255))
        seek.thumbTintList = ColorStateList.valueOf(ICE)
        seek.setPadding(ctx.dpi(6), ctx.dpi(10), ctx.dpi(6), ctx.dpi(4))
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val m = info ?: return
                if (fromUser) { elapsed.text = fmtClock(m.duration * p / 1000); remaining.text = "-" + fmtClock(m.duration - m.duration * p / 1000) }
            }
            override fun onStartTrackingTouch(s: SeekBar?) { dragging = true }
            override fun onStopTrackingTouch(s: SeekBar?) {
                dragging = false
                val m = info ?: return
                IslandController.seekMedia(m.duration * (s?.progress ?: 0) / 1000)
            }
        })
        progressBox.addView(seek, LayoutParams(-1, -2))
        val times = LinearLayout(ctx).apply { orientation = HORIZONTAL; setPadding(ctx.dpi(6), 0, ctx.dpi(6), 0) }
        times.addView(elapsed, LayoutParams(0, -2, 1f))
        times.addView(remaining)
        progressBox.addView(times, LayoutParams(-1, -2).apply { topMargin = -ctx.dpi(2) })
        addView(progressBox, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(12) })

        val controls = LinearLayout(ctx).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER }
        prev.setImageDrawable(IconDrawable(Icon.PREVIOUS, Color.WHITE))
        next.setImageDrawable(IconDrawable(Icon.NEXT, Color.WHITE))
        play.setImageDrawable(IconDrawable(Icon.PLAY, SMOKE))
        controls.addView(prev, control(prev, 56, 0.22f, disc = false) { IslandController.mediaPrevious() })
        controls.addView(play, control(play, 68, 0.2f, disc = true) { IslandController.mediaPlayPause() })
        controls.addView(next, control(next, 56, 0.22f, disc = false) { IslandController.mediaNext() })
        addView(controls, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(4) })

        // a call in progress rides along under the player as a slim card
        callCard.gravity = Gravity.CENTER_VERTICAL
        callCard.background = glassShape(ctx, Color.argb(22, 170, 215, 240), 22f)
        callCard.setPadding(ctx.dpi(12), ctx.dpi(8), ctx.dpi(10), ctx.dpi(8))
        callCard.addView(ImageView(ctx).apply {
            setImageDrawable(IconDrawable(Icon.CALL, ICE)); val p = ctx.dpi(9); setPadding(p, p, p, p)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.argb(30, 170, 215, 240)) }
        }, LayoutParams(ctx.dpi(40), ctx.dpi(40)))
        val ct = LinearLayout(ctx).apply { orientation = VERTICAL }
        Type.title(callName, 16f); Type.body(callTime, 13f); callName.maxLines = 1
        ct.addView(callName); ct.addView(callTime)
        callCard.addView(ct, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12) })
        callMute.setImageDrawable(IconDrawable(Icon.MUTE, BONE)); callMute.setPadding(ctx.dpi(10), ctx.dpi(10), ctx.dpi(10), ctx.dpi(10))
        callMute.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.argb(30, 170, 215, 240)) }
        callEnd.setImageDrawable(IconDrawable(Icon.HANGUP, BONE)); callEnd.setPadding(ctx.dpi(10), ctx.dpi(10), ctx.dpi(10), ctx.dpi(10))
        callEnd.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(RED) }
        callCard.addView(callMute, LayoutParams(ctx.dpi(40), ctx.dpi(40)).apply { marginEnd = ctx.dpi(8) })
        callCard.addView(callEnd, LayoutParams(ctx.dpi(40), ctx.dpi(40)))
        callCard.visibility = GONE
        addView(callCard, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(10) })
    }

    private fun bindCall() {
        val c = IslandController.others { it.type == ActivityType.CALL && it.priority < 200 }.firstOrNull()
        if (c == null) { callCard.visibility = GONE; callTimer = null; return }
        callCard.visibility = VISIBLE
        callName.text = c.title
        callTimer = c.trailing as? Trailing.Timer
        callTime.text = callTimer?.let { timerText(it) } ?: c.subtitle
        val mute = c.buttons.firstOrNull { it.label.toString().contains("mute", true) }
        callMute.visibility = if (mute == null) GONE else VISIBLE
        callMute.setOnClickListener { mute?.run?.invoke() }
        val end = c.buttons.firstOrNull { it.color == RED }
        callEnd.visibility = if (end == null) GONE else VISIBLE
        callEnd.setOnClickListener { end?.run?.invoke() }
    }

    fun setTopInset(px: Int) = setPadding(context.dpi(20), context.dpi(16) + px, context.dpi(20), context.dpi(10))

    private fun control(b: ImageButton, sizeDp: Int, padFrac: Float, disc: Boolean, onClick: () -> Unit): LayoutParams {
        val face = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (disc) ICE else Color.argb(24, 170, 215, 240))
        }
        // round mask, or the press highlight flashes as a square
        val mask = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        b.background = RippleDrawable(ColorStateList.valueOf(Color.argb(60, 255, 255, 255)), face, mask)
        b.scaleType = ImageView.ScaleType.FIT_CENTER
        val pad = context.dpi((sizeDp * padFrac).toInt())
        b.setPadding(pad, pad, pad, pad)
        b.setOnClickListener { onClick() }
        return LayoutParams(context.dpi(sizeDp), context.dpi(sizeDp)).apply {
            marginStart = context.dpi(12); marginEnd = context.dpi(12)
        }
    }

    fun bind(a: IslandActivity, accent: Int) {
        val m = a.media ?: return
        info = m
        accentNow = accent
        bindCall()
        art.style(a, accent, 72)
        art.setImageDrawable(iconOf(a))
        wave.barColor = accent
        wave.playing = m.playing
        seek.progressTintList = ColorStateList.valueOf(ICE)
        if (title.text.toString() != m.title) title.text = m.title
        artist.text = m.artist
        artist.visibility = if (m.artist.isEmpty()) GONE else VISIBLE
        if (shownPlaying != m.playing) {
            shownPlaying = m.playing
            play.setImageDrawable(IconDrawable(if (m.playing) Icon.PAUSE else Icon.PLAY, SMOKE))
        }
        val a2 = if (m.live) 1f else 0.35f
        prev.alpha = a2; next.alpha = a2
        prev.isEnabled = m.live; next.isEnabled = m.live
        seek.isEnabled = m.live && m.canSeek
        tick()
    }

    fun tick() {
        callTimer?.let { callTime.text = timerText(it) }
        val m = info ?: return
        if (m.duration <= 0) { progressBox.visibility = INVISIBLE; art.fraction = -1f; return }
        progressBox.visibility = VISIBLE
        if (dragging) return
        val pos = m.currentPosition()
        art.fraction = (pos.toFloat() / m.duration).coerceIn(0f, 1f)   // the ring around the cover is the track position
        seek.progress = ((pos * 1000) / m.duration).toInt()
        elapsed.text = fmtClock(pos)
        remaining.text = "-" + fmtClock(m.duration - pos)
    }
}

/**
 * Expanded view for everything else: header row with the app, details, a big timer / ring when there is one, a thin
 * progress bar, capsule buttons tinted with the accent (solid for call actions), and a glass reply field.
 */
class GenericExpandedView(ctx: Context, private val onWantKeyboard: () -> Unit, private val onDoneTyping: () -> Unit) : LinearLayout(ctx) {
    val header = LinearLayout(ctx)
    private val spacer = View(ctx)
    private val icon = RingIconView(ctx)
    private val title = TextView(ctx)
    private val sub = TextView(ctx)
    private val timer = TextView(ctx)
    private val ring = RingView(ctx)
    private val label = TextView(ctx)
    private val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal)
    /** The chat's messages, scrollable, newest at the bottom (header then shows only the title). */
    private val historyList = LinearLayout(ctx).apply { orientation = VERTICAL }
    private val historyScroll = object : android.widget.ScrollView(ctx) {
        override fun onMeasure(w: Int, h: Int) =
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(ctx.dpi(HISTORY_MAX_DP), MeasureSpec.AT_MOST))
    }.apply { isVerticalScrollBarEnabled = true; isVerticalFadingEdgeEnabled = true; setFadingEdgeLength(ctx.dpi(18)) }
    private val buttons = LinearLayout(ctx)
    private val extras = LinearLayout(ctx).apply { orientation = VERTICAL }
    private val replyRow = LinearLayout(ctx)
    private val replyField = EditText(ctx)
    private val replySend = ImageButton(ctx)
    private var timerSpec: Trailing.Timer? = null
    private var reply: ReplyAction? = null
    private var accentNow = Color.WHITE

    init {
        orientation = VERTICAL
        setPadding(ctx.dpi(18), 0, ctx.dpi(18), ctx.dpi(16))
        addView(spacer, LayoutParams(-1, ctx.dpi(30)))
        header.orientation = HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.isClickable = true
        // icon and text together in one row below the camera, the live value (timer / ring / label) on the right
        header.addView(icon, LayoutParams(ctx.dpi(44), ctx.dpi(44)))
        val texts = LinearLayout(ctx).apply { orientation = VERTICAL }
        Type.title(title, 17f)
        Type.body(sub, 15f)
        sub.isSingleLine = false
        sub.maxLines = 3
        sub.ellipsize = TextUtils.TruncateAt.END
        texts.addView(title)
        texts.addView(sub, LayoutParams(-2, -2).apply { topMargin = ctx.dpi(1) })
        header.addView(texts, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12); marginEnd = ctx.dpi(8) })
        Type.number(timer, 30f)
        Type.title(label, 15f)
        label.maxWidth = ctx.dpi(100)
        header.addView(timer); header.addView(label)
        header.addView(ring, LayoutParams(ctx.dpi(36), ctx.dpi(36)))
        addView(header, LayoutParams(-1, -2))
        addView(extras, LayoutParams(-1, -2))

        historyScroll.addView(historyList, android.widget.FrameLayout.LayoutParams(-1, -2))
        addView(historyScroll, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(10) })

        bar.max = 1000
        slimBar(ctx, bar, 3f)
        bar.progressBackgroundTintList = ColorStateList.valueOf(Color.argb(44, 170, 225, 245))
        addView(bar, LayoutParams(-1, ctx.dpi(4)).apply { topMargin = ctx.dpi(14) })

        buttons.orientation = HORIZONTAL
        buttons.gravity = Gravity.CENTER
        addView(buttons, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(14) })

        replyRow.orientation = HORIZONTAL
        replyRow.gravity = Gravity.CENTER_VERTICAL
        replyField.setTextColor(Color.WHITE)
        replyField.setHintTextColor(WHITE_50)
        replyField.textSize = 15f
        replyField.isSingleLine = true
        replyField.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        replyField.imeOptions = EditorInfo.IME_ACTION_SEND
        replyField.setPadding(ctx.dpi(16), 0, ctx.dpi(16), 0)
        replyField.background = glassShape(ctx, Color.argb(26, 170, 215, 240))
        // Overlay windows are not focusable by default; ask for focus the moment the field is touched.
        replyField.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) onWantKeyboard()
            false
        }
        replyField.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_SEND) { sendReply(); true } else false }
        replySend.setImageDrawable(IconDrawable(Icon.SEND, SMOKE))
        replySend.scaleType = ImageView.ScaleType.FIT_CENTER
        replySend.setPadding(ctx.dpi(10), ctx.dpi(10), ctx.dpi(10), ctx.dpi(10))
        replySend.setOnClickListener { sendReply() }
        replyRow.addView(replyField, LayoutParams(0, ctx.dpi(44), 1f))
        replyRow.addView(replySend, LayoutParams(ctx.dpi(44), ctx.dpi(44)).apply { marginStart = ctx.dpi(8) })
        addView(replyRow, LayoutParams(-1, -2).apply { topMargin = ctx.dpi(12) })
    }

    fun setCamera(@Suppress("UNUSED_PARAMETER") half: Int, inset: Int) {
        val h = maxOf(inset - context.dpi(6), context.dpi(12))
        if ((spacer.layoutParams as LayoutParams).height != h) { spacer.layoutParams = LayoutParams(-1, h); requestLayout() }
    }

    private fun bindHistory(lines: List<CharSequence>) {
        historyScroll.visibility = if (lines.isEmpty()) GONE else VISIBLE
        historyList.removeAllViews()
        lines.forEachIndexed { i, line ->
            historyList.addView(TextView(context).apply {
                // older messages a little dimmer, the newest one in full white
                Type.body(this, 15f)
                if (i == lines.lastIndex) setTextColor(Color.WHITE)
                text = line
            }, LayoutParams(-1, -2).apply { if (i > 0) topMargin = context.dpi(6) })
        }
        // open at the newest message; older ones are above
        historyScroll.post { historyScroll.scrollTo(0, historyList.height) }
    }

    private fun sendReply() {
        val text = replyField.text.toString().trim()
        if (text.isEmpty()) return
        reply?.send?.invoke(text)
        replyField.setText("")
        context.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(replyField.windowToken, 0)
        onDoneTyping()
    }

    fun bind(a: IslandActivity, accent: Int) {
        accentNow = accent
        icon.style(a, accent, 44)
        icon.fraction = ringFractionOf(a)
        icon.setImageDrawable(iconOf(a))
        title.text = a.title
        sub.text = a.subtitle
        val chat = a.history.isNotEmpty()
        sub.visibility = if (a.subtitle.isEmpty() || chat) GONE else VISIBLE
        bindHistory(a.history)
        header.setOnClickListener { IslandController.open(a) }
        for (v in listOf<View>(timer, ring, label)) v.visibility = GONE
        timerSpec = null
        when (val t = a.trailing) {
            is Trailing.Timer -> { timer.visibility = VISIBLE; timerSpec = t; timer.text = timerText(t) }
            is Trailing.Ring -> { ring.visibility = VISIBLE; ring.color = accent; ring.fraction = t.fraction }
            is Trailing.Label -> { label.visibility = VISIBLE; label.text = t.text }
            else -> {}
        }
        if (a.progress >= 0f) {
            bar.visibility = VISIBLE
            bar.progress = (a.progress * 1000).toInt()
            bar.progressTintList = ColorStateList.valueOf(ICE)
        } else bar.visibility = GONE

        bindExtras(a)
        buttons.removeAllViews()
        buttons.visibility = if (a.buttons.isEmpty()) GONE else VISIBLE
        if (a.type == ActivityType.CALL && a.priority < 200 && a.buttons.isNotEmpty()) { bindCallControls(a); return bindTail(a) }
        buttons.orientation = HORIZONTAL
        // many buttons, or long labels such as "Headphones" / a Bluetooth name: use the compact style so nothing is cut
        val compact = a.buttons.size > 3 || a.buttons.any { it.label.length > 9 }
        a.buttons.forEachIndexed { i, b ->
            buttons.addView(makeButton(b, compact), LayoutParams(0, context.dpi(if (compact) 40 else 46), 1f).apply {
                if (i > 0) marginStart = context.dpi(8)
            })
        }
        bindTail(a)
    }

    private fun bindTail(a: IslandActivity) {
        reply = a.reply
        replyRow.visibility = if (a.reply == null) GONE else VISIBLE
        replyField.hint = a.reply?.hint ?: ""
        replySend.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ICE) }
    }

    /** Other alerts that fired at the same time (Bluetooth and Wi-Fi, say) as extra rows in the same card, like a notification drop. */
    private fun bindExtras(a: IslandActivity) {
        extras.removeAllViews()
        if (a.type != ActivityType.ALERT) return
        val ctx = context
        for (o in IslandController.others { it.type == ActivityType.ALERT && it.isTransient }.take(3)) {
            extras.addView(View(ctx).apply { setBackgroundColor(Color.argb(28, 170, 225, 245)) }, LayoutParams(-1, 1).apply { topMargin = ctx.dpi(10) })
            val row = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, ctx.dpi(10), 0, 0); isClickable = true; setOnClickListener { IslandController.open(o) } }
            row.addView(ImageView(ctx).apply {
                setImageDrawable(o.icon?.invoke()); scaleType = ImageView.ScaleType.FIT_CENTER
                val p = ctx.dpi(9); setPadding(p, p, p, p)
                background = glassShape(ctx, Color.argb(30, 170, 215, 240), 12f)
            }, LayoutParams(ctx.dpi(40), ctx.dpi(40)))
            val t = LinearLayout(ctx).apply { orientation = VERTICAL }
            t.addView(TextView(ctx).apply { Type.title(this, 16f); text = o.title; maxLines = 1 })
            if (o.subtitle.isNotEmpty()) t.addView(TextView(ctx).apply { Type.body(this, 13f); text = o.subtitle; maxLines = 1 })
            row.addView(t, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12) })
            row.addView(ImageView(ctx).apply { setImageDrawable(IconDrawable(Icon.CHEVRON, WHITE_70)) }, LayoutParams(ctx.dpi(20), ctx.dpi(20)))
            extras.addView(row, LayoutParams(-1, -2))
        }
    }

    /** In-call controls: round glass buttons with a label under each, and the red hang-up bar across the bottom. */
    private fun bindCallControls(a: IslandActivity) {
        val ctx = context
        buttons.orientation = VERTICAL
        buttons.gravity = Gravity.CENTER_HORIZONTAL
        val row = LinearLayout(ctx).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER }
        val neutral = a.buttons.filter { it.color != RED }
        val hang = a.buttons.firstOrNull { it.color == RED }
        for (b in neutral) {
            val on = b.color != 0
            val l = b.label.toString()
            val ic = when {
                l.contains("mute", true) -> Icon.MUTE
                l.contains("bluetooth", true) -> Icon.BLUETOOTH
                l.contains("headphone", true) -> Icon.HEADPHONES
                l.contains("back", true) -> Icon.CHEVRON
                l.contains("speaker", true) || l.contains("earpiece", true) -> Icon.VOLUME
                else -> Icon.MORE
            }
            val cell = LinearLayout(ctx).apply { orientation = VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; isClickable = true; setOnClickListener { b.run() } }
            cell.addView(ImageView(ctx).apply {
                setImageDrawable(IconDrawable(ic, if (on) SMOKE else BONE))
                scaleType = ImageView.ScaleType.FIT_CENTER
                val p = ctx.dpi(13); setPadding(p, p, p, p)
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(if (on) ICE else Color.argb(30, 170, 215, 240)); if (!on) setStroke(ctx.dpi(1), Color.argb(40, 170, 225, 245)) }
            }, LayoutParams(ctx.dpi(48), ctx.dpi(48)))
            cell.addView(TextView(ctx).apply {
                Type.caption(this); text = l.removeSuffix(" \u25BE"); gravity = Gravity.CENTER; maxLines = 1
                setTextColor(if (on) ICE else WHITE_70)
            }, LayoutParams(-2, -2).apply { topMargin = ctx.dpi(4) })
            row.addView(cell, LayoutParams(0, -2, 1f))
        }
        if (neutral.isNotEmpty()) buttons.addView(row, LayoutParams(-1, -2))
        if (hang != null) buttons.addView(TextView(ctx).apply {
            Type.title(this, 15f); gravity = Gravity.CENTER; text = hang.label
            setCompoundDrawables(IconDrawable(Icon.HANGUP, BONE).apply { setBounds(0, 0, ctx.dpi(22), ctx.dpi(22)) }, null, null, null)
            compoundDrawablePadding = ctx.dpi(8); setPadding(ctx.dpi(60), 0, ctx.dpi(60), 0)
            background = RippleDrawable(ColorStateList.valueOf(Color.argb(60, 255, 255, 255)), glassShape(ctx, hang.color, 100f, edge = false), null)
            isClickable = true; setOnClickListener { hang.run() }
        }, LayoutParams(-1, ctx.dpi(46)).apply { topMargin = ctx.dpi(14) })
    }

    /** Neutral actions are capsules tinted with the accent; actions with their own colour (answer / decline) are solid. */
    private fun makeButton(b: ActionButton, compact: Boolean): TextView {
        val fill = if (b.color == 0) Color.TRANSPARENT else b.color
        return TextView(context).apply {
            text = b.label
            Type.title(this, if (compact) 13f else 15f)
            gravity = Gravity.CENTER
            setPadding(context.dpi(10), 0, context.dpi(10), 0)
            background = RippleDrawable(ColorStateList.valueOf(Color.argb(60, 255, 255, 255)),
                if (b.color == 0) glassShape(context, fill, 100f, edge = false).apply { setStroke(context.dpi(1), Color.argb(44, 170, 225, 245)) }
                else glassShape(context, fill, 100f, edge = false), null)
            b.icon?.invoke()?.let {
                val s = context.dpi(18)
                it.setBounds(0, 0, s, s)
                it.setTint(BONE)
                setCompoundDrawables(it, null, null, null)
                compoundDrawablePadding = context.dpi(6)
            }
            isClickable = true
            setOnClickListener { b.run() }
        }
    }

    val hasTimer get() = timerSpec != null
    fun tick() { timerSpec?.let { timer.text = timerText(it) } }
    fun clearReply() { replyField.setText("") }

    /** Called once the island window has become focusable: focus the field and bring up the keyboard. */
    fun focusReply() {
        replyField.requestFocus()
        context.getSystemService(InputMethodManager::class.java)
            ?.showSoftInput(replyField, InputMethodManager.SHOW_IMPLICIT)
    }
}
