package com.discgolf.ljubljana.data

/**
 * Course achievements (lifetime badges) and match awards (end-of-round cards).
 * Catalog + thresholds were calibrated against real Ljubljana score data.
 * All conditions are computed from a few primitives reduced into [RoundView] /
 * [MatchPlayerView] so they work regardless of how the rating is stored.
 */

enum class AchTier { BRONZE, SILVER, GOLD, PLATINUM }

private fun trL(en: String, si: String) = if (S.lang == Lang.SI) si else en

// ── Reduced views over the primitives ──────────────────────────────────────

/** One completed round, reduced to what achievements reason about. */
data class RoundView(
    val date: String,
    val total: Int,
    val relPar: Int,
    val dgr: Float,
    val scores: List<Int>,
    val holes: List<HoleData>
) {
    val holeDiffs: List<Int> = scores.indices.filter { it < holes.size }.map { scores[it] - holes[it].par }
    val birdies: Int get() = holeDiffs.count { it <= -1 }
    val worstHole: Int get() = holeDiffs.maxOrNull() ?: 0
    fun diffAtHole(number: Int): Int? {
        val i = holes.indexOfFirst { it.number == number }
        return if (i in holeDiffs.indices) holeDiffs[i] else null
    }
}

private fun longestAtOrUnderPar(diffs: List<Int>): Int {
    var best = 0; var run = 0
    for (d in diffs) { if (d <= 0) { run++; if (run > best) best = run } else run = 0 }
    return best
}

/** One player's line in a single match, reduced to what awards reason about. */
data class MatchPlayerView(
    val name: String,
    val total: Int,
    val relPar: Int,
    val dgr: Float,
    val scores: List<Int>,
    val holes: List<HoleData>
) {
    val holeDiffs: List<Int> = scores.indices.filter { it < holes.size }.map { scores[it] - holes[it].par }
    val birdies: Int get() = holeDiffs.count { it <= -1 }
    val bogeys: Int get() = holeDiffs.count { it == 1 }
    val doublesPlus: Int get() = holeDiffs.count { it >= 2 }
    val worstHole: Int get() = holeDiffs.maxOrNull() ?: 0
    val isFull: Boolean get() = holeDiffs.size >= 18
    val front9: Int get() = (0 until 9).sumOf { holeDiffs.getOrElse(it) { 0 } }
    val back9: Int get() = (9 until 18).sumOf { holeDiffs.getOrElse(it) { 0 } }
    fun diffAtHole(number: Int): Int? {
        val i = holes.indexOfFirst { it.number == number }
        return if (i in holeDiffs.indices) holeDiffs[i] else null
    }
    fun hasParFourEagle(): Boolean =
        scores.indices.any { it < holes.size && holes[it].par == 4 && scores[it] == 2 }
}

// ── Achievements ───────────────────────────────────────────────────────────

data class AchievementDef(
    val id: String,
    val emoji: String,
    val tier: AchTier,
    val nameEn: String, val nameSi: String,
    val descEn: String, val descSi: String,
    val target: Int,
    val metric: (List<RoundView>) -> Int
) {
    val name: String get() = trL(nameEn, nameSi)
    val desc: String get() = trL(descEn, descSi)
}

data class EarnedAchievement(val def: AchievementDef, val current: Int) {
    val unlocked: Boolean get() = current >= def.target
    val fraction: Float get() = if (def.target <= 0) 1f else (current.toFloat() / def.target).coerceIn(0f, 1f)
}

object Achievements {
    /**
     * The catalog is calibrated for the 18-hole default Ljubljana course: absolute totals
     * ("under 65") and its signature holes. It is only evaluated for full normal rounds on
     * [DEFAULT_COURSE] — see GameViewModel.getAchievements.
     */
    val courseId: String get() = DEFAULT_COURSE.id

