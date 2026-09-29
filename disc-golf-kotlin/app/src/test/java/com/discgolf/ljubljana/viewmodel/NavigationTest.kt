package com.discgolf.ljubljana.viewmodel

import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.data.Screen.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bottom-bar navigation: one back stack per tab, and every rule system back follows. */
class NavigationTest {

    private val TabNav.screens: List<Screen> get() = stack.map { it.screen }
    private fun TabNav.screensOf(t: Tab): List<Screen> = stacks.getValue(t).map { it.screen }
    private fun BackStep.nav(): TabNav = (this as BackStep.To).nav

    // ── Roots and ownership ────────────────────────────────────────────────

    @Test fun tabsStartOnTheirOwnScreen() {
        assertEquals(HOME, Tab.HOME.root)
        assertEquals(SELECT_COURSE, Tab.PLAY.root)
        assertEquals(LEADERBOARD, Tab.STATS.root) // the canvas' Stats tab lands on the table
        assertEquals(CREW, Tab.CREW.root)
        val start = TabNav()
        Tab.entries.forEach { assertEquals(listOf(it.root), start.screensOf(it)) }
        assertEquals(HOME, start.screen)
        assertTrue(start.atTabRoot)
    }

    @Test fun everyScreenHasATabOrIsADetail() {
        for (s in Screen.entries) {
            val tab = s.homeTab
            val detail = s in setOf(GAME_DETAIL, PLAYER_DETAIL, HEAD_TO_HEAD, COURSE_STATS, MANAGE_PLAYERS, MANAGE_COURSES, EDIT_COURSE, TRASH)
            assertEquals("$s", detail, tab == null)
        }
        Tab.entries.forEach { assertEquals(it, it.root.homeTab) }
    }

    @Test fun theBarHidesOnlyInTheRoundAndOnThePoster() {
        val hidden = Screen.entries.filterNot { it.showsBottomBar }.toSet()
        assertEquals(setOf(ORDER, PLAY, SEASON_WRAPPED), hidden)
    }

    // ── go / select / back ─────────────────────────────────────────────────

    @Test fun detailScreensOpenInTheCurrentTabAndBackReturnsThere() {
        val nav = TabNav().select(Tab.STATS).go(PLAYER_DETAIL).go(HEAD_TO_HEAD)
        assertEquals(Tab.STATS, nav.tab)
        assertEquals(listOf(LEADERBOARD, PLAYER_DETAIL, HEAD_TO_HEAD), nav.screens)
        assertEquals(PLAYER_DETAIL, nav.back()!!.screen)
    }

    @Test fun aScreenOfAnotherTabSwitchesToItFromItsRoot() {
        // Resume round on Home lands in Play; History from the match report lands in Stats.
        val resumed = TabNav().go(PLAY)
        assertEquals(Tab.PLAY, resumed.tab)
        assertEquals(listOf(SELECT_COURSE, PLAY), resumed.screens)
        assertEquals(listOf(HOME), resumed.screensOf(Tab.HOME))
        // A tab left mid-way is started over, not appended to.
        val stale = TabNav().select(Tab.STATS).go(PLAYER_DETAIL).select(Tab.HOME)
        assertEquals(listOf(LEADERBOARD, HISTORY), stale.go(HISTORY).screens)
    }

    @Test fun manageAndTrashPagesStayInTheTabThatOpenedThem() {
        val fromSettings = TabNav().go(SETTINGS).go(MANAGE_PLAYERS)
        assertEquals(Tab.HOME, fromSettings.tab)
        assertEquals(listOf(HOME, SETTINGS, MANAGE_PLAYERS), fromSettings.screens)
        val fromCrew = TabNav().select(Tab.CREW).go(MANAGE_PLAYERS)
        assertEquals(Tab.CREW, fromCrew.tab)
        assertEquals(listOf(CREW, MANAGE_PLAYERS), fromCrew.screens)
    }

