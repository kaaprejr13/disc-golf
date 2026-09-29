package com.discgolf.ljubljana.ui.screens.setup

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.ChallengerMode
import com.discgolf.ljubljana.data.RoundFormat
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.Tab

// Play setup (canvas: Play-Setup-1, Play-Setup-2) with the group's names on the par-58 course.

private val Crew = listOf("Aleks", "Bodo", "Bert", "Jesse", "Ted", "Jason", "Vasko")

private fun newRound(challenger: ChallengerMode? = null, format: RoundFormat = RoundFormat.FULL) = NewRoundUi(
    courseName = "Ljubljana",
    holes = 18,
    par = 58,
    rematch = listOf("Aleks", "Bodo", "Bert", "Jesse"),
    formats = listOf(
        FormatOption(RoundFormat.FULL, RoundFormat.FULL.title(18), 58),
        FormatOption(RoundFormat.FRONT, RoundFormat.FRONT.title(18), 28),
        FormatOption(RoundFormat.BACK, RoundFormat.BACK.title(18), 30),
        FormatOption(RoundFormat.REVERSE, RoundFormat.REVERSE.title(18), 58),
    ),
    format = format,
    challenger = challenger,
    players = Crew.mapIndexed { i, n -> PlayerChoice(n, i < 4) },
    minPlayers = 1,
)

@Composable
private fun NewRoundInShell(theme: ThemePref, ui: () -> NewRoundUi) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = true, onSelectTab = {}) {
            NewRoundScreen(ui = ui(), onAction = {})
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun NewRoundDaylight() = NewRoundInShell(ThemePref.LIGHT) { newRound() }
@PreviewTest @PhonePreviews @Composable fun NewRoundNeonChallenger() = NewRoundInShell(ThemePref.DARK) { newRound(ChallengerMode.JOKER_HOLES) }
@PreviewTest @PhonePreviews @Composable fun NewRoundSunBackNine() = NewRoundInShell(ThemePref.HIGH_CONTRAST) { newRound(format = RoundFormat.BACK) }

@Composable
private fun TeeOrderInShell(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = false, onSelectTab = {}) {
            val four = listOf("Aleks", "Bodo", "Bert", "Jesse")
            TeeOrderScreen(
                ui = TeeOrderUi(
                    subtitle = "Ljubljana · ${RoundFormat.FULL.title(18)} · 4",
                    order = listOf("Aleks", "Bert", "Jesse", "Bodo"),
                    predictions = PredictionsUi(four, picking = "Bodo", winner = "Bodo", loser = null, done = setOf("Aleks")),
                ),
                onAction = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun TeeOrderDaylight() = TeeOrderInShell(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun TeeOrderNeon() = TeeOrderInShell(ThemePref.DARK)

@Composable
private fun NoCourses(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = true, onSelectTab = {}) { NoCoursesScreen(onAddCourse = {}) }
    }
}

@PreviewTest @PhonePreviews @Composable fun NewRoundNoCourses() = NoCourses(ThemePref.LIGHT)
