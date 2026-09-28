package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*

// Round consequences: what one saved round changed (course record, belts, PBs, the season
// table, the beer tab, badges, win streaks), plus the "since you last looked" feed of rounds
// synced in from the group's other phones. Everything is derived from history on demand, so
// nothing new is persisted: the feed's seen-key set is a device-local input the caller keeps.

/**
 * One thing a round changed. Typed data rather than a finished sentence so the UI can pick
 * its own emphasis, and so [text] localises at display time (a stored string would freeze
 * the language it was built in).
 */
sealed class Consequence {
    /** Everyone the line is about, the protagonist first (for "what happened to me" views). */
    abstract val players: List<String>

    /** [name] carded the lowest counted total ever on the course, under [previousBest]. */
    data class CourseRecord(val name: String, val total: Int, val previousBest: Int) : Consequence() {
        override val players: List<String> get() = listOf(name)
    }

    /**
     * [holder] now holds the belt of the pair ([holder], [opponent]). [from] is who held it
     * before — the opponent, or null when this was the pair's first decisive meeting and the
     * belt is brand new rather than taken.
     */
    data class BeltChanged(val holder: String, val from: String?, val opponent: String) : Consequence() {
        override val players: List<String> get() = listOf(holder, opponent)
    }

    /** [holder] beat [opponent] again; [defenses] is the holder's run of straight wins. */
    data class BeltDefended(val holder: String, val opponent: String, val defenses: Int) : Consequence() {
        override val players: List<String> get() = listOf(holder, opponent)
    }

    /** [name] beat their own previous best total on this course. */
    data class PersonalBest(val name: String, val total: Int, val previousBest: Int) : Consequence() {
        override val players: List<String> get() = listOf(name)
    }

    /** [name] moved on this calendar year's points table (1-based ranks). */
    data class TableMove(val name: String, val fromRank: Int, val toRank: Int) : Consequence() {
        override val players: List<String> get() = listOf(name)
    }

    /** [debtor]'s net beer debt to [creditor] grew by [beersAdded], to [total]. */
    data class BeersOwed(val debtor: String, val creditor: String, val beersAdded: Int, val total: Int) : Consequence() {
        override val players: List<String> get() = listOf(debtor, creditor)
    }

    /** [name] unlocked the course achievement [achievementId] (see [Achievements.ALL]). */
    data class AchievementUnlocked(val name: String, val achievementId: String) : Consequence() {
        override val players: List<String> get() = listOf(name)
    }

    /** [name] has now won [wins] counted rounds in a row (reported from 3 up). */
    data class Streak(val name: String, val wins: Int) : Consequence() {
        override val players: List<String> get() = listOf(name)
    }
}

/**
 * What one round changed, most important first. [counted] is false for rounds that don't
 * count for stats (challenger, nines, incomplete cards) — they have no consequences by
 * definition, and the UI may want to say why the list is empty.
 */
data class RoundConsequences(
    val gameId: Long,
    val counted: Boolean,
    val items: List<Consequence>
) {
    /** The single line worth a notification or a feed card. */
    val headline: Consequence? get() = items.firstOrNull()
}

/**
 * Before/after diff of the stats for the round [gameId]: one [StatsEngine] without the round,
 * one with it. Order: course record, belts taken, belts defended, PBs, table moves, beers,
 * achievements, streaks, then brand-new belts; each kind gets its best line before any kind
 * gets a second, so a pile of belt defences in a six-player round can't crowd out the one PB
 * that's real news. At most [maxItems] lines.
 *
 * The diff is "as of" the round: rounds saved after it are left out of both sides. For the
 * round just saved that is exactly history-without-it vs history; for an older round (a
 * synced one in the feed, a round reopened from history) it keeps the story it had when it
 * was played instead of being rewritten by every later round.
 *
 * Only counted rounds have consequences: every source here (belts, beers, table, PBs,
 * records, badges, streaks) reads counted rounds only, so any other round's diff is empty.
 */
fun roundConsequences(
    history: List<GameRecord>,
    courses: List<CourseData>,
    savedPlayers: List<String>,
    gameId: Long,
    now: Long,
    maxItems: Int = MAX_CONSEQUENCES
): RoundConsequences {
    val game = history.find { it.id == gameId }
        ?: return RoundConsequences(gameId, counted = false, items = emptyList())
    return consequencesOf(game, history, courses, savedPlayers, now, maxItems)
}

private const val MAX_CONSEQUENCES = 8

