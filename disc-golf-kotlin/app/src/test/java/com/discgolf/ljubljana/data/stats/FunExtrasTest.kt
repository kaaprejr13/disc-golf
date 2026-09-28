package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

/** Hole intel, live banter, the ace pot and the monthly challenge (FunExtras.kt + FunText). */
class FunExtrasTest {

    @After fun resetLanguage() { S.lang = Lang.EN }

    // ── Hole intel ────────────────────────────────────────────────────────────

    @Test fun kingNeedsEnoughPlaysThenLowestAverageThenMorePlays() {
        val h = listOf(
            round(1, card("A", 5 to 3), card("B", 5 to 3), card("Zed", 5 to 2), card("E", 5 to 4)),
            round(2, card("A", 5 to 3), card("B", 5 to 3), card("E", 5 to 4)),
            round(3, card("B", 5 to 3), card("E", 5 to 4)),
            round(4, card("B", 5 to 3)),
        )
        // Zed's lone 2 is the best average but only one play; A and B tie on 3.0, B has more plays.
        assertEquals("B", holeIntel(h, ID, 5, null, minPlays = 2).king)
        assertEquals(3f, holeIntel(h, ID, 5, null, minPlays = 2).kingAvg!!, 0f)
        // Default minPlays = 3 drops A (2 plays) as well.
        assertEquals("B", holeIntel(h, ID, 5, null).king)
        // With everyone eligible the lone 2 wins outright.
        assertEquals("Zed", holeIntel(h, ID, 5, null, minPlays = 1).king)
    }

    @Test fun kingTieOnAverageAndPlaysGoesToTheName() {
        val h = listOf(
            round(1, card("Bodo", 7 to 2), card("Aleks", 7 to 4)),
            round(2, card("Bodo", 7 to 4), card("Aleks", 7 to 2)),
        )
        val intel = holeIntel(h, ID, 7, null, minPlays = 2)
        assertEquals("Aleks", intel.king)
        assertEquals(3f, intel.kingAvg!!, 0f)
    }

    @Test fun intelNumbersComeFromCountedRoundsOnTheCourseOnly() {
        val counted = listOf(
            round(1, card("Bodo", 9 to 4), card("Bert", 9 to 6)),
            round(2, card("Bodo", 9 to 5), card("Bert", 9 to 7)),
            round(3, card("Bodo", 9 to 3)),
        )
        val noise = listOf(
            // A front nine, a challenger round and another course, each with an ace on hole 9:
            // none may touch hole 9's numbers.
            round(4, PlayerGameResult("Bert", List(9) { 1 }), holes = HOLES.take(9), halfRound = "first"),
            round(5, card("Bert", 9 to 1), challenger = "putters_only"),
            round(6, card("Bert", 9 to 1), courseId = "elsewhere"),
        )
        val intel = holeIntel(counted + noise, ID, 9, "Bert")
        assertEquals(5f, intel.groupAvg!!, 1e-6f) // (4+6+5+7+3)/5
        assertEquals(5, intel.groupPlays)
        assertEquals(6, intel.playerBest)
        assertEquals(6.5f, intel.playerAvg!!, 1e-6f)
        assertEquals("Bodo", intel.king) // 3 plays, avg 4.0; Bert has only 2
        assertEquals(4f, intel.kingAvg!!, 1e-6f)

        val nobody = holeIntel(counted, ID, 9, player = null)
        assertNull(nobody.playerBest)
        assertNull(nobody.playerAvg)
        val empty = holeIntel(emptyList(), ID, 9, "Bert")
        assertEquals(HoleIntel(null, 0, null, null, null, null), empty)
    }

    @Test fun holesAreMatchedByNumberNotCardPosition() {
        val reversed = HOLES.reversed()
        val scores = reversed.map { it.par }.toMutableList().apply { this[0] = 2 } // position 0 is hole 18
        val g = GameRecord(
            id = 1, date = "d1", courseId = ID, courseName = "",
            players = listOf(PlayerGameResult("Ted", scores, scores.sum(), scores.sum() - 58)),
            courseHoles = reversed
        )
        assertTrue(g.isCounted)
        assertEquals(2f, holeIntel(listOf(g), ID, 18, "Ted").groupAvg!!, 0f)
        assertEquals(3f, holeIntel(listOf(g), ID, 1, "Ted").groupAvg!!, 0f)
        // The ace pot reads hole numbers the same way: card position 1 is hole 17 here.
        val aced = g.copy(players = g.players.map { p -> p.copy(scores = p.scores.toMutableList().apply { this[1] = 1 }) })
        assertEquals(17, acePot(listOf(aced), now = Long.MAX_VALUE).lastAce!!.holeNumber)
    }

