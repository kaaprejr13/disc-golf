package com.discgolf.ljubljana.ui.screens.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.data.stats.Moment
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.Tab

// The hole screen and its sheets (canvas: Hole-Light/Dark/Sun, ExitSheet, Scorecard,
// FinishReview, Ace) with the group's real names on a par-58 course.

private fun tr(en: String, si: String) = if (S.lang == Lang.SI) si else en

/** Ljubljana's 18 holes: par 58, hole 9 a 148 m par 4. */
private val Course = listOf(3, 3, 3, 4, 3, 3, 3, 3, 4, 3, 3, 3, 4, 3, 3, 3, 3, 4).mapIndexed { i, par ->
    HoleData(number = i + 1, par = par, distance = if (i == 8) 148 else 60 + i * 5, difficulty = if (i == 8) 4 else 2 + i % 3)
}

private fun holeNine(sun: Boolean = false) = HoleUi(
    courseName = "Ljubljana",
    holeNumber = 9,
    position = 9,
    holesTotal = 18,
    par = 4,
    distance = 148,
    difficulty = 4,
    intel = tr("Group avg 4.6 · Your best 3 · Bodo owns it", "Povprečje skupine 4,6 · Tvoj najboljši 3 · Bodojeva luknja"),
    standings = listOf(
        StandingUi("Bodo", -1, leader = true),
        StandingUi("Aleks", 1, leader = false),
        StandingUi("Bert", 2, leader = false),
        StandingUi("Jesse", 5, leader = false),
    ),
    rows = listOf(
        HoleRowUi("Aleks", 3, 26, 1),
        HoleRowUi("Bodo", 4, 24, -1),
        HoleRowUi("Bert", 5, 27, 2),
        HoleRowUi("Jesse", 4, 30, 5),
    ),
    banter = banterUi(Moment.BeltOnTheLine(holder = "Bodo", challenger = "Aleks", defenses = 2, gap = 2)),
    sunOn = sun,
)

@Composable
private fun HoleInShell(theme: ThemePref, ui: () -> HoleUi) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = false, onSelectTab = {}) {
            HoleScreen(ui = ui(), onAction = {}, snackbar = remember { SnackbarHostState() })
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun HoleDaylight() = HoleInShell(ThemePref.LIGHT) { holeNine() }
@PreviewTest @PhonePreviews @Composable fun HoleNeon() = HoleInShell(ThemePref.DARK) { holeNine() }
@PreviewTest @PhonePreviews @Composable fun HoleSun() = HoleInShell(ThemePref.HIGH_CONTRAST) { holeNine(sun = true) }

/** Six players on the last hole: standings scroll sideways, the CTA finishes the round. */
@PreviewTest @Preview(name = "Default", widthDp = 390, heightDp = 844, showBackground = true)
@Composable fun HoleLastSixPlayers() = HoleInShell(ThemePref.DARK) {
    val names = listOf("Aleks", "Bodo", "Ted", "Bert", "Jason", "Jesse")
    holeNine().copy(
        holeNumber = 18, position = 18, par = 4, distance = 131, difficulty = 3, intel = null,
        standings = names.mapIndexed { i, n -> StandingUi(n, i * 2 - 1, leader = i == 0) },
        rows = names.mapIndexed { i, n -> HoleRowUi(n, 4, 57 + i * 2, i * 2 - 1) },
        banter = null,
    )
}

// ── Sheets ──────────────────────────────────────────────────────────────────

@Composable
private fun OnSheet(theme: ThemePref, content: @Composable () -> Unit) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .background(if (theme == ThemePref.LIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh)
                .padding(top = Space.xl)
        ) { content() }
    }
}

@Composable
private fun ExitSheet(theme: ThemePref) = OnSheet(theme) {
    ExitSheetContent(ui = holeNine(), onKeepPlaying = {}, onLeave = {}, onDiscard = {})
}

@PreviewTest @PhonePreviews @Composable fun ExitSheetDaylight() = ExitSheet(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun ExitSheetNeon() = ExitSheet(ThemePref.DARK)

private val Cards = listOf(
    ScorecardRow("Aleks", listOf(3, 4, 3, 5, 2, 3, 3, 3) + List(10) { null }),
    ScorecardRow("Bodo", listOf(3, 3, 2, 4, 3, 3, 3, 3) + List(10) { null }),
    ScorecardRow("Bert", listOf(4, 3, 3, 4, 3, 4, 3, 3) + List(10) { null }),
    ScorecardRow("Jesse", listOf(3, 5, 3, 5, 3, 4, 4, 3) + List(10) { null }),
)

@Composable
private fun ScorecardSheet(theme: ThemePref) = OnSheet(theme) {
    ScorecardSheetContent(
        saved = 8, holes = Course, rows = Cards, currentIndex = 8,
        fix = ScoreFix(row = 3, hole = 1, value = 4),
        onCellClick = { _, _ -> }, onFixChange = {}, onSaveFix = {}, onClose = {},
    )
}

@PreviewTest @PhonePreviews @Composable fun ScorecardSheetDaylight() = ScorecardSheet(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun ScorecardSheetSun() = ScorecardSheet(ThemePref.HIGH_CONTRAST)

@Composable
private fun Finish(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = false, onSelectTab = {}) {
            FinishReview(
                courseName = "Ljubljana",
                dateLabel = tr("18 Apr", "18. apr."),
                holesTotal = 18,
                rows = listOf(
                    FinishRowUi(1, "Bodo", 55, -3, 1.25f, record = true),
                    FinishRowUi(2, "Aleks", 61, 3, 1.13f),
                    FinishRowUi(2, "Bert", 61, 3, 1.13f),
                    FinishRowUi(4, "Jesse", 70, 12, 0.84f),
                ),
                lastHole = Course.last(),
                lastEntries = listOf(LastHoleEntry("Bodo", 3), LastHoleEntry("Aleks", 4), LastHoleEntry("Bert", 5), LastHoleEntry("Jesse", 7)),
                onBack = {}, onFullScorecard = {}, onSave = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun FinishReviewDaylight() = Finish(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun FinishReviewNeon() = Finish(ThemePref.DARK)

@Composable
private fun Ace(theme: ThemePref) = OnSheet(theme) {
    AceCard(
        name = "Bert", holeNumber = 6, distance = 49,
        potLine = tr("Ace pot: 14", "Blagajna za as: 14"),
        onConfirm = {}, onDismiss = {},
        modifier = Modifier.padding(Space.l),
    )
}

@PreviewTest @PhonePreviews @Composable fun AceDaylight() = Ace(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun AceSun() = Ace(ThemePref.HIGH_CONTRAST)
