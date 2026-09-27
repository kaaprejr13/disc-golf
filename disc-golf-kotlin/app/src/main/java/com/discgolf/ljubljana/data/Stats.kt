package com.discgolf.ljubljana.data

// Pure stat rules shared by the ViewModel and the unit tests: functions of the stored
// history only (no Android, no ViewModel state), so they can be tested on the JVM.

/**
 * The single "does this round count for stats" rule: a normal round (no challenger mode),
 * played in full (not a front/back/reverse nine), where every player has a complete card.
 * Averages, bests, PBs, form, handicaps, records, leaderboards and awards all use it, so a
 * 9-hole round can never pose as an 18-hole best.
 */
val GameRecord.isCounted: Boolean
    get() {
        if (challengerMode != null || halfRound != null || players.isEmpty()) return false
        val holes = courseHoles?.size ?: players.first().scores.size
        return holes > 0 && players.all { it.scores.size == holes }
    }

/** Counted rounds, newest first (history order is not guaranteed after restores/syncs). */
fun countedRounds(history: List<GameRecord>): List<GameRecord> =
    history.filter { it.isCounted }.sortedByDescending { it.id }

/**
 * Lowest total [player] has carded in a counted round on [courseId], ignoring
 * [excludeGameId] (pass the round just played to ask "was that a PB?"). Null if none.
 */
fun personalBest(history: List<GameRecord>, player: String, courseId: String, excludeGameId: Long? = null): Int? =
    history.asSequence()
        .filter { it.isCounted && it.courseId == courseId && it.id != excludeGameId }
        .mapNotNull { g -> g.players.find { it.name == player }?.total }
        .minOrNull()

/**
 * Per-player aggregates over counted rounds. Totals (average and best score) only compare
 * like with like, so they come from the player's most-played course; everything relative
 * to par or rated uses every counted round.
 */
fun playerStats(history: List<GameRecord>): List<PlayerStats> {
    val byPlayer = linkedMapOf<String, MutableList<Pair<GameRecord, PlayerGameResult>>>()
    countedRounds(history).forEach { g ->
        g.players.forEach { p -> byPlayer.getOrPut(p.name) { mutableListOf() }.add(g to p) }
    }
    return byPlayer.map { (name, rows) ->
        val results = rows.map { it.second } // newest first
        val homeCourse = rows.groupingBy { it.first.courseId }.eachCount().maxByOrNull { it.value }!!.key
        val homeTotals = rows.filter { it.first.courseId == homeCourse }.map { it.second.total }
        // Form: latest round's DGR against the average of every earlier one.
        val latestForm = if (results.size >= 2) {
            results.first().rating.overall - results.drop(1).map { it.rating.overall }.average().toFloat()
        } else null
        PlayerStats(
            name = name,
            games = results.size,
            avgScore = homeTotals.average().toFloat(),
            avgRelPar = results.map { it.relPar }.average().toFloat(),
            bestScore = homeTotals.min(),
            bestRelPar = results.minOf { it.relPar },
            avgRating = results.map { it.rating.overall }.average().toFloat(),
            bestRating = results.maxOf { it.rating.overall },
            latestForm = latestForm
        )
    }.sortedBy { it.avgRelPar }
}