    @Test fun holeKingsListsEveryHoleWithAKing() {
        val h = listOf(
            round(1, card("Bodo", 9 to 4), card("Bert", 9 to 3)),
            round(2, card("Bodo", 9 to 5), card("Bert", 9 to 3)),
            round(3, card("Bodo", 9 to 3)),
        )
        val kings = holeKings(h, ID, minPlays = 2)
        assertEquals((1..18).toList(), kings.keys.toList())
        assertEquals("Bert", kings[9]) // 3.0 over Bodo's 4.0
        assertEquals("Bodo", kings[1]) // level on par everywhere else: more plays wins
        assertTrue(holeKings(h, ID, minPlays = 4).isEmpty())
    }

    @Test fun intelLineInBothLanguagesWithTheSloveneDecimalComma() {
        val intel = HoleIntel(5.1f, 10, 3, 4.2f, "Bodo", 4.0f)
        assertEquals("Group avg 5.1 · Your best 3 · King of the hole: Bodo", FunText.holeIntelLine(intel))
        S.lang = Lang.SI
        assertEquals("Povprečje skupine 5,1 · Tvoj najboljši 3 · Kralj luknje: Bodo", FunText.holeIntelLine(intel))
    }

    @Test fun intelLineOmitsPartsWithoutData() {
        assertEquals("Group avg 5.0", FunText.holeIntelLine(HoleIntel(5f, 2, null, null, null, null)))
        assertEquals("Group avg 5.0 · King of the hole: Bodo",
            FunText.holeIntelLine(HoleIntel(5f, 6, null, null, "Bodo", 4f)))
        assertEquals("Your best 3", FunText.holeIntelLine(HoleIntel(null, 0, 3, 3f, null, null)))
        assertNull(FunText.holeIntelLine(HoleIntel(null, 0, null, null, null, null)))
    }

    // ── Live banter ───────────────────────────────────────────────────────────

    /** Bodo beat Bert once (a belt), and the course record is Bodo's 58. */
    private val banterEngine = StatsEngine(
        history = listOf(round(1, card("Bodo"), card("Bert", 1 to 4))),
        courses = listOf(DEFAULT_COURSE),
        savedPlayers = listOf("Bert", "Bodo"),
        now = 10 * DAY
    )

    private fun live(
        played: Int, standings: Map<String, Int>, last: Map<String, Int> = standings.mapValues { 0 },
        earlier: List<Map<String, Int>> = emptyList(), courseId: String? = null
    ) = LiveMoment(played, played, 18, standings, last, earlier, courseId)

    @Test fun silenceWhenNothingIsInteresting() {
        val early = live(3, mapOf("Bodo" to 1, "Bert" to 2), last = mapOf("Bodo" to 0, "Bert" to 1), courseId = ID)
        assertNull(momentOf(early, banterEngine))
        // A finished round is the summary screen's job, even with a one-stroke finish.
        assertNull(momentOf(live(18, mapOf("Ted" to 3, "Vasko" to 4)), banterEngine))
    }

    @Test fun beltOnTheLineOnlyOnTheBackHalfAndWithinTwo() {
        assertEquals(
            Moment.BeltOnTheLine("Bodo", "Bert", defenses = 1, gap = 1),
            momentOf(live(12, mapOf("Bodo" to 5, "Bert" to 6, "Jason" to 20)), banterEngine)
        )
        assertEquals(
            Moment.BeltOnTheLine("Bodo", "Bert", defenses = 1, gap = -2),
            momentOf(live(9, mapOf("Bodo" to 7, "Bert" to 5)), banterEngine)
        )
        assertNull(momentOf(live(12, mapOf("Bodo" to 5, "Bert" to 8)), banterEngine))
        assertNull(momentOf(live(8, mapOf("Bodo" to 5, "Bert" to 6)), banterEngine))
    }

