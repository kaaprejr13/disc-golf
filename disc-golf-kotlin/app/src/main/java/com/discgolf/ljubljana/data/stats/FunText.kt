package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import java.util.Locale

/**
 * Words for the fun extras in FunExtras.kt, EN + Slovene, following the app language in
 * [S.lang]. Kept apart from Strings.kt so the feature ships self-contained. Two Slovene rules
 * shape every sentence: counts go through [slPlural] (never a number glued to a fixed plural),
 * and player names stay in the nominative, because nicknames have no reliable declension.
 */
object FunText {
    private fun tr(en: String, si: String): String = if (S.lang == Lang.SI) si else en

    /** Slovene count form by n mod 100: 1 → [one], 2 → [two], 3–4 → [few], else [other]. */
    fun slPlural(n: Int, one: String, two: String, few: String, other: String): String =
        when (Math.floorMod(n, 100)) {
            1 -> one
            2 -> two
            3, 4 -> few
            else -> other
        }

    private fun count(n: Int, en: String, enMany: String, si1: String, si2: String, si34: String, siMany: String) =
        tr("$n ${if (n == 1) en else enMany}", "$n ${slPlural(n, si1, si2, si34, siMany)}")

    // Slovene case matters: "še 3 luknje" (nominative) but "za 3 mete" (accusative after za).
    private fun holes(n: Int) = count(n, "hole", "holes", "luknja", "luknji", "luknje", "lukenj")
    private fun rounds(n: Int) = count(n, "round", "rounds", "krog", "kroga", "krogi", "krogov")
    private fun strokesAfterZa(n: Int) = count(n, "stroke", "strokes", "met", "meta", "mete", "metov")
    private fun placesAfterZa(n: Int) = count(n, "place", "places", "mesto", "mesti", "mesta", "mest")
    private fun birdies(n: Int) = count(n, "birdie", "birdies", "birdie", "birdieja", "birdieji", "birdiejev")
    private fun days(n: Int) = count(n, "day", "days", "dan", "dneva", "dnevi", "dni")

    /** One decimal place; Slovene takes a decimal comma. Independent of the device locale. */
    fun decimal(x: Float): String {
        val s = String.format(Locale.ROOT, "%.1f", x)
        return if (S.lang == Lang.SI) s.replace('.', ',') else s
    }

    private fun ordinalEn(n: Int): String {
        val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
        return "$n$suffix"
    }

    private fun joinNames(names: List<String>): String = when (names.size) {
        0 -> ""
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + tr(" & ", " in ") + names.last()
    }

    // ── Hole intel ────────────────────────────────────────────────────────

    /**
     * "Group avg 5.1 · Your best 3 · King of the hole: Bodo". Parts without data are left out
     * rather than shown as zero; null when there is nothing to say at all.
     */
    fun holeIntelLine(intel: HoleIntel): String? {
        val parts = buildList {
            intel.groupAvg?.let { add(tr("Group avg ${decimal(it)}", "Povprečje skupine ${decimal(it)}")) }
            intel.playerBest?.let { add(tr("Your best $it", "Tvoj najboljši $it")) }
            intel.king?.let { add(tr("King of the hole: $it", "Kralj luknje: $it")) }
        }
        return if (parts.isEmpty()) null else parts.joinToString(" · ")
    }

    // ── Live banter ───────────────────────────────────────────────────────

    /** The icon for a banter line, kept separate so the UI can style it apart from the text. */
    fun momentEmoji(m: Moment): String = when (m) {
        is Moment.BeltOnTheLine -> "🥊"
        is Moment.LeaderUnderPressure -> "😬"
        is Moment.HotStreak -> "🔥"
        is Moment.RecordPace -> "📈"
        is Moment.Comeback -> "🚀"
    }

    /** The banter line itself (without its [momentEmoji]). */
    fun moment(m: Moment): String = when (m) {
        is Moment.BeltOnTheLine -> {
            val holder = if (m.defenses >= 2) tr("${m.holder} (${m.defenses} straight)", "${m.holder} (${m.defenses} zapored)")
                else m.holder
            val state = when {
                m.gap > 0 -> tr("the holder leads by ${strokesAfterZa(m.gap)}", "nosilec vodi za ${strokesAfterZa(m.gap)}")
                m.gap < 0 -> tr("the challenger leads by ${strokesAfterZa(-m.gap)}", "izzivalec vodi za ${strokesAfterZa(-m.gap)}")
                else -> tr("dead level", "izenačeno")
            }
            tr("Belt on the line: $holder vs ${m.challenger}, $state",
               "Pas je na kocki: $holder – ${m.challenger}, $state")
        }
        is Moment.LeaderUnderPressure ->
            if (m.lead == 0) tr("All square at the top: ${m.leader} and ${m.chaser}, ${holes(m.holesLeft)} to play",
                                "Na vrhu izenačeno: ${m.leader} in ${m.chaser}, še ${holes(m.holesLeft)}")
            else tr("${m.leader} leads by just ${strokesAfterZa(m.lead)} with ${holes(m.holesLeft)} to play, ${m.chaser} is right there",
                    "${m.leader} vodi le za ${strokesAfterZa(m.lead)}, ${m.chaser} diha za ovratnik, še ${holes(m.holesLeft)}")
        is Moment.HotStreak ->
            tr("${m.player} is on fire: ${birdies(m.birdies)} in the last three holes",
               "${m.player} gori: ${birdies(m.birdies)} v zadnjih treh luknjah")
        is Moment.RecordPace ->
            tr("${m.player} is on course-record pace: tracking ${m.projectedTotal}, record ${m.record}",
               "${m.player} je na poti do rekorda igrišča: tempo ${m.projectedTotal}, rekord ${m.record}")
        is Moment.Comeback ->
            tr("${m.player} climbs ${placesAfterZa(m.placesGained)}, now ${ordinalEn(m.place)}",
               "${m.player} skoči za ${placesAfterZa(m.placesGained)}, zdaj na ${m.place}. mestu")
    }