// Per-kind ceilings for the kinds that scale with the number of pairs in the round.
private const val CAP_DEFENCES = 2
private const val CAP_TABLE = 3
private const val CAP_BEERS = 2
private const val CAP_ACHIEVEMENTS = 3
private const val CAP_NEW_BELTS = 2

private fun consequencesOf(
    game: GameRecord,
    history: List<GameRecord>,
    courses: List<CourseData>,
    savedPlayers: List<String>,
    now: Long,
    maxItems: Int
): RoundConsequences {
    if (!game.isCounted) return RoundConsequences(game.id, counted = false, items = emptyList())

    val key = gameKey(game)
    // Same-millisecond rounds from different phones are ordered by key, so "before" is a
    // total order and the result doesn't depend on the order history happens to be stored in.
    val earlier = history.filter { it.id < game.id || (it.id == game.id && gameKey(it) < key) }
    val before = StatsEngine(earlier, courses, savedPlayers, now)
    val after = StatsEngine(earlier + game, courses, savedPlayers, now)
    val names = game.players.map { it.name }.distinct().sorted()

    val records = courseRecords(game, before)
    val recordHolders = records.map { it.name }.toSet()
    val belts = beltDiffs(names, savedPlayers, before, after)

    val buckets = listOf(
        records,
        belts.taken,
        belts.defended.take(CAP_DEFENCES),
        personalBests(game, earlier, recordHolders),
        tableMoves(names, before, after).take(CAP_TABLE),
        beersOwed(before, after).take(CAP_BEERS),
        achievements(game, names, after).take(CAP_ACHIEVEMENTS),
        streaks(game, after),
        belts.created.take(CAP_NEW_BELTS)
    )
    return RoundConsequences(game.id, counted = true, items = pick(buckets, maxItems))
}

/**
 * Takes up to [max] lines from the importance-ordered [buckets]: first the top line of every
 * non-empty kind, then the leftovers in importance order. Output keeps bucket order.
 */
private fun pick(buckets: List<List<Consequence>>, max: Int): List<Consequence> {
    val taken = IntArray(buckets.size)
    var left = max
    for (i in buckets.indices) {
        if (left > 0 && buckets[i].isNotEmpty()) { taken[i] = 1; left-- }
    }
    for (i in buckets.indices) {
        val extra = minOf(left, buckets[i].size - taken[i])
        if (extra > 0) { taken[i] += extra; left -= extra }
    }
    return buckets.indices.flatMap { buckets[it].take(taken[it]) }
}

/** New lowest total on the course. A course's first counted round sets no "record" — there was nothing to beat. */
private fun courseRecords(game: GameRecord, before: StatsEngine): List<Consequence.CourseRecord> {
    val previous = before.getCourseBestTotal(game.courseId) ?: return emptyList()
    val best = game.players.minOf { it.total }
    if (best >= previous) return emptyList()
    return game.players.filter { it.total == best }.map { it.name }.distinct().sorted()
        .map { Consequence.CourseRecord(it, best, previous) }
}

/** Beat their own best. A first-ever round isn't a PB, and a course record already says it. */
private fun personalBests(
    game: GameRecord,
    earlier: List<GameRecord>,
    recordHolders: Set<String>
): List<Consequence.PersonalBest> =
    game.players.filter { it.name !in recordHolders }.mapNotNull { p ->
        val previous = personalBest(earlier, p.name, game.courseId) ?: return@mapNotNull null
        if (p.total < previous) Consequence.PersonalBest(p.name, p.total, previous) else null
    }
        .distinctBy { it.name }
        .sortedWith(compareByDescending<Consequence.PersonalBest> { it.previousBest - it.total }.thenBy { it.name })

private class BeltDiffs(
    val taken: List<Consequence.BeltChanged>,
    val defended: List<Consequence.BeltDefended>,
    val created: List<Consequence.BeltChanged>
)

/**
 * Belt changes for every pair in the round. Limited to the saved roster, like the Belts
 * screen ([StatsEngine.getBelts]), so a line never points at a belt the app doesn't show.
 * A tie resets the holder's run to 0, so it reads as neither a defence nor a change.
 */
