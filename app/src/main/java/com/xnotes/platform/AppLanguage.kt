package com.xnotes.platform

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's own language (fork): the system's, English or Japanese, whatever the phone is set to.
 * From Android 13 the system keeps the choice per app ([LocaleManager]) and restarts the screen
 * itself; before it, the choice is kept here and every activity's context is wrapped in it.
 */
object AppLanguage {

    /** The languages offered, as tags; "" follows the system. */
    val TAGS = listOf("", "en", "ja")

    private const val PREFS = "sokki_language"
    private const val KEY = "tag"

    /** The language chosen: a tag of [TAGS]. */
    fun current(ctx: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(LocaleManager::class.java)?.applicationLocales?.takeIf { !it.isEmpty }?.get(0)?.language ?: ""
        } else {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        }

    /** The key the choice travels under in a backup's UI category. */
    const val BACKUP_KEY = "app_language"

    /** The choice as a backup carries it. */
    fun forBackup(ctx: Context): String = current(ctx)

    /**
     * Takes the choice out of a backup. It is stored and handed to the system, which redraws the
     * app in it from Android 13; before that it is in force from the next start.
     */
    fun restore(ctx: Context, tag: String) {
        if (tag !in TAGS) return
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        reassert(ctx)
    }

    /** Switches the app to [tag] and redraws [activity] in it. */
    fun set(activity: Activity, tag: String) {
        if (tag == current(activity)) return
        // Kept in the app's own preferences on every Android version: see [reassert].
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.recreate()
        }
    }

    /**
     * Puts the stored choice back where the system has lost it. EMUI does not keep the per-app
     * language across a sideloaded update, so from Android 13 the tag is stored here as well and
     * handed to the system again at start. An install that chose its language before the tag was
     * stored has none yet: the system's own answer is adopted then, never overwritten.
     */
    fun reassert(ctx: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val system = current(ctx)
        if (!prefs.contains(KEY)) {
            prefs.edit().putString(KEY, system).apply()
            return
        }
        val stored = prefs.getString(KEY, "") ?: ""
        if (stored != system) {
            ctx.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (stored.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(stored)
        }
    }

    /** [base] in the chosen language, for an activity's attachBaseContext before Android 13. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
