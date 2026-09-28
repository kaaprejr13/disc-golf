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
