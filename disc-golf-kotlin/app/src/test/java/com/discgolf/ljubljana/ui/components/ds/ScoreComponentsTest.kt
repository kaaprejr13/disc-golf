package com.discgolf.ljubljana.ui.components.ds

import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.theme.DaylightScores
import com.discgolf.ljubljana.ui.theme.NeonScores
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The logic under the score and stat components: notation, bands, words, totals, grid packing. */
class ScoreComponentsTest {

    @After fun resetLanguage() { S.lang = Lang.EN }

    // ── Notation ────────────────────────────────────────────────────────────

    @Test fun notationFollowsGolfConvention() {
        assertEquals(ScoreNotation.DOUBLE_CIRCLE, ScoreNotation.forDiff(-3))
        assertEquals(ScoreNotation.DOUBLE_CIRCLE, ScoreNotation.forDiff(-2))
        assertEquals(ScoreNotation.CIRCLE, ScoreNotation.forDiff(-1))
        assertEquals(ScoreNotation.NONE, ScoreNotation.forDiff(0))
        assertEquals(ScoreNotation.SQUARE, ScoreNotation.forDiff(1))
        assertEquals(ScoreNotation.DOUBLE_SQUARE, ScoreNotation.forDiff(2))
        assertEquals(ScoreNotation.DOUBLE_SQUARE, ScoreNotation.forDiff(7))
    }

    @Test fun notationShapesAreRoundUnderParAndSquareOver() {
        for (diff in -4..6) {
            val n = ScoreNotation.forDiff(diff)
            when {
                diff < 0 -> assertTrue("round under par ($diff)", n.round)
                diff > 0 -> assertTrue("square over par ($diff)", !n.round)
                else -> assertEquals(0, n.rings)
            }
            assertEquals("rings for $diff", if (diff == 0) 0 else if (diff in -1..1) 1 else 2, n.rings)
        }
    }

    /** Shape and colour must never disagree: each notation maps to exactly one score hue. */
    @Test fun notationAndColourShareCutOffs() {
        for (scores in listOf(DaylightScores, NeonScores)) {
            val hueByNotation = mutableMapOf<ScoreNotation, Any>()
            for (diff in -5..8) {
                val hue = scores.forDiff(diff)
                val previous = hueByNotation.put(ScoreNotation.forDiff(diff), hue)
                if (previous != null) assertEquals("diff $diff", previous, hue)
            }
            assertEquals(5, hueByNotation.values.toSet().size)
        }
    }

    // ── DGR bands ───────────────────────────────────────────────────────────

    @Test fun ratingBandCutOffs() {
        assertEquals(RatingBand.EXCEPTIONAL, RatingBand.of(1.25f))
        assertEquals(RatingBand.EXCEPTIONAL, RatingBand.of(1.15f))
        assertEquals(RatingBand.GREAT, RatingBand.of(1.144f))
        assertEquals(RatingBand.GREAT, RatingBand.of(1.05f))
        assertEquals(RatingBand.SOLID, RatingBand.of(1.0f))
        assertEquals(RatingBand.SOLID, RatingBand.of(0.95f))
        assertEquals(RatingBand.BELOW, RatingBand.of(0.91f))
        assertEquals(RatingBand.BELOW, RatingBand.of(0.85f))
        assertEquals(RatingBand.ROUGH, RatingBand.of(0.844f))
        assertEquals(RatingBand.ROUGH, RatingBand.of(0.2f))
    }

    /** A rating that READS as a cut-off is in that band: the number and its colour agree. */
    @Test fun bandFollowsTheRatingAsShown() {
        mapOf(
            1.149f to RatingBand.EXCEPTIONAL, // shows "1.15"
            1.049f to RatingBand.GREAT,       // "1.05"
            0.949f to RatingBand.SOLID,       // "0.95"
            0.849f to RatingBand.BELOW,       // "0.85"
        ).forEach { (r, band) ->
            assertEquals("rating $r shows ${ScoreStrings.ratingText(r)}", band, RatingBand.of(r))
            assertEquals(DaylightScores.forBand(band), DaylightScores.forRating(r))
        }
        assertEquals("DGR 1.15, Exceptional", ScoreStrings.ratingDescription(1.149f))
    }

    /**
     * Every rating the app can show: the band comes from exactly the number on screen, including
     * half-way values such as 0.945 (a float, just under 0.945), which read "0.94" and must not
     * be coloured as 0.95. Found on a device with Bert's real season average.
     */
    @Test fun bandAndTextAgreeForEveryShownRating() {
        var i = 0
        while (i <= 20_000) {
            val r = 0.5f + i * 0.00005f
            val text = ScoreStrings.ratingText(r)
            assertEquals("rating $r reads $text", RatingBand.of(text.toFloat()), RatingBand.of(r))
            i++
        }
        assertEquals("0.94", ScoreStrings.ratingText(0.945f))
        assertEquals(RatingBand.BELOW, RatingBand.of(0.945f))
    }