    val ALL: List<AchievementDef> = listOf(
        AchievementDef("breaking_the_seal", "🐦", AchTier.BRONZE,
            "Breaking the Seal", "Prvi birdie",
            "Your first-ever birdie on the course. Welcome to the scoring club.",
            "Tvoj prvi birdie na igrišču. Dobrodošel v klubu.",
            1) { rs -> rs.sumOf { it.birdies } },
        AchievementDef("just_showed_up", "🎉", AchTier.BRONZE,
            "Just Happy To Be Here", "Glavno, da sem tu",
            "Showing up is half the battle. Play 5 rounds.",
            "Priti je pol uspeha. Odigraj 5 krogov.",
            5) { rs -> rs.size },
        AchievementDef("above_the_curve", "📈", AchTier.BRONZE,
            "Above the Curve", "Nad povprečjem",
            "Play a round that beats the group average (DGR 1.00+).",
            "Odigraj krog nad povprečjem skupine (DGR 1.00+).",
            1) { rs -> rs.count { it.dgr >= 1.00f } },
        AchievementDef("survived_the_beast", "🐉", AchTier.BRONZE,
            "Survived the Beast", "Preživel zver",
            "Tame hole #14 — 195m, par 4, the meanest brute — at par or better.",
            "Ukroti luknjo #14 — 195m, par 4, najhujšo — na par ali bolje.",
            1) { rs -> rs.count { (it.diffAtHole(14) ?: 99) <= 0 } },
        AchievementDef("bag_of_bricks", "🧱", AchTier.BRONZE,
            "Bag of Bricks", "Vreča opek",
            "You met The Wall. Repeatedly. Survive 5 rounds with a triple-or-worse hole.",
            "Spoznal si zid. Večkrat. Preživi 5 krogov s trojnim ali hujšim.",
            5) { rs -> rs.count { it.worstHole >= 3 } },
        AchievementDef("crossing_seventy", "🎯", AchTier.SILVER,
            "Crossing Seventy", "Pod 70",
            "Card a round under 70. The upper half of humanity.",
            "Odigraj krog pod 70. Zgornja polovica človeštva.",
            1) { rs -> rs.count { it.total < 70 } },
        AchievementDef("grinder", "⚙️", AchTier.SILVER,
            "Grinder", "Garač",
            "Loyalty pays. Log 10 rounds on the course.",
            "Zvestoba se splača. Odigraj 10 krogov.",
            10) { rs -> rs.size },
        AchievementDef("birdie_brace", "🐦", AchTier.SILVER,
            "Double Trouble", "Dvojni birdie",
            "Two birdies in a single round. Twice the magic.",
            "Dva birdieja v enem krogu. Dvojna magija.",
            1) { rs -> rs.count { it.birdies >= 2 } },
        AchievementDef("closing_time", "🔒", AchTier.SILVER,
            "Closing Time", "Zaključek",
            "Play the closing stretch #16–#18 at even par or better, 3 times.",
            "Odigraj zaključek #16–#18 na par ali bolje, 3-krat.",
            3) { rs -> rs.count { r ->
                val a = r.diffAtHole(16); val b = r.diffAtHole(17); val c = r.diffAtHole(18)
                a != null && b != null && c != null && a + b + c <= 0
            } },
        AchievementDef("consistently_mediocre", "➖", AchTier.SILVER,
            "Consistently Mediocre", "Vztrajno povprečen",
            "Never great, never terrible. Post 8 rounds of pure average (DGR 0.95–1.05).",
            "Nikoli odličen, nikoli grozen. 8 povprečnih krogov (DGR 0.95–1.05).",
            8) { rs -> rs.count { it.dgr in 0.95f..1.05f } },
        AchievementDef("sub_65_club", "🔥", AchTier.GOLD,
            "Sixty-Five Club", "Klub pod 65",
            "A round under 65. Elite air — only the best ever get here.",
            "Krog pod 65. Elitni zrak — le najboljši pridejo sem.",
            1) { rs -> rs.count { it.total < 65 } },
        AchievementDef("par_train", "🚂", AchTier.GOLD,
            "Par Train", "Par vlak",
            "Five holes in a row at par or better, in one round.",
            "Pet lukenj zapored na par ali bolje, v enem krogu.",
            5) { rs -> rs.maxOfOrNull { longestAtOrUnderPar(it.holeDiffs) } ?: 0 },
        AchievementDef("clean_sheet", "🧼", AchTier.GOLD,
            "Clean Sheet", "Čista kartica",
            "A whole round with zero double bogeys or worse. Very rare.",
            "Cel krog brez dvojnega bogeyja ali hujšega. Zelo redko.",
            1) { rs -> rs.count { it.worstHole <= 1 } },
        AchievementDef("eagle_has_landed", "🦅", AchTier.GOLD,
            "The Eagle Has Landed", "Orel je pristal",
            "An eagle on a par-4: a 2 where par is 4. Pure disrespect.",
            "Eagle na par-4: dvojka, kjer je par 4. Čisto nespoštovanje.",
            1) { rs -> rs.sumOf { r -> r.scores.indices.count { i -> i < r.holes.size && r.holes[i].par == 4 && r.scores[i] == 2 } } },
        AchievementDef("signature_sweep", "⚔️", AchTier.GOLD,
            "Signature Sweep", "Mojstrski niz",
            "Par-or-better on the signature monsters #9, #14 AND #18 in one round.",
            "Par ali bolje na #9, #14 IN #18 v enem krogu.",
            1) { rs -> rs.count { r ->
                val a = r.diffAtHole(9); val b = r.diffAtHole(14); val c = r.diffAtHole(18)
                a != null && b != null && c != null && a <= 0 && b <= 0 && c <= 0
            } },
        AchievementDef("rating_royalty", "👑", AchTier.GOLD,
            "Rating Royalty", "Kraljevi rating",
            "Post a 1.18 DGR round. Genuinely elite.",
            "Odigraj krog z DGR 1.18. Resnično elitno.",
            1) { rs -> rs.count { it.dgr >= 1.18f } },
        AchievementDef("hat_trick_hunter", "🎩", AchTier.PLATINUM,
            "Hat-Trick Hunter", "Hat-trick",
            "THREE birdies in one round. The stuff of legend.",
            "TRIJE birdieji v enem krogu. Legendarno.",
            1) { rs -> rs.count { it.birdies >= 3 } },
        AchievementDef("into_the_fifties", "🌌", AchTier.PLATINUM,
            "Into the Fifties", "V petdeseta",
            "Break 60. The white whale — never recorded on this course.",
            "Pod 60. Beli kit — še nikoli zabeleženo.",
            1) { rs -> rs.count { it.total < 60 } },
        AchievementDef("hole_in_one", "🌟", AchTier.PLATINUM,
            "Hole in One", "Luknja v enem",
            "An ACE. Score 1 on any hole. Be the first in the history books.",
            "AS. Vrzi 1 na katerikoli luknji. Bodi prvi v zgodovini.",
            1) { rs -> rs.sumOf { r -> r.scores.count { it == 1 } } },
        AchievementDef("impossible_trinity", "🏅", AchTier.PLATINUM,
            "The Impossible Trinity", "Nemogoča trojica",
            "Across your career: a sub-60 round, an ace, AND a 3-birdie round.",
            "V karieri: krog pod 60, as IN krog s 3 birdieji.",
            3) { rs -> listOf(
                rs.any { it.total < 60 },
                rs.any { r -> r.scores.any { it == 1 } },
                rs.any { it.birdies >= 3 }
            ).count { it } }
    )
}