private fun beltDiffs(names: List<String>, savedPlayers: List<String>, before: StatsEngine, after: StatsEngine): BeltDiffs {
    val roster = savedPlayers.toSet()
    val pool = names.filter { it in roster }
    val taken = mutableListOf<Consequence.BeltChanged>()
    val defended = mutableListOf<Consequence.BeltDefended>()
    val created = mutableListOf<Consequence.BeltChanged>()
    for (i in pool.indices) for (j in i + 1 until pool.size) {
        val cur = after.getBelt(pool[i], pool[j]) ?: continue
        val was = before.getBelt(pool[i], pool[j])
        when {
            was == null -> created.add(Consequence.BeltChanged(cur.holder, null, cur.opponent))
            was.holder != cur.holder -> taken.add(Consequence.BeltChanged(cur.holder, was.holder, cur.opponent))
            cur.defenses > was.defenses -> defended.add(Consequence.BeltDefended(cur.holder, cur.opponent, cur.defenses))
        }
    }
    val byPair = compareBy<Consequence.BeltChanged>({ it.holder }, { it.opponent })
    return BeltDiffs(
        taken = taken.sortedWith(byPair),
        defended = defended.sortedWith(
            compareByDescending<Consequence.BeltDefended> { it.defenses }.thenBy { it.holder }.thenBy { it.opponent }),
        created = created.sortedWith(byPair)
    )
}

/**
 * Rank changes on this calendar year's table (points, ties by name), for the round's own
 * players only: a bystander being pushed down one place is noise, not news. Players new to
 * the table have no "from" rank and aren't reported.
 */
private fun tableMoves(names: List<String>, before: StatsEngine, after: StatsEngine): List<Consequence.TableMove> {
    fun ranks(e: StatsEngine): Map<String, Int> = e.getLeaderboard(SeasonRange.THIS_YEAR)
        .sortedWith(compareByDescending<LeaderboardEntry> { it.points }.thenBy { it.name })
        .mapIndexed { i, row -> row.name to i + 1 }.toMap()
    val was = ranks(before)
    val cur = ranks(after)
    return names.mapNotNull { n ->
        val from = was[n] ?: return@mapNotNull null
        val to = cur[n] ?: return@mapNotNull null
        if (from != to) Consequence.TableMove(n, from, to) else null
    }.sortedWith(compareBy({ it.toRank }, { it.name }))
}

/** Debts that grew. A debt shrinking (the debtor won one back) is the flip side of a line already here. */
private fun beersOwed(before: StatsEngine, after: StatsEngine): List<Consequence.BeersOwed> {
    val was = before.getBeerLedger().associate { (it.debtor to it.creditor) to it.beers }
    return after.getBeerLedger().mapNotNull { d ->
        val prior = was[d.debtor to d.creditor] ?: -(was[d.creditor to d.debtor] ?: 0)
        val added = d.beers - prior
        if (added > 0) Consequence.BeersOwed(d.debtor, d.creditor, added, d.beers) else null
    }.sortedWith(compareByDescending<Consequence.BeersOwed> { it.total }.thenBy { it.debtor }.thenBy { it.creditor })
}

private val catalogIndex: Map<String, Int> by lazy { Achievements.ALL.withIndex().associate { (i, d) -> d.id to i } }

/** Badges unlocked by this round; rarer tiers first. */
private fun achievements(game: GameRecord, names: List<String>, after: StatsEngine): List<Consequence.AchievementUnlocked> =
    names.flatMap { n -> after.getNewlyUnlocked(n, game.courseId, game.id).map { n to it } }
        .sortedWith(
            compareByDescending<Pair<String, AchievementDef>> { it.second.tier.ordinal }
                .thenBy { catalogIndex[it.second.id] ?: Int.MAX_VALUE }
                .thenBy { it.first })
        .map { (n, def) -> Consequence.AchievementUnlocked(n, def.id) }

/** The round's winners (ties share the win, as in [StatsEngine.getWinStreak]) on a run of 3+. */
private fun streaks(game: GameRecord, after: StatsEngine): List<Consequence.Streak> {
    if (game.players.size < 2) return emptyList()
    val best = game.players.minOf { it.total }
    return game.players.filter { it.total == best }.map { it.name }.distinct()
        .mapNotNull { n -> after.getWinStreak(n).takeIf { it >= 3 }?.let { Consequence.Streak(n, it) } }
        .sortedWith(compareByDescending<Consequence.Streak> { it.wins }.thenBy { it.name })
}

// ── "Since you last looked" feed ─────────────────────────────────────────────

/** One round another phone added to the group, for the Home feed. */
data class FeedItem(
    val gameKey: String,
    val date: String,
    val courseName: String,
    val winner: String,
    val winnerTotal: Int,
    val winnerRelPar: Int,
    val playerCount: Int,
    /** The round's most important consequence, or null (nothing notable, or it didn't count). */
    val headline: Consequence?,
    /** Everyone tied for the lowest total, [winner] first — a shared win is shown as shared. */
    val coWinners: List<String> = listOf(winner)
)

/** A round's group-wide identity, identical to the sync merge key ([Merge.gameKey]). */
fun gameKey(g: GameRecord): String = Merge.gameKey(g)

