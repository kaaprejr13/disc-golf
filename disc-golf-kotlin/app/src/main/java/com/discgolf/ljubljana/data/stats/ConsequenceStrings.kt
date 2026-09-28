package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.Achievements
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S

/** The line for this consequence in the current app language ([S.lang]). */
fun Consequence.text(): String = ConsequenceStrings.text(this)

/** One-line summary of a feed round ("Aleks wins with 61 (+3) · 6 players"). */
fun FeedItem.text(): String = ConsequenceStrings.feedLine(this)

/**
 * EN + SI copy for round consequences and the feed. Kept out of [S] so this pack doesn't
 * touch Strings.kt; it reads [S.lang] so the in-app language switch applies here too.
 *
 * Slovene names aren't declined (we can't inflect arbitrary names), so sentences keep the
 * name in the nominative or lean on "igralca/igralcu <name>", and verbs stay in the present
 * tense, which is gender-neutral. Every count goes through a plural helper.
 */
object ConsequenceStrings {

    fun text(c: Consequence): String = when (c) {
        is Consequence.CourseRecord -> tr(
            "Course record! ${c.name} cards ${c.total} (old mark ${c.previousBest})",
            "Rekord igrišča! ${c.name}: ${c.total} (stari rekord ${c.previousBest})"
        )
        is Consequence.BeltChanged -> if (c.from == null) tr(
            "${c.holder} claims the first belt vs ${c.opponent}",
            "${c.holder} osvoji prvi pas proti igralcu ${c.opponent}"
        ) else tr(
            "${c.holder} snatches the belt from ${c.from}",
            "${c.holder} iztrga pas igralcu ${c.from}"
        )
        is Consequence.BeltDefended -> tr(
            "${c.holder} keeps the belt vs ${c.opponent}, ${c.defenses} straight",
            "${c.holder} ubrani pas proti igralcu ${c.opponent}, ${c.defenses} zapored"
        )
        is Consequence.PersonalBest -> tr(
            "${c.name} smashes a personal best: ${c.total} (was ${c.previousBest})",
            "${c.name} podre osebni rekord: ${c.total} (prej ${c.previousBest})"
        )
        is Consequence.TableMove -> when {
            c.toRank == 1 -> tr(
                "${c.name} goes top of the table",
                "${c.name} skoči na vrh lestvice"
            )
            c.toRank < c.fromRank -> tr(
                "${c.name} climbs to #${c.toRank} on the table (from #${c.fromRank})",
                "${c.name} se povzpne na ${c.toRank}. mesto lestvice (prej ${c.fromRank}.)"
            )
            else -> tr(
                "${c.name} slips to #${c.toRank} on the table (from #${c.fromRank})",
                "${c.name} zdrsne na ${c.toRank}. mesto lestvice (prej ${c.fromRank}.)"
            )
        }
        is Consequence.BeersOwed -> when {
            c.beersAdded == c.total -> tr(
                "${c.debtor} now owes ${c.creditor} ${beers(c.total)}",
                "${c.debtor} zdaj dolguje igralcu ${c.creditor} ${beers(c.total)}"
            )
            c.beersAdded == 1 -> tr(
                "${c.debtor} owes ${c.creditor} another beer, ${beers(c.total)} on the tab",
                "${c.debtor} dolguje igralcu ${c.creditor} še eno pivo, skupaj ${beers(c.total)}"
            )
            else -> tr(
                "${c.debtor} owes ${c.creditor} ${beers(c.beersAdded)} more, ${beers(c.total)} on the tab",
                "${c.debtor} dolguje igralcu ${c.creditor} še ${beers(c.beersAdded)}, skupaj ${beers(c.total)}"
            )
        }
        is Consequence.AchievementUnlocked -> {
            val badge = Achievements.ALL.find { it.id == c.achievementId }?.name ?: c.achievementId
            tr("${c.name} unlocks “$badge”", "${c.name} odklene dosežek „$badge“")
        }
        is Consequence.Streak -> tr(
            "Nobody can stop ${c.name}: ${wins(c.wins)} in a row",
            "Nihče ne ustavi igralca ${c.name}: ${wins(c.wins)} zapored"
        )
    }

    /** Header for the Home feed of rounds synced in from other phones. */
    val feedTitle: String get() = tr("New since you last looked", "Novo od zadnjič")

    /** Badge for the number of unseen rounds ("3 novi krogi"). */
    fun newRounds(n: Int): String = tr(
        en(n, "new round", "new rounds"),
        si(n, "nov krog", "nova kroga", "novi krogi", "novih krogov")
    )

    fun feedLine(f: FeedItem): String = tr(
        "${f.winner} wins with ${f.winnerTotal} (${rel(f.winnerRelPar)}) · ${players(f.playerCount)}",
        "Zmaga ${f.winner}: ${f.winnerTotal} (${rel(f.winnerRelPar)}) · ${players(f.playerCount)}"
    )

    private fun beers(n: Int) = tr(en(n, "beer", "beers"), si(n, "pivo", "piva", "piva", "piv"))
    private fun wins(n: Int) = tr(en(n, "win", "wins"), si(n, "zmaga", "zmagi", "zmage", "zmag"))
    private fun players(n: Int) = tr(en(n, "player", "players"), si(n, "igralec", "igralca", "igralci", "igralcev"))

    private fun rel(r: Int) = if (r == 0) "E" else if (r > 0) "+$r" else "$r"

    /** "n word" in English: singular only for exactly one. */
    internal fun en(n: Int, one: String, other: String): String = "$n ${if (n == 1) one else other}"

    /**
     * "n word" in Slovene, which has singular, dual, plural and genitive plural chosen by the
     * last two digits: 1, 101 → one; 2, 102 → two; 3, 4, 103 → few; 0, 5–100, 111 → other.
     */
    internal fun si(n: Int, one: String, two: String, few: String, other: String): String {
        val form = when (kotlin.math.abs(n) % 100) {
            1 -> one
            2 -> two
            3, 4 -> few
            else -> other
        }
        return "$n $form"
    }

    private fun tr(en: String, si: String): String = when (S.lang) {
        Lang.EN -> en
        Lang.SI -> si
    }
}
