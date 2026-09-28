package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import com.discgolf.ljubljana.data.stats.Consequence.AchievementUnlocked
import com.discgolf.ljubljana.data.stats.Consequence.BeersOwed
import com.discgolf.ljubljana.data.stats.Consequence.BeltChanged
import com.discgolf.ljubljana.data.stats.Consequence.BeltDefended
import com.discgolf.ljubljana.data.stats.Consequence.CourseRecord
import com.discgolf.ljubljana.data.stats.Consequence.PersonalBest
import com.discgolf.ljubljana.data.stats.Consequence.Streak
import com.discgolf.ljubljana.data.stats.Consequence.TableMove
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round consequences (the before/after diff), their EN/SI lines, and the since-last-seen feed. */
class ConsequencesTest {

    // Achievements only exist on the default course, so most scenarios play on this one to
    // keep badge lines out of the way.
    private val park = CourseData("park", "Park", (1..18).map { HoleData(it, 3, 80, 3) }) // par 54
    private val courses = listOf(park, DEFAULT_COURSE)
    private val roster = listOf("A", "B", "C", "D", "E", "F")

    @After fun resetLanguage() { S.lang = Lang.EN }

    /** A card [over] strokes over par: +1 on the first holes (or -1 on the last ones when negative). */
    private fun line(name: String, over: Int, holes: List<HoleData>): PlayerGameResult {
        val base = Math.floorDiv(over, holes.size)
        val rem = Math.floorMod(over, holes.size)
        val scores = holes.mapIndexed { i, h -> h.par + base + if (i < rem) 1 else 0 }
        return PlayerGameResult(name, scores, scores.sum(), scores.sum() - holes.sumOf { it.par })
    }

    /** A round on [day] (days after T0); each pair is (player, strokes over par). */
    private fun round(
        day: Int, vararg cards: Pair<String, Int>, course: CourseData = park,
        mode: String? = null, half: String? = null, origin: String? = "me"
    ): GameRecord {
        val holes = if (half != null) course.holes.take(9) else course.holes
        return GameRecord(
            id = T0 + day * DAY, date = "d$day", courseId = course.id, courseName = course.name,
            players = cards.map { (n, o) -> line(n, o, holes) }, challengerMode = mode, halfRound = half,
            courseHoles = holes, originDeviceId = origin
        )
    }

    private fun consequences(history: List<GameRecord>, game: GameRecord, max: Int = 8): List<Consequence> =
        roundConsequences(history, courses, roster, game.id, NOW, max).items

    // ── Records and personal bests ──────────────────────────────────────────
    @Test fun firstRoundIsNeitherAPersonalBestNorARecord() {
        val r1 = round(1, "A" to 5, "B" to 8)
        assertEquals(
            listOf(BeersOwed("B", "A", 1, 1), BeltChanged("A", null, "B")),
            consequences(listOf(r1), r1)
        )
    }

    @Test fun courseRecordAndPersonalBest() {
        val r1 = round(1, "A" to 6, "B" to 8) // A 60, B 62
        val r2 = round(2, "A" to 7, "B" to 5) // B 59 beats the course best 60
        val r3 = round(3, "A" to 5, "B" to 9) // A 59 only ties the record: a PB, not a record
        val h = listOf(r3, r2, r1)

        val c2 = consequences(h, r2)
        assertEquals(CourseRecord("B", 59, 60), c2.first())
        assertTrue("a record already says PB", c2.none { it is PersonalBest })

        val c3 = consequences(h, r3)
        assertTrue(c3.none { it is CourseRecord })
        assertTrue(PersonalBest("A", 59, 60) in c3)
    }

    @Test fun nonCountedRoundsHaveNoConsequences() {
        val r1 = round(1, "A" to 5, "B" to 8)
        val challenger = round(2, "A" to 0, "B" to 9, mode = "putters_only")
        val nine = round(3, "A" to 0, "B" to 4, half = "first")
        val h = listOf(nine, challenger, r1)
        for (g in listOf(challenger, nine)) {
            val rc = roundConsequences(h, courses, roster, g.id, NOW)
            assertFalse(rc.counted)
            assertTrue(rc.items.isEmpty())
            assertNull(rc.headline)
        }
        assertEquals(RoundConsequences(99L, false, emptyList()), roundConsequences(h, courses, roster, 99L, NOW))
    }