    @Test fun bandFillMatchesTheRatingColour() {
        var r = 0.5f
        while (r <= 1.5f) {
            for (scores in listOf(DaylightScores, NeonScores)) {
                assertEquals("rating $r", scores.forRating(r), scores.forBand(RatingBand.of(r)))
            }
            r += 0.005f
        }
    }

    @Test fun bandNamesInBothLanguages() {
        assertEquals("Great", ScoreStrings.bandName(RatingBand.GREAT))
        assertEquals("Rough", ScoreStrings.bandName(RatingBand.ROUGH))
        S.lang = Lang.SI
        assertEquals("Odlično", ScoreStrings.bandName(RatingBand.GREAT))
        assertEquals("Pod povprečjem", ScoreStrings.bandName(RatingBand.BELOW))
    }

    @Test fun ratingTextUsesTheDecimalCommaInSlovene() {
        assertEquals("1.14", ScoreStrings.ratingText(1.14f))
        assertEquals("0.80", ScoreStrings.ratingText(0.8f))
        assertEquals("–", ScoreStrings.ratingText(Float.NaN))
        assertEquals("DGR 1.14, Great", ScoreStrings.ratingDescription(1.14f))
        S.lang = Lang.SI
        assertEquals("1,14", ScoreStrings.ratingText(1.14f))
        assertEquals("DGR 1,25, Izjemno", ScoreStrings.ratingDescription(1.25f))
        assertEquals("DGR še ni izračunan", ScoreStrings.ratingDescription(Float.NaN))
    }

    // ── Spoken scores ───────────────────────────────────────────────────────

    @Test fun glyphDescriptionsSpellTheScoreOut() {
        assertEquals("4, par", ScoreStrings.scoreDescription(4, 4))
        assertEquals("3, birdie", ScoreStrings.scoreDescription(3, 4))
        assertEquals("2, eagle", ScoreStrings.scoreDescription(2, 4))
        assertEquals("2, albatross", ScoreStrings.scoreDescription(2, 5))
        assertEquals("1, ace", ScoreStrings.scoreDescription(1, 3))
        assertEquals("5, bogey", ScoreStrings.scoreDescription(5, 4))
        assertEquals("6, double bogey", ScoreStrings.scoreDescription(6, 4))
        assertEquals("7, 3 over par", ScoreStrings.scoreDescription(7, 4))
        S.lang = Lang.SI
        assertEquals("1, as", ScoreStrings.scoreDescription(1, 3))
        assertEquals("6, dvojni bogey", ScoreStrings.scoreDescription(6, 4))
        assertEquals("8, 4 nad parom", ScoreStrings.scoreDescription(8, 4))
    }

    @Test fun stepperNamesThePlayer() {
        assertEquals("Decrease score for Bodo", ScoreStrings.decreaseScore("Bodo"))
        assertEquals("Increase score for Bodo", ScoreStrings.increaseScore("Bodo"))
        assertEquals("Bodo: 4, par", ScoreStrings.playerScoreDescription("Bodo", 4, 4))
        S.lang = Lang.SI
        assertEquals("Zmanjšaj rezultat za Bodo", ScoreStrings.decreaseScore("Bodo"))
        assertEquals("Povečaj rezultat za Bodo", ScoreStrings.increaseScore("Bodo"))
        assertEquals("Bodo: 3, birdie", ScoreStrings.playerScoreDescription("Bodo", 3, 4))
    }

    @Test fun scorecardSummaryUsesTheScreenTitleAndSlovenePlurals() {
        assertEquals("Scorecard, 1 hole, par 3", ScoreStrings.scorecardSummary(1, 3))
        S.lang = Lang.SI
        assertEquals("Rezultatna kartica, 2 luknji, par 6", ScoreStrings.scorecardSummary(2, 6))
        assertEquals("Rezultatna kartica, 3 luknje, par 9", ScoreStrings.scorecardSummary(3, 9))
        assertEquals("Rezultatna kartica, 18 lukenj, par 57", ScoreStrings.scorecardSummary(18, 57))
    }