    @Test fun pushingAScreenAlreadyOnTheStackPopsBackToItWithTheNewArgs() {
        val bodo = DestArgs(player = "Bodo")
        val nav = TabNav().select(Tab.CREW)
            .go(PLAYER_DETAIL, args = DestArgs(player = "Aleks"))
            .go(HEAD_TO_HEAD, args = DestArgs(player = "Aleks", opponent = "Bodo"))
            .go(PLAYER_DETAIL, args = bodo)                  // Bodo's profile from the head-to-head
        assertEquals(listOf(CREW, PLAYER_DETAIL), nav.screens)
        assertEquals(bodo, nav.dest.args)
        // Saving a course goes back to the list it came from.
        val course = TabNav().go(SETTINGS).go(MANAGE_COURSES).go(EDIT_COURSE).go(MANAGE_COURSES)
        assertEquals(listOf(HOME, SETTINGS, MANAGE_COURSES), course.screens)
    }

    @Test fun tabsKeepTheirHistoryAndWhatItShowsAndReselectGoesToTheRoot() {
        val inStats = TabNav().select(Tab.STATS).go(PLAYER_DETAIL, args = DestArgs(player = "Bodo"))
        val away = inStats.select(Tab.CREW).go(PLAYER_DETAIL, args = DestArgs(player = "Aleks"))
        val back = away.select(Tab.STATS)
        assertEquals(PLAYER_DETAIL, back.screen)
        assertEquals("Bodo", back.dest.args.player)                     // not Aleks
        assertEquals("Aleks", back.select(Tab.CREW).dest.args.player)
        assertEquals(LEADERBOARD, back.select(Tab.STATS).screen)        // re-tap: root
    }

    @Test fun backAtATabRootGoesHomeAndHomeRootLeaves() {
        val crew = TabNav().select(Tab.CREW)
        assertEquals(Tab.HOME, crew.back()!!.tab)
        assertEquals(null, TabNav().back())
    }

    // ── The round ──────────────────────────────────────────────────────────

    private val round = TabNav().go(SELECT_COURSE).go(GAME_MODE).go(SETUP).go(ORDER).go(PLAY)

    @Test fun roundFlowStaysInPlayAndDoesNotGrowPerHole() {
        assertEquals(Tab.PLAY, round.tab)
        assertEquals(listOf(SELECT_COURSE, GAME_MODE, SETUP, ORDER, PLAY), round.screens)
        // Holes are saved on the hole screen itself: the stack doesn't change from hole to hole.
        val next = round.go(PLAY, Nav.REPLACE)
        assertEquals(round.screens, next.screens)
        val done = next.go(SUMMARY, Nav.RESET)
        assertEquals(listOf(SELECT_COURSE, SUMMARY), done.screens)
    }

    @Test fun backMidRoundIsTheScreensToAsk() {
        assertEquals(BackStep.ScreenHandlesIt, round.backFrom(currentHole = 2))
        assertEquals(BackStep.ScreenHandlesIt, round.backFrom(currentHole = 18))
        assertFalse(round.shellTakesBack(currentHole = 2))
    }

    @Test fun backOnHoleOneReturnsToTheTeeOrder() {
        assertEquals(listOf(SELECT_COURSE, GAME_MODE, SETUP, ORDER), round.backFrom(currentHole = 1).nav().screens)
        // A resumed round never saw the tee order: it replaces the hole screen.
        val resumed = TabNav().go(PLAY)
        assertEquals(listOf(SELECT_COURSE, ORDER), resumed.backFrom(currentHole = 1).nav().screens)
        assertTrue(resumed.shellTakesBack(currentHole = 1))
    }

    @Test fun backFromTheMatchReportGoesHomeAndStartsPlayOver() {
        val report = round.go(SUMMARY, Nav.RESET)
        val home = report.backFrom(currentHole = 18).nav()
        assertEquals(Tab.HOME, home.tab)
        assertEquals(listOf(HOME), home.screens)
        assertEquals(listOf(SELECT_COURSE), home.screensOf(Tab.PLAY))   // next Play tap: new setup
        // A player opened from the report goes back to the report first.
        val player = report.go(PLAYER_DETAIL)
        assertEquals(SUMMARY, player.backFrom(currentHole = 18).nav().screen)
    }

    @Test fun backPopsEverywhereElseAndLeavesOnlyFromHomesRoot() {
        assertEquals(LEADERBOARD, TabNav().select(Tab.STATS).go(HISTORY).backFrom(1).nav().screen)
        assertEquals(Tab.HOME, TabNav().select(Tab.CREW).backFrom(1).nav().tab)
        assertEquals(BackStep.LeaveApp, TabNav().backFrom(1))
        assertFalse(TabNav().shellTakesBack(1))
    }
}
