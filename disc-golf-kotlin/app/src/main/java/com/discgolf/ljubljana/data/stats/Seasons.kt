package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.GameRecord
import com.discgolf.ljubljana.data.LeaderboardMetric
import com.discgolf.ljubljana.data.isCounted
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

// Seasons, the season table and the Hall of Champions. Everything here is derived from the
// history on demand: no season, table or title is ever stored, so nothing new reaches
// backups or the sync blob, and an edited or deleted round re-scores every season it touched.

/**
 * One calendar year of play (1 Jan 00:00 up to the next 1 Jan 00:00) in the device's time
 * zone. A round belongs to the season its id — its creation time — falls in.
 */
data class Season(val year: Int) {

    /** Whether the round with this id was played in this season. */
    fun contains(gameId: Long, zone: TimeZone = TimeZone.getDefault()): Boolean =
        of(gameId, zone).year == year

    /** 1 Jan 00:00 of this season in [zone], epoch ms (inclusive). */
    fun startMs(zone: TimeZone = TimeZone.getDefault()): Long = jan1(year, zone)

    /** 1 Jan 00:00 of the next season in [zone], epoch ms (exclusive). */
    fun endMs(zone: TimeZone = TimeZone.getDefault()): Long = jan1(year + 1, zone)

    /** "Season 2026" / "Sezona 2026", in the current language. */
    val label: String get() = SeasonStrings.seasonLabel(year)

    companion object {
        /** The season [timeMs] falls in. Always Gregorian: a Thai or Japanese device locale
         *  would otherwise make Calendar.getInstance() report a different year number. */
        fun of(timeMs: Long, zone: TimeZone = TimeZone.getDefault()): Season =
            Season(GregorianCalendar(zone).apply { timeInMillis = timeMs }.get(Calendar.YEAR))

        private fun jan1(year: Int, zone: TimeZone): Long =
            GregorianCalendar(zone).apply { clear(); set(year, Calendar.JANUARY, 1) }.timeInMillis
    }
}

/** Seasons with at least one counted round, newest first. */
fun seasonsIn(history: List<GameRecord>, zone: TimeZone = TimeZone.getDefault()): List<Season> =
    history.asSequence()
        .filter { it.isCounted }
        .map { Season.of(it.id, zone) }
        .distinct()
        .sortedByDescending { it.year }
        .toList()

/** One player's line in a [SeasonTable]. */
data class SeasonTableRow(
    val name: String,
    val rounds: Int,
    val wins: Int,
    /** Placement points ×2. A shared place is worth a half point (two tied for 1st of 3 get
     *  2.5 each), and doubling keeps every total an exact Int to sort and compare on. */
    val halfPoints: Int,
    val avgDgr: Float,
    val bestRelPar: Int,
    /** Played at least the table's minimum rounds; unqualified players rank below everyone
     *  who did, so one lucky round can't top a season. */
    val qualified: Boolean,
    /** 1-based position in [SeasonTable.rows]. */
    val rank: Int,
    /** Places gained (+) or lost (−) since before the season's latest round; null for a
     *  player that round introduced, or when it was the season's first. */
    val movement: Int?
) {
    val points: Float get() = halfPoints / 2f
}

/** A season's standings as of now, in table order (see [seasonTable]). */
data class SeasonTable(
    val season: Season,
    val minRounds: Int,
    val rows: List<SeasonTableRow>,
    /** Rounds that scored in the table: counted, with at least two players. */
    val rounds: Int,
    /** The season is over (an earlier year than now), so these are final standings. */
    val complete: Boolean
) {
    val leader: SeasonTableRow? get() = rows.firstOrNull()

    /** The rows ordered by one of the leaderboard's metrics. Qualified players still come
     *  first — that matters most for average DGR, where one great round would otherwise lead. */
    fun rowsBy(metric: LeaderboardMetric): List<SeasonTableRow> = when (metric) {
        LeaderboardMetric.POINTS -> rows
        LeaderboardMetric.AVG_DGR -> rows.sortedWith(
            compareByDescending<SeasonTableRow> { it.qualified }.thenByDescending { it.avgDgr }
                .thenByDescending { it.halfPoints }.thenBy { it.name })
        LeaderboardMetric.WINS -> rows.sortedWith(
            compareByDescending<SeasonTableRow> { it.qualified }.thenByDescending { it.wins }
                .thenByDescending { it.avgDgr }.thenBy { it.name })
    }
}

