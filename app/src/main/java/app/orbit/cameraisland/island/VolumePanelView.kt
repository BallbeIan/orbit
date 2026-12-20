package app.orbit.cameraisland.island

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import app.orbit.cameraisland.alerts.VirtualVolume
import app.orbit.cameraisland.tr

/**
 * The expanded volume island: one slider per sound (media, call, ring, notifications, alarm) and the current audio
 * output. Opens when the volume banner is tapped. Sliders move in 5% steps like the volume keys and the banner.
 */
class VolumePanelView(ctx: Context) : LinearLayout(ctx) {
    private val am = ctx.getSystemService(AudioManager::class.java)
    private val spacer = View(ctx)
    private val rows = ArrayList<Row>()
    private val outTitle = TextView(ctx)
    private val outSub = TextView(ctx)
    private val outIcon = ImageView(ctx)

    private inner class Row(val stream: Int, val label: String, val icon: Icon) {
        val pct = TextView(context)
        val seek = SeekBar(context)
        var dragging = false

        fun refresh() {
            if (dragging) return
            val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
            val p = VirtualVolume.shown(stream, am.getStreamVolume(stream), max)
            seek.progress = p
            pct.text = "$p%"
        }
    }

    init {
        orientation = VERTICAL
        setPadding(ctx.dpi(18), 0, ctx.dpi(18), ctx.dpi(16))
        addView(spacer, LayoutParams(-1, ctx.dpi(30)))

        val head = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(ctx).apply { setImageDrawable(IconDrawable(Icon.VOLUME, ICE)) }, LayoutParams(ctx.dpi(24), ctx.dpi(24)))
        head.addView(TextView(ctx).apply { Type.title(this, 20f); text = tr("Volume") },
            LayoutParams(-2, -2).apply { marginStart = ctx.dpi(10) })
        addView(head, LayoutParams(-1, -2).apply { bottomMargin = ctx.dpi(10) })

        val card = LinearLayout(ctx).apply {
            orientation = VERTICAL
            background = glassShape(ctx, Color.argb(22, 170, 215, 240), 22f)
            setPadding(ctx.dpi(14), ctx.dpi(6), ctx.dpi(14), ctx.dpi(6))
        }
        val defs = listOf(
            Row(AudioManager.STREAM_MUSIC, tr("Media"), Icon.MUSIC),
            Row(AudioManager.STREAM_VOICE_CALL, tr("Call"), Icon.CALL),
            Row(AudioManager.STREAM_RING, tr("Ring"), Icon.BELL),
            Row(AudioManager.STREAM_NOTIFICATION, tr("Notifications"), Icon.MESSAGE),
            Row(AudioManager.STREAM_ALARM, tr("Alarm"), Icon.ALARM),
        )
        defs.forEachIndexed { i, r ->
            rows += r
            if (i > 0) card.addView(View(ctx).apply { setBackgroundColor(Color.argb(22, 170, 225, 245)) }, LayoutParams(-1, 1))
            card.addView(buildRow(r), LayoutParams(-1, -2))
        }
        addView(card, LayoutParams(-1, -2))

        val out = LinearLayout(ctx).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = glassShape(ctx, Color.argb(22, 170, 215, 240), 22f)
            setPadding(ctx.dpi(12), ctx.dpi(10), ctx.dpi(14), ctx.dpi(10))
        }
        out.addView(tile(outIcon), LayoutParams(ctx.dpi(40), ctx.dpi(40)))
        val t = LinearLayout(ctx).apply { orientation = VERTICAL }
        Type.title(outTitle, 16f); Type.body(outSub, 13f)
        t.addView(outTitle); t.addView(outSub)
        out.addView(t, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12) })
        addView(TextView(ctx).apply { Type.title(this, 15f); text = tr("Audio output") },
            LayoutParams(-1, -2).apply { topMargin = ctx.dpi(12); bottomMargin = ctx.dpi(8); marginStart = ctx.dpi(2) })
        addView(out, LayoutParams(-1, -2))
    }

    /** Rounded-square glass tile holding [v] (the shape the Smoked Glass design uses for icons). */
    private fun tile(v: ImageView): ImageView {
        v.background = glassShape(context, Color.argb(30, 170, 215, 240), 12f)
        v.scaleType = ImageView.ScaleType.FIT_CENTER
        val p = context.dpi(9); v.setPadding(p, p, p, p)
        return v
    }

    private fun buildRow(r: Row): View {
        val ctx = context
        val col = LinearLayout(ctx).apply { orientation = VERTICAL; setPadding(0, ctx.dpi(9), 0, ctx.dpi(5)) }
        val top = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL }
        val ic = tile(ImageView(ctx)).also { it.setImageDrawable(IconDrawable(r.icon, ICE)) }
        top.addView(ic, LayoutParams(ctx.dpi(40), ctx.dpi(40)))
        val right = LinearLayout(ctx).apply { orientation = VERTICAL }
        val line = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL }
        line.addView(TextView(ctx).apply { Type.title(this, 15f); text = r.label }, LayoutParams(0, -2, 1f))
        Type.caption(r.pct)
        line.addView(r.pct)
        right.addView(line, LayoutParams(-1, -2))
        r.seek.max = 100
        slimBar(ctx, r.seek, 4f, 14f)
        r.seek.progressBackgroundTintList = ColorStateList.valueOf(Color.argb(44, 170, 225, 245))
        r.seek.progressTintList = ColorStateList.valueOf(ICE)
        r.seek.thumbTintList = ColorStateList.valueOf(ICE)
        r.seek.setPadding(ctx.dpi(7), ctx.dpi(6), ctx.dpi(7), ctx.dpi(2))
        r.seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (!fromUser) return
                val pct = (Math.round(p / 5f) * 5).coerceIn(0, 100)
                r.pct.text = "$pct%"
                val max = am.getStreamMaxVolume(r.stream)
                val target = Math.round(pct * max / 100f).coerceIn(0, max)
                VirtualVolume.remember(r.stream, target, pct)
                try { am.setStreamVolume(r.stream, target, 0) } catch (_: SecurityException) { /* do not disturb blocks ring changes */ }
                IslandController.touchTransient()
            }
            override fun onStartTrackingTouch(s: SeekBar?) { r.dragging = true }
            override fun onStopTrackingTouch(s: SeekBar?) { r.dragging = false }
        })
        right.addView(r.seek, LayoutParams(-1, ctx.dpi(24)))
        top.addView(right, LayoutParams(0, -2, 1f).apply { marginStart = ctx.dpi(12) })
        col.addView(top)
        return col
    }

    fun setCamera(inset: Int) {
        val h = maxOf(inset - context.dpi(6), context.dpi(12))
        if ((spacer.layoutParams as LayoutParams).height != h) { spacer.layoutParams = LayoutParams(-1, h); requestLayout() }
    }

    fun bind() {
        rows.forEach { it.refresh() }
        val bt = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        val wired = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        when {
            bt != null -> {
                outIcon.setImageDrawable(IconDrawable(Icon.BLUETOOTH, ICE))
                outTitle.text = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
                outSub.text = "Bluetooth"
            }
            wired != null -> {
                outIcon.setImageDrawable(IconDrawable(Icon.HEADPHONES, ICE))
                outTitle.text = tr("Headphones"); outSub.text = tr("Wired")
            }
            else -> {
                outIcon.setImageDrawable(IconDrawable(Icon.VOLUME, ICE))
                outTitle.text = tr("Phone speaker"); outSub.text = tr("This phone")
            }
        }
    }
}
