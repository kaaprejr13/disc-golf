package com.discgolf.ljubljana.ui.screens.home

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.AppShell
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.viewmodel.Tab

// Home (canvas: Home-Light, Home-Dark, Home-Empty) and the first run, with the group's names.

private fun tr(en: String, si: String) = if (S.lang == Lang.SI) si else en

private fun aleks() = HomeUi(
    dayLine = tr("Saturday · Ljubljana", "Sobota · Ljubljana"),
    greeting = S.hi("Aleks"),
    resume = null,
    hero = HeroUi(1.14f, 0.06f, listOf(1.08f, 1.11f, 1.02f, 1.16f, 1.12f, 1.20f, 1.14f, 1.25f)),
    tiles = listOf(
        HomeTileUi(S.winStreakLabel, "3", S.winsInRow(3), HomeTileIcon.STREAK, HomeAction.OpenProfile),
        HomeTileUi(S.versus("Bodo"), "4–1", S.beltHolder, HomeTileIcon.BELT, HomeAction.OpenRival("Bodo")),
        HomeTileUi(S.courseRecordLabel, "61", "(+3) · Aleks", HomeTileIcon.RECORD, HomeAction.OpenCourse),
        HomeTileUi(S.beersOwedLabel, "3", S.owesYou("Jesse"), HomeTileIcon.BEER, HomeAction.OpenBanter, valueIsBeer = true),
    ),
    feed = listOf(
        FeedRowUi("a", tr("Ted won at Ljubljana", "Ted je zmagal v Ljubljani"), "64 (+6) · 25 Sep", HomeTileIcon.RECORD, 1L),
        FeedRowUi("b", tr("Jason took the belt from Vasko", "Jason je Vasku vzel pas"), tr("Rivalry belt · 25 Sep", "Pas rivalstva · 25. sep."), HomeTileIcon.BELT, 2L),
    ),
    feedNew = 2,
    goal = 12 to 20,
    challenge = ChallengeUi(S.monthChallenge(tr("September", "September")), tr("Birdie Hunt", "Lov na birdieje"), tr("Birdies by anyone in the group", "Birdieji celotne skupine"), 21, 30, tr("21 / 30 · 2 days left", "21 / 30 · še 2 dni")),
    onThisDay = null,
    pickMe = null,
    noRounds = false,
    defaultCourse = "Ljubljana",
)

@Composable
private fun HomeInShell(theme: ThemePref, ui: () -> HomeUi) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        AppShell(selected = Tab.HOME, showBar = true, onSelectTab = {}) { HomeScreen(ui(), onAction = {}) }
    }
}

@PreviewTest @PhonePreviews @Composable fun HomeDaylight() = HomeInShell(ThemePref.LIGHT) { aleks() }
@PreviewTest @PhonePreviews @Composable fun HomeNeon() = HomeInShell(ThemePref.DARK) { aleks() }
@PreviewTest @PhonePreviews @Composable fun HomeResumeSun() = HomeInShell(ThemePref.HIGH_CONTRAST) {
    aleks().copy(resume = ResumeUi("Ljubljana", 9, 18), feed = emptyList())
}
@PreviewTest @PhonePreviews @Composable fun HomePickMe() = HomeInShell(ThemePref.LIGHT) {
    aleks().copy(
        greeting = S.welcomeCrew, hero = null, tiles = emptyList(), feed = emptyList(), goal = null, challenge = null,
        pickMe = PickMeUi(listOf("Aleks", "Bodo", "Bert", "Jesse", "Ted", "Jason", "Vasko"), 38),
        defaultCourse = "Ljubljana · par 58",
    )
}

@Composable
private fun FirstRun(theme: ThemePref, step: Int) {
    PreviewLanguage()
    DiscGolfTheme(theme) {
        when (step) {
            1 -> FirstRunStep(1, S.whoAreYou, S.whoAreYouBody, S.continueText, {}, S.skip, {}) {
                WhoAreYou(listOf("Aleks", "Bodo", "Bert", "Jesse", "Ted", "Jason", "Vasko"), me = "Aleks", onPick = {})
            }
            2 -> FirstRunStep(2, S.yourCrew, S.yourCrewBody, S.continueText, {}, S.skip, {}) {
                YourCrew(listOf("Bodo", "Bert", "Jesse", "Ted"), onAdd = {})
            }
            else -> FirstRunStep(3, S.joinGroup, S.joinGroupBody, S.connectFinish, {}, S.playSolo, {}, ctaEnabled = false) {
                GroupCode("", error = false, onCode = {})
            }
        }
    }
}

@PreviewTest @PhonePreviews @Composable fun FirstRun1() = FirstRun(ThemePref.LIGHT, 1)
@PreviewTest @PhonePreviews @Composable fun FirstRun2() = FirstRun(ThemePref.LIGHT, 2)
@PreviewTest @PhonePreviews @Composable fun FirstRun3Neon() = FirstRun(ThemePref.DARK, 3)
