package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Saving, undoing and fixing holes in a round in progress. */
class LiveRoundTest {

    // The first four holes of Ljubljana (par 3, 3, 3, 3), then hole 9 (par 4) as the last of a
    // five-hole test round.
    private val holes = listOf(HoleData(1, 3), HoleData(2, 3), HoleData(3, 3), HoleData(4, 3), HoleData(9, 4))

    private val start = RoundProgress(
        order = listOf("Aleks", "Bodo", "Bert", "Jesse"),
        scores = mapOf("Aleks" to emptyList(), "Bodo" to emptyList(), "Bert" to emptyList(), "Jesse" to emptyList()),
        entries = mapOf("Aleks" to 3, "Bodo" to 4, "Bert" to 2, "Jesse" to 3),
        hole = 1,
    )

    @Test fun savingAHoleReordersTheTeeInPlaceAndStartsTheNextAtPar() {
        val next = start.saveHole(holes)
        assertEquals(2, next.hole)
        // Best on the hole throws first; Aleks and Jesse tied on 3 keep the order they threw in.
        assertEquals(listOf("Bert", "Aleks", "Jesse", "Bodo"), next.order)
        assertEquals(mapOf("Aleks" to listOf(3), "Bodo" to listOf(4), "Bert" to listOf(2), "Jesse" to listOf(3)), next.scores)
        assertEquals(setOf(3), next.entries.values.toSet())
        assertEquals(listOf(start.order), next.orderHistory)
    }

    @Test fun anUnchangedEntryCountsAsPar() {
        val next = start.copy(entries = mapOf("Aleks" to 2)).saveHole(holes)
        assertEquals(listOf(3), next.scores["Bodo"])
        assertEquals("Aleks", next.order.first())
    }

    @Test fun undoPutsTheScoresAndTheTeeOrderBack() {
        val two = start.saveHole(holes).copy(entries = mapOf("Bert" to 5, "Aleks" to 3, "Jesse" to 3, "Bodo" to 3))
        val undone = two.undoLastHole(holes)!!
        assertEquals(1, undone.hole)
        assertEquals(start.order, undone.order)
        assertEquals(start.entries, undone.entries)
        assertEquals(start.scores, undone.scores)
        assertEquals(emptyList<List<String>>(), undone.orderHistory)
        // Saving again gives exactly the same next hole.
        assertEquals(start.saveHole(holes), undone.saveHole(holes))
    }

    @Test fun nothingToUndoOnTheFirstHoleAndAnOldRoundKeepsItsOrder() {
        assertNull(start.undoLastHole(holes))
        // A round resumed from before the tee order was kept: undo still works, order stays.
        val legacy = start.saveHole(holes).copy(orderHistory = emptyList())
        val undone = legacy.undoLastHole(holes)!!
        assertEquals(legacy.order, undone.order)
        assertEquals(mapOf("Bert" to 2, "Aleks" to 3, "Jesse" to 3, "Bodo" to 4), undone.entries)
    }

    @Test fun theLastHoleIsFinishedNotSaved() {
        var round = start
        repeat(4) { round = round.saveHole(holes) }
        assertEquals(5, round.hole)
        val thrown = runCatching { round.saveHole(holes) }.exceptionOrNull()
        assertEquals(IllegalStateException::class.java, thrown?.javaClass)
        val cards = round.copy(entries = round.order.associateWith { 4 }).finalScores(holes)
        assertEquals(listOf(3, 3, 3, 3, 4), cards["Aleks"])
        assertEquals(5, cards.getValue("Jesse").size)
    }

    @Test fun fixingAHoleTouchesOnlyThatCell() {
        val three = start.saveHole(holes).saveHole(holes)
        val fixed = three.fixScore("Jesse", 0, 6)
        assertEquals(listOf(6, 3), fixed.scores["Jesse"])
        assertEquals(three.order, fixed.order)                      // no re-sort
        assertEquals(three.entries, fixed.entries)
        assertEquals(three.scores - "Jesse", fixed.scores - "Jesse")
        assertEquals(three, three.fixScore("Nobody", 0, 5))         // unknown player
        assertEquals(three, three.fixScore("Jesse", 2, 5))          // not saved yet
        assertEquals(1, three.fixScore("Jesse", 0, 0).scores.getValue("Jesse")[0])
    }

    @Test fun standingsAreAgainstParOverSavedHoles() {
        val two = start.saveHole(holes)
        assertEquals(mapOf("Aleks" to 0, "Bodo" to 1, "Bert" to -1, "Jesse" to 0), two.relPar(holes))
        assertEquals(start.order.associateWith { 0 }, start.relPar(holes))
    }

    @Test fun banterInputDescribesTheLastSavedHole() {
        assertNull(start.liveMoment(holes, "c"))
        val three = start.saveHole(holes).copy(entries = mapOf("Bert" to 4, "Aleks" to 2, "Jesse" to 3, "Bodo" to 3)).saveHole(holes)
        val m = three.liveMoment(holes, courseId = "c")!!
        assertEquals(2, m.holeNumber)
        assertEquals(2, m.holesPlayed)
        assertEquals(5, m.holesTotal)
        assertEquals(mapOf("Bert" to 1, "Aleks" to -1, "Jesse" to 0, "Bodo" to 0), m.lastHoleScores)
        assertEquals(listOf(mapOf("Bert" to -1, "Aleks" to 0, "Jesse" to 0, "Bodo" to 1)), m.earlierHoles)
        assertEquals(mapOf("Bert" to 0, "Aleks" to -1, "Jesse" to 0, "Bodo" to 1), m.standings)
        assertEquals("c", m.courseId)
    }

    @Test fun finishLinesRankBestFirstAndShareTies() {
        var round = start
        repeat(4) { round = round.saveHole(holes) }
        val lines = round.copy(entries = mapOf("Aleks" to 4, "Bodo" to 4, "Bert" to 5, "Jesse" to 3)).finishLines(holes, "Test")
        // Totals: Aleks 3+3+3+3+4 = 16, Bodo 4+3+3+3+4 = 17, Bert 2+3+3+3+5 = 16, Jesse 3+3+3+3+3 = 15.
        // Bert and Aleks tie on 16: they share 2nd, in tee order (Bert has had the honour since hole 1).
        assertEquals(listOf("Bert", "Aleks", "Jesse", "Bodo"), round.order)
        assertEquals(listOf("Jesse" to 1, "Bert" to 2, "Aleks" to 2, "Bodo" to 4), lines.map { it.name to it.rank })
        assertEquals(15, lines.first().strokes)
        assertEquals(-1, lines.first().relPar)
    }
}
