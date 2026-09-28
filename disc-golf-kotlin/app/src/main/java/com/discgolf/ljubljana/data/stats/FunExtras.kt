package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

// Playful extras (hole intel, live banter, the ace pot, the monthly group challenge). All of
// it is DERIVED from history plus plain parameters and nothing is persisted, so it can never
// disagree between synced phones. Time only arrives through explicit arguments, which keeps
// every rule deterministic and pinned by JVM tests. Display text lives in [FunText].

// ── Hole intel ────────────────────────────────────────────────────────────────

/**
 * What the group knows about one hole, for the tee-pad hint on the play screen. Nulls mean
 * "no data yet" so the UI can drop that part instead of showing a misleading zero.
 */
data class HoleIntel(
    val groupAvg: Float?,
    val groupPlays: Int,
    val playerBest: Int?,
    val playerAvg: Float?,
    val king: String?,
    val kingAvg: Float?
)

/** One player's running totals on one hole. */
private class HoleTally {
    var sum = 0L
    var plays = 0
    var best = Int.MAX_VALUE
    val avg: Float get() = sum.toFloat() / plays
}

/**
 * The course hole a card position refers to. The round's snapshot carries the real hole
 * numbers, so a layout played out of order still lands on the right hole; legacy rounds
 * without a snapshot were always stored in course order.
 */
private fun holeNumberAt(game: GameRecord, index: Int): Int =
    game.courseHoles?.getOrNull(index)?.number ?: (index + 1)

/** hole number → player → tally, over counted rounds on [courseId]. */
private fun holeTallies(history: List<GameRecord>, courseId: String): Map<Int, Map<String, HoleTally>> {
    val out = HashMap<Int, HashMap<String, HoleTally>>()
    history.forEach { g ->
        if (!g.isCounted || g.courseId != courseId) return@forEach
        g.players.forEach { p ->
            p.scores.forEachIndexed { i, s ->
                val t = out.getOrPut(holeNumberAt(g, i)) { HashMap() }.getOrPut(p.name) { HoleTally() }
                t.sum += s; t.plays++
                if (s < t.best) t.best = s
            }
        }
    }
    return out
}

/**
 * Lowest average among players with at least [minPlays] plays; ties go to the one with more
 * plays (a proven average beats a lucky one), then to the name so the crown never flickers.
 * Averages are compared as exact fractions — float rounding must not pick the king.
 */
private fun kingOf(byPlayer: Map<String, HoleTally>, minPlays: Int): Pair<String, HoleTally>? =
    byPlayer.entries
        .filter { it.value.plays >= minPlays.coerceAtLeast(1) }
        .sortedWith { a, b ->
            val byAvg = (a.value.sum * b.value.plays).compareTo(b.value.sum * a.value.plays)
            when {
                byAvg != 0 -> byAvg
                a.value.plays != b.value.plays -> b.value.plays.compareTo(a.value.plays)
                else -> a.key.compareTo(b.key)
            }
        }
        .firstOrNull()?.let { it.key to it.value }

/**
 * Group and personal numbers for hole [holeNumber] on [courseId], from counted rounds only.
 * [player] is this device's player (null = none chosen, so the personal parts stay empty).
 * [minPlays] keeps a one-off lucky score from being crowned king of the hole.
 */
fun holeIntel(
    history: List<GameRecord>,
    courseId: String,
    holeNumber: Int,
    player: String?,
    minPlays: Int = 3
): HoleIntel {
    val byPlayer = holeTallies(history, courseId)[holeNumber].orEmpty()
    val plays = byPlayer.values.sumOf { it.plays }
    val mine = player?.let { byPlayer[it] }
    val king = kingOf(byPlayer, minPlays)
    return HoleIntel(
        groupAvg = if (plays == 0) null else byPlayer.values.sumOf { it.sum }.toFloat() / plays,
        groupPlays = plays,
        playerBest = mine?.best,
        playerAvg = mine?.avg,
        king = king?.first,
        kingAvg = king?.second?.avg
    )
}

/** Every hole's king on [courseId] (hole number → player), holes without one omitted. */
fun holeKings(history: List<GameRecord>, courseId: String, minPlays: Int = 3): Map<Int, String> =
    holeTallies(history, courseId).entries
        .sortedBy { it.key }
        .mapNotNull { (hole, byPlayer) -> kingOf(byPlayer, minPlays)?.let { hole to it.first } }
        .toMap(LinkedHashMap())