    // ── Belts, beers, table, streaks ────────────────────────────────────────
    @Test fun beltIsCreatedTakenDefendedAndTied() {
        val r1 = round(1, "A" to 5, "B" to 8) // first decisive meeting: a new belt
        val r2 = round(2, "A" to 9, "B" to 6) // B takes it
        val r3 = round(3, "A" to 9, "B" to 6) // B defends
        val r4 = round(4, "A" to 7, "B" to 7) // a tie resets the run: neither
        val h = listOf(r1, r2, r3, r4)
        assertTrue(BeltChanged("A", null, "B") in consequences(h, r1))
        // The diff is as of the round: r3 and r4 are in history but don't rewrite r2's story.
        assertEquals(BeltChanged("B", "A", "A"), roundConsequences(h, courses, roster, r2.id, NOW).headline)
        assertTrue(BeltDefended("B", "A", 2) in consequences(h, r3))
        assertTrue(consequences(h, r4).none { it is BeltChanged || it is BeltDefended })
    }

    @Test fun beersFollowTheLedger() {
        val r1 = round(1, "A" to 5, "B" to 8)
        val r2 = round(2, "A" to 5, "B" to 8)
        val r3 = round(3, "A" to 8, "B" to 5)
        val h = listOf(r1, r2, r3)
        assertEquals(listOf(BeersOwed("B", "A", 1, 1)), consequences(h, r1).filterIsInstance<BeersOwed>())
        assertEquals(listOf(BeersOwed("B", "A", 1, 2)), consequences(h, r2).filterIsInstance<BeersOwed>())
        assertTrue("B won one back: the debt shrank", consequences(h, r3).none { it is BeersOwed })

        // Guests off the roster have no belt or tab (the Belts / Beer screens don't show them).
        val g1 = round(1, "A" to 3, "Guest" to 6)
        val g2 = round(2, "A" to 3, "Guest" to 6)
        assertTrue(consequences(listOf(g1, g2), g2).none { it is BeersOwed || it is BeltDefended || it is BeltChanged })
    }

    @Test fun tableMovesAreForTheRoundsOwnPlayers() {
        val r1 = round(1, "A" to 1, "B" to 2, "C" to 3) // A 3, B 2, C 1
        val r2 = round(2, "C" to 1, "A" to 2, "B" to 3) // A 5, C 4, B 3
        val r3 = round(3, "C" to 1, "B" to 2)           // C 6, A 5, B 4
        val h = listOf(r1, r2, r3)
        assertEquals(listOf(TableMove("C", 3, 2), TableMove("B", 2, 3)), consequences(h, r2).filterIsInstance<TableMove>())
        // A drops to #2 without playing: not this round's news.
        assertEquals(listOf(TableMove("C", 2, 1)), consequences(h, r3).filterIsInstance<TableMove>())
        assertEquals("C goes top of the table", TableMove("C", 2, 1).text())
    }

    @Test fun achievementUnlockedOnTheHomeCourse() {
        val home = DEFAULT_COURSE
        val r1 = round(1, "A" to 13, "B" to 20, course = home) // A 71
        val r2 = round(2, "A" to 11, "B" to 20, course = home) // A 69: first round under 70
        assertEquals(
            listOf(AchievementUnlocked("A", "crossing_seventy")),
            consequences(listOf(r2, r1), r2, max = 50).filterIsInstance<AchievementUnlocked>()
        )
        assertEquals("A unlocks “Crossing Seventy”", AchievementUnlocked("A", "crossing_seventy").text())

        // A strong first round unlocks a pile of badges; the three rarest are kept.
        val debut = round(1, "A" to 5, "B" to 20, course = home) // A 63
        assertEquals(
            listOf("sub_65_club", "par_train", "clean_sheet"),
            consequences(listOf(debut), debut, max = 50).filterIsInstance<AchievementUnlocked>().map { it.achievementId }
        )
        // Other courses have no badges (the catalog is calibrated for the home course).
        val away = round(1, "A" to 5, "B" to 20)
        assertTrue(consequences(listOf(away), away, max = 50).none { it is AchievementUnlocked })
    }