    @Test fun priorityPutsTheBeltAboveTheLeaderUnderPressure() {
        val input = live(16, mapOf("Bodo" to 5, "Bert" to 6))
        val all = momentsOf(input, banterEngine)
        assertEquals(
            listOf(Moment.BeltOnTheLine("Bodo", "Bert", 1, 1), Moment.LeaderUnderPressure("Bodo", "Bert", 1, 2)),
            all
        )
        assertEquals(all.first(), momentOf(input, banterEngine))
    }

    @Test fun leaderUnderPressureNeedsATightLeadLate() {
        assertEquals(
            Moment.LeaderUnderPressure("Ted", "Vasko", lead = 1, holesLeft = 2),
            momentOf(live(16, mapOf("Vasko" to 11, "Ted" to 10, "Jesse" to 30)), banterEngine)
        )
        assertEquals( // tied at the top: the name orders the pair
            Moment.LeaderUnderPressure("Ted", "Vasko", lead = 0, holesLeft = 3),
            momentOf(live(15, mapOf("Vasko" to 10, "Ted" to 10)), banterEngine)
        )
        assertNull(momentOf(live(16, mapOf("Ted" to 10, "Vasko" to 12)), banterEngine))
        assertNull(momentOf(live(14, mapOf("Ted" to 10, "Vasko" to 11)), banterEngine))
    }

    @Test fun hotStreakNeedsABirdieOnTheLastHoleAndTwoOfThree() {
        val standings = mapOf("Ted" to -4, "Vasko" to 3)
        // Holes 1–4; only the last two (par, birdie) are inside the three-hole window.
        val earlier = listOf(mapOf("Ted" to -1), mapOf("Ted" to -1), mapOf("Ted" to 0), mapOf("Ted" to -1))
        assertEquals(
            Moment.HotStreak("Ted", birdies = 2),
            momentOf(live(5, standings, last = mapOf("Ted" to -1, "Vasko" to 0), earlier = earlier), banterEngine)
        )
        // Two birdies earlier but a par on the hole just played: the streak has cooled.
        assertNull(momentOf(live(5, standings, last = mapOf("Ted" to 0, "Vasko" to 0),
            earlier = listOf(mapOf("Ted" to -1), mapOf("Ted" to -1))), banterEngine))
        // Not enough holes to judge a streak.
        assertNull(momentOf(live(2, standings, last = mapOf("Ted" to -1), earlier = listOf(mapOf("Ted" to -1))), banterEngine))
    }

    @Test fun recordPaceProjectsFromAThirdOfTheWayIn() {
        val standings = mapOf("Ted" to -1, "Vasko" to 5)
        assertEquals( // 58 + (-1 × 18/9) = 56 against Bodo's 58
            Moment.RecordPace("Ted", projectedTotal = 56, record = 58),
            momentOf(live(9, standings, courseId = ID), banterEngine)
        )
        assertNull(momentOf(live(9, standings), banterEngine))                      // round won't count
        assertNull(momentOf(live(5, standings, courseId = ID), banterEngine))       // too early
        assertNull(momentOf(live(9, mapOf("Ted" to 0), courseId = ID), banterEngine)) // level pace ≠ a record
    }

    @Test fun comebackIsDerivedFromTheLastHole() {
        val after = mapOf("Jason" to 2, "Vasko" to 3, "Jesse" to 3, "Ted" to 4)
        val last = mapOf("Jason" to 0, "Vasko" to 0, "Jesse" to -2, "Ted" to 0)
        // Before: Jason 2, Vasko 3, Ted 4, Jesse 5 → Jesse climbs from 4th to a shared 2nd.
        assertEquals(Moment.Comeback("Jesse", placesGained = 2, place = 2), momentOf(live(6, after, last), banterEngine))
        // A birdie from 3rd to 2nd is one place: not a comeback.
        assertNull(momentOf(live(6, after, last.mapValues { 0 } + ("Jesse" to -1)), banterEngine))
    }