// ── Live banter ───────────────────────────────────────────────────────────────

/**
 * A snapshot of the live round right after a hole is entered. Everything is relative to par
 * so rounds on any course compare. [standings] is the running relPar AFTER the hole; the
 * standings before it are derived by subtracting [lastHoleScores], so a comeback needs no
 * extra input. [earlierHoles] (vs par, oldest first) is only read for its last two entries
 * and only feeds the hot-streak line — leave it empty to skip that line. [courseId] is only
 * needed for the course-record-pace line; pass null for rounds that won't count (challenger
 * or half rounds) so they can't claim a record pace. [holeNumber] is not used by the rules;
 * it rides along so the UI can key a shown line to its hole.
 */
data class LiveMoment(
    val holeNumber: Int,
    val holesPlayed: Int,
    val holesTotal: Int,
    val standings: Map<String, Int>,
    val lastHoleScores: Map<String, Int>,
    val earlierHoles: List<Map<String, Int>> = emptyList(),
    val courseId: String? = null
) {
    val holesLeft: Int get() = holesTotal - holesPlayed
}

/** One line of live banter. Typed so the UI can pick an icon; [FunText.moment] words it. */
sealed class Moment {
    /** A title belt is at stake: [gap] = challenger relPar − holder relPar (> 0: holder ahead). */
    data class BeltOnTheLine(val holder: String, val challenger: String, val defenses: Int, val gap: Int) : Moment()

    /** A lead of at most one stroke (0 = tied at the top) with at most three holes to go. */
    data class LeaderUnderPressure(val leader: String, val chaser: String, val lead: Int, val holesLeft: Int) : Moment()

    /** Under par on the hole just played and on [birdies] (≥ 2) of the last three. */
    data class HotStreak(val player: String, val birdies: Int) : Moment()

    /** On pace (linear projection of relPar so far) to beat the course's best counted total. */
    data class RecordPace(val player: String, val projectedTotal: Int, val record: Int) : Moment()

    /** Climbed [placesGained] (≥ 2) places on the hole just played, now in [place]. */
    data class Comeback(val player: String, val placesGained: Int, val place: Int) : Moment()
}

/**
 * Every banter line that applies right now, most interesting first: belt, leader under
 * pressure, hot streak, record pace, comeback. The UI shows the first; the full list lets it
 * skip a line it already showed on the previous hole without breaking determinism. Empty
 * once the round is complete — the summary screen owns the finale.
 */
fun momentsOf(input: LiveMoment, engine: StatsEngine): List<Moment> {
    if (input.holesPlayed <= 0 || input.holesLeft <= 0 || input.standings.isEmpty()) return emptyList()
    return listOfNotNull(
        beltOnTheLine(input, engine),
        leaderUnderPressure(input),
        hotStreak(input),
        recordPace(input, engine),
        comeback(input)
    )
}

/** The single banter line to show after this hole, or null when nothing is worth saying. */
fun momentOf(input: LiveMoment, engine: StatsEngine): Moment? = momentsOf(input, engine).firstOrNull()

/** Belts only matter once the round has turned: an early two-stroke gap means nothing. */
private fun beltOnTheLine(input: LiveMoment, engine: StatsEngine): Moment.BeltOnTheLine? {
    if (input.holesPlayed * 2 < input.holesTotal) return null
    val names = input.standings.keys.sorted()
    val candidates = mutableListOf<Moment.BeltOnTheLine>()
    for (i in names.indices) for (j in i + 1 until names.size) {
        val belt = engine.getBelt(names[i], names[j]) ?: continue
        val gap = input.standings.getValue(belt.opponent) - input.standings.getValue(belt.holder)
        if (abs(gap) <= 2) candidates += Moment.BeltOnTheLine(belt.holder, belt.opponent, belt.defenses, gap)
    }
    // Closest fight first; at equal distance a challenger in front is the bigger story.
    return candidates.minWithOrNull(
        compareBy<Moment.BeltOnTheLine>({ abs(it.gap) }, { it.gap }, { -it.defenses }, { it.holder }, { it.challenger })
    )
}