    @Test fun winStreakIsReportedFromThree() {
        val rounds = (1..4).map { round(it, "A" to 3, "B" to 6) }
        assertTrue(consequences(rounds, rounds[1]).none { it is Streak })
        assertEquals(listOf(Streak("A", 3)), consequences(rounds, rounds[2]).filterIsInstance<Streak>())
        assertEquals(listOf(Streak("A", 4)), consequences(rounds, rounds[3]).filterIsInstance<Streak>())
    }

    // ── Ordering and the cap ────────────────────────────────────────────────
    /** Four rounds among A–D, then a six-player round where almost every kind of line happens. */
    private fun busyHistory(): Pair<List<GameRecord>, GameRecord> {
        val home = DEFAULT_COURSE
        val r1 = round(1, "A" to 3, "B" to 10, "C" to 12, "D" to 14, course = home)
        val r2 = round(2, "A" to 4, "B" to 11, "C" to 9, "D" to 15, course = home)
        val r3 = round(3, "A" to 5, "B" to 12, "C" to 13, "D" to 10, course = home)
        val r4 = round(4, "A" to -1, "C" to 6, "D" to 7, "B" to 8, "E" to 20, "F" to 25, course = home)
        return listOf(r4, r3, r2, r1) to r4
    }

    @Test fun orderedByImportanceWithEveryKindBeforeSeconds() {
        val (h, last) = busyHistory()
        assertEquals(
            listOf(
                CourseRecord("A", 57, 61),
                BeltChanged("C", "B", "B"),
                BeltDefended("A", "B", 4),
                PersonalBest("C", 64, 67),
                TableMove("C", 3, 2),
                BeersOwed("B", "A", 1, 4),
                AchievementUnlocked("A", "into_the_fifties"),
                Streak("A", 4)
            ),
            consequences(h, last)
        )
        assertEquals(
            listOf(CourseRecord("A", 57, 61), BeltChanged("C", "B", "B"), BeltDefended("A", "B", 4)),
            consequences(h, last, max = 3)
        )
    }

    @Test fun uncappedListKeepsKindOrderAndPerKindLimits() {
        val (h, last) = busyHistory()
        val all = consequences(h, last, max = 50)
        val kinds = all.map { kindRank(it) }
        assertEquals(kinds.sorted(), kinds)
        assertEquals(2, all.count { it is BeltDefended })
        assertEquals(2, all.count { it is BeersOwed })
        assertEquals(3, all.count { it is AchievementUnlocked })
        assertEquals(listOf(BeltChanged("A", null, "E"), BeltChanged("A", null, "F")),
            all.filter { it is BeltChanged && it.from == null })
        assertEquals(listOf(PersonalBest("C", 64, 67), PersonalBest("D", 65, 68), PersonalBest("B", 66, 68)),
            all.filterIsInstance<PersonalBest>())
    }

    @Test fun orderDoesNotDependOnStorageOrder() {
        val (h, last) = busyHistory()
        val shuffled = h.reversed().map { it.copy(players = it.players.reversed()) }
        for (max in listOf(3, 8, 50)) {
            assertEquals(consequences(h, last, max), consequences(shuffled, last, max))
        }
    }

    /** The importance order the feature promises (brand-new belts sit last). */
    private fun kindRank(c: Consequence): Int = when (c) {
        is CourseRecord -> 0
        is BeltChanged -> if (c.from != null) 1 else 8
        is BeltDefended -> 2
        is PersonalBest -> 3
        is TableMove -> 4
        is BeersOwed -> 5
        is AchievementUnlocked -> 6
        is Streak -> 7
    }