/**
 * The fair season table. Only counted rounds with two or more players score (a solo round
 * has nobody to beat). Each round gives (#players − position) points; tied players share the
 * average of the places they span, exactly. The lowest total wins, and co-winners all get the
 * win. Rows run by points, then average DGR, then name, with unqualified players (fewer than
 * [minRounds] rounds) listed after the qualified ones. [now] decides whether the season is
 * [SeasonTable.complete]; rounds are never filtered by it, so a round from a phone whose clock
 * runs ahead still scores.
 */
fun seasonTable(
    history: List<GameRecord>,
    season: Season,
    now: Long,
    minRounds: Int = 3,
    zone: TimeZone = TimeZone.getDefault()
): SeasonTable {
    val games = tableRounds(history, season, zone)
    val rows = rankRows(games, minRounds)
    // Movement compares against the table before the latest scoring round, so the arrows
    // show what the most recent round did.
    val before = if (games.size < 2) null
        else rankRows(games.drop(1), minRounds).associate { it.name to it.rank }
    val moved = rows.map { r -> r.copy(movement = before?.get(r.name)?.let { it - r.rank }) }
    return SeasonTable(season, minRounds, moved, games.size, complete = season.year < Season.of(now, zone).year)
}

/** The champion of a finished season, from its final [SeasonTable]. */
data class Champion(
    val season: Season,
    val name: String,
    /** Placement points ×2, as in [SeasonTableRow.halfPoints]. */
    val halfPoints: Int,
    val rounds: Int,
    val wins: Int,
    /** False when nobody reached the minimum rounds that year and the title went to the
     *  overall points leader. */
    val qualified: Boolean,
    val runnerUp: String?
) {
    val points: Float get() = halfPoints / 2f
}

/**
 * One champion per completed season (every year before [now]'s), newest first: the top of
 * that season's table, i.e. the best qualified player, or the overall leader when nobody
 * qualified. The season in progress never appears — its title is still open.
 */
fun hallOfChampions(
    history: List<GameRecord>,
    now: Long,
    minRounds: Int = 3,
    zone: TimeZone = TimeZone.getDefault()
): List<Champion> {
    val current = Season.of(now, zone).year
    return seasonsIn(history, zone).filter { it.year < current }.mapNotNull { season ->
        val rows = rankRows(tableRounds(history, season, zone), minRounds)
        val top = rows.firstOrNull() ?: return@mapNotNull null // only solo rounds that year
        // The runner-up is judged like the champion: the next qualified player when the champion
        // qualified, so a two-round visitor can't be "runner-up" to a season regular.
        val runnerUp = rows.drop(1).firstOrNull { it.qualified == top.qualified } ?: rows.getOrNull(1)
        Champion(season, top.name, top.halfPoints, top.rounds, top.wins, top.qualified, runnerUp?.name)
    }
}

/** A season's scoring rounds, newest first. */
private fun tableRounds(history: List<GameRecord>, season: Season, zone: TimeZone): List<GameRecord> =
    history.filter { it.isCounted && it.players.size >= 2 && season.contains(it.id, zone) }
        .sortedByDescending { it.id }

/** Scores [games] and returns rows in table order, ranked, with no movement yet. */
private fun rankRows(games: List<GameRecord>, minRounds: Int): List<SeasonTableRow> {
    class Acc(val name: String) {
        var rounds = 0; var wins = 0; var halfPoints = 0
        var dgrSum = 0.0; var best = Int.MAX_VALUE
    }
    val acc = linkedMapOf<String, Acc>()
    games.forEach { g ->
        val ranked = g.players.sortedBy { it.total }
        val n = ranked.size
        var i = 0
        while (i < n) {
            var j = i
            while (j < n && ranked[j].total == ranked[i].total) j++
            // Places i..j-1 (0-based) are worth n-i … n-j+1; their average, doubled.
            val half = 2 * (n - i) - (j - i - 1)
            for (k in i until j) {
                val p = ranked[k]
                val a = acc.getOrPut(p.name) { Acc(p.name) }
                a.rounds++
                a.halfPoints += half
                if (i == 0) a.wins++
                a.dgrSum += p.rating.overall
                if (p.relPar < a.best) a.best = p.relPar
            }
            i = j
        }
    }
    return acc.values
        .map { a ->
            SeasonTableRow(a.name, a.rounds, a.wins, a.halfPoints, (a.dgrSum / a.rounds).toFloat(),
                a.best, qualified = a.rounds >= minRounds, rank = 0, movement = null)
        }
        .sortedWith(compareByDescending<SeasonTableRow> { it.qualified }.thenByDescending { it.halfPoints }
            .thenByDescending { it.avgDgr }.thenBy { it.name })
        .mapIndexed { i, r -> r.copy(rank = i + 1) }
}