private fun leaderUnderPressure(input: LiveMoment): Moment.LeaderUnderPressure? {
    if (input.holesLeft !in 1..3 || input.standings.size < 2) return null
    val (first, second) = input.standings.entries.sortedWith(compareBy({ it.value }, { it.key }))
    val lead = second.value - first.value
    return if (lead <= 1) Moment.LeaderUnderPressure(first.key, second.key, lead, input.holesLeft) else null
}

private fun hotStreak(input: LiveMoment): Moment.HotStreak? {
    if (input.earlierHoles.size < 2) return null
    val window = input.earlierHoles.takeLast(2) + input.lastHoleScores
    return input.standings.keys
        .filter { (input.lastHoleScores[it] ?: 0) < 0 }
        .map { name -> Moment.HotStreak(name, window.count { (it[name] ?: 0) < 0 }) }
        .filter { it.birdies >= 2 }
        .minWithOrNull(compareBy({ -it.birdies }, { input.standings.getValue(it.player) }, { it.player }))
}

/** From a third of the way in, so one opening birdie can't "project" a miracle round. */
private fun recordPace(input: LiveMoment, engine: StatsEngine): Moment.RecordPace? {
    val courseId = input.courseId ?: return null
    if (input.holesPlayed * 3 < input.holesTotal) return null
    val course = engine.courses.find { it.id == courseId } ?: return null
    if (course.totalHoles != input.holesTotal) return null
    val record = engine.getCourseBestTotal(courseId) ?: return null
    return input.standings
        .map { (name, rel) ->
            val projected = (course.totalPar + rel.toFloat() * input.holesTotal / input.holesPlayed).roundToInt()
            Moment.RecordPace(name, projected, record)
        }
        .filter { it.projectedTotal < record }
        .minWithOrNull(compareBy({ it.projectedTotal }, { it.player }))
}

private fun comeback(input: LiveMoment): Moment.Comeback? {
    val before = input.standings.mapValues { (name, rel) -> rel - (input.lastHoleScores[name] ?: 0) }
    val placeBefore = places(before)
    val placeNow = places(input.standings)
    return input.standings.keys
        .map { Moment.Comeback(it, placeBefore.getValue(it) - placeNow.getValue(it), placeNow.getValue(it)) }
        .filter { it.placesGained >= 2 }
        .minWithOrNull(compareBy({ -it.placesGained }, { it.place }, { it.player }))
}

/** Sports ranking: tied players share a place and the next place is skipped (1, 2, 2, 4). */
private fun places(relPar: Map<String, Int>): Map<String, Int> =
    relPar.mapValues { (_, r) -> 1 + relPar.values.count { it < r } }

// ── Ace pot ───────────────────────────────────────────────────────────────────

/** One ace: a score of 1 on a hole of a counted round. */
data class AceEvent(val name: String, val holeNumber: Int, val date: String, val gameId: Long)

/**
 * The running ace pot: every player in a counted round chips in a stake, and the next ace
 * takes everything. [lastAceRound] lists every ace of the round that last cracked the pot (in
 * play order), and [lastPotWon] is what that round's aces took — split evenly between
 * [lastWinners] (per player, so two aces by one player don't double their share).
 */
data class AcePot(
    val roundsSinceLastAce: Int,
    val lastAce: AceEvent?,
    val potUnits: Int,
    val contributors: Map<String, Int>,
    val lastAceRound: List<AceEvent> = emptyList(),
    val lastPotWon: Int = 0
) {
    val lastWinners: List<String> get() = lastAceRound.map { it.name }.distinct()
    val lastShare: Float get() = if (lastWinners.isEmpty()) 0f else lastPotWon.toFloat() / lastWinners.size
}

/**
 * The ace pot as of [now], derived from counted rounds only (so a putters-only fluke can't
 * empty it). The ace round's own buy-ins go to its winners, then the pot restarts from zero.
 * Rounds stamped after [now] are ignored so a clock-skewed synced round can't pre-fill it.
 * [contributors] is ordered biggest contributor first.
 */