/**
 * Rounds minted on other phones that this device hasn't shown yet, newest first, at most
 * [maxItems]. Legacy rounds with no origin count as "other" (their origin is unknown).
 *
 * "Seen" is a set of [gameKey]s, not a last-looked timestamp, because a synced round's id is
 * its creation time on the phone that played it: a friend who logs a round offline and syncs
 * next week delivers a round older than your last look, which a timestamp would hide forever.
 *
 * On first use, seed the set with [markSeen] over the current history, or the whole archive
 * would be announced as news. Treat the set as opaque (it can hold a trim marker).
 * [courses] and [savedPlayers] feed each item's headline, as in [roundConsequences].
 */
fun sinceLastSeen(
    history: List<GameRecord>,
    courses: List<CourseData>,
    savedPlayers: List<String>,
    seenKeys: Set<String>,
    myDeviceId: String?,
    now: Long,
    maxItems: Int = 5
): List<FeedItem> =
    unseen(history, seenKeys, myDeviceId).take(maxItems.coerceAtLeast(0)).map { g ->
        val top = g.players.minWith(compareBy<PlayerGameResult>({ it.total }, { it.name }))
        val coWinners = g.players.filter { it.total == top.total }.map { it.name }.sorted()
        FeedItem(
            gameKey = gameKey(g),
            date = g.date,
            courseName = g.courseName,
            winner = top.name,
            winnerTotal = top.total,
            winnerRelPar = top.relPar,
            playerCount = g.players.size,
            headline = consequencesOf(g, history, courses, savedPlayers, now, 1).headline,
            coWinners = coWinners
        )
    }

/** How many rounds [sinceLastSeen] would list without a cap (for a badge). */
fun unseenCount(history: List<GameRecord>, seenKeys: Set<String>, myDeviceId: String?): Int =
    unseen(history, seenKeys, myDeviceId).size

private fun unseen(history: List<GameRecord>, seenKeys: Set<String>, myDeviceId: String?): List<GameRecord> {
    val horizon = trimHorizon(seenKeys)
    return history.filter { g ->
        g.players.isNotEmpty() &&
            (g.originDeviceId == null || g.originDeviceId != myDeviceId) &&
            gameKey(g) !in seenKeys &&
            (horizon == null || g.id > horizon)
    }.sortedWith(compareByDescending<GameRecord> { it.id }.thenBy { gameKey(it) })
}

/**
 * [seenKeys] plus every round in [history], bounded to [max] entries by keeping the newest
 * (by round id). When keys are dropped, a trim marker remembers the newest dropped id and
 * [sinceLastSeen] treats anything at or below it as seen — otherwise a long history would
 * resurface its forgotten old rounds as "new". The price: a round synced in that is older
 * than the whole remembered window is never announced.
 */
fun markSeen(seenKeys: Set<String>, history: List<GameRecord>, max: Int = 200): Set<String> {
    // The bound includes the markers: one "seeded" marker always, one trim marker when trimming.
    val cap = max.coerceAtLeast(3)
    var horizon = trimHorizon(seenKeys)
    val keys = (seenKeys.filterNot { it.startsWith(MARKER_PREFIX) } + history.map(::gameKey))
        .distinct()
        .sortedWith(compareByDescending<String> { keyId(it) ?: Long.MIN_VALUE }.thenBy { it })
    val room = if (horizon == null && keys.size <= cap - 1) cap - 1 else cap - 2
    keys.drop(room).mapNotNull(::keyId).maxOrNull()?.let { horizon = maxOf(horizon ?: it, it) }
    val out = LinkedHashSet(keys.take(room))
    horizon?.let { out.add(TRIM_MARKER + it) }
    out.add(SEEDED_MARKER)
    return out
}

/**
 * Whether [markSeen] has ever run for this set. Seed on first use (mark everything already on
 * the phone as seen) only when this is false — an empty set is not the signal, because a set
 * seeded on an empty history is empty too, and re-seeding would swallow the first sync's rounds.
 */
fun isSeeded(seenKeys: Set<String>): Boolean = SEEDED_MARKER in seenKeys

// Markers can't collide with a real key: origins are install UUIDs or "legacy".
private const val MARKER_PREFIX = "~"
private const val TRIM_MARKER = "~trimmed:"
private const val SEEDED_MARKER = "~seeded"

private fun keyId(key: String): Long? = key.substringAfterLast(':').toLongOrNull()

private fun trimHorizon(seenKeys: Set<String>): Long? =
    seenKeys.filter { it.startsWith(TRIM_MARKER) }.mapNotNull(::keyId).maxOrNull()
