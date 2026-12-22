package app.orbit.cameraisland.island

import app.orbit.cameraisland.Lang
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import app.orbit.cameraisland.WakeActivity
import android.view.WindowManager
import app.orbit.cameraisland.IslandAccessibilityService
import app.orbit.cameraisland.IslandService
import app.orbit.cameraisland.activities.MediaProvider
import app.orbit.cameraisland.gestures.ActionRunner
import app.orbit.cameraisland.gestures.Gesture
import app.orbit.cameraisland.settings.Prefs
import app.orbit.cameraisland.settings.ScreenPrefs
import java.util.Calendar

/**
 * The single shared brain. The notification listener and the accessibility service both feed it;
 * providers post [IslandActivity]s; it decides which one is primary/secondary and drives the overlay.
 */
object IslandController : SharedPreferences.OnSharedPreferenceChangeListener {

    private lateinit var app: Context
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())

    private val acts = LinkedHashMap<String, IslandActivity>()
    private val snoozed = HashSet<String>()
    private val expiry = HashMap<String, Runnable>()
    /** How long each transient has actually been on screen as the main pill, and which ones ran out of time unseen. */
    private val shownMs = HashMap<String, Long>()
    private val waiting = HashSet<String>()
    /** Transients whose time ran out while the screen was off: they get their full time once the screen is on. */
    private val parked = HashSet<String>()
    private var primarySinceId: String? = null
    private var primarySince = 0L

    private fun totalShown(id: String): Long =
        (shownMs[id] ?: 0L) + if (primarySinceId == id && screenOn) SystemClock.uptimeMillis() - primarySince else 0L
    private var pinned: String? = null
    private var announceId: String? = null
    private var expandedId: String? = null

    private var overlay: IslandOverlay? = null
    private var overlayHost: Any? = null

    var a11y: IslandAccessibilityService? = null
        private set
    var listener: IslandService? = null
        private set
    var media: MediaProvider? = null

    private val modules = ArrayList<IslandModule>()
    private var started = false

    // rule state
    private var foregroundPkg: String? = null
    /** The app in front, as last reported by the accessibility service (null if unknown). */
    val foregroundApp: String? get() = foregroundPkg
    private var screenOn = true
    private val idle = IslandActivity("idle", ActivityType.IDLE)

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false; panelOpen = false; overlay?.setPaused(true)
                    handler.removeCallbacks(wakeOff)
                    wakeOnly = false
                    creditShownTime()
                }
                Intent.ACTION_SCREEN_ON -> onScreenOn()
                Intent.ACTION_USER_PRESENT -> cancelWakeScreenOff()   // unlocked: leave the screen on
            }
            recompute()
        }
    }

    // ================= Lifecycle =================

    private fun init(ctx: Context) {
        if (::app.isInitialized) return
        app = ctx.applicationContext
        prefs = Prefs.get(app)
        Lang.init(app)
    }

    fun attachAccessibility(svc: IslandAccessibilityService) {
        init(svc)
        a11y = svc
        ensureStarted()
        recompute()
    }

    fun detachAccessibility(svc: IslandAccessibilityService) {
        if (a11y !== svc) return
        a11y = null
        foregroundPkg = null
        fullscreen = false
        recompute()
        stopIfIdle()
    }

    fun attachListener(svc: IslandService) {
        init(svc)
        listener = svc
        ensureStarted()
        recompute()
    }

    fun detachListener(svc: IslandService) {
        if (listener !== svc) return
        listener = null
        media = null
        removeWhere { it.id == "media" || it.id.startsWith("n:") }
        recompute()
        stopIfIdle()
    }

    private fun ensureStarted() {
        if (started) return
        started = true
        prefs.registerOnSharedPreferenceChangeListener(this)
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        Intents.register(app, screenReceiver, f)
        screenOn = app.getSystemService(PowerManager::class.java).isInteractive
        for (m in IslandModules.create(app)) { modules.add(m); m.start() }
    }

    private fun stopIfIdle() {
        if (!started || a11y != null || listener != null) return
        started = false
        for (m in modules) try { m.stop() } catch (_: Exception) {}
        modules.clear()
        try { app.unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        prefs.unregisterOnSharedPreferenceChangeListener(this)
        overlay?.destroy(); overlay = null; overlayHost = null
        acts.clear(); expiry.values.forEach { handler.removeCallbacks(it) }; expiry.clear(); shownMs.clear(); waiting.clear()
    }

    // ================= Activities =================

    fun post(a: IslandActivity, announce: Boolean = false) {
        if (!::app.isInitialized) return
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { post(a, announce) }; return }
        val existing = acts[a.id]
        a.postedAt = if (existing != null && !announce) existing.postedAt else System.currentTimeMillis()
        acts[a.id] = a
        if (announce) { snoozed.remove(a.id); announceId = a.id; shownMs.remove(a.id); waiting.remove(a.id); wakeScreenFor(a) }
        scheduleExpiry(a)
        recompute()
    }

    private const val PARK_MAX_MS = 15 * 60_000L

    /** Everything that has to happen when the screen comes on (also used when a missed SCREEN_ON is noticed late). */
    private val watchdog = Runnable { overlay?.resyncIfBroken() }

    /** Checks twice, shortly after something that tends to leave the island in a bad state (wake, full-screen exit). */
    private fun scheduleWatchdog() {
        handler.removeCallbacks(watchdog)
        handler.postDelayed(watchdog, 700)
        handler.postDelayed(watchdog, 2500)
    }

    private fun onScreenOn() {
        scheduleWatchdog()
        screenOn = true; overlay?.setPaused(false); a11y?.refreshWindowState(); a11y?.refreshWindowStateSoon()
        primarySince = SystemClock.uptimeMillis()   // time with the screen off doesn't count as shown
        releaseParked()
    }

    /** Credits the main pill with the time it has been on screen so far. */
    private fun creditShownTime() {
        val now = SystemClock.uptimeMillis()
        primarySinceId?.let { shownMs[it] = (shownMs[it] ?: 0L) + (now - primarySince) }
        primarySince = now
    }

    /**
     * The screen came on: notifications and alerts that arrived (or ran out of time) while it was off are shown now,
     * each with its full time. Ones older than [PARK_MAX_MS] are dropped rather than replayed.
     */
    private fun releaseParked() {
        if (parked.isEmpty()) return
        val now = System.currentTimeMillis()
        for (id in parked.toList()) {
            parked.remove(id)
            val a = acts[id] ?: continue
            if (now - a.postedAt > PARK_MAX_MS) { remove(id); continue }
            shownMs.remove(id)
            scheduleExpiry(a)
        }
    }

    /** The black "Notification only" cover is up (the island must show even with "Hide on the lock screen"). */
    var wakeCover = false
        set(v) { field = v; recompute() }

    private val wakeOff = Runnable { wakeTimeUp() }
    /** Set when the user unlocks or touches the island after a wake: the screen is then left on. */
    private var wakeOffCancelled = false

    /**
     * Turns the screen on for a new call / notification so the island can be seen while the phone is off.
     * Notifications follow "Wake screen for notifications" (off / whole screen / notification only) and
     * "Screen stays on for"; calls keep the phone's own timeout, as the call screen takes over anyway.
     */
    @Suppress("DEPRECATION")
    private fun wakeScreenFor(a: IslandActivity) {
        // trust the real screen state, not the remembered one: a missed SCREEN_OFF would otherwise block every wake
        val interactive = app.getSystemService(PowerManager::class.java).isInteractive
        if (interactive && !screenOn) onScreenOn() else if (!interactive) screenOn = false
        if (interactive || !enabled) return
        val call = a.type == ActivityType.CALL
        val style = when {
            call -> if (prefs.getBoolean(Prefs.WAKE_CALLS, true)) "screen" else "off"
            a.id.startsWith("n:") -> Prefs.wakeStyle(prefs)
            else -> "off"
        }
        if (style == "off") return
        // woken for a notification: show just that, not the music / timers behind it (until the phone is used)
        if (!call && prefs.getBoolean(Prefs.WAKE_ONLY_NOTIF, true)) wakeOnly = true
        val secs = if (call) 0 else Prefs.wakeSeconds(prefs)
        wakeOffCancelled = false
        val pm = app.getSystemService(PowerManager::class.java)
        fun wholeScreen() { try {
            val lock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "orbit:alert")
            lock.acquire(if (call) 30_000L else if (secs > 0) secs * 1000L else 6_000L)
            // newer Android versions may ignore ACQUIRE_CAUSES_WAKEUP; if the screen is still off, use a turnScreenOn activity
            handler.postDelayed({
                if (!pm.isInteractive) try { WakeActivity.start(app, cover = false) } catch (_: Exception) {}
            }, 400)
            if (secs > 0) { handler.removeCallbacks(wakeOff); handler.postDelayed(wakeOff, secs * 1000L) }
        } catch (_: Exception) {} }

        if (style == "notification") {
            // the cover ends itself after the time; if Android doesn't let it start, light the whole screen instead
            try { WakeActivity.start(app, cover = true, seconds = if (secs > 0) secs else WakeActivity.DEFAULT_COVER_SECONDS) }
            catch (_: Exception) { wholeScreen(); return }
            handler.postDelayed({ if (!pm.isInteractive) wholeScreen() }, 600)
        } else wholeScreen()
    }

    /**
     * The "Screen stays on for" time is over: turn the screen off again, unless the phone was unlocked or the island
     * touched in the meantime (both cancel this). Needs the accessibility service (lock-screen action, Android 9+).
     */
    fun wakeTimeUp() {
        handler.removeCallbacks(wakeOff)
        if (!screenOn || wakeOffCancelled) return
        if (!app.getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
        if (android.os.Build.VERSION.SDK_INT >= 28) a11y?.performGlobalAction(8 /* GLOBAL_ACTION_LOCK_SCREEN */)
    }

    /** The user is using the phone: leave the screen on. */
    fun cancelWakeScreenOff() {
        wakeOffCancelled = true; handler.removeCallbacks(wakeOff)
        if (wakeOnly) { wakeOnly = false; recompute() }
    }

    /**
     * The screen was woken for a notification and the phone hasn't been used since: the island shows only
     * notifications and urgent things (calls, a ringing alarm, system alerts), not music, timers or other live activities.
     */
    private var wakeOnly = false

    fun remove(id: String) {
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { remove(id) }; return }
        if (acts.remove(id) == null) return
        snoozed.remove(id); parked.remove(id)
        if (pinned == id) pinned = null
        expiry.remove(id)?.let { handler.removeCallbacks(it) }
        shownMs.remove(id); waiting.remove(id)
        recompute()
    }

    fun get(id: String): IslandActivity? = acts[id]

    /** Other live activities (not the main pill) matching [pred], newest first. */
    fun others(pred: (IslandActivity) -> Boolean): List<IslandActivity> =
        acts.values.filter { it.id != primaryId && pred(it) }.sortedByDescending { it.postedAt }

    fun removeWhere(pred: (IslandActivity) -> Boolean) {
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { removeWhere(pred) }; return }
        val ids = acts.values.filter(pred).map { it.id }
        ids.forEach { acts.remove(it); snoozed.remove(it); parked.remove(it); shownMs.remove(it); waiting.remove(it); expiry.remove(it)?.let { r -> handler.removeCallbacks(r) } }
        if (ids.isNotEmpty()) recompute()
    }

    fun unsnooze(id: String) { if (snoozed.remove(id)) recompute() }

    private fun scheduleExpiry(a: IslandActivity) {
        expiry.remove(a.id)?.let { handler.removeCallbacks(it) }
        if (!a.isTransient) return
        val r = object : Runnable {
            override fun run() {
                if (screenOn && panelOpen) {
                    // The island is tucked away while the quick-settings panel is open, so this alert has not been
                    // seen (a Wi-Fi / Bluetooth / hotspot toggle fires right under the panel): keep it for when it closes.
                    expiry.remove(a.id); parked.add(a.id); return
                }
                if (!screenOn) {
                    expiry.remove(a.id)
                    // never seen (arrived with the screen off): keep it for when the screen comes on; seen: it's done
                    if (totalShown(a.id) < 1500) parked.add(a.id) else remove(a.id)
                    return
                }
                if (expandedId == a.id) { handler.postDelayed(this, 3000); return }
                expiry.remove(a.id)
                // under ~1.5 s on screen = it was only the main pill for an instant (e.g. posted a moment before another)
                if (totalShown(a.id) < 1500 && acts[a.id] === a) {
                    // It never had its turn on screen (another alert was in front): don't swallow it. Keep it until it
                    // becomes the main pill, which then starts a fresh, full timer. A generous cap stops a stuck queue.
                    waiting.add(a.id)
                    val cap = Runnable {
                        if (!screenOn) { expiry.remove(a.id); waiting.remove(a.id); parked.add(a.id) }
                        else if (waiting.remove(a.id)) remove(a.id)
                    }
                    expiry[a.id] = cap
                    handler.postDelayed(cap, 20_000)
                    return
                }
                remove(a.id)
            }
        }
        expiry[a.id] = r
        handler.postDelayed(r, a.transientMs)
    }

    /** The user is interacting with a transient (e.g. dragging the volume slider): keep it alive. */
    fun touchTransient() {
        val p = primaryId?.let { acts[it] } ?: return
        if (p.isTransient) scheduleExpiry(p)
    }

    /** Swaps the two pills as if the small one had been tapped (used by the debug hook). */
    fun swapSecondary() { secondaryId?.let { swapTo(it) } }

    fun swapTo(id: String) {
        pinned = id
        overlay?.noteSwap()
        recompute()
    }

    /** Collapse if expanded; else dismiss a transient; else hide the current activity until it is re-announced. */
    fun dismissCurrent() {
        val o = overlay ?: return
        val id = primaryId ?: return
        when {
            o.mode == IslandOverlay.Mode.EXPANDED -> o.collapse()
            acts[id]?.isTransient == true -> remove(id)
            o.mode == IslandOverlay.Mode.BANNER -> o.collapseBanner()
            else -> { snoozed.add(id); recompute() }
        }
    }

    fun toggleExpand() { overlay?.toggleExpand() }

    /**
     * Opens the activity's app from the island (header tap, long press, tapping a peek) and puts the pill away:
     * a peek or alert is dismissed, an expanded or banner pill goes back to the small pill.
     */
    fun open(a: IslandActivity) {
        a.onOpen?.invoke()
        val o = overlay ?: return
        when {
            a.isTransient -> remove(a.id)
            primaryId != a.id -> {}
            o.mode == IslandOverlay.Mode.EXPANDED -> o.collapse()
            o.mode == IslandOverlay.Mode.BANNER -> o.collapseBanner()
        }
    }

    /** Only a user-initiated expansion keeps a transient alive; auto-expanded alerts still time out. */
    fun onOverlayExpanded(id: String, expanded: Boolean, byUser: Boolean) {
        expandedId = if (expanded && byUser) id else if (expandedId == id) null else expandedId
    }

    // ================= Decisions =================

    private var primaryId: String? = null
    private var secondaryId: String? = null

    private val enabled get() = prefs.getBoolean(Prefs.ENABLED, true)

    private fun ordered(): List<IslandActivity> {
        val list = acts.values.filter { it.id !in snoozed }
            .sortedWith(compareByDescending<IslandActivity> { it.priority }.thenByDescending { it.postedAt })
            .toMutableList()
        val pin = pinned
        if (pin != null) {
            if (list.size >= 2 && list[1].id == pin) { val t = list[0]; list[0] = list[1]; list[1] = t }
            else if (list.none { it.id == pin }) pinned = null
        }
        return list
    }

    fun recompute() {
        if (!::app.isInitialized) return
        if (Looper.myLooper() != Looper.getMainLooper()) { handler.post { recompute() }; return }
        handler.removeCallbacks(recomputeRunnable)
        val host = chooseHost()
        if (host == null || !enabled) {
            overlay?.destroy()
            overlay = null; overlayHost = null
            primaryId = null
            return
        }
        if (overlay == null || overlayHost != host.key) {
            overlay?.destroy()
            overlay = IslandOverlay(host.ctx, host.type)
            overlayHost = host.key
            overlay?.setPaused(!screenOn)
        }
        val o = overlay!!

        val all = ordered().let { list ->
            if (!wakeOnly) list
            else list.filter { it.isTransient || it.type == ActivityType.CALL || it.type == ActivityType.ALARM }
        }
        val (inds, main) = all.partition { it.type == ActivityType.INDICATOR }
        val slots = main + inds
        var p = slots.getOrNull(0)
        val s = slots.getOrNull(1)
        if (p == null && !wakeOnly && prefs.getString(Prefs.SHOW_MODE, "activity") == "always") p = idle
        primaryId = p?.id
        secondaryId = s?.id
        // bookkeeping for the queue: credit the previous main pill with the time it was shown
        val nowMs = SystemClock.uptimeMillis()
        if (primarySinceId != p?.id) {
            if (screenOn) primarySinceId?.let { shownMs[it] = (shownMs[it] ?: 0L) + (nowMs - primarySince) }
            primarySinceId = p?.id; primarySince = nowMs
        }
        // an alert that waited in the queue gets its full time now that it is the main pill
        if (p != null && waiting.remove(p.id)) { shownMs.remove(p.id); scheduleExpiry(p) }
        val dots = inds.filter { it.id != p?.id && it.id != s?.id }.map { (it.trailing as? Trailing.Dot)?.color ?: it.accent }

        o.setSuppressed(!visibleNow())
        if (screenOn && !panelOpen && parked.isNotEmpty()) releaseParked()   // the panel closed: show what it hid
        val announce = p != null && announceId == p.id
        if (announce) announceId = null
        o.render(p, s, dots, announce)
        scheduleBoundary()
    }

    private val recomputeRunnable = Runnable { recompute() }

    private class Host(val ctx: Context, val type: Int, val key: Any)

    private fun chooseHost(): Host? {
        a11y?.let { return Host(it, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, it) }
        listener?.let { return Host(it, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, it) }
        return null
    }

    // ================= Visibility rules =================

    /** Whether the island may be shown right now (every hiding rule in one place). */
    private fun visibleNow(): Boolean {
        if (!enabled || !screenOn || panelOpen) return false
        if (fullscreen && !prefs.getBoolean(Prefs.SHOW_IN_FULLSCREEN, false) && !hasAlertShowing() && !notificationShowing()) return false
        if (prefs.getBoolean(Prefs.SCHEDULE_ON, false) && !inSchedule()) return false
        if (prefs.getBoolean(Prefs.HIDE_LOCK, false) && !hasAlertShowing() && !wakeCover &&
            app.getSystemService(KeyguardManager::class.java).isKeyguardLocked) return false
        val fg = foregroundPkg
        if (fg != null && prefs.getStringSet(Prefs.HIDE_APPS, emptySet())?.contains(fg) == true) return false
        if (prefs.getBoolean(Prefs.HIDE_LANDSCAPE, false) &&
            app.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) return false
        return true
    }

    /** A system alert banner, the volume slider or a ringing call is up: these show even over a full-screen app. */
    private fun hasAlertShowing() = acts.values.any {
        it.id.startsWith("alert:") || it.id == "volume" || (it.type == ActivityType.CALL && it.priority >= 200)
    }

    /** A notification peek is up and the user lets notifications through over a full-screen app. */
    private fun notificationShowing() = prefs.getBoolean(Prefs.NOTIFS_IN_FULLSCREEN, true) &&
        acts.values.any { it.type == ActivityType.NOTIFICATION && it.id !in snoozed }

    private fun minutesNow(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    private fun inSchedule(): Boolean {
        val s = prefs.getInt(Prefs.SCHEDULE_START, 7 * 60)
        val e = prefs.getInt(Prefs.SCHEDULE_END, 23 * 60)
        val n = minutesNow()
        return if (s <= e) n in s until e else n >= s || n < e
    }

    /** One wake-up at the next schedule edge; no polling. */
    private fun scheduleBoundary() {
        if (!prefs.getBoolean(Prefs.SCHEDULE_ON, false)) return
        val s = prefs.getInt(Prefs.SCHEDULE_START, 7 * 60)
        val e = prefs.getInt(Prefs.SCHEDULE_END, 23 * 60)
        val n = minutesNow()
        val next = listOf(s, e).map { (it - n + 1440) % 1440 }.filter { it > 0 }.minOrNull() ?: return
        handler.postDelayed(recomputeRunnable, next * 60_000L)
    }

    // ---- notification shade / Quick Settings: the island hides while they are open ----
    private var panelOpen = false
    private var fullscreen = false
    private var panelOpenedAt = 0L
    private val panelTimeout = Runnable { setPanel(false) }

    /** [open] true from the systemui panel window event; false when another app window announces itself. */
    fun onSystemPanel(open: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (open) {
            panelOpenedAt = now
            handler.removeCallbacks(panelTimeout)
            handler.postDelayed(panelTimeout, 20_000)   // safety net if no closing event ever arrives
            setPanel(true)
        } else if (panelOpen && now - panelOpenedAt > 500) {
            handler.removeCallbacks(panelTimeout)
            setPanel(false)
        }
    }

    /** Authoritative state from the accessibility window list: no timeout needed. */
    fun setSystemPanel(open: Boolean) {
        handler.removeCallbacks(panelTimeout)
        setPanel(open)
    }

    /** From the accessibility window list: an app is currently full screen. */
    fun setFullscreen(v: Boolean) {
        if (fullscreen == v) return
        fullscreen = v
        scheduleWatchdog()
        recompute()
    }

    private fun setPanel(v: Boolean) {
        if (panelOpen == v) return
        panelOpen = v
        scheduleWatchdog()
        recompute()
    }

    fun onForegroundApp(pkg: String?) {
        if (foregroundPkg == pkg) return
        foregroundPkg = pkg
        recompute()
    }

    fun onConfigChanged() {
        overlay?.refreshAppearance()
        recompute()
    }

    // ================= Gestures & media pass-through =================

    fun onGesture(g: Gesture) {
        cancelWakeScreenOff()   // touching the island counts as using the phone
        val primary = primaryId?.let { acts[it] }
        // a tap on the always-on idle pill is a tap on the camera: nothing is showing
        val gesture = if (g == Gesture.TAP && primaryId == "idle") Gesture.CAMERA_TAP else g
        ActionRunner.run(app, gesture.action(app), gesture, primary)
    }

    fun mediaPlayPause() = media?.playPause() ?: MediaProvider.fallbackPlayPause(app)
    fun mediaNext() { media?.next() }
    fun mediaPrevious() { media?.previous() }
    fun seekMedia(ms: Long) { media?.seekTo(ms) }

    // ================= Preferences =================

    private val appearanceKeys = setOf(
        Prefs.PILL_HEIGHT, Prefs.DROP_OFFSET, Prefs.CORNER, Prefs.BG_COLOR, Prefs.BG_ALPHA, Prefs.OUTLINE, Prefs.GLOW, Prefs.PILL_GRADIENT, Prefs.PILL_GRADIENT_COLOR, Prefs.PILL_GRADIENT_STRENGTH, Prefs.PILL_GRADIENT_BRIGHTNESS,
        Prefs.WALLPAPER_ACCENT, Prefs.DOUBLE_SIDE, Prefs.DOUBLE_GAP, Prefs.DOUBLE_PILL, Prefs.WIDTH,
    )

    override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
        for (m in modules) try { m.onPrefChanged(key) } catch (_: Exception) {}
        media?.onPrefChanged(key)
        when (ScreenPrefs.baseKey(key)) {
            Prefs.VOLUME_REPLACE -> a11y?.syncKeyFilter()
            Prefs.LANGUAGE -> { Lang.init(app); overlay?.refreshAppearance() }
            Prefs.OFFSET, Prefs.XOFFSET, Prefs.AUTO_CAMERA -> overlay?.updateOffset()
            in appearanceKeys -> overlay?.refreshAppearance()
        }
        recompute()
    }
}