// ── Match awards ────────────────────────────────────────────────────────────

data class MatchAwardDef(
    val id: String,
    val emoji: String,
    val positive: Boolean,
    val priority: Int, // lower shows first
    val nameEn: String, val nameSi: String,
    val descEn: String, val descSi: String
) {
    val name: String get() = trL(nameEn, nameSi)
    val desc: String get() = trL(descEn, descSi)
}

/**
 * Which rounds an award may fire on. Several awards were calibrated on the 18-hole
 * Ljubljana course: absolute totals ("under 65") or its signature hole numbers (#9, #14,
 * #16-#18). On a 9-hole round or another course those would hand out nonsense, so each
 * rule declares the least it needs.
 */
enum class AwardScope {
    /** Meaningful on any round (relative to the field or per hole). */
    ANY,
    /** Needs a full round — counts of bogeys/birdies across "the whole card", front vs back. */
    FULL,
    /** Needs a full normal round on the default Ljubljana course (absolute totals, hole numbers). */
    HOME
}

/** What kind of round the awards are for. */
data class MatchRound(val full: Boolean, val homeCourse: Boolean)

private class AwardRule(
    val def: MatchAwardDef,
    val scope: AwardScope = AwardScope.ANY,
    val winners: (List<MatchPlayerView>) -> List<String>
)

