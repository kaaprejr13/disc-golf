package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Formats, challenger rules and the rematch line-up of the new-round screen. */
class RoundSetupTest {

    private val course = CourseData(id = "lj", name = "Ljubljana", holes = (1..18).map { HoleData(it, if (it in setOf(9, 13, 15, 18)) 4 else 3) })
    private val numbers = { plan: RoundPlan -> plan.holes.map { it.number } }

    @Test fun formatsPlayTheirHolesInOrder() {
        assertEquals((1..18).toList(), numbers(planRound(course, RoundFormat.FULL, null)))
        assertEquals((1..9).toList(), numbers(planRound(course, RoundFormat.FRONT, null)))
        assertEquals((10..18).toList(), numbers(planRound(course, RoundFormat.BACK, null)))
        assertEquals((10..18).toList() + (1..9).toList(), numbers(planRound(course, RoundFormat.REVERSE, null)))
        assertEquals(28, RoundFormat.FRONT.holesOf(course).sumOf { it.par })
        assertEquals(30, RoundFormat.BACK.holesOf(course).sumOf { it.par })
    }

    @Test fun halfRoundIsStoredTheWayOldRecordsAre() {
        assertNull(planRound(course, RoundFormat.FULL, null).halfRound)
        assertEquals("first", planRound(course, RoundFormat.FRONT, null).halfRound)
        assertEquals("second", planRound(course, RoundFormat.BACK, null).halfRound)
        assertEquals("reverse", planRound(course, RoundFormat.REVERSE, null).halfRound)
        RoundFormat.entries.forEach { assertEquals(it, RoundFormat.fromHalfRound(it.halfRound)) }
    }

    @Test fun reverseNineRuleOverridesTheFormatAndJokersPickThreePositions() {
        val reversed = planRound(course, RoundFormat.FRONT, ChallengerMode.REVERSE_NINE)
        assertEquals(10, reversed.holes.first().number)
        assertEquals(18, reversed.holes.size)
        val jokers = planRound(course, RoundFormat.FRONT, ChallengerMode.JOKER_HOLES) { n -> listOf(1, 5, n) }
        assertEquals(listOf(1, 5, 9), jokers.jokerHoles)
        assertEquals(emptyList<Int>(), planRound(course, RoundFormat.FULL, ChallengerMode.PUTTERS_ONLY).jokerHoles)
        val real = planRound(course, RoundFormat.FULL, ChallengerMode.JOKER_HOLES).jokerHoles
        assertEquals(3, real.distinct().size)
        assert(real.all { it in 1..18 })
    }

    @Test fun shortCoursesOnlyOfferTheFullRound() {
        assertEquals(RoundFormat.entries, formatsFor(course))
        assertEquals(listOf(RoundFormat.FULL), formatsFor(CourseData(holes = (1..3).map { HoleData(it, 3) })))
    }

    @Test fun rematchIsTheNewestRoundsPeopleWithPairsSplit() {
        val saved = listOf("Aleks", "Bodo", "Bert", "Jesse", "Ted")
        val history = listOf(
            GameRecord(id = 1, courseId = "old", players = listOf(PlayerGameResult("Ted"))),
            GameRecord(id = 3, courseId = "lj", players = listOf(PlayerGameResult("Bodo & Aleks"), PlayerGameResult("Jesse & Gone"))),
            GameRecord(id = 2, courseId = "lj", players = listOf(PlayerGameResult("Bert"))),
        )
        assertEquals(Rematch("lj", listOf("Bodo", "Aleks", "Jesse")), lastRematch(history, saved))
        assertNull(lastRematch(emptyList(), saved))
    }

    @Test fun newRoundsStartOnTheLastCourseStillAround() {
        val other = CourseData(id = "other")
        val history = listOf(GameRecord(id = 5, courseId = "lj"))
        assertEquals("lj", defaultCourse(history, listOf(other, course))?.id)
        assertEquals("other", defaultCourse(listOf(GameRecord(id = 5, courseId = "gone")), listOf(other, course))?.id)
        assertNull(defaultCourse(history, emptyList()))
    }

    @Test fun pairsRulesNeedTwoPlayers() {
        assertEquals(1, minPlayers(null))
        assertEquals(2, minPlayers(ChallengerMode.BEST_DISC))
        assertEquals(1, minPlayers(ChallengerMode.JOKER_HOLES))
    }
}
