package com.discgolf.ljubljana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.discgolf.ljubljana.ui.components.ds.DgBottomBar
import com.discgolf.ljubljana.ui.components.ds.DgTab
import com.discgolf.ljubljana.viewmodel.Tab

/**
 * True while the screen on show is its tab's first one. Those screens leave out their back
 * arrow: there is nothing to go back to inside the tab, and the bar is the way elsewhere.
 */
val LocalAtTabRoot = staticCompositionLocalOf { false }

/**
 * The app frame: the screen above, the bottom bar below. Each inset has one owner. The status
 * bar is padded here, once, above every screen (their own top bars then have nothing left to
 * pad). The navigation bar is padded by [DgBottomBar] when the bar shows, and here otherwise,
 * together with the keyboard. While the keyboard is up the bar steps aside, so a field being
 * typed into is never hidden behind it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppShell(
    selected: Tab,
    showBar: Boolean,
    onSelectTab: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val barVisible = showBar && !WindowInsets.isImeVisible
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                // Side insets (a landscape tablet's navigation bar, a cutout) always; the bottom
                // only when the bar isn't there to take it.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .then(
                    if (barVisible) Modifier
                    else Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
                    )
                ),
        ) { content() }
        if (barVisible) {
            DgBottomBar(selected = selected.toDgTab(), onSelect = { onSelectTab(it.toTab()) })
        }
    }
}

// The design-system bar has its own tab enum (it knows nothing about navigation); the two are
// mapped here, in one place.
private fun Tab.toDgTab(): DgTab = when (this) {
    Tab.HOME -> DgTab.HOME
    Tab.PLAY -> DgTab.PLAY
    Tab.STATS -> DgTab.STATS
    Tab.CREW -> DgTab.CREW
}

private fun DgTab.toTab(): Tab = when (this) {
    DgTab.HOME -> Tab.HOME
    DgTab.PLAY -> Tab.PLAY
    DgTab.STATS -> Tab.STATS
    DgTab.CREW -> Tab.CREW
}