object MatchAwards {
    private fun mvp(vs: List<MatchPlayerView>): MatchPlayerView? =
        vs.minWithOrNull(compareBy<MatchPlayerView> { it.total }.thenByDescending { it.birdies }.thenByDescending { it.dgr })

    private val RULES: List<AwardRule> = listOf(
        AwardRule(MatchAwardDef("mvp", "🏆", true, 0,
            "MVP", "MVP",
            "Lowest total in the match. The one everyone was chasing.",
            "Najnižji skupni rezultat. Tisti, ki so ga vsi lovili.")) { vs ->
            listOfNotNull(mvp(vs)?.name) },
        AwardRule(MatchAwardDef("curb_stomp", "😤", true, 1,
            "Curb Stomp", "Razbitje",
            "Won by 8+ strokes. Not a match — an execution.",
            "Zmaga z 8+ meti. Ne tekma — usmrtitev.")) { vs ->
            if (vs.size < 2) emptyList() else {
                val s = vs.sortedBy { it.total }
                if (s[1].total - s[0].total >= 8) listOf(s[0].name) else emptyList()
            } },
        AwardRule(MatchAwardDef("birdie_hunter", "🏹", true, 2,
            "Birdie Hunter", "Lovec na birdieje",
            "Most birdies in the match. The sniper of the group.",
            "Največ birdiejev v tekmi. Ostrostrelec skupine.")) { vs ->
            // most birdies wins; tie → lowest total
            val w = vs.filter { it.birdies >= 1 }
                .sortedWith(compareByDescending<MatchPlayerView> { it.birdies }.thenBy { it.total })
                .firstOrNull()
            listOfNotNull(w?.name) },
        AwardRule(MatchAwardDef("beast_slayer", "🐲", true, 2,
            "Beast Slayer", "Pobijalec zveri",
            "Best combined score on the signature trio #9, #14, #18.",
            "Najboljši skupni rezultat na #9, #14, #18."), AwardScope.HOME) { vs ->
            val elig = vs.filter { it.diffAtHole(9) != null && it.diffAtHole(14) != null && it.diffAtHole(18) != null }
            val w = elig.minWithOrNull(compareBy<MatchPlayerView> {
                it.diffAtHole(9)!! + it.diffAtHole(14)!! + it.diffAtHole(18)!!
            }.thenBy { it.total })
            listOfNotNull(w?.name) },
        AwardRule(MatchAwardDef("the_closer", "🔒", true, 2,
            "The Closer", "Zaključevalec",
            "Ice in the veins: best score across the final three holes #16–#18.",
            "Mirne živce: najboljši na zadnjih treh luknjah #16–#18."), AwardScope.HOME) { vs ->
            val elig = vs.filter { it.diffAtHole(16) != null && it.diffAtHole(17) != null && it.diffAtHole(18) != null }
            val w = elig.minWithOrNull(compareBy<MatchPlayerView> {
                it.diffAtHole(16)!! + it.diffAtHole(17)!! + it.diffAtHole(18)!!
            }.thenBy { it.total })
            listOfNotNull(w?.name) },
        AwardRule(MatchAwardDef("steady_hands", "🧤", true, 3,
            "Steady Hands", "Mirne roke",
            "Calmest disc in the field: fewest blow-up holes.",
            "Najmirnejši disk: najmanj polomljenih lukenj.")) { vs ->
            if (vs.size < 2) emptyList()
            else listOf(vs.sortedWith(compareBy<MatchPlayerView> { it.doublesPlus }.thenBy { it.total }).first().name) },
        AwardRule(MatchAwardDef("comeback_kid", "📈", true, 3,
            "Comeback Kid", "Preobrat",
            "Back-9 way better than the front-9. Finished like a different player.",
            "Zadnjih 9 veliko boljših od prvih 9. Kot drug igralec."), AwardScope.FULL) { vs ->
            vs.filter { it.isFull && (it.front9 - it.back9) >= 4 }.map { it.name } },
        AwardRule(MatchAwardDef("sub_65_sniper", "🔭", true, 4,
            "Sub-65 Sniper", "Ostrostrelec pod 65",
            "Posted a round under 65. Elite scoring, certified.",
            "Krog pod 65. Elitno, potrjeno."), AwardScope.HOME) { vs ->
            vs.filter { it.total < 65 }.map { it.name } },
        AwardRule(MatchAwardDef("eagle_eye", "🦅", true, 4,
            "Eagle Eye", "Orlovo oko",
            "Dropped an eagle on a par-4. Highlight-reel stuff.",
            "Eagle na par-4. Za posnetek tedna.")) { vs ->
            vs.filter { it.hasParFourEagle() }.map { it.name } },
        AwardRule(MatchAwardDef("the_machine", "🤖", true, 4,
            "The Machine", "Stroj",
            "Robotic: every hole within one of par. No disasters.",
            "Robotsko: vsaka luknja znotraj enega od para. Brez polomov."), AwardScope.FULL) { vs ->
            vs.filter { it.worstHole <= 1 }.map { it.name } },
        AwardRule(MatchAwardDef("personal_everest", "⛰️", true, 5,
            "Personal Everest", "Osebni Everest",
            "Broke 70 this round. A milestone all the same.",
            "Pod 70 ta krog. Vseeno mejnik."), AwardScope.HOME) { vs ->
            val m = mvp(vs)?.name
            vs.filter { it.total < 70 && it.name != m }.map { it.name } },
        AwardRule(MatchAwardDef("wall_magnet", "🧱", false, 6,
            "Wall Magnet", "Magnet za zid",
            "The trees loved you. Most double-bogey-or-worse holes (5+).",
            "Drevesa so te oboževala. Največ dvojnih bogeyjev ali hujših (5+)."), AwardScope.FULL) { vs ->
            // most blow-up holes wins; tie → worse (higher) total
            val w = vs.sortedWith(compareByDescending<MatchPlayerView> { it.doublesPlus }.thenByDescending { it.total }).firstOrNull()
            if (w != null && w.doublesPlus >= 5) listOf(w.name) else emptyList() },
        AwardRule(MatchAwardDef("blew_the_lead", "🫠", false, 6,
            "Blew the Lead", "Zapravil prednost",
            "Best front-9 of the group, then folded on the back. Choke documented.",
            "Najboljših prvih 9, nato zlom na zadnjih. Dokumentirano."), AwardScope.FULL) { vs ->
            val full = vs.filter { it.isFull }
            if (full.size < 2) emptyList() else {
                val leader = full.minWithOrNull(compareBy<MatchPlayerView> { it.front9 }.thenBy { it.total })
                val champ = vs.minByOrNull { it.total }
                if (leader != null && champ != null && leader.name != champ.name && leader.back9 > leader.front9)
                    listOf(leader.name) else emptyList()
            } },
        AwardRule(MatchAwardDef("sandbaggers_mirage", "🏜️", false, 6,
            "Spectacular Implosion", "Veličastni polom",
            "The match's single most spectacular blow-up hole (+4 or worse).",
            "Najbolj veličastna polomljena luknja (+4 ali hujše).")) { vs ->
            // biggest single blow-up hole wins; tie → worse (higher) total
            val w = vs.sortedWith(compareByDescending<MatchPlayerView> { it.worstHole }.thenByDescending { it.total }).firstOrNull()
            if (w != null && w.worstHole >= 4) listOf(w.name) else emptyList() },
        AwardRule(MatchAwardDef("wooden_spoon", "🥄", false, 7,
            "Wooden Spoon", "Lesena žlica",
            "Someone has to come last. Today, that's you.",
            "Nekdo mora biti zadnji. Danes si to ti.")) { vs ->
            if (vs.size < 3) emptyList()
            else listOf(vs.sortedWith(compareByDescending<MatchPlayerView> { it.total }.thenBy { it.dgr }).first().name) },
        AwardRule(MatchAwardDef("plus_thirty_club", "🪣", false, 8,
            "Plus-Thirty Club", "Klub +30",
            "Finished at +30 or worse. The course filed a restraining order.",
            "Končal pri +30 ali hujše. Igrišče je vložilo tožbo.")) { vs ->
            vs.filter { it.relPar >= 30 }.map { it.name } },
        AwardRule(MatchAwardDef("birdieless", "🚫", false, 8,
            "Birdie-Less", "Brez birdieja",
            "A full round and not a single birdie. The chances were there. Allegedly.",
            "Cel krog brez birdieja. Priložnosti so bile. Baje."), AwardScope.FULL) { vs ->
            vs.filter { it.birdies == 0 }.map { it.name } },
        AwardRule(MatchAwardDef("bogey_golf", "😐", false, 8,
            "Bogey Golf", "Bogey golf",
            "Bogey after bogey. Relentlessly, painfully average.",
            "Bogey za bogeyjem. Neusmiljeno povprečno."), AwardScope.FULL) { vs ->
            vs.filter { it.bogeys >= 12 && it.birdies == 0 }.map { it.name } },
        AwardRule(MatchAwardDef("participation", "🎖️", false, 9,
            "Participation Trophy", "Trofeja za udeležbo",
            "You finished all the holes. That is a sentence we can say about you.",
            "Končal si vse luknje. To je stavek, ki ga lahko rečemo o tebi."), AwardScope.FULL) { vs ->
            val m = mvp(vs)?.name
            vs.filter { it.name != m && it.birdies == 0 && it.relPar >= 15 }.map { it.name } }
    )