    @Test fun banterWordsInBothLanguages() {
        val belt = Moment.BeltOnTheLine("Bodo", "Bert", 5, 1)
        val tied = Moment.LeaderUnderPressure("Ted", "Vasko", 0, 3)
        val back = Moment.Comeback("Jesse", 2, 2)
        assertEquals("Belt on the line: Bodo (5 straight) vs Bert, the holder leads by 1 stroke", FunText.moment(belt))
        assertEquals("All square at the top: Ted and Vasko, 3 holes to play", FunText.moment(tied))
        assertEquals("Jesse climbs 2 places, now 2nd", FunText.moment(back))
        assertEquals("🥊", FunText.momentEmoji(belt))
        S.lang = Lang.SI
        assertEquals("Pas je na kocki: Bodo (5 zapored) – Bert, nosilec vodi za 1 met", FunText.moment(belt))
        assertEquals("Na vrhu izenačeno: Ted in Vasko, še 3 luknje", FunText.moment(tied))
        assertEquals("Jesse skoči za 2 mesti, zdaj na 2. mestu", FunText.moment(back))
        assertEquals("Ted vodi le za 2 meta, Vasko diha za ovratnik, še 1 luknja",
            FunText.moment(Moment.LeaderUnderPressure("Ted", "Vasko", 2, 1)))
        assertEquals("Ted gori: 3 birdieji v zadnjih treh luknjah", FunText.moment(Moment.HotStreak("Ted", 3)))
    }

    // ── Ace pot ───────────────────────────────────────────────────────────────

    @Test fun potAccumulatesThenResetsOnAnAce() {
        val r1 = round(1 * DAY, card("A"), card("B"))
        val r2 = round(2 * DAY, card("A"), card("B"), card("C"))
        val r3 = round(3 * DAY, card("A"), card("B"), card("C"), card("D"))
        val before = acePot(listOf(r3, r1, r2), now = 10 * DAY)
        assertEquals(3, before.roundsSinceLastAce)
        assertEquals(9, before.potUnits)
        assertNull(before.lastAce)
        assertEquals(listOf("A" to 3, "B" to 3, "C" to 2, "D" to 1), before.contributors.toList())
        assertTrue(before.lastWinners.isEmpty())

        val r4 = round(4 * DAY, card("A"), card("C", 6 to 1))
        val cracked = acePot(listOf(r4, r3, r1, r2), now = 10 * DAY)
        assertEquals(0, cracked.roundsSinceLastAce)
        assertEquals(0, cracked.potUnits)
        assertTrue(cracked.contributors.isEmpty())
        assertEquals(AceEvent("C", 6, "d${4 * DAY}", 4 * DAY), cracked.lastAce)
        assertEquals(11, cracked.lastPotWon) // 9 carried + this round's 2
        assertEquals(listOf("C"), cracked.lastWinners)

        val r5 = round(5 * DAY, card("A"), card("B"))
        val after = acePot(listOf(r1, r2, r3, r4, r5), now = 10 * DAY)
        assertEquals(1, after.roundsSinceLastAce)
        assertEquals(2, after.potUnits)
        assertEquals(mapOf("A" to 1, "B" to 1), after.contributors)
        assertEquals("C", after.lastAce!!.name)
    }

    @Test fun twoAcesInOneRoundSplitThePot() {
        val h = listOf(
            round(1 * DAY, card("A"), card("B")),
            round(2 * DAY, card("A", 11 to 1), card("B", 6 to 1), card("C")),
        )
        val pot = acePot(h, now = 10 * DAY)
        assertEquals(listOf(6, 11), pot.lastAceRound.map { it.holeNumber }) // play order
        assertEquals(AceEvent("A", 11, "d${2 * DAY}", 2 * DAY), pot.lastAce)
        assertEquals(listOf("B", "A"), pot.lastWinners)
        assertEquals(5, pot.lastPotWon)
        assertEquals(2.5f, pot.lastShare, 0f)
        assertEquals("B & A split the pot of 5", FunText.lastPayoutLine(pot))
        assertNull(FunText.lastPayoutLine(acePot(h.take(1), now = 10 * DAY)))
        S.lang = Lang.SI
        assertEquals("Blagajno 5 si delita B in A", FunText.lastPayoutLine(pot))
    }

    @Test fun stakeNowAndUncountedRounds() {
        val h = listOf(
            round(1 * DAY, card("A"), card("B")),
            round(2 * DAY, PlayerGameResult("A", List(9) { 1 }), holes = HOLES.take(9), halfRound = "first"),
            round(3 * DAY, card("A", 3 to 1), challenger = "putters_only"),
            round(20 * DAY, card("A", 3 to 1), card("B")), // after 'now'
        )
        val pot = acePot(h, now = 10 * DAY, stakePerPlayer = 2)
        assertEquals(1, pot.roundsSinceLastAce)
        assertEquals(4, pot.potUnits)
        assertNull(pot.lastAce)
        assertEquals(mapOf("A" to 2, "B" to 2), pot.contributors)
    }

