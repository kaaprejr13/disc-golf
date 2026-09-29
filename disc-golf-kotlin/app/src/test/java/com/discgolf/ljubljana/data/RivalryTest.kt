package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The tale of the tape between two players. */
class RivalryTest {

    private val holes = listOf(3, 3, 3, 4).mapIndexed { i, p -> HoleData(i + 1, p) }
    private fun card(name: String, scores: List<Int>) = PlayerGameResult(name, scores, scores.sum(), scores.sum() - 13)
    private fun round(id: Long, a: List<Int>, b: List<Int>, half: String? = null) =
        GameRecord(id = id, courseId = "lj", players = listOf(card("Aleks", a), card("Bodo", b)), halfRound = half, courseHoles = holes)

    private val history = listOf(
        round(1, listOf(3, 3, 3, 4), listOf(3, 4, 3, 4)),      // Aleks by 1: holes 1–0, 3 halved
        round(2, listOf(2, 3, 5, 4), listOf(3, 3, 3, 4)),      // Bodo by 1: birdie + double for Aleks
        round(3, listOf(3, 3, 3, 3), listOf(4, 4, 4, 6)),      // Aleks by 6
        round(4, listOf(3, 3, 3, 3), listOf(3, 3, 3, 3), half = "first"), // not counted
    )

    @Test fun meetingsAreCountedRoundsNewestFirst() {
        val t = rivalryTape(history, "Aleks", "Bodo") { it.courseHoles }
        assertEquals(listOf(3L, 2L, 1L), t.meetings.map { it.gameId })
        assertEquals(2, t.wins); assertEquals(1, t.losses); assertEquals(0, t.ties)
        assertEquals(Triple(6, 1, 5), Triple(t.aHoles, t.bHoles, t.halved))
    }

    @Test fun birdiesDoublesMarginsAndStreak() {
        val t = rivalryTape(history, "Aleks", "Bodo") { it.courseHoles }
        assertEquals(2, t.aBirdies)       // hole 1 in round 2, hole 4 in round 3
        assertEquals(1, t.aDoubles)       // the 5 on a par 3
        assertEquals(1, t.bDoubles)       // the 6 on the par 4
        assertEquals(8f / 3, t.avgMargin, 0.001f)
        assertEquals(2L, t.closest?.gameId)  // margin 1 both ways: the newest
        assertEquals("Aleks" to 1, t.streak)
        val m = t.meetings.last()
        assertEquals(Pair(6, 7), m.aFront to m.bFront)
    }

    @Test fun noMeetingsNoStreak() {
        val t = rivalryTape(history, "Aleks", "Ted") { it.courseHoles }
        assertEquals(0, t.meetings.size)
        assertNull(t.streak)
        assertNull(t.closest)
    }
}
