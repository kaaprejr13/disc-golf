package com.discgolf.ljubljana.ui.screens.crew

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.Tab

// The Crew tab inside the app shell (bar included), at phone size: the group's real season.

@Preview(name = "Default", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Large text", widthDp = 390, heightDp = 844, showBackground = true, fontScale = 2f)
@Preview(name = "Slovene", widthDp = 390, heightDp = 844, showBackground = true, locale = "sl")
annotation class PhonePreviews

private val Season = listOf(
    CrewMember("Aleks", 8, 1.14f, 0.02f, 3, isMe = true),
    CrewMember("Bodo", 5, 1.09f, -0.15f, 6, isMe = false),
    CrewMember("Ted", 4, 1.02f, -0.01f, 11, isMe = false),
    CrewMember("Bert", 8, 0.94f, -0.05f, 16, isMe = false),
    CrewMember("Jason", 7, 0.93f, -0.05f, 16, isMe = false),
    CrewMember("Vasko", 4, 0.88f, 0.03f, 22, isMe = false),
    CrewMember("Jesse", 2, 0.81f, -0.04f, 28, isMe = false),
    CrewMember("Mitja", 0, null, null, null, isMe = false),
)

@Composable
private fun CrewInShell(theme: ThemePref, members: List<CrewMember>) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.CREW, showBar = true, onSelectTab = {}) {
            CrewContent(
                ui = CrewUi(members, S.crewSummary(members.size, 8)),
                sort = CrewSort.DGR,
                onSort = {},
                onOpenPlayer = {},
                onManagePlayers = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun CrewDaylight() = CrewInShell(ThemePref.LIGHT, Season)
@PreviewTest @PhonePreviews @Composable fun CrewNeon() = CrewInShell(ThemePref.DARK, Season)
@PreviewTest @PhonePreviews @Composable fun CrewSun() = CrewInShell(ThemePref.HIGH_CONTRAST, Season)
@PreviewTest @PhonePreviews @Composable fun CrewEmptyDaylight() = CrewInShell(ThemePref.LIGHT, emptyList())
