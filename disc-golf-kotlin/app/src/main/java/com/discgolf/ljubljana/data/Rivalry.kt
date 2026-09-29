package com.discgolf.ljubljana.data

import kotlin.math.abs

// The tale of the tape between two players (canvas: Crew-H2H): every counted round they both
// finished, hole by hole. Pure, so it is unit-tested; the head-to-head page and the Rivals
// tab read it.

/** One round both players finished, from [a]'s side. */
data class Meeting(
    val gameId: Long,
    val aTotal: Int,
    val bTotal: Int,
    val aRelPar: Int,
    val bRelPar: Int,
    /** Holes where a scored lower / b scored lower / they tied. */
    val aHoles: Int,
    val bHoles: Int,
    val halved: Int,
    /** Strokes on the front and back half (the round split at its middle hole). */
    val aFront: Int,
    val bFront: Int,
    val aBack: Int,
    val bBack: Int,
) {
    val margin: Int get() = bTotal - aTotal
}

data class Tape(
    val a: String,
    val b: String,
    /** Newest first. */
    val meetings: List<Meeting>,
    val aBirdies: Int,
    val bBirdies: Int,
    val aDoubles: Int,
    val bDoubles: Int,
) {
    val wins: Int get() = meetings.count { it.aTotal < it.bTotal }
    val losses: Int get() = meetings.count { it.aTotal > it.bTotal }
    val ties: Int get() = meetings.count { it.aTotal == it.bTotal }
    val aAvg: Float get() = if (meetings.isEmpty()) 0f else meetings.map { it.aTotal }.average().toFloat()
    val bAvg: Float get() = if (meetings.isEmpty()) 0f else meetings.map { it.bTotal }.average().toFloat()
    val aHoles: Int get() = meetings.sumOf { it.aHoles }
    val bHoles: Int get() = meetings.sumOf { it.bHoles }
    val halved: Int get() = meetings.sumOf { it.halved }
    val avgMargin: Float get() = if (meetings.isEmpty()) 0f else meetings.map { abs(it.margin) }.average().toFloat()

    /** The tightest meeting that had a winner (newest on a tie), or null. */
    val closest: Meeting? get() = meetings.filter { it.margin != 0 }.minByOrNull { abs(it.margin) }

    /** Who won the most recent meetings in a row, and how many (ties break a run). */
    val streak: Pair<String, Int>? get() {
        val first = meetings.firstOrNull() ?: return null
        if (first.margin == 0) return null
        val aWon = first.margin > 0
        val n = meetings.takeWhile { if (aWon) it.margin > 0 else it.margin < 0 }.size
        return (if (aWon) a else b) to n
    }
}

/**
 * Every counted round both [a] and [b] finished, with the holes as played ([holesFor]; rounds
 * whose holes can't be resolved or whose cards are incomplete are left out).
 */
fun rivalryTape(history: List<GameRecord>, a: String, b: String, holesFor: (GameRecord) -> List<HoleData>?): Tape {
    var aBird = 0; var bBird = 0; var aDbl = 0; var bDbl = 0
    val meetings = history.filter { it.isCounted }.sortedByDescending { it.id }.mapNotNull { g ->
        val pa = g.players.find { it.name == a } ?: return@mapNotNull null
        val pb = g.players.find { it.name == b } ?: return@mapNotNull null
        val holes = holesFor(g) ?: return@mapNotNull null
        if (pa.scores.size != holes.size || pb.scores.size != holes.size) return@mapNotNull null
        var ah = 0; var bh = 0; var hv = 0
        holes.indices.forEach { i ->
            val sa = pa.scores[i]; val sb = pb.scores[i]
            when {
                sa < sb -> ah++
                sb < sa -> bh++
                else -> hv++
            }
            if (sa < holes[i].par) aBird++
            if (sb < holes[i].par) bBird++
            if (sa >= holes[i].par + 2) aDbl++
            if (sb >= holes[i].par + 2) bDbl++
        }
        val mid = holes.size / 2
        Meeting(
            gameId = g.id, aTotal = pa.total, bTotal = pb.total, aRelPar = pa.relPar, bRelPar = pb.relPar,
            aHoles = ah, bHoles = bh, halved = hv,
            aFront = pa.scores.take(mid).sum(), bFront = pb.scores.take(mid).sum(),
            aBack = pa.scores.drop(mid).sum(), bBack = pb.scores.drop(mid).sum(),
        )
    }
    return Tape(a, b, meetings, aBird, bBird, aDbl, bDbl)
}
