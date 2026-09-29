package com.discgolf.ljubljana.ui.screens.stats

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.LeaderboardMetric
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.StatsTab
import com.discgolf.ljubljana.viewmodel.Tab

// Stats (canvas: Stats-Table, Stats-Rounds, Stats-Courses, Stats-Banter, Stats-HallOfChampions).

private fun table() = TableUi(
    metric = LeaderboardMetric.POINTS,
    arrowsLine = S.arrowsAfter("13 Jun"),
    qualified = listOf(
        TableRowUi(1, "Aleks", true, S.bestRel("+3"), "38", 8, 8, 1.14f, 0, null),
        TableRowUi(2, "Bodo", false, S.bestRel("+5"), "18", 5, 0, 1.09f, 1, null),
        TableRowUi(3, "Ted", false, S.bestRel("+12"), "18", 4, 0, 1.02f, 1, null),
        TableRowUi(4, "Bert", false, S.bestRel("+15"), "18", 8, 0, 0.94f, -2, null),
        TableRowUi(5, "Jason", false, S.bestRel("+13"), "13", 7, 0, 0.93f, 0, null),
    ),
    unqualified = listOf(TableRowUi(null, "Jesse", false, S.bestRel("+18"), "2", 2, 0, 0.81f, null, S.roundsOfMin(2, 3))),
    minRounds = 3,
    acePot = 38,
    championLine = "2026 · ${S.inProgress}",
    championSub = S.crownedOn("1 Jan 2027"),
    wrappedLine = S.yourSeason(2026),
)

private fun months() = listOf(
    MonthUi("June 2026 · ${S.rounds(2)}", listOf(
        RoundRowUi(1, "13", "SAT", "Aleks", 62, 4, 6, true, false, "Ted snatches the belt from Bodo", listOf(0, -1, 0, 1, 0, 0, 0, 0, 1, 0, 1, 0, 1, 1, 0, 1, 0, 0)),
        RoundRowUi(2, "8", "MON", "Aleks", 61, 3, 6, true, true, null, listOf(0, 0, 0, 0, -1, 0, 0, 1, 0, 0, 0, 0, 1, 1, 0, 0, 2, 0)),
    )),
)

private fun course() = CourseUi(
    courses = listOf("lj" to "Ljubljana"),
    selectedId = "lj",
    name = "Disc Golf Ljubljana",
    line = "18 holes · par 58 · 1795 m",
    home = true,
    rounds = 8, cards = 38, avgCard = 75.0f, avgVsPar = 17.0f, aces = 0,
    records = listOf(RecordUi("Lowest round", "61 (+3)", "Aleks", "18 Apr"), RecordUi("Most birdies", "3", "Aleks", "8 Jun")),
    holes = (1..18).map { HoleRowUi(it, if (it in setOf(9, 14, 17, 18)) 4 else 3, 60 + it * 5, 3.5f + it % 3 * 0.4f, 0.5f + it % 3 * 0.4f - (if (it == 6) 0.6f else 0f), if (it == 6) 0.21f else 0.03f, if (it % 4 == 0) "Bodo" else "Aleks") },
)

@Composable
private fun Hub(theme: ThemePref, tab: StatsTab) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.STATS, showBar = true, onSelectTab = {}) {
            StatsHub(S.statsLine("Season 2026", 8, "Ljubljana"), listOf(2026, 2025), 2026, {}, tab, {}) {
                when (tab) {
                    StatsTab.TABLE -> tableTab(table(), {}, {}, {}, {}, {})
                    StatsTab.ROUNDS -> roundsTab(months(), 2, {}, {})
                    StatsTab.COURSES -> coursesTab(course(), HoleSort.NUMBER, 9, "Group avg 5.2 · Your best 4 · King of the hole: Bodo", {}, {}, {})
                }
            }
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun StatsTableDaylight() = Hub(ThemePref.LIGHT, StatsTab.TABLE)
@PreviewTest @PhonePreviews @Composable fun StatsTableNeon() = Hub(ThemePref.DARK, StatsTab.TABLE)
@PreviewTest @PhonePreviews @Composable fun StatsRoundsDaylight() = Hub(ThemePref.LIGHT, StatsTab.ROUNDS)
@PreviewTest @PhonePreviews @Composable fun StatsCoursesSun() = Hub(ThemePref.HIGH_CONTRAST, StatsTab.COURSES)

@Composable
private fun Banter(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.STATS, showBar = true, onSelectTab = {}) {
            BanterScreen(
                BanterUi(
                    subtitle = "Season 2026 · ${S.banterSub}",
                    challenge = ChallengeCardUi("September challenge", S.daysLeft(3), "Get Out There", "Rounds played by the group", 0, 4, "October: Birdie Hunt"),
                    acePot = AcePotUi(38, "No ace yet in 8 rounds", null, listOf("Aleks" to 8, "Bert" to 8, "Jason" to 7, "Bodo" to 5)),
                    belts = listOf(BeltUi("Aleks", "Bert", 8), BeltUi("Aleks", "Jason", 7), BeltUi("Bodo", "Bert", 5)),
                    debts = listOf(DebtUi("Bert", "Aleks", 8), DebtUi("Jason", "Aleks", 7)),
                    oracle = emptyList(),
                    mvp = emptyList(),
                ),
                onBack = {}, onPlayer = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun BanterDaylight() = Banter(ThemePref.LIGHT)

@Composable
private fun Hall(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.STATS, showBar = true, onSelectTab = {}) {
            HallOfChampionsScreen(
                HallUi("Season 2026", "Aleks", true, "8 wins · 8 rounds", "1.14", "38", S.leadBy("20", "Bodo & Ted"), S.daysLeftSeason(94), S.endsOn("31 Dec 2026"),
                    emptyList(), S.firstChampionOn("1 Jan 2027"), 3),
                onBack = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun HallNeon() = Hall(ThemePref.DARK)
