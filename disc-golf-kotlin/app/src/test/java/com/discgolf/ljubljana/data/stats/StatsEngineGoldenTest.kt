package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden values from the group's real rounds (test resource `disc_golf_scores.txt`). The
 * expected numbers are what the Python validators (validate_roadmap.py, validate_wave2.py)
 * derive from the same file, so the engine and the scripts must agree.
 */
class StatsEngineGoldenTest {

    private val engine: StatsEngine by lazy {
        val text = javaClass.classLoader!!.getResource("disc_golf_scores.txt")!!.readText()
        val rounds = parseRounds(text)
        val players = rounds.flatMap { r -> r.players.map { it.name } }.distinct().sorted()
        StatsEngine(rounds, listOf(DEFAULT_COURSE), players, now = rounds.first().id + DAY)
    }

    /** File order is chronological (oldest first); ids are one day apart. */
    private fun parseRounds(text: String): List<GameRecord> {
        val holes = DEFAULT_COURSE.holes
        val par = holes.sumOf { it.par }
        return text.split("ROUND:").drop(1).mapIndexed { idx, block ->
            val names = Regex("""Hole \| Par \| (.+)""").find(block)!!.groupValues[1].split("|").map { it.trim() }
            val scores = names.associateWith { mutableListOf<Int>() }
            block.lines().forEach { line ->
                val m = Regex("""^\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(.+)$""").find(line) ?: return@forEach
                if (m.groupValues[1].toInt() !in 1..18) return@forEach
                val vals = m.groupValues[3].split("|").map { it.trim().toInt() }
                if (vals.size == names.size) names.zip(vals).forEach { (n, v) -> scores.getValue(n).add(v) }
            }
            val lines = names.filter { scores.getValue(it).size == 18 }.map { n ->
                val sc = scores.getValue(n)
                PlayerGameResult(n, sc, sc.sum(), sc.sum() - par, RatingCalculator.calculate(sc, DEFAULT_COURSE))
            }
            GameRecord(
                id = BASE + idx * DAY, date = "r$idx", courseId = DEFAULT_COURSE.id,
                courseName = DEFAULT_COURSE.name, players = lines, courseHoles = holes
            )
        }.sortedByDescending { it.id } // the app stores newest first
    }

    @Test fun handicapsAndWinStreaks() {
        val expected = mapOf("Aleks" to 3, "Bert" to 16, "Bodo" to 6, "Jason" to 16, "Jesse" to 28, "Ted" to 11, "Vasko" to 22)
        expected.forEach { (p, hcp) ->
            assertEquals(p, hcp, engine.getHandicap(p, DEFAULT_COURSE.id)!!.strokes)
        }
        assertEquals(8, engine.getWinStreak("Aleks"))
        assertEquals(0, engine.getWinStreak("Bodo"))
    }

    @Test fun allTimeLeaderboard() {
        val rows = engine.getLeaderboard(SeasonRange.ALL).associateBy { it.name }
        fun check(p: String, rounds: Int, wins: Int, points: Int) {
            val r = rows.getValue(p)
            assertEquals("$p rounds", rounds, r.rounds)
            assertEquals("$p wins", wins, r.wins)
            assertEquals("$p points", points, r.points)
        }
        check("Aleks", 8, 8, 38); check("Bodo", 5, 0, 18); check("Bert", 8, 0, 18); check("Ted", 4, 0, 18)
        check("Jason", 7, 0, 13); check("Vasko", 4, 0, 7); check("Jesse", 2, 0, 2)
    }

    @Test fun headToHeadBeltsAndBeers() {
        val aleks = mapOf("Bert" to 8, "Bodo" to 5, "Jason" to 7, "Jesse" to 2, "Ted" to 4, "Vasko" to 4)
        aleks.forEach { (opp, w) ->
            val h = engine.getHeadToHead("Aleks", opp)
            assertEquals(opp, w to 0, h.wins to h.losses)
        }
        val belts = engine.getBelts()
        assertEquals(21, belts.size)                       // every pair of the 7 players has met
        assertEquals(14, belts.count { it.defenses >= 2 }) // the validator lists only these
        assertTrue(belts.any { it.holder == "Aleks" && it.opponent == "Bert" && it.defenses == 8 })
        assertTrue(belts.any { it.holder == "Bodo" && it.opponent == "Bert" && it.defenses == 5 })
        assertTrue(belts.any { it.holder == "Ted" && it.opponent == "Vasko" && it.defenses == 4 })

        val ledger = engine.getBeerLedger()
        assertEquals(20, ledger.size)
        assertEquals(BeerDebt("Bert", "Aleks", 8), ledger.first())
        assertTrue(BeerDebt("Bert", "Bodo", 5) in ledger)
        assertTrue(BeerDebt("Jesse", "Vasko", 1) in ledger)
    }

    @Test fun consistencyDreamRoundAndCourseRecord() {
        val c = engine.getConsistencyProfile("Aleks")!!
        assertEquals(8, c.rounds)
        assertEquals(5.4f, c.avgRelPar, 0.05f)
        assertEquals(1.2f, c.front9Avg!!, 0.05f)
        assertEquals(4.1f, c.back9Avg!!, 0.05f)
        val dream = mapOf("Aleks" to 52, "Bert" to 63, "Bodo" to 58, "Jason" to 64, "Jesse" to 84, "Ted" to 62, "Vasko" to 72)
        dream.forEach { (p, t) -> assertEquals(p, t, engine.getDreamRound(p, DEFAULT_COURSE.id)!!.dreamTotal) }
        assertEquals(61, engine.getCourseBestTotal(DEFAULT_COURSE.id))
        // Aleks shot 61 in the first round and again later: the record stays with the first.
        val lowest = engine.getCourseRecords(DEFAULT_COURSE.id).first()
        val firstRound = engine.history.minBy { it.id }
        assertEquals("Aleks" to Fmt.roundDate(firstRound), lowest.holder to lowest.date)
    }

    @Test fun ratingsSitOnTheCalibratedScale() {
        // DGR 1.00 = a typical group round; the best player averages about 1.14 (see RatingCalculator).
        val avg = engine.getPlayerStats().single { it.name == "Aleks" }.avgRating
        assertTrue("Aleks avg DGR $avg", avg in 1.08f..1.20f)
    }

    private companion object {
        const val DAY = 24L * 3600 * 1000
        const val BASE = 1_776_000_000_000L // April 2026
    }
}
