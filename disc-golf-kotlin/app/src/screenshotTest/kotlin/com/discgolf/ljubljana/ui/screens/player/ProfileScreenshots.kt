package com.discgolf.ljubljana.ui.screens.player

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.Meeting
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.Tape
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.Tab

// Crew profile (canvas: Crew-Overview, Crew-Holes, Crew-Rivals) and head-to-head (Crew-H2H).

private fun header() = ProfileHeaderUi("Aleks", true, S.handicapRounds(3, 8), S.tablePos(1, "38"), 8, false)

private fun overview() = OverviewUi(
    dgr = 1.14f, form = 0.02f, bestDgr = 1.18f, trend = listOf(1.08f, 1.11f, 1.02f, 1.16f, 1.12f, 1.18f, 1.14f, 1.16f), trendCaption = S.allRoundsOf(8, 2026),
    bestRound = "61", bestRel = "+3", bestWhen = "18 Apr & 8 Jun", avg = "63.4", avgRel = "+5.4", spread = "±2.1", range = S.rangeOf("+3", "+9"),
    front = 1.3f, back = 4.1f,
    coach = listOf("Rated 1.14 — comfortably above the group average.", "Hole 6 is your playground (−0.5 vs par)."), coachFrom = S.fromRounds(8),
    sgTop = listOf(Triple("Hole 14", "par 4 · 195 m", 1.11f), Triple("Hole 12", "par 3 · 102 m", 1.02f)), sgLeast = listOf("Hole 3" to 0.24f),
    goalLine = S.roundsSoFar(8, 2026), goal = null,
)

private fun holes() = HolesUi(
    cells = (1..18).map { HoleCellUi(it, 3, listOf(0f, 0.4f, 0.1f, 0.4f, -0.1f, -0.5f, 0.4f, 0.1f, 0.5f, 0.8f, -0.1f, 0.4f, 0.8f, 0.6f, 0f, 1f, 0f, 0.8f)[it - 1]) },
    rounds = 8,
    detail = HoleDetailUi(9, "par 4 · 148 m", 0.5f, "4.5", "5.2", "4", "Bodo"),
    kingsOf = listOf(1, 2, 4, 5, 6, 7, 8, 11, 12, 14, 15, 16, 17),
    dream = DreamUi(52, -6, listOf(3, 3, 3, 3, 2, 2, 2, 3, 4, 3, 2, 3, 3, 4, 2, 3, 3, 4), S.betterThanReal(9, 61)),
    targets = (1..6).map { TargetUi(it, 3, 3, it == 6) },
    kryptonite = null,
)

@Composable
private fun Profile(theme: ThemePref, tab: ProfileTab) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.CREW, showBar = true, onSelectTab = {}) {
            ProfileScreen(header(), tab, onAction = {}) {
                when (tab) {
                    ProfileTab.HOLES -> holesTab(holes()) {}
                    ProfileTab.RIVALS -> rivalsTab(RivalsUi("30–0", "6/6", 30, S.closestCall("17 May"), "${S.beltVs("Bodo")} · ${S.wonBy(1)}",
                        listOf(RivalRowUi("Bert", "8–0", S.closestBy(9), 8, S.owesYouN(8)), RivalRowUi("Bodo", "5–0", S.closestBy(1), 5, S.owesYouN(5))))) {}
                    else -> overviewTab(overview()) {}
                }
            }
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun ProfileOverviewDaylight() = Profile(ThemePref.LIGHT, ProfileTab.OVERVIEW)
@PreviewTest @PhonePreviews @Composable fun ProfileHolesNeon() = Profile(ThemePref.DARK, ProfileTab.HOLES)
@PreviewTest @PhonePreviews @Composable fun ProfileRivalsDaylight() = Profile(ThemePref.LIGHT, ProfileTab.RIVALS)

@Composable
private fun H2H(theme: ThemePref) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.CREW, showBar = true, onSelectTab = {}) {
            val meetings = listOf(
                Meeting(5, 62, 78, 4, 20, 10, 1, 7, 29, 41, 33, 37),
                Meeting(4, 61, 63, 3, 5, 5, 2, 11, 30, 31, 31, 32),
                Meeting(3, 67, 68, 9, 10, 5, 6, 7, 33, 31, 34, 37),
            )
            HeadToHeadScreen(
                tape = Tape("Aleks", "Bodo", meetings, 9, 2, 5, 11),
                sides = H2HSide("Aleks", true, "#1", 1.14f) to H2HSide("Bodo", false, "#2", 1.09f),
                dates = mapOf(5L to "13 Jun", 4L to "8 Jun", 3L to "17 May"),
                beltLine = S.beltOf("Aleks") to S.defenses(5),
                beerLine = "${S.owesName("Bodo")} Aleks" to 5,
                onBack = {}, onPlayer = {}, onRound = {},
            )
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun HeadToHeadDaylight() = H2H(ThemePref.LIGHT)
@PreviewTest @PhonePreviews @Composable fun HeadToHeadSun() = H2H(ThemePref.HIGH_CONTRAST)
