package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

/** Seasons, the fair season table, the Hall of Champions and the tie fixes in StatsEngine. */
class SeasonsTest {

    private val zone: TimeZone = TimeZone.getTimeZone("Europe/Ljubljana")

    @Before fun english() { S.lang = Lang.EN }
    @After fun resetLanguage() { S.lang = Lang.EN }

    /** Epoch ms of a wall-clock moment in [tz] (month is 1-based). */
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0, tz: TimeZone = zone): Long =
        GregorianCalendar(tz).apply { clear(); set(year, month - 1, day, hour, minute) }.timeInMillis

    /** A counted one-hole round from (name, total) cards; DGR 1.0 unless given. */
    private fun round(
        id: Long, vararg cards: Pair<String, Int>,
        dgr: Map<String, Float> = emptyMap(), social: GameSocialData? = null
    ) = GameRecord(
        id = id, date = "d$id", courseId = "c", courseName = "C", social = social,
        players = cards.map { (n, t) -> PlayerGameResult(n, listOf(t), t, t - 3, PlayerRating(overall = dgr[n] ?: 1f)) }
    )

    private fun table(history: List<GameRecord>, minRounds: Int = 1, year: Int = 2026) =
        seasonTable(history, Season(year), now = at(2026, 9, 1), minRounds = minRounds, zone = zone)

    private fun SeasonTable.row(name: String) = rows.single { it.name == name }

    // ── Points, wins, solo rounds ───────────────────────────────────────────
    @Test fun tiedPlayersShareTheirPlacesPointsExactly() {
        val r1 = round(at(2026, 5, 1), "A" to 50, "B" to 50, "C" to 55)
        val t = table(listOf(r1))
        assertEquals(5, t.row("A").halfPoints); assertEquals(2.5f, t.row("A").points, 0f)
        assertEquals(5, t.row("B").halfPoints)
        assertEquals(2, t.row("C").halfPoints); assertEquals(1f, t.row("C").points, 0f)

        // Two tied for 2nd of 4 split 3+2; three tied for last of 4 split 3+2+1.
        val r2 = round(at(2026, 5, 2), "A" to 50, "B" to 52, "C" to 52, "D" to 60)
        val r3 = round(at(2026, 5, 3), "A" to 50, "B" to 60, "C" to 60, "D" to 60)
        val t2 = table(listOf(r2, r3))
        assertEquals(8 + 8, t2.row("A").halfPoints)
        assertEquals(5 + 4, t2.row("B").halfPoints)
        assertEquals(5 + 4, t2.row("C").halfPoints)
        assertEquals(2 + 4, t2.row("D").halfPoints)
        assertEquals(2 * (10 + 10), t2.rows.sumOf { it.halfPoints }) // no point lost to rounding

        // The legacy leaderboard keeps its integer numbers (the current UI still reads it).
        val legacy = StatsEngine(listOf(r1), emptyList(), listOf("A", "B", "C"), now = at(2026, 9, 1))
            .getLeaderboard(SeasonRange.ALL).associateBy { it.name }
        assertEquals(2, legacy.getValue("A").points)
    }

    @Test fun coWinnersAllGetTheWin() {
        val t = table(listOf(
            round(at(2026, 5, 1), "A" to 50, "B" to 50, "C" to 55),
            round(at(2026, 5, 2), "A" to 49, "B" to 51, "C" to 49)
        ))
        assertEquals(2, t.row("A").wins)
        assertEquals(1, t.row("B").wins)
        assertEquals(1, t.row("C").wins)
    }

    @Test fun soloRoundsDoNotScore() {
        val t = table(listOf(
            round(at(2026, 5, 1), "A" to 40),                // alone: nobody to beat
            round(at(2026, 5, 2), "A" to 55, "B" to 50)
        ))
        assertEquals(1, t.rounds)
        assertEquals(1, t.row("A").rounds); assertEquals(0, t.row("A").wins); assertEquals(2, t.row("A").halfPoints)
        assertEquals(55 - 3, t.row("A").bestRelPar) // the solo 40 is not their best here
        assertEquals(1, t.row("B").wins)
    }

    // ── Ordering and qualification ─────────────────────────────────────────
    @Test fun unqualifiedPlayersRankBelowQualifiedOnes() {
        val history = listOf(
            round(at(2026, 5, 1), "C" to 48, "A" to 50, "B" to 52, dgr = mapOf("A" to 1.0f, "B" to 1.3f, "C" to 1.1f)),
            round(at(2026, 5, 2), "A" to 50, "B" to 55, dgr = mapOf("A" to 1.0f, "B" to 1.3f))
        )
        // A 4 pts (2 rounds), B 2 pts (2 rounds), C 3 pts but only 1 round.
        val t = table(history, minRounds = 2)
        assertEquals(listOf("A", "B", "C"), t.rows.map { it.name })
        assertEquals(listOf(1, 2, 3), t.rows.map { it.rank })
        assertEquals(listOf(true, true, false), t.rows.map { it.qualified })
        assertEquals("A", t.leader!!.name)

        // Without a minimum, points alone decide.
        assertEquals(listOf("A", "C", "B"), table(history, minRounds = 1).rows.map { it.name })

        // The metric views keep qualified players first too.
        assertEquals(listOf("B", "A", "C"), t.rowsBy(LeaderboardMetric.AVG_DGR).map { it.name })
        assertEquals(listOf("A", "B", "C"), t.rowsBy(LeaderboardMetric.WINS).map { it.name })
        assertEquals(t.rows, t.rowsBy(LeaderboardMetric.POINTS))
    }

    @Test fun equalPointsBreakOnAverageDgrThenName() {
        val t = table(listOf(
            round(at(2026, 5, 1), "Y" to 50, "X" to 50, "Z" to 50, dgr = mapOf("X" to 1.1f, "Y" to 1.2f, "Z" to 1.1f))
        ))
        assertEquals(listOf("Y", "X", "Z"), t.rows.map { it.name })
    }

    @Test fun movementComparesWithTheTableBeforeTheLatestRound() {
        val r1 = round(at(2026, 5, 1), "A" to 50, "B" to 52, "C" to 54)
        val r2 = round(at(2026, 5, 2), "A" to 50, "B" to 52)
        val r3 = round(at(2026, 5, 3), "A" to 54, "C" to 50, "D" to 52)
        // Before r3: A 5, B 3, C 1. After: A 6, C 4, B 3, D 2. History order must not matter.
        val t = table(listOf(r2, r3, r1))
        assertEquals(listOf("A", "C", "B", "D"), t.rows.map { it.name })
        assertEquals(0, t.row("A").movement)
        assertEquals(1, t.row("C").movement)   // ▲ 3rd → 2nd
        assertEquals(-1, t.row("B").movement)  // ▼ 2nd → 3rd
        assertNull(t.row("D").movement)        // new this round

        // The season's first round has nothing to compare with.
        assertTrue(table(listOf(r1)).rows.all { it.movement == null })
    }

    // ── Seasons and their boundaries ────────────────────────────────────────
    @Test fun seasonBoundaryFollowsTheGivenTimeZone() {
        val lastMinute = at(2025, 12, 31, 23, 59)
        val midnight = at(2026, 1, 1, 0, 0)
        assertEquals(Season(2025), Season.of(lastMinute, zone))
        assertEquals(Season(2026), Season.of(midnight, zone))
        assertEquals(Season(2025), Season.of(midnight - 1, zone))
        assertTrue(Season(2025).contains(lastMinute, zone))
        assertFalse(Season(2025).contains(midnight, zone))
        assertEquals(midnight, Season(2026).startMs(zone))
        assertEquals(midnight, Season(2025).endMs(zone))
        // Ljubljana's midnight is still 31 Dec in UTC, so the zone decides the season.
        assertEquals(Season(2025), Season.of(midnight, TimeZone.getTimeZone("UTC")))

        val history = listOf(round(lastMinute, "A" to 50, "B" to 52), round(midnight, "B" to 50, "A" to 52))
        assertEquals(listOf(Season(2026), Season(2025)), seasonsIn(history, zone))
        assertEquals("A", table(history, year = 2025).leader!!.name)
        assertEquals("B", table(history, year = 2026).leader!!.name)
        assertEquals(1, table(history, year = 2026).rounds)
    }

    @Test fun seasonLabelIsTranslated() {
        assertEquals("Season 2026", Season(2026).label)
        S.lang = Lang.SI
        assertEquals("Sezona 2026", Season(2026).label)
    }

    // ── Hall of Champions ───────────────────────────────────────────────────
    @Test fun hallOfChampionsCrownsEachCompletedSeason() {
        fun three(year: Int, winner: String, loser: String) = (1..3).map {
            round(at(year, 6, it), winner to 50, loser to 55)
        }
        val y2022 = listOf(
            // F wins twice in big fields (10 pts) but plays only 2 rounds; G qualifies with 9.
            round(at(2022, 6, 1), "F" to 40, "G" to 50, "H" to 51, "I" to 52, "J" to 53),
            round(at(2022, 6, 2), "F" to 40, "H" to 50, "G" to 51, "I" to 52, "J" to 53),
            round(at(2022, 6, 3), "G" to 50, "H" to 52)
        )
        val y2023 = listOf(round(at(2023, 6, 1), "D" to 50, "E" to 55)) // nobody reaches 3 rounds
        val history = y2022 + y2023 + three(2024, "A", "B") + three(2025, "B", "A") + three(2026, "C", "A")

        val hall = hallOfChampions(history, now = at(2026, 6, 30), zone = zone)
        assertEquals(listOf(2025, 2024, 2023, 2022), hall.map { it.season.year }) // 2026 is still open
        assertEquals(Champion(Season(2025), "B", 12, 3, 3, true, "A"), hall[0])
        assertEquals(Champion(Season(2024), "A", 12, 3, 3, true, "B"), hall[1])
        assertEquals(Champion(Season(2023), "D", 4, 1, 1, false, "E"), hall[2])
        assertEquals("G", hall[3].name); assertEquals(9f, hall[3].points, 0f); assertEquals("H", hall[3].runnerUp)

        // Once the year turns, the season just ended joins the hall.
        val next = hallOfChampions(history, now = at(2027, 1, 1, 0, 0), zone = zone)
        assertEquals(Champion(Season(2026), "C", 12, 3, 3, true, "A"), next.first())
    }

    @Test fun seasonWithOnlySoloRoundsHasNoChampion() {
        val history = listOf(round(at(2025, 6, 1), "A" to 50))
        assertEquals(listOf(Season(2025)), seasonsIn(history, zone))
        assertTrue(hallOfChampions(history, now = at(2026, 6, 1), zone = zone).isEmpty())
    }

    // ── StatsEngine tie fixes ───────────────────────────────────────────────
    @Test fun oracleAcceptsAnyCoWinnerOrCoLast() {
        val picks = mapOf(
            "X" to PodiumPick(winner = "B", loser = "D"),
            "Y" to PodiumPick(winner = "A", loser = "C"),
            "Z" to PodiumPick(winner = "C", loser = "A")
        )
        val g = round(at(2026, 5, 1), "A" to 50, "B" to 50, "C" to 60, "D" to 60, social = GameSocialData(predictions = picks))
        val oracle = StatsEngine(listOf(g), emptyList(), emptyList(), now = at(2026, 6, 1))
            .getOracleStandings().associateBy { it.name }
        assertEquals(OracleStanding("X", 2, 2), oracle.getValue("X"))
        assertEquals(OracleStanding("Y", 2, 2), oracle.getValue("Y"))
        assertEquals(OracleStanding("Z", 2, 0), oracle.getValue("Z"))
    }

    @Test fun tiedMeetingsNeitherMoveTheBeltNorEndTheStreak() {
        fun belt(vararg results: Pair<Int, Int>): Belt? {
            val games = results.mapIndexed { i, (a, b) -> round(at(2026, 5, 1 + i), "A" to a, "B" to b) }
            return StatsEngine(games, emptyList(), listOf("A", "B"), now = at(2026, 6, 1)).getBelt("A", "B")
        }
        // Oldest first.
        assertEquals(Belt("A", "B", 2), belt(50 to 55, 50 to 55, 52 to 52))
        assertEquals(Belt("A", "B", 2), belt(50 to 55, 52 to 52, 50 to 55))
        assertEquals(Belt("B", "A", 1), belt(50 to 55, 55 to 50, 52 to 52))
        assertNull(belt(52 to 52, 50 to 50))
    }

    // ── Season-scoped Wrapped ───────────────────────────────────────────────
    @Test fun wrappedCoversOnlyTheChosenSeason() {
        val history = listOf(
            round(at(2025, 6, 1), "A" to 50, "B" to 55, social = GameSocialData(mvpVotes = listOf("B"))),
            round(at(2025, 6, 2), "A" to 50, "B" to 55),
            round(at(2026, 6, 1), "C" to 48, "A" to 50, social = GameSocialData(mvpVotes = listOf("C", "C")))
        )
        val engine = StatsEngine(history, emptyList(), listOf("A", "B", "C"), now = at(2026, 6, 15))

        val w2025 = engine.getSeasonWrapped(Season(2025)).associateBy { it.emoji }
        assertEquals("Your 2025 season", w2025.getValue("🥏").title)
        assertEquals("2 rounds", w2025.getValue("🥏").headline)
        assertEquals("A", w2025.getValue("👑").headline)
        assertEquals("4 points · 2 wins", w2025.getValue("👑").sub)
        assertEquals("B", w2025.getValue("🌟").headline)
        assertEquals("1 vote", w2025.getValue("🌟").sub)

        // The no-arg recap is the season in progress.
        val now = engine.getSeasonWrapped().associateBy { it.emoji }
        assertEquals("1 round", now.getValue("🥏").headline)
        assertEquals("C", now.getValue("👑").headline)
        assertEquals("2 votes", now.getValue("🌟").sub)

        assertTrue(engine.getSeasonWrapped(Season(2024)).isEmpty())
    }

    @Test fun slovenePluralsFollowTheLastTwoDigits() {
        S.lang = Lang.SI
        val expected = mapOf(0 to "0 krogov", 1 to "1 krog", 2 to "2 kroga", 3 to "3 krogi", 4 to "4 krogi",
            5 to "5 krogov", 11 to "11 krogov", 101 to "101 krog", 102 to "102 kroga", 104 to "104 krogi")
        expected.forEach { (n, text) -> assertEquals(text, SeasonStrings.rounds(n)) }
        assertEquals("v 1 krogu", SeasonStrings.acrossRounds(1))
        assertEquals("v 5 krogih", SeasonStrings.acrossRounds(5))
        assertEquals("2,5 točke", SeasonStrings.points(5))
        assertEquals("1 točka", SeasonStrings.points(2))
        assertEquals("38 točk", SeasonStrings.points(76))
        assertEquals("2 zmagi", SeasonStrings.wins(2))
        assertEquals("3 glasovi", SeasonStrings.votes(3))
        S.lang = Lang.EN
        assertEquals("2.5 points", SeasonStrings.points(5))
        assertEquals("1 point", SeasonStrings.points(2))
        assertEquals("1 win", SeasonStrings.wins(1))
    }

    // ── Golden data ─────────────────────────────────────────────────────────
    @Test fun goldenRoundsFormOneSeasonMatchingTheLegacyTable() {
        val text = javaClass.classLoader!!.getResource("disc_golf_scores.txt")!!.readText()
        val rounds = parseRounds(text)
        val now = rounds.first().id + DAY
        val seasons = seasonsIn(rounds, zone)
        assertEquals(1, seasons.size)

        val t = seasonTable(rounds, seasons.single(), now, zone = zone)
        assertEquals(8, t.rounds)
        val aleks = t.row("Aleks")
        assertEquals(38f, aleks.points, 0f); assertEquals(8, aleks.wins); assertEquals(8, aleks.rounds)
        assertEquals(1, aleks.rank)
        assertFalse(t.complete)

        // No ties in this data, so every line equals the legacy all-time leaderboard.
        val legacy = StatsEngine(rounds, listOf(DEFAULT_COURSE), emptyList(), now).getLeaderboard(SeasonRange.ALL)
        assertEquals(legacy.size, t.rows.size)
        legacy.forEach { l ->
            val r = t.row(l.name)
            assertEquals(l.name, l.points * 2, r.halfPoints)
            assertEquals(l.name, l.wins, r.wins)
            assertEquals(l.name, l.rounds, r.rounds)
            assertEquals(l.name, l.bestRelPar, r.bestRelPar)
        }
    }

    /** File order is chronological (oldest first); ids are one day apart (as StatsEngineGoldenTest). */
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
        }.sortedByDescending { it.id }
    }

    private companion object {
        const val DAY = 24L * 3600 * 1000
        const val BASE = 1_776_000_000_000L // April 2026
    }
}