fun acePot(history: List<GameRecord>, now: Long, stakePerPlayer: Int = 1): AcePot {
    val stake = stakePerPlayer.coerceAtLeast(0)
    val rounds = history
        .filter { it.isCounted && it.id <= now }
        .sortedWith(compareBy({ it.id }, { it.originDeviceId ?: "" }))
    var pot = 0
    var since = 0
    var contributors = HashMap<String, Int>()
    var lastAceRound = emptyList<AceEvent>()
    var lastWon = 0
    rounds.forEach { g ->
        g.players.forEach { p -> contributors[p.name] = (contributors[p.name] ?: 0) + stake }
        pot += g.players.size * stake
        since++
        val aces = g.players
            .flatMap { p -> p.scores.indices.filter { p.scores[it] == 1 }.map { i -> i to p.name } }
            .sortedWith(compareBy({ it.first }, { it.second }))
            .map { (i, name) -> AceEvent(name, holeNumberAt(g, i), g.date, g.id) }
        if (aces.isNotEmpty()) {
            lastAceRound = aces
            lastWon = pot
            pot = 0
            since = 0
            contributors = HashMap()
        }
    }
    val ordered = contributors.entries
        .filter { it.value > 0 } // a zero stake means nobody has paid in
        .sortedWith(compareBy({ -it.value }, { it.key }))
        .associateTo(LinkedHashMap()) { it.key to it.value }
    return AcePot(since, lastAceRound.lastOrNull(), pot, ordered, lastAceRound, lastWon)
}

// ── Monthly group challenge ───────────────────────────────────────────────────

/**
 * Cooperative monthly goals: the whole group works toward one number, so everyone helps
 * regardless of skill. [floor]/[ceiling] keep a calibrated target reachable yet non-trivial;
 * [fallback] is the target before the group has any history.
 */
enum class ChallengeKind(val floor: Int, val ceiling: Int, val fallback: Int) {
    /** Holes played under par by anyone. */
    BIRDIES(floor = 5, ceiling = 120, fallback = 12),
    /** Counted rounds played by the group. */
    ROUNDS(floor = 2, ceiling = 20, fallback = 4),
    /** Holes played at par or better by anyone. */
    PAR_OR_BETTER(floor = 20, ceiling = 500, fallback = 60),
    /** Counted rounds with four or more players. */
    BIG_GROUP_ROUNDS(floor = 1, ceiling = 8, fallback = 2),
    /** Cards with no double bogey or worse. Per card, not per round: with a whole group a
     *  round with nobody taking a double would almost never happen. */
    CLEAN_CARDS(floor = 1, ceiling = 8, fallback = 1)
}

/** This month's group challenge; [done] once [progress] reaches [target]. */
data class MonthlyChallenge(
    val kind: ChallengeKind,
    val year: Int,
    val month: Int,
    val target: Int,
    val progress: Int,
    val daysLeft: Int
) {
    val done: Boolean get() = progress >= target
}

/**
 * The challenge for calendar [month] (1–12) of [year]. The kind depends only on (year, month),
 * so every phone shows the same challenge without syncing anything. The target is 1.2 × the
 * median over the group's last 12 active months before it (months with no rounds are skipped
 * so a winter break doesn't drag it to the floor), clamped to the kind's range. [progress]
 * counts counted rounds in that month; [daysLeft] counts today and runs to 0 once it's over.
 * [courses] is only a fallback for legacy rounds saved without a hole snapshot.
 */
fun monthlyChallenge(
    history: List<GameRecord>,
    year: Int,
    month: Int,
    now: Long,
    courses: List<CourseData> = emptyList(),
    timeZone: TimeZone = TimeZone.getDefault()
): MonthlyChallenge {
    require(month in 1..12) { "month must be 1-12, was $month" }
    val kind = challengeKindFor(year, month)
    val key = year * 12 + (month - 1)
    // Like the ace pot, ignore rounds stamped after `now` (a phone with its clock ahead).
    val byMonth = history.filter { it.isCounted && it.id <= now }.groupBy { monthKey(it.id, timeZone) }
    val past = byMonth.keys.filter { it < key }.sortedDescending().take(12)
        .map { challengeValue(kind, byMonth.getValue(it), courses) }
    val target = if (past.isEmpty()) kind.fallback
        else (median(past) * 1.2).roundToInt().coerceIn(kind.floor, kind.ceiling)
    val progress = challengeValue(kind, byMonth[key].orEmpty(), courses)

    val cal = GregorianCalendar(timeZone, Locale.ROOT).apply { clear(); set(year, month - 1, 1) }
    val start = cal.timeInMillis
    val daysInMonth = cal.getActualMaximum(GregorianCalendar.DAY_OF_MONTH)
    cal.add(GregorianCalendar.MONTH, 1)
    val daysLeft = when {
        now >= cal.timeInMillis -> 0
        now < start -> daysInMonth
        else -> daysInMonth - GregorianCalendar(timeZone, Locale.ROOT)
            .apply { timeInMillis = now }.get(GregorianCalendar.DAY_OF_MONTH) + 1
    }
    return MonthlyChallenge(kind, year, month, target, progress, daysLeft)
}

