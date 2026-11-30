package io.github.aedev.flow.ui.theme

import android.content.Context
import androidx.core.content.edit

/**
 * The theme's accent, kept where code with no UI can read it: notifications are built by workers and
 * services, often with no screen open, and wear the palette's colour like the rest of the app.
 */
object ThemeAccent {
    private const val PREFS = "theme_accent"
    private const val KEY = "argb"
    private const val DEFAULT = 0xFFE5484D.toInt()

    @Volatile
    private var cached: Int? = null

    fun argb(context: Context): Int =
        cached ?: context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY, DEFAULT)
            .also { cached = it }

    fun remember(
        context: Context,
        argb: Int,
    ) {
        if (cached == argb) return
        cached = argb
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putInt(KEY, argb) }
    }
}