    // ── Since-last-seen feed ────────────────────────────────────────────────
    @Test fun feedListsOtherPhonesUnseenRoundsNewestFirst() {
        val mine = round(1, "A" to 3, "B" to 6, origin = "me")
        val legacy = round(2, "A" to 4, "B" to 6, origin = null)
        val theirsOld = round(3, "B" to 2, "A" to 6, origin = "phoneB")
        val theirsSeen = round(4, "A" to 1, "B" to 6, origin = "phoneB")
        val theirsNew = round(5, "C" to 3, "A" to 5, "B" to 7, origin = "phoneC")
        val h = listOf(mine, legacy, theirsOld, theirsSeen, theirsNew)
        val seen = setOf(gameKey(theirsSeen))

        val feed = sinceLastSeen(h, courses, roster, seen, "me", NOW)
        assertEquals(
            listOf("phoneC:${theirsNew.id}", "phoneB:${theirsOld.id}", "legacy:${legacy.id}"),
            feed.map { it.gameKey }
        )
        assertEquals(FeedItem(gameKey(theirsNew), "d5", "Park", "C", 57, 3, 3, BeltDefended("A", "B", 2)), feed[0])
        assertEquals("a record outranks the belt B took in the same round", CourseRecord("B", 56, 57), feed[1].headline)
        assertEquals("C wins with 57 (+3) · 3 players", feed[0].text())

        assertEquals(1, sinceLastSeen(h, courses, roster, seen, "me", NOW, maxItems = 1).size)
        assertEquals(3, unseenCount(h, seen, "me"))
        assertEquals(0, unseenCount(h, markSeen(seen, h), "me"))
    }

    @Test fun aRoundOlderThanTheLastLookStillShows() {
        val a = round(10, "A" to 3, "B" to 5, origin = "phoneB")
        val seen = markSeen(emptySet(), listOf(a))                  // looked on day 10
        val late = round(2, "A" to 6, "B" to 4, origin = "phoneC")  // played on day 2, synced after
        val h = listOf(a, late)
        assertEquals(listOf(gameKey(late)), sinceLastSeen(h, courses, roster, seen, "me", NOW).map { it.gameKey })
        assertTrue(sinceLastSeen(h, courses, roster, markSeen(seen, h), "me", NOW).isEmpty())
    }

    @Test fun markSeenIsBoundedAndKeepsTheNewest() {
        val h = (1..10).map { round(it, "A" to 3, "B" to 5, origin = "phoneB") }
        val seen = markSeen(emptySet(), h, max = 5)
        assertEquals(5, seen.size)                            // the bound includes both markers
        assertTrue(h.takeLast(3).all { gameKey(it) in seen }) // the newest three + trim + seeded
        assertTrue(h.take(7).none { gameKey(it) in seen })
        assertTrue(isSeeded(seen))
        assertEquals("trimmed rounds don't come back as new", 0, unseenCount(h, seen, "me"))

        val fresh = round(11, "B" to 3, "A" to 5, origin = "phoneB")
        assertEquals(listOf(gameKey(fresh)), sinceLastSeen(h + fresh, courses, roster, seen, "me", NOW).map { it.gameKey })
        val again = markSeen(seen, h + fresh, max = 5)
        assertEquals(5, again.size)
        assertTrue(gameKey(fresh) in again)
        assertEquals(0, unseenCount(h + fresh, again, "me"))

        // Within the bound nothing is dropped and only the seeded marker is added.
        val all = markSeen(emptySet(), h)
        assertEquals(h.map(::gameKey).toSet(), all.filterNot { it.startsWith("~") }.toSet())
        assertEquals(h.size + 1, all.size)
    }

    @Test fun aSeededButEmptySetStillAnnouncesTheFirstSync() {
        assertFalse(isSeeded(emptySet()))
        val seeded = markSeen(emptySet(), emptyList())       // first launch, nothing on the phone yet
        assertTrue(isSeeded(seeded))                         // so the caller won't seed again...
        val firstSync = listOf(round(1, "A" to 3, "B" to 5, origin = "phoneB"))
        assertEquals(1, unseenCount(firstSync, seeded, "me")) // ...and the friend's round is news
    }