    @Test fun aceTextWithSlovenePlurals() {
        val dry = AcePot(8, null, 23, emptyMap())
        assertEquals("Ace pot: 23", FunText.acePotHeadline(dry))
        assertEquals("No ace yet in 8 rounds", FunText.aceDrought(dry))
        assertEquals("1 round since the last ace",
            FunText.aceDrought(AcePot(1, AceEvent("Bodo", 6, "d", 1), 2, emptyMap())))
        S.lang = Lang.SI
        assertEquals("Blagajna za as: 23", FunText.acePotHeadline(dry))
        assertEquals("Brez asa že 8 krogov", FunText.aceDrought(dry))
        assertEquals("Brez asa že 2 kroga", FunText.aceDrought(dry.copy(roundsSinceLastAce = 2)))
        assertEquals("Brez asa že 3 krogi", FunText.aceDrought(dry.copy(roundsSinceLastAce = 3)))
        assertEquals("Brez asa že 101 krog", FunText.aceDrought(dry.copy(roundsSinceLastAce = 101)))
        assertEquals("Zadnji as: Bodo, luknja 6 · 18 Apr", FunText.lastAceLine(AceEvent("Bodo", 6, "18 Apr", 1)))
    }

    // ── Monthly challenge ─────────────────────────────────────────────────────

    @Test fun kindIsStableAndVariedAndNeverRepeatsBackToBack() {
        var prev = challengeKindFor(2019, 12)
        for (y in 2020..2045) {
            val year = (1..12).map { challengeKindFor(y, it) }
            assertEquals(year, (1..12).map { challengeKindFor(y, it) })
            assertTrue("$y: $year", year.toSet().size >= 3)
            year.forEach { k -> assertNotEquals("repeat in $y", prev, k); prev = k }
        }
        // The kind ignores history, so every phone agrees without syncing.
        val busy = List(10) { round(utc(2026, 8, it + 1), card("A"), card("B")) }
        assertEquals(
            monthlyChallenge(emptyList(), 2026, 9, utc(2026, 9, 5), timeZone = UTC).kind,
            monthlyChallenge(busy, 2026, 9, utc(2026, 9, 5), timeZone = UTC).kind
        )
    }

    @Test fun targetIsCalibratedFromPastActiveMonths() {
        val (y, m) = firstMonthOf(ChallengeKind.ROUNDS)
        val now = utc(y, m, 10)
        assertEquals(ChallengeKind.ROUNDS.fallback, challenge(emptyList(), y, m, now).target)
        // Active months with 2, 4, 6, 10 rounds (and an empty one) → median 5 × 1.2 = 6.
        val h = roundsIn(monthsBack(y, m, 1), 4) + roundsIn(monthsBack(y, m, 2), 10) +
            roundsIn(monthsBack(y, m, 4), 2) + roundsIn(monthsBack(y, m, 5), 6)
        assertEquals(6, challenge(h, y, m, now).target)
        // Sparse history hits the floor; a frantic month hits the ceiling.
        assertEquals(2, challenge(roundsIn(monthsBack(y, m, 1), 1), y, m, now).target)
        assertEquals(20, challenge(roundsIn(monthsBack(y, m, 1), 30), y, m, now).target)
        // Only the latest 12 active months count: an old busy era doesn't set today's bar.
        val recent = (1..12).flatMap { roundsIn(monthsBack(y, m, it), 1) }
        val old = (13..25).flatMap { roundsIn(monthsBack(y, m, it), 20) }
        assertEquals(2, challenge(recent + old, y, m, now).target)
        // Months after the target never feed its calibration.
        assertEquals(ChallengeKind.ROUNDS.fallback, challenge(roundsIn(monthsBack(y, m, -1), 30), y, m, now).target)
    }

