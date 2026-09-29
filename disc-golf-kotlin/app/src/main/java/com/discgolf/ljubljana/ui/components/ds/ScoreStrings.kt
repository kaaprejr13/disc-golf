package com.discgolf.ljubljana.ui.components.ds

import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.stats.FunText
import com.discgolf.ljubljana.ui.theme.holeName
import java.util.Locale

/**
 * EN + SI words for the score and stat components, following the in-app language in [S.lang].
 * Kept out of Strings.kt so this pack ships self-contained (the FunText pattern). Player names
 * stay in the nominative ("rezultat za Bodo"): nicknames have no reliable declension.
 *
 * Most of this is what TalkBack says, so it spells things out that the screen abbreviates
 * ("double bogey", not "Dbl Bogey"; "3 over par", not "+3").
 */
object ScoreStrings {
    private fun tr(en: String, si: String): String = if (S.lang == Lang.SI) si else en

    // ── Stepper ──────────────────────────────────────────────────────────
    fun decreaseScore(name: String) = tr("Decrease score for $name", "Zmanjšaj rezultat za $name")
    fun increaseScore(name: String) = tr("Increase score for $name", "Povečaj rezultat za $name")
    val enterScore get() = tr("Enter score", "Vpiši rezultat")

    // ── Score names ──────────────────────────────────────────────────────

    /**
     * The spoken name of [score] on a hole of [par], lower case so it sits inside a sentence.
     * Built on [holeName]; only the cases it abbreviates or can't know are spelled out here.
     */
    fun scoreName(score: Int, par: Int): String {
        val diff = score - par
        return when {
            score == 1 -> tr("ace", "as")
            diff == 2 -> tr("double bogey", "dvojni bogey")
            diff > 2 -> overPar(diff)
            else -> holeName(score, par).removeSuffix("!").lowercase(Locale.ROOT)
        }
    }

    /** "4, par": what a score glyph says. */
    fun scoreDescription(score: Int, par: Int) = "$score, ${scoreName(score, par)}"

    /** "Bodo: 4, par": a stepper's score, which has to say whose it is. */
    fun playerScoreDescription(name: String, score: Int, par: Int) = "$name: ${scoreDescription(score, par)}"

    /** A total against par, in words ("even par", "3 over par", "2 under par"). */
    fun relParSpoken(diff: Int): String = when {
        diff == 0 -> tr("even par", "enako paru")
        diff > 0 -> overPar(diff)
        else -> tr("${-diff} under par", "${-diff} pod parom")
    }

    private fun overPar(n: Int) = tr("$n over par", "$n nad parom")

    // ── Scorecard ────────────────────────────────────────────────────────
    // Column labels are display-only (the header rows are summarised for TalkBack instead).
    val holeHeader get() = tr("HOLE", "LUKNJA")
    val parHeader get() = "PAR"
    val totalHeader get() = tr("TOT", "SKUPAJ")
    val notPlayed get() = tr("not played", "ni vpisano")
    val editScore get() = tr("Edit score", "Uredi rezultat")

    /**
     * "Aleks, hole 3, par 3: 4, bogey" (", current hole" on the hole being played). Hole is the
     * course's own number, never an index.
     */
    fun cellDescription(name: String, holeNumber: Int, par: Int, score: Int?, current: Boolean = false): String =
        tr("$name, hole $holeNumber, par $par: ", "$name, luknja $holeNumber, par $par: ") +
            (score?.let { scoreDescription(it, par) } ?: notPlayed) +
            (if (current) tr(", current hole", ", trenutna luknja") else "")

    /** "Aleks, total 25, 1 over par, leader". */
    fun totalDescription(name: String, strokes: Int, vsPar: Int, played: Int, leader: Boolean): String {
        if (played == 0) return tr("$name, no scores yet", "$name, še brez rezultatov")
        val base = tr("$name, total $strokes, ", "$name, skupaj $strokes, ") + relParSpoken(vsPar)
        return if (leader) base + tr(", leader", ", vodilni") else base
    }

    /**
     * What the header rows say as one node: "Scorecard, 18 holes, par 57". Same word as the
     * screen title (S.scorecard), so TalkBack and the screen agree.
     */
    fun scorecardSummary(holes: Int, par: Int): String = tr(
        "Scorecard, $holes ${if (holes == 1) "hole" else "holes"}, par $par",
        "Rezultatna kartica, $holes ${FunText.slPlural(holes, "luknja", "luknji", "luknje", "lukenj")}, par $par"
    )

    val legendEagle get() = "Eagle+"
    val legendBirdie get() = "Birdie"
    val legendBogey get() = "Bogey"
    val legendDouble get() = tr("Double+", "Dvojni+")

    // ── DGR rating ───────────────────────────────────────────────────────
    fun bandName(band: RatingBand): String = when (band) {
        RatingBand.EXCEPTIONAL -> tr("Exceptional", "Izjemno")
        RatingBand.GREAT -> tr("Great", "Odlično")
        RatingBand.SOLID -> tr("Solid", "Solidno")
        RatingBand.BELOW -> tr("Below", "Pod povprečjem")
        RatingBand.ROUGH -> tr("Rough", "Slabo")
    }

    /** A rating with two decimals in the app language ([Fmt.dgr]); a dash when not rated yet. */
    internal fun ratingText(rating: Float): String = if (rating.isNaN()) "–" else Fmt.dgr(rating)

    /** "DGR 1.14, Great" / "DGR 1,14, Odlično". */
    fun ratingDescription(rating: Float): String =
        if (rating.isNaN()) tr("DGR not rated yet", "DGR še ni izračunan")
        else "DGR ${ratingText(rating)}, ${bandName(RatingBand.of(rating))}"

    // ── Ranked rows ──────────────────────────────────────────────────────
    fun rankDescription(rank: Int, leader: Boolean): String =
        tr("Rank $rank", "$rank. mesto") + if (leader) tr(", leader", ", vodilni") else ""
}