    /** Fallback so every finisher gets at least one card (CS2 end screen is never empty). */
    private val FALLBACK = MatchAwardDef("mr_reliable", "🥏", true, 50,
        "Mr. Reliable", "G. Zanesljivi",
        "Showed up, played every hole, caused no headlines. A round was had.",
        "Prišel, odigral vse luknje, brez naslovnic. Krog je bil odigran.")

    /**
     * Assign awards to each player (capped & priority-sorted for a tidy end screen). Rules
     * whose [AwardScope] the [round] doesn't satisfy are skipped.
     */
    fun assign(views: List<MatchPlayerView>, round: MatchRound): Map<String, List<MatchAwardDef>> {
        if (views.isEmpty()) return emptyMap()
        val byPlayer = linkedMapOf<String, MutableList<MatchAwardDef>>()
        views.forEach { byPlayer[it.name] = mutableListOf() }
        RULES.forEach { rule ->
            val allowed = when (rule.scope) {
                AwardScope.ANY -> true
                AwardScope.FULL -> round.full
                AwardScope.HOME -> round.full && round.homeCourse
            }
            if (allowed) rule.winners(views).forEach { name -> byPlayer[name]?.add(rule.def) }
        }
        return byPlayer.mapValues { (_, list) ->
            (if (list.isEmpty()) listOf(FALLBACK) else list).sortedBy { it.priority }.take(4)
        }
    }
}