    @Test fun progressAndDaysLeft() {
        val (y, m) = firstMonthOf(ChallengeKind.ROUNDS)
        val h = roundsIn(y to m, 3) + round(utc(y, m, 2), card("A"), challenger = "putters_only")
        val days = GregorianCalendar(UTC).apply { clear(); set(y, m - 1, 1) }.getActualMaximum(GregorianCalendar.DAY_OF_MONTH)
        val mid = challenge(h, y, m, utc(y, m, 10))
        assertEquals(3, mid.progress)
        assertEquals(days - 9, mid.daysLeft) // the 10th itself still counts
        assertEquals(1, challenge(h, y, m, utc(y, m, days, 23)).daysLeft)
        assertEquals(days, challenge(h, y, m, utc(y, m, 1, 0) - 1).daysLeft)
        assertEquals(0, challenge(h, y, m, utc(y, m, days, 23) + 3_600_000).daysLeft)
        assertTrue(!mid.done)
        assertTrue(mid.copy(progress = mid.target).done)
    }

    @Test fun scoreBasedKindsCountTheRightThings() {
        run {
            val (y, m) = firstMonthOf(ChallengeKind.BIRDIES)
            val h = listOf(
                round(utc(y, m, 3), card("A", 1 to 2, 2 to 2), card("B", 9 to 3)),
                round(utc(y, m, 4), card("A", 1 to 2), challenger = "putters_only"),
            )
            assertEquals(3, challenge(h, y, m, utc(y, m, 5)).progress)
        }
        run {
            val (y, m) = firstMonthOf(ChallengeKind.PAR_OR_BETTER)
            val h = listOf(round(utc(y, m, 3), card("A"), card("B", 1 to 4)))
            assertEquals(35, challenge(h, y, m, utc(y, m, 5)).progress)
        }
        run {
            val (y, m) = firstMonthOf(ChallengeKind.CLEAN_CARDS)
            val h = listOf(round(utc(y, m, 3), card("A"), card("B", 3 to 5), card("C", 3 to 4, 9 to 5)))
            assertEquals(2, challenge(h, y, m, utc(y, m, 5)).progress)
        }
        run {
            val (y, m) = firstMonthOf(ChallengeKind.BIG_GROUP_ROUNDS)
            val h = listOf(
                round(utc(y, m, 3), card("A"), card("B"), card("C"), card("D")),
                round(utc(y, m, 4), card("A"), card("B"), card("C")),
            )
            assertEquals(1, challenge(h, y, m, utc(y, m, 5)).progress)
        }
    }

    @Test fun challengeTextWithSloveneDays() {
        val ch = MonthlyChallenge(ChallengeKind.BIRDIES, 2026, 9, target = 18, progress = 12, daysLeft = 9)
        assertEquals("12 / 18 · 9 days left", FunText.challengeProgress(ch))
        assertEquals("12 / 18 · 1 day left", FunText.challengeProgress(ch.copy(daysLeft = 1)))
        assertEquals("18 / 18 · done!", FunText.challengeProgress(ch.copy(progress = 18)))
        assertEquals("12 / 18 · month over", FunText.challengeProgress(ch.copy(daysLeft = 0)))
        S.lang = Lang.SI
        assertEquals("12 / 18 · še 1 dan", FunText.challengeProgress(ch.copy(daysLeft = 1)))
        assertEquals("12 / 18 · še 2 dneva", FunText.challengeProgress(ch.copy(daysLeft = 2)))
        assertEquals("12 / 18 · še 4 dnevi", FunText.challengeProgress(ch.copy(daysLeft = 4)))
        assertEquals("12 / 18 · še 9 dni", FunText.challengeProgress(ch))
        assertEquals("Lov na birdieje", FunText.challengeTitle(ChallengeKind.BIRDIES))
    }

    @Test fun slovenePluralRule() {
        val forms = listOf(1, 2, 3, 4, 5, 11, 12, 100, 101, 102, 103, 111, 0)
            .map { FunText.slPlural(it, "krog", "kroga", "krogi", "krogov") }
        assertEquals(listOf("krog", "kroga", "krogi", "krogi", "krogov", "krogov", "krogov", "krogov",
            "krog", "kroga", "krogi", "krogov", "krogov"), forms)
    }

    // ── Golden: the group's real rounds ──────────────────────────────────────