    // ── Localisation ────────────────────────────────────────────────────────
    @Test fun slovenePluralsFollowTheLastTwoDigits() {
        S.lang = Lang.SI
        assertEquals("B zdaj dolguje igralcu A 1 pivo", BeersOwed("B", "A", 1, 1).text())
        assertEquals("B dolguje igralcu A še eno pivo, skupaj 2 piva", BeersOwed("B", "A", 1, 2).text())
        assertEquals("B dolguje igralcu A še eno pivo, skupaj 4 piva", BeersOwed("B", "A", 1, 4).text())
        assertEquals("B dolguje igralcu A še eno pivo, skupaj 5 piv", BeersOwed("B", "A", 1, 5).text())
        assertEquals("B dolguje igralcu A še 2 piva, skupaj 101 pivo", BeersOwed("B", "A", 2, 101).text())
        assertEquals("Nihče ne ustavi igralca A: 3 zmage zapored", Streak("A", 3).text())
        assertEquals("Nihče ne ustavi igralca A: 5 zmag zapored", Streak("A", 5).text())
        assertEquals("Nihče ne ustavi igralca A: 102 zmagi zapored", Streak("A", 102).text())
        assertEquals(
            listOf("1 nov krog", "2 nova kroga", "3 novi krogi", "4 novi krogi", "5 novih krogov", "11 novih krogov", "104 novi krogi"),
            listOf(1, 2, 3, 4, 5, 11, 104).map { ConsequenceStrings.newRounds(it) }
        )
        assertEquals("A se povzpne na 2. mesto lestvice (prej 3.)", TableMove("A", 3, 2).text())

        S.lang = Lang.EN
        assertEquals("B now owes A 1 beer", BeersOwed("B", "A", 1, 1).text())
        assertEquals("B owes A another beer, 2 beers on the tab", BeersOwed("B", "A", 1, 2).text())
        assertEquals("1 new round", ConsequenceStrings.newRounds(1))
    }

    @Test fun everyLineRendersInBothLanguagesWithoutEmoji() {
        val (h, last) = busyHistory()
        val all = consequences(h, last, max = 50)
        for (lang in Lang.entries) {
            S.lang = lang
            all.forEach { c ->
                val t = c.text()
                assertTrue("$lang: $c", t.isNotBlank())
                assertTrue("$lang emoji in: $t", t.codePoints().noneMatch { it >= 0x1F000 || it in 0x2600..0x27BF })
            }
        }
    }

    // ── Golden: the group's real rounds ─────────────────────────────────────
    @Test fun goldenNewestRound() {
        val text = javaClass.classLoader!!.getResource("disc_golf_scores.txt")!!.readText()
        val rounds = parseRounds(text) // newest first
        val players = rounds.flatMap { r -> r.players.map { it.name } }.distinct().sorted()
        val newest = rounds.first()
        val rc = roundConsequences(rounds, listOf(DEFAULT_COURSE), players, newest.id, now = newest.id + DAY)
        val earlier = rounds.drop(1)

        assertTrue(rc.counted)
        assertTrue(rc.items.size <= 8)
        newest.players.forEach { p ->
            val previous = personalBest(earlier, p.name, DEFAULT_COURSE.id)
            val pbOrRecord = rc.items.filter {
                (it is PersonalBest && it.name == p.name) || (it is CourseRecord && it.name == p.name)
            }
            if (previous == null || previous <= p.total) assertTrue("${p.name} ${p.total} vs $previous", pbOrRecord.isEmpty())
        }
        rc.items.filterIsInstance<PersonalBest>().forEach { pb ->
            assertEquals(personalBest(earlier, pb.name, DEFAULT_COURSE.id), pb.previousBest)
            assertTrue(pb.total < pb.previousBest)
        }
        assertTrue("62 doesn't beat the 61 record", rc.items.none { it is CourseRecord })
        assertTrue(Streak("Aleks", 8) in rc.items)
    }

    /** Same parser as StatsEngineGoldenTest: file order is oldest first, ids one day apart. */
    private fun parseRounds(text: String): List<GameRecord> {
        val holes = DEFAULT_COURSE.holes
        val par = holes.sumOf { it.par }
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
                id = BASE + idx * DAY, date = "r$idx", courseId = DEFAULT_COURSE.id,
                courseName = DEFAULT_COURSE.name, players = lines, courseHoles = holes
            )
        }.sortedByDescending { it.id }
    }

    private companion object {
        const val DAY = 24L * 3600 * 1000
        const val T0 = 1_780_000_000_000L   // late May 2026: every synthetic round sits mid-year
        const val NOW = T0 + 60 * DAY       // so the calendar-year table holds them in any time zone
        const val BASE = 1_776_000_000_000L // April 2026 (golden file)
    }
}
