package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The counted-round rule, personal bests, player stats and award scoping (v1.2 fixes). */
class StatsAndAwardsTest {

    private val home = DEFAULT_COURSE.holes                       // 18 holes, par 58
    private val front9 = home.take(9)
    private val par72 = (1..18).map { HoleData(it, 4, 300, 3) }   // a custom 18-hole course

    /** A player line: [strokesOver] extra strokes spread over the first holes of [holes]. */
    private fun line(name: String, holes: List<HoleData>, strokesOver: Int): PlayerGameResult {
        val scores = holes.mapIndexed { i, h -> h.par + if (i < strokesOver) 1 else 0 }
        val total = scores.sum()
        return PlayerGameResult(name, scores, total, total - holes.sumOf { it.par })
    }

    private fun round(
        id: Long, holes: List<HoleData>, vararg lines: PlayerGameResult,
        courseId: String = DEFAULT_COURSE.id, half: String? = null, mode: String? = null
    ) = GameRecord(
        id = id, date = "d$id", courseId = courseId, courseName = "C", players = lines.toList(),
        challengerMode = mode, halfRound = half, courseHoles = holes
    )

    // ── isCounted ───────────────────────────────────────────────────────────
    @Test fun fullNormalRoundCounts() {
        assertTrue(round(1, home, line("A", home, 5)).isCounted)
    }

    @Test fun halfChallengerAndIncompleteRoundsDoNotCount() {
        assertFalse(round(1, front9, line("A", front9, 0), half = "first").isCounted)
        assertFalse(round(2, home, line("A", home, 0), mode = "putters_only").isCounted)
        val short = PlayerGameResult("B", listOf(3, 3), 6, 0)
        assertFalse(round(3, home, line("A", home, 0), short).isCounted)
        assertFalse(GameRecord(id = 4).isCounted)
    }

    // ── personal best ───────────────────────────────────────────────────────
    @Test fun halfRoundNeverBecomesAnEighteenHoleBest() {
        val history = listOf(
            round(1, home, line("A", home, 5)),                          // 63
            round(2, front9, line("A", front9, 0), half = "first")       // 27 — must be ignored
        )
        assertEquals(63, personalBest(history, "A", DEFAULT_COURSE.id))
    }

    @Test fun personalBestExcludesTheRoundJustPlayedAndOtherCourses() {
        val history = listOf(
            round(3, home, line("A", home, 2)),                          // 60, the round just played
            round(2, par72, line("A", par72, 0), courseId = "other"),    // 72 elsewhere
            round(1, home, line("A", home, 6))                           // 64
        )
        assertEquals(64, personalBest(history, "A", DEFAULT_COURSE.id, excludeGameId = 3))
        assertNull(personalBest(history, "Nobody", DEFAULT_COURSE.id))
    }

    // ── player stats ────────────────────────────────────────────────────────
    @Test fun playerStatsIgnoreHalfRoundsAndCompareTotalsOnTheMainCourse() {
        val history = listOf(
            round(4, front9, line("A", front9, 0), half = "second"),
            round(3, par72, line("A", par72, 0), courseId = "other"),
            round(2, home, line("A", home, 4)),                          // 62
            round(1, home, line("A", home, 8))                           // 66
        )
        val a = playerStats(history).single { it.name == "A" }
        assertEquals(3, a.games)                                         // half round excluded
        assertEquals(62, a.bestScore)                                    // not 27, not 72
        assertEquals(64f, a.avgScore, 0.001f)                            // main course only
        assertEquals(0, a.bestRelPar)                                    // relPar uses every counted round
    }

    // ── award scoping ───────────────────────────────────────────────────────
    private fun views(holes: List<HoleData>, vararg lines: PlayerGameResult) =
        lines.map { MatchPlayerView(it.name, it.total, it.relPar, 1.0f, it.scores, holes) }

    private fun ids(awards: Map<String, List<MatchAwardDef>>, name: String) = awards[name].orEmpty().map { it.id }

    @Test fun subSixtyFiveNeedsAFullRoundOnTheHomeCourse() {
        // B (63) breaks 65 without being MVP, so the per-player cap of 4 cards doesn't hide it.
        val fullHome = MatchAwards.assign(views(home, line("A", home, 3), line("B", home, 5)),
            MatchRound(full = true, homeCourse = true))
        assertTrue("sub_65_sniper" in ids(fullHome, "B"))

        // A 9-hole round totals ~30 — "under 65" must not fire.
        val half = MatchAwards.assign(views(front9, line("A", front9, 0), line("B", front9, 3)),
            MatchRound(full = false, homeCourse = false))
        assertFalse(half.values.flatten().any { it.id == "sub_65_sniper" || it.id == "personal_everest" })
        assertFalse(half.values.flatten().any { it.id == "birdieless" || it.id == "bogey_golf" })

        // A full round on another course: full-round awards yes, Ljubljana-specific ones no.
        val other = MatchAwards.assign(views(par72, line("A", par72, 0), line("B", par72, 12)),
            MatchRound(full = true, homeCourse = false))
        val all = other.values.flatten().map { it.id }
        assertFalse("sub_65_sniper" in all)
        assertFalse("beast_slayer" in all)
        assertFalse("the_closer" in all)
        assertTrue("birdieless" in all)                                  // FULL scope still applies
    }

    @Test fun everyoneStillGetsACard() {
        val half = MatchAwards.assign(views(front9, line("A", front9, 0), line("B", front9, 0)),
            MatchRound(full = false, homeCourse = false))
        assertTrue(half.values.all { it.isNotEmpty() })
    }
}
