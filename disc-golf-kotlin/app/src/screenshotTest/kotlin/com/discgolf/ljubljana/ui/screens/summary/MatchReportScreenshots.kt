package com.discgolf.ljubljana.ui.screens.summary

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.Tab

// The match report (canvas: MatchReport-Light, MatchReport-Dark): a six-player round on the
// par-58 course, Aleks winning by 12.

private fun tr(en: String, si: String) = if (S.lang == Lang.SI) si else en

private val Holes = listOf(3, 3, 3, 3, 3, 3, 3, 3, 4, 3, 3, 3, 4, 3, 4, 3, 3, 4).mapIndexed { i, p -> HoleData(i + 1, p) }

private fun report() = MatchReportUi(
    title = S.matchReport,
    subtitle = tr("13 Jun 2026 · Ljubljana", "13. jun. 2026 · Ljubljana"),
    headline = S.winsBy("Aleks", 12),
    line = S.reportSub(6, 58, "1.16"),
    streak = 3,
    challenger = null,
    counted = true,
    podium = listOf(PodiumUi(1, "Aleks", 62, 4), PodiumUi(2, "Ted", 74, 16), PodiumUi(3, "Bodo", 78, 20)),
    rows = listOf(
        ReportRowUi(1, "Aleks", true, 62, 4, 1.16f, false),
        ReportRowUi(2, "Ted", false, 74, 16, 1.01f, false),
        ReportRowUi(3, "Bodo", false, 78, 20, 0.97f, false),
        ReportRowUi(4, "Vasko", false, 79, 21, 0.91f, true),
        ReportRowUi(5, "Bert", false, 81, 23, 0.90f, false),
        ReportRowUi(6, "Jason", false, 83, 25, 0.89f, false),
    ),
    changes = listOf(
        tr("Ted snatches the belt from Bodo", "Ted vzame pas Bodoju"),
        tr("Vasko smashes a personal best: 79, was 85", "Vasko podre osebni rekord: 79, prej 85"),
        tr("Bert owes Aleks another beer — 3 on the tab", "Bert dolguje Aleksu še eno pivo — 3 na računu"),
        tr("Nobody can stop Aleks: 3 wins in a row", "Aleksa nihče ne ustavi: 3 zmage zapored"),
    ),
    badges = listOf(tr("Vasko unlocks Breaking the Seal", "Vasko odklene Prvi pečat")),
    awards = listOf(
        AwardLineUi("Aleks", 4, "MVP", true),
        AwardLineUi("Bodo", 3, tr("Spectacular Implosion", "Spektakularen zlom"), false),
    ),
    awardsTotal = 14,
    net = NetUi(S.winsNet("Vasko"), S.netCalc(79, 22, 57), listOf("Aleks" to 1, "Ted" to 5), listOf("62−3", "74−11")),
    predictions = listOf(
        PredictionUi("Ted", 2, 2, "Aleks" to true, "Jason" to true),
        PredictionUi("Aleks", 1, 2, "Aleks" to true, "Bert" to false),
    ),
    predictionsNote = S.actualPodium("Aleks", "Jason"),
    mvp = MvpUi(listOf("Aleks", "Ted", "Bodo", "Vasko", "Bert", "Jason"), "Ted", 1),
    holes = Holes,
    cards = listOf(
        ScorecardRow("Aleks", listOf(3, 2, 3, 4, 3, 3, 3, 3, 3, 3, 4, 3, 4, 3, 4, 3, 4, 5)),
        ScorecardRow("Ted", listOf(4, 3, 4, 4, 3, 4, 4, 5, 4, 4, 4, 4, 5, 4, 5, 4, 4, 5)),
    ),
)

@Composable
private fun InShell(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.PLAY, showBar = true, onSelectTab = {}) { MatchReportScreen(report(), onAction = {}) }
    }
}

@PreviewTest @PhonePreviews @Composable fun MatchReportDaylight() = InShell(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun MatchReportNeon() = InShell(ThemePref.DARK)
