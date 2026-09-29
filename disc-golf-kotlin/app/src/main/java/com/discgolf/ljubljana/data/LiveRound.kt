package com.discgolf.ljubljana.data

import com.discgolf.ljubljana.data.stats.LiveMoment

// The round being played, hole by hole, as pure functions: the ViewModel holds the state and
// these decide what saving, undoing and fixing a hole do to it, so every rule is pinned by JVM
// tests. Positions are 1-based places in the round's own hole list (a back-nine start is still
// position 1), never the course's hole numbers.

/**
 * The part of a round in progress that changes as it is played. [scores] holds each player's
 * saved holes in play order; [entries] the scores being entered for the current hole; [hole] is
 * the current position; [orderHistory] the tee order each saved hole was played in, so undoing a
 * hole also puts the order back.
 */
data class RoundProgress(
    val order: List<String>,
    val scores: Map<String, List<Int>>,
    val entries: Map<String, Int>,
    val hole: Int,
    val orderHistory: List<List<String>> = emptyList(),
) {
    /** Holes saved so far. */
    val saved: Int get() = hole - 1
}

/**
 * The tee order for the next hole: the best score on the hole just played throws first, and
 * ties keep the order they threw in — disc golf's honours.
 */
fun nextTeeOrder(order: List<String>, holeScores: Map<String, Int>): List<String> =
    order.withIndex()
        .sortedWith(compareBy({ holeScores[it.value] ?: Int.MAX_VALUE }, { it.index }))
        .map { it.value }

/**
 * Save the current hole and start the next: the entries join [RoundProgress.scores], the tee
 * order is re-sorted in place (the old one is kept for undo) and every entry starts at the next
 * hole's par. Not for the last hole — that one is finished (after a review), not saved; see
 * [finalScores].
 */
fun RoundProgress.saveHole(holes: List<HoleData>): RoundProgress {
    check(hole in 1 until holes.size) { "Hole $hole of ${holes.size} can't be saved; the last one is finished" }
    val par = holes[hole - 1].par
    val played = order.associateWith { entries[it] ?: par }
    val nextOrder = nextTeeOrder(order, played)
    val nextPar = holes[hole].par
    return RoundProgress(
        order = nextOrder,
        scores = order.associateWith { p -> scores[p].orEmpty() + played.getValue(p) },
        entries = nextOrder.associateWith { nextPar },
        hole = hole + 1,
        orderHistory = orderHistory + listOf(order),
    )
}

/**
 * Take back the last saved hole: its scores become the entries again and the tee order is the
 * one it was played in. Null on the first hole, where nothing has been saved. A round resumed
 * from before the order was kept falls back to the current order.
 */
fun RoundProgress.undoLastHole(holes: List<HoleData>): RoundProgress? {
    if (hole <= 1 || hole > holes.size) return null
    val previousOrder = orderHistory.lastOrNull() ?: order
    val par = holes[hole - 2].par
    return RoundProgress(
        order = previousOrder,
        scores = previousOrder.associateWith { p -> scores[p].orEmpty().dropLast(1) },
        entries = previousOrder.associateWith { p -> scores[p]?.lastOrNull() ?: par },
        hole = hole - 1,
        orderHistory = orderHistory.dropLast(1),
    )
}

/**
 * Correct one saved score. Only that cell changes: the tee order and every other hole stay as
 * they are ("fixing a hole never touches the others"). Unknown players and unsaved holes are
 * ignored.
 */
fun RoundProgress.fixScore(player: String, holeIndex: Int, value: Int): RoundProgress {
    val card = scores[player] ?: return this
    if (holeIndex !in card.indices) return this
    val fixed = card.toMutableList().also { it[holeIndex] = value.coerceIn(1, MAX_HOLE_SCORE) }
    return copy(scores = scores + (player to fixed))
}

/** Every player's whole card: the saved holes plus the entries for the current (last) hole. */
fun RoundProgress.finalScores(holes: List<HoleData>): Map<String, List<Int>> {
    val par = holes.getOrNull(hole - 1)?.par ?: 3
    return order.associateWith { p -> scores[p].orEmpty() + (entries[p] ?: par) }
}

/** Each player's score against par over the saved holes. */
fun RoundProgress.relPar(holes: List<HoleData>): Map<String, Int> {
    val par = holes.take(saved).sumOf { it.par }
    return order.associateWith { (scores[it]?.sum() ?: 0) - par }
}

/**
 * The input for live banter after the last saved hole, or null before any hole is saved.
 * [courseId] only for rounds that count (a putters-only round can't be on record pace).
 */
fun RoundProgress.liveMoment(holes: List<HoleData>, courseId: String?): LiveMoment? {
    if (saved <= 0 || saved > holes.size) return null
    val perHole = (0 until saved).map { i ->
        val par = holes[i].par
        order.associateWith { p -> (scores[p]?.getOrNull(i) ?: par) - par }
    }
    return LiveMoment(
        holeNumber = holes[saved - 1].number,
        holesPlayed = saved,
        holesTotal = holes.size,
        standings = relPar(holes),
        lastHoleScores = perHole.last(),
        earlierHoles = perHole.dropLast(1),
        courseId = courseId,
    )
}

/** One line of the finish review: the player's whole card, where it ranks, and its DGR. */
data class FinishLine(val name: String, val strokes: Int, val relPar: Int, val rank: Int, val rating: Float)

/**
 * The finish review's table: every card complete, best first. Ties share a rank (1, 2, 2, 4)
 * and keep the tee order between them.
 */
fun RoundProgress.finishLines(holes: List<HoleData>, courseName: String): List<FinishLine> {
    val cards = finalScores(holes)
    val par = holes.sumOf { it.par }
    val course = CourseData(name = courseName, holes = holes)
    val lines = order.map { p ->
        val card = cards.getValue(p)
        FinishLine(p, card.sum(), card.sum() - par, rank = 0, rating = RatingCalculator.calculate(card, course).overall)
    }
    return lines
        .sortedBy { it.strokes }
        .map { line -> line.copy(rank = 1 + lines.count { it.strokes < line.strokes }) }
}

/** No hole takes more than this; the stepper stops here too. */
const val MAX_HOLE_SCORE = 99
