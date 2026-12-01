package app.orbit.cameraisland

import android.content.Context
import android.os.Build
import app.orbit.cameraisland.settings.Prefs
import java.util.Locale

/**
 * The app's language: English (the text in the code) or Spanish (looked up in [ES]).
 * Setting: Setup → App → Language ([Prefs.LANGUAGE]: "system" | "en" | "es"). "system" follows the phone, including
 * Android 13+'s per-app language setting. Call [init] wherever the app starts (activity, services, island).
 */
object Lang {
    @Volatile var spanish = false
        private set

    fun init(ctx: Context) {
        spanish = when (Prefs.get(ctx).getString(Prefs.LANGUAGE, "system")) {
            "es" -> true
            "en" -> false
            else -> Locale.getDefault().language == "es"
        }
    }

    /** Saves the choice and, on Android 13+, also sets it as the app's language in system settings. */
    fun set(ctx: Context, value: String) {
        Prefs.get(ctx).edit().putString(Prefs.LANGUAGE, value).commit()
        if (Build.VERSION.SDK_INT >= 33) try {
            ctx.getSystemService(android.app.LocaleManager::class.java).applicationLocales =
                if (value == "system") android.os.LocaleList.getEmptyLocaleList() else android.os.LocaleList.forLanguageTags(value)
        } catch (_: Exception) {}
        init(ctx)
    }

    val locale: Locale get() = if (spanish) Locale("es") else Locale.ENGLISH
}

/** [s] in the app's language. English text is the key; anything missing from the dictionary stays in English. */
fun tr(s: String): String = if (Lang.spanish) ES[s] ?: s else s

/** A template such as "%d apps" in the app's language, filled in with [args]. */
fun tr(s: String, vararg args: Any?): String = String.format(Lang.locale, tr(s), *args)