    @Test fun goldenHoleNineAverageAndNoAcesYet() {
        val rounds = parseRounds(javaClass.classLoader!!.getResource("disc_golf_scores.txt")!!.readText())
        assertEquals(8, rounds.count { it.isCounted })
        val cards = rounds.flatMap { it.players }
        assertTrue(cards.all { it.scores.size == 18 })

        val intel = holeIntel(rounds, ID, 9, "Aleks")
        assertEquals(cards.map { it.scores[8] }.average().toFloat(), intel.groupAvg!!, 1e-6f)
        assertEquals(cards.size, intel.groupPlays)

        val pot = acePot(rounds, now = rounds.maxOf { it.id } + DAY)
        assertEquals(8, pot.roundsSinceLastAce)
        assertNull(pot.lastAce)
        assertEquals(cards.size, pot.potUnits)
    }

    // ── Fixtures ──────────────────────────────────────────────────────────────

    /** A full card on the default course: par everywhere except the (hole → score) overrides. */
    private fun card(name: String, vararg overrides: Pair<Int, Int>): PlayerGameResult {
        val sc = HOLES.map { it.par }.toMutableList()
        overrides.forEach { (hole, s) -> sc[hole - 1] = s }
        return PlayerGameResult(name, sc, sc.sum(), sc.sum() - 58)
    }

    private fun round(
        id: Long, vararg cards: PlayerGameResult, holes: List<HoleData> = HOLES,
        halfRound: String? = null, challenger: String? = null, courseId: String = ID
    ) = GameRecord(
        id = id, date = "d$id", courseId = courseId, courseName = "", players = cards.toList(),
        challengerMode = challenger, halfRound = halfRound, courseHoles = holes
    )

    private fun utc(y: Int, m: Int, d: Int, h: Int = 12): Long =
        GregorianCalendar(UTC).apply { clear(); set(y, m - 1, d, h, 0) }.timeInMillis

    private fun monthsBack(y: Int, m: Int, k: Int): Pair<Int, Int> {
        val t = y * 12 + (m - 1) - k
        return Math.floorDiv(t, 12) to Math.floorMod(t, 12) + 1
    }

    /** [n] one-player par rounds spread over days 1…n (wrapping) of that month. */
    private fun roundsIn(month: Pair<Int, Int>, n: Int): List<GameRecord> =
        (0 until n).map { i -> round(utc(month.first, month.second, i % 28 + 1) + i, card("A")) }

    private fun firstMonthOf(kind: ChallengeKind): Pair<Int, Int> =
        (2026..2030).flatMap { y -> (1..12).map { y to it } }.first { (y, m) -> challengeKindFor(y, m) == kind }

    private fun challenge(h: List<GameRecord>, y: Int, m: Int, now: Long) =
        monthlyChallenge(h, y, m, now, timeZone = UTC).also { assertEquals(y to m, it.year to it.month) }

    /** Same parser as StatsEngineGoldenTest: file order is chronological, ids a day apart. */
    private fun parseRounds(text: String): List<GameRecord> {
        val par = HOLES.sumOf { it.par }
        return text.split("ROUND:").drop(1).mapIndexed { idx, block ->
            val names = Regex("""Hole \| Par \| (.+)""").find(block)!!.groupValues[1].split("|").map { it.trim() }
            val scores = names.associateWith { mutableListOf<Int>() }
            block.lines().forEach { line ->
                val m = Regex("""^\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(.+)$""").find(line) ?: return@forEach
                if (m.groupValues[1].toInt() !in 1..18) return@forEach
                val vals = m.groupValues[3].split("|").map { it.trim().toInt() }
                if (vals.size == names.size) names.zip(vals).forEach { (n, v) -> scores.getValue(n).add(v) }
            }
            val lines = names.filter { scores.getValue(it).size == 18 }.map { n ->
                val sc = scores.getValue(n)
                PlayerGameResult(n, sc, sc.sum(), sc.sum() - par, RatingCalculator.calculate(sc, DEFAULT_COURSE))
            }
            GameRecord(
                id = BASE + idx * DAY, date = "r$idx", courseId = ID,
                courseName = DEFAULT_COURSE.name, players = lines, courseHoles = HOLES
            )
        }.sortedByDescending { it.id }
    }

    private companion object {
        val ID = DEFAULT_COURSE.id
        val HOLES = DEFAULT_COURSE.holes
        val UTC: TimeZone = TimeZone.getTimeZone("UTC")
        const val DAY = 24L * 3600 * 1000
        const val BASE = 1_776_000_000_000L // April 2026
    }
}