    /** What the Scorecard itself says per cell: a back-nine start reads "hole 10", never "hole 1". */
    @Test fun scorecardCellsSayTheCourseHoleNumber() {
        val backNine = (10..18).map { HoleData(it, if (it == 14) 4 else 3) }
        val rows = listOf(ScorecardRow("Aleks", listOf(4, 3, null)), ScorecardRow("Bodo", listOf(3)))
        assertEquals("Aleks, hole 10, par 3: 4, bogey", scorecardCellDescription(backNine, rows, 0, 0, currentHoleIndex = 2))
        assertEquals("Aleks, hole 12, par 3: not played, current hole", scorecardCellDescription(backNine, rows, 0, 2, currentHoleIndex = 2))
        assertEquals("Bodo, hole 11, par 3: not played", scorecardCellDescription(backNine, rows, 1, 1, currentHoleIndex = null))
        S.lang = Lang.SI
        assertEquals("Aleks, luknja 12, par 3: ni vpisano, trenutna luknja", scorecardCellDescription(backNine, rows, 0, 2, 2))
    }

    // ── Scorecard totals ────────────────────────────────────────────────────

    private val holes = listOf(HoleData(1, 3), HoleData(2, 3), HoleData(3, 4), HoleData(4, 3))

    @Test fun totalsCountOnlyPlayedHoles() {
        val t = scorecardTotal(holes, listOf(3, null, 6, 2))
        assertEquals(11, t.strokes)
        assertEquals(1, t.vsPar) // par 3 + 4 + 3 = 10 over the three played holes
        assertEquals(3, t.played)
        assertEquals(ScorecardTotal(0, 0, 0), scorecardTotal(holes, emptyList()))
        // Extra scores beyond the holes list are ignored rather than crashing.
        assertEquals(3, scorecardTotal(holes.take(1), listOf(3, 9, 9)).strokes)
    }

    @Test fun leaderIsBestAgainstParAndTiesShare() {
        val a = ScorecardTotal(strokes = 12, vsPar = 0, played = 4)
        val b = ScorecardTotal(strokes = 9, vsPar = 2, played = 2) // fewer throws, but behind
        val c = ScorecardTotal(strokes = 13, vsPar = 0, played = 4)
        assertEquals(setOf(0, 2), scorecardLeaders(listOf(a, b, c)))
        assertEquals(setOf(0), scorecardLeaders(listOf(a, b)))
    }

    @Test fun nobodyLeadsWhenAloneLevelOrUnplayed() {
        val a = ScorecardTotal(12, 0, 4)
        val none = ScorecardTotal(0, 0, 0)
        assertEquals(emptySet<Int>(), scorecardLeaders(listOf(a)))
        assertEquals(emptySet<Int>(), scorecardLeaders(listOf(a, a.copy())))
        assertEquals(emptySet<Int>(), scorecardLeaders(listOf(none, none)))
        // A player with no scores yet can't lead or block a leader.
        assertEquals(setOf(0), scorecardLeaders(listOf(a, none)))
    }

    @Test fun totalWordsSayLeaderAndEvenPar() {
        assertEquals("Aleks, total 25, 1 over par, leader", ScoreStrings.totalDescription("Aleks", 25, 1, 8, leader = true))
        assertEquals("Bodo, total 24, even par", ScoreStrings.totalDescription("Bodo", 24, 0, 8, leader = false))
        assertEquals("Bert, no scores yet", ScoreStrings.totalDescription("Bert", 0, 0, 0, leader = false))
        S.lang = Lang.SI
        assertEquals("Jesse, skupaj 20, 2 pod parom", ScoreStrings.totalDescription("Jesse", 20, -2, 8, leader = false))
    }

    // ── Bento grid ──────────────────────────────────────────────────────────

    @Test fun bentoPacksHalvesInPairsAndKeepsOrder() {
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3, 4)), packBentoRows(listOf(2, 1, 1, 1, 1)))
        // A half tile before a wide one keeps its place and its half width.
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), packBentoRows(listOf(1, 2, 1)))
        assertEquals(listOf(listOf(0, 1), listOf(2)), packBentoRows(listOf(1, 1, 1)))
        assertEquals(emptyList<List<Int>>(), packBentoRows(emptyList()))
    }

    @Test fun rankWords() {
        assertEquals("Rank 1, leader", ScoreStrings.rankDescription(1, leader = true))
        assertEquals("Rank 3", ScoreStrings.rankDescription(3, leader = false))
        S.lang = Lang.SI
        assertEquals("1. mesto, vodilni", ScoreStrings.rankDescription(1, leader = true))
    }

    @Test fun shareFormatsAre1080WideAt360Dp() {
        for (f in ShareFormat.entries) {
            assertEquals(1080, f.widthPx)
            assertEquals(3f, f.density, 0f)
        }
        assertEquals(450f, ShareFormat.PORTRAIT.heightDp.value, 0.001f)
        assertEquals(640f, ShareFormat.STORY.heightDp.value, 0.001f)
    }
}
