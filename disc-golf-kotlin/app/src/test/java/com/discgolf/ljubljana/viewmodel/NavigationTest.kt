package com.discgolf.ljubljana.viewmodel

import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.data.Screen.*
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {
    private fun path(vararg s: Screen) = listOf(*s)

    @Test fun backReturnsToWhereYouCameFrom() {
        // Player opened from the Leaderboard goes back to the Leaderboard, not History.
        val stack = path(HOME).navigate(LEADERBOARD).navigate(PLAYER_DETAIL)
        assertEquals(path(HOME, LEADERBOARD), stack.popped())
        val fromHome = path(HOME).navigate(GAME_DETAIL)
        assertEquals(path(HOME), fromHome.popped())
    }

    @Test fun navigatingToAScreenAlreadyOnTheStackPopsBackToIt() {
        val stack = path(HOME, SETTINGS, MANAGE_COURSES, EDIT_COURSE)
        assertEquals(path(HOME, SETTINGS, MANAGE_COURSES), stack.navigate(MANAGE_COURSES)) // save course
    }

    @Test fun roundHopsReplaceAndTheResultResets() {
        val setup = path(HOME).navigate(SELECT_COURSE).navigate(GAME_MODE).navigate(SETUP).navigate(ORDER).navigate(PLAY)
        val betweenHoles = setup.navigate(ORDER_NEXT, Nav.REPLACE)
        assertEquals(path(HOME, SELECT_COURSE, GAME_MODE, SETUP, ORDER, ORDER_NEXT), betweenHoles)
        assertEquals(setup, betweenHoles.navigate(PLAY, Nav.REPLACE))                 // stack doesn't grow per hole
        assertEquals(path(HOME, SUMMARY), setup.navigate(SUMMARY, Nav.RESET))
        assertEquals(path(HOME), setup.navigate(HOME))
    }

    @Test fun theStackNeverEmpties() {
        assertEquals(path(HOME), path(HOME).popped())
        assertEquals(path(HOME, PLAY), emptyList<Screen>().navigate(PLAY, Nav.REPLACE))
    }
}

class TabNavTest {
    @Test fun detailScreensOpenInTheCurrentTabAndBackReturnsThere() {
        val nav = TabNav().select(Tab.STATS).go(PLAYER_DETAIL).go(HEAD_TO_HEAD)
        assertEquals(Tab.STATS, nav.tab)
        assertEquals(listOf(HISTORY, PLAYER_DETAIL, HEAD_TO_HEAD), nav.stack)
        assertEquals(PLAYER_DETAIL, nav.back()!!.screen)
    }

    @Test fun aScreenOfAnotherTabSwitchesToIt() {
        val nav = TabNav().go(PLAY)                      // Resume round on Home
        assertEquals(Tab.PLAY, nav.tab)
        assertEquals(listOf(SELECT_COURSE, PLAY), nav.stack)
        assertEquals(listOf(HOME), nav.stacks.getValue(Tab.HOME))
    }

    @Test fun tabsKeepTheirHistoryAndReselectGoesToTheRoot() {
        val inStats = TabNav().select(Tab.STATS).go(GAME_DETAIL)
        val away = inStats.select(Tab.CREW)
        assertEquals(GAME_DETAIL, away.select(Tab.STATS).screen)            // restored
        assertEquals(HISTORY, away.select(Tab.STATS).select(Tab.STATS).screen) // re-tap: root
    }

    @Test fun backAtATabRootGoesHomeAndHomeRootLeaves() {
        val crew = TabNav().select(Tab.CREW)
        assertEquals(Tab.HOME, crew.back()!!.tab)
        assertEquals(null, TabNav().back())
    }

    @Test fun roundFlowStaysInPlayAndResultsResetIt() {
        val round = TabNav().go(SELECT_COURSE).go(GAME_MODE).go(SETUP).go(ORDER).go(PLAY)
        assertEquals(Tab.PLAY, round.tab)
        val next = round.go(ORDER_NEXT, Nav.REPLACE).go(PLAY, Nav.REPLACE)
        assertEquals(round.stack, next.stack)                                  // no growth per hole
        val done = next.go(SUMMARY, Nav.RESET)
        assertEquals(listOf(SELECT_COURSE, SUMMARY), done.stack)
        assertEquals(listOf(SELECT_COURSE), done.resetTab(Tab.PLAY).stack)
    }
}