    // ── Ace pot ───────────────────────────────────────────────────────────

    fun acePotHeadline(pot: AcePot): String = tr("Ace pot: ${pot.potUnits}", "Blagajna za as: ${pot.potUnits}")

    /** How long the pot has been growing. */
    fun aceDrought(pot: AcePot): String = when {
        pot.lastAce == null && pot.roundsSinceLastAce == 0 ->
            tr("The pot is waiting for its first round", "Blagajna čaka na prvi krog")
        pot.lastAce != null && pot.roundsSinceLastAce == 0 ->
            tr("Cracked in the last round!", "Izpraznjena v zadnjem krogu!")
        pot.lastAce == null ->
            tr("No ace yet in ${rounds(pot.roundsSinceLastAce)}", "Brez asa že ${rounds(pot.roundsSinceLastAce)}")
        else ->
            tr("${rounds(pot.roundsSinceLastAce)} since the last ace", "Brez asa že ${rounds(pot.roundsSinceLastAce)}")
    }

    fun lastAceLine(ace: AceEvent): String =
        tr("Last ace: ${ace.name}, hole ${ace.holeNumber} · ${ace.date}",
           "Zadnji as: ${ace.name}, luknja ${ace.holeNumber} · ${ace.date}")

    /** Who took the last pot; null before the first ace. */
    fun lastPayoutLine(pot: AcePot): String? {
        val winners = pot.lastWinners
        return when (winners.size) {
            0 -> null
            1 -> tr("${winners[0]} took the pot of ${pot.lastPotWon}", "Blagajna ${pot.lastPotWon}: ${winners[0]}")
            2 -> tr("${joinNames(winners)} split the pot of ${pot.lastPotWon}",
                    "Blagajno ${pot.lastPotWon} si delita ${joinNames(winners)}")
            else -> tr("${joinNames(winners)} split the pot of ${pot.lastPotWon}",
                       "Blagajno ${pot.lastPotWon} si delijo ${joinNames(winners)}")
        }
    }

    // ── Monthly challenge ─────────────────────────────────────────────────

    fun challengeTitle(kind: ChallengeKind): String = when (kind) {
        ChallengeKind.BIRDIES -> tr("Birdie Hunt", "Lov na birdieje")
        ChallengeKind.ROUNDS -> tr("Get Out There", "Kar na igrišče")
        ChallengeKind.PAR_OR_BETTER -> tr("Par Patrol", "Patrulja za par")
        ChallengeKind.BIG_GROUP_ROUNDS -> tr("Bring the Crew", "Pripelji ekipo")
        ChallengeKind.CLEAN_CARDS -> tr("Clean Sheet", "Čista kartica")
    }

    /** What counts toward the goal, in one short line under the title. */
    fun challengeGoal(kind: ChallengeKind): String = when (kind) {
        ChallengeKind.BIRDIES -> tr("Birdies by anyone in the group", "Birdieji celotne skupine")
        ChallengeKind.ROUNDS -> tr("Rounds played by the group", "Krogi, ki jih odigra skupina")
        ChallengeKind.PAR_OR_BETTER -> tr("Holes at par or better, whole group", "Luknje na par ali bolje, cela skupina")
        ChallengeKind.BIG_GROUP_ROUNDS -> tr("Rounds with 4+ players", "Krogi s 4 ali več igralci")
        ChallengeKind.CLEAN_CARDS -> tr("Cards without a double bogey", "Kartice brez dvojnega bogeyja")
    }

    /** "12 / 18 · 9 days left", or done / month over. */
    fun challengeProgress(ch: MonthlyChallenge): String {
        val tally = "${ch.progress} / ${ch.target}"
        return when {
            ch.done -> tr("$tally · done!", "$tally · opravljeno!")
            ch.daysLeft <= 0 -> tr("$tally · month over", "$tally · mesec je mimo")
            else -> tr("$tally · ${days(ch.daysLeft)} left", "$tally · še ${days(ch.daysLeft)}")
        }
    }
}
