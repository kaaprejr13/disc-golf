package com.discgolf.ljubljana.util

import android.app.UiModeManager
import com.discgolf.ljubljana.data.ThemePref
import org.junit.Assert.assertEquals
import org.junit.Test

class AppNightModeTest {
    @Test fun explicitThemesPinTheNightMode() {
        assertEquals(UiModeManager.MODE_NIGHT_NO, AppNightMode.forPref(ThemePref.LIGHT))
        assertEquals(UiModeManager.MODE_NIGHT_YES, AppNightMode.forPref(ThemePref.DARK))
        // Sun is a black-ground scheme: its splash and window must be the dark ones.
        assertEquals(UiModeManager.MODE_NIGHT_YES, AppNightMode.forPref(ThemePref.HIGH_CONTRAST))
    }

    @Test fun systemThemesFollowThePhone() {
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, AppNightMode.forPref(ThemePref.SYSTEM))
        // Retired Dynamic is loaded as System, so it follows the phone too.
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, AppNightMode.forPref(ThemePref.DYNAMIC))
    }
}