/**
 * The challenge kind for [month] (1–12) of [year] — public so the UI can tease next month's.
 * Months are cut into consecutive blocks of one per kind and each block is a hash-seeded
 * shuffle of the catalog, so any 12 months show every kind and no kind repeats back to back,
 * yet the order still feels random. If a block would open with the kind the previous one
 * closed on, its first two swap — the last slot is never touched, so the fix can't cascade.
 */
fun challengeKindFor(year: Int, month: Int): ChallengeKind {
    val kinds = ChallengeKind.entries
    val n = kinds.size
    val t = year * 12L + (month - 1)
    val block = Math.floorDiv(t, n.toLong())
    val order = blockOrder(block, n)
    if (order[0] == blockOrder(block - 1, n)[n - 1]) {
        val tmp = order[0]; order[0] = order[1]; order[1] = tmp
    }
    return kinds[order[Math.floorMod(t, n.toLong()).toInt()]]
}

/** A Fisher–Yates shuffle of 0 until [n] driven by a fixed mixing hash of [block]. */
private fun blockOrder(block: Long, n: Int): IntArray {
    val order = IntArray(n) { it }
    var state = block
    for (i in n - 1 downTo 1) {
        state = mix64(state)
        val j = Math.floorMod(state, (i + 1).toLong()).toInt()
        val tmp = order[i]; order[i] = order[j]; order[j] = tmp
    }
    return order
}

/** SplitMix64 finaliser: a stable, platform-independent hash (unlike java.util.Random). */
private fun mix64(x: Long): Long {
    var z = x + -0x61c8864680b583ebL
    z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
    z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
    return z xor (z ushr 31)
}

private fun monthKey(millis: Long, timeZone: TimeZone): Int {
    val c = GregorianCalendar(timeZone, Locale.ROOT).apply { timeInMillis = millis }
    return c.get(GregorianCalendar.YEAR) * 12 + c.get(GregorianCalendar.MONTH)
}

private fun median(xs: List<Int>): Double {
    val s = xs.sorted()
    return if (s.size % 2 == 1) s[s.size / 2].toDouble() else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
}

private fun challengeValue(kind: ChallengeKind, rounds: List<GameRecord>, courses: List<CourseData>): Int =
    when (kind) {
        ChallengeKind.ROUNDS -> rounds.size
        ChallengeKind.BIG_GROUP_ROUNDS -> rounds.count { it.players.size >= 4 }
        ChallengeKind.BIRDIES, ChallengeKind.PAR_OR_BETTER, ChallengeKind.CLEAN_CARDS -> rounds.sumOf { g ->
            val pars = parsFor(g, courses) ?: return@sumOf 0
            g.players.filter { it.scores.size == pars.size }.sumOf { p ->
                val diffs = p.scores.indices.map { p.scores[it] - pars[it] }
                when (kind) {
                    ChallengeKind.BIRDIES -> diffs.count { it < 0 }
                    ChallengeKind.PAR_OR_BETTER -> diffs.count { it <= 0 }
                    else -> if (diffs.all { it <= 1 }) 1 else 0
                }
            }
        }
    }

/** Pars as played: the round's snapshot, else the course as it is now (legacy rounds). */
private fun parsFor(game: GameRecord, courses: List<CourseData>): List<Int>? =
    game.courseHoles?.takeIf { it.isNotEmpty() }?.map { it.par }
        ?: (courses + DEFAULT_COURSE).find { it.id == game.courseId }?.holes?.map { it.par }
