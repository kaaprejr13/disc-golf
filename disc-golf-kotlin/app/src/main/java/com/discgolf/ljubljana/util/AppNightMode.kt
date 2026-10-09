package com.discgolf.ljubljana.util

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.discgolf.ljubljana.data.ThemePref

/**
 * Keeps the system's per-app night mode in step with the in-app theme choice.
 *
 * The splash screen and the window background are drawn by the system from the app's resources
 * before any app code runs, so they follow the phone's dark setting, not Settings > Theme. On
 * Android 12+ the app can pin its own night mode; the system remembers it across launches, so
 * the next splash already matches. Older versions have no such switch and keep following the
 * phone, as before.
 */
object AppNightMode {
    /** Sun and Trail are dark-ground schemes, so they ask for the night resources like Dark does. */
    fun forPref(pref: ThemePref): Int = when (pref) {
        ThemePref.LIGHT -> UiModeManager.MODE_NIGHT_NO
        ThemePref.DARK, ThemePref.HIGH_CONTRAST, ThemePref.TRAIL -> UiModeManager.MODE_NIGHT_YES
        ThemePref.SYSTEM, ThemePref.DYNAMIC -> UiModeManager.MODE_NIGHT_AUTO
    }

    /**
     * Applies [pref]. The system ignores a repeat of the stored value; a real change is a
     * configuration change, so the activity is recreated like on a system dark-mode switch
     * (screen state lives in GameViewModel, which survives it).
     */
    fun apply(context: Context, pref: ThemePref) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = context.getSystemService(UiModeManager::class.java) ?: return
        // Only the pre-Compose colours depend on this; never let it take the app down.
        runCatching { uiModeManager.setApplicationNightMode(forPref(pref)) }
    }
}
