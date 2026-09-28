package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S

/**
 * Text for seasons, the season table and the season-scoped Wrapped. Kept apart from [S] so
 * this pack owns its strings, but it follows [S.lang] so the whole app switches together.
 * Every count goes through a plural form: Slovene has four (1 krog, 2 kroga, 3 krogi,
 * 5 krogov), so a number is never glued to one fixed word.
 */
object SeasonStrings {

    fun seasonLabel(year: Int) = tr("Season $year", "Sezona $year")

    fun wrapIntro(year: Int) = tr("Your $year season", "Tvoja sezona $year")

    fun rounds(n: Int) = tr(
        if (n == 1) "1 round" else "$n rounds",
        sl(n, "$n krog", "$n kroga", "$n krogi", "$n krogov")
    )

    /** "across 3 rounds": Slovene uses the locative, which only differs for the singular. */
    fun acrossRounds(n: Int) = tr(
        if (n == 1) "across 1 round" else "across $n rounds",
        sl(n, "v $n krogu", "v $n krogih", "v $n krogih", "v $n krogih")
    )

    fun throwsTotal(n: Int) = tr(
        if (n == 1) "1 throw flung in total" else "$n throws flung in total",
        sl(n, "skupno $n vržen met", "skupno $n vržena meta", "skupno $n vrženi meti", "skupno $n vrženih metov")
    )

    fun wins(n: Int) = tr(
        if (n == 1) "1 win" else "$n wins",
        sl(n, "$n zmaga", "$n zmagi", "$n zmage", "$n zmag")
    )

    fun votes(n: Int) = tr(
        if (n == 1) "1 vote" else "$n votes",
        sl(n, "$n glas", "$n glasova", "$n glasovi", "$n glasov")
    )

    /** Placement points from their doubled form: "38", "2.5" (EN) / "2,5" (SI). */
    fun pointsValue(halfPoints: Int): String {
        val whole = halfPoints / 2
        return if (halfPoints % 2 == 0) "$whole" else tr("$whole.5", "$whole,5")
    }

    /** "38 points" / "38 točk". A shared place gives a half point, and Slovene puts a
     *  decimal in the genitive singular ("2,5 točke", like "1,5 litra"). */
    fun points(halfPoints: Int): String {
        val v = pointsValue(halfPoints)
        if (halfPoints % 2 != 0) return tr("$v points", "$v točke")
        val n = halfPoints / 2
        return tr(if (n == 1) "1 point" else "$v points", sl(n, "$v točka", "$v točki", "$v točke", "$v točk"))
    }

    fun pointsAndWins(halfPoints: Int, wins: Int) = "${points(halfPoints)} · ${wins(wins)}"

    /** Slovene plural form picked by the last two digits: 1, 2, 3–4, everything else. */
    private fun sl(n: Int, one: String, two: String, few: String, other: String): String =
        when (Math.floorMod(n, 100)) {
            1 -> one
            2 -> two
            3, 4 -> few
            else -> other
        }

    private fun tr(en: String, si: String): String = when (S.lang) {
        Lang.EN -> en
        Lang.SI -> si
    }
}
