package com.discgolf.ljubljana.data.stats

import com.discgolf.ljubljana.data.*
import java.util.*

/**
 * Every stat the app shows that depends only on the stored data: history, courses and the
 * saved roster, as of [now]. Pure — no Android, no ViewModel — so it runs in JVM tests, and
 * one instance can be reused while the data is unchanged. The live round (current scores,
 * ratings, form, net standings) stays in the ViewModel.
 */
class StatsEngine(
    val history: List<GameRecord>,
    val courses: List<CourseData>,
    val savedPlayers: List<String>,
    val now: Long = System.currentTimeMillis()
) {
    /** A calendar set to [now] (the engine never reads the wall clock itself). */
    private fun calendarNow(): Calendar = Calendar.getInstance().apply { timeInMillis = now }

    /** Current win streak: consecutive most-recent rounds the player won (lowest total). */
    fun getWinStreak(player: String): Int {
        val games = history
            .filter { it.isCounted && it.players.any { p -> p.name == player } }
            .sortedByDescending { it.id }
        var streak = 0
        for (g in games) {
            val me = g.players.find { it.name == player } ?: break
            val minTotal = g.players.minOf { it.total }
            if (g.players.size >= 2 && me.total == minTotal) streak++ else break
        }
        return streak
    }

    /** Consecutive 7-day weeks (up to now, one week's grace) in which [player] logged a round. */
    fun getPlayStreak(player: String): Int {
        val weekMs = 7L * 24 * 3600 * 1000
        val weeks = history
            .filter { g -> g.players.any { it.name == player } }
            .map { it.id / weekMs }.toHashSet()
        if (weeks.isEmpty()) return 0
        var w = now / weekMs
        if (w !in weeks) { if ((w - 1) in weeks) w -= 1 else return 0 } // grace: nothing yet this week
        var streak = 0
        while (w in weeks) { streak++; w-- }
        return streak
    }

    /** Per-player aggregates over counted rounds (see [playerStats] and [isCounted]). */
    fun getPlayerStats(): List<PlayerStats> = allPlayerStats
    private val allPlayerStats by lazy { playerStats(history) }

    /**
     * Course handicap for a player: take their last ≤20 full normal rounds on the
     * course, average the best (lowest) ~40% of relPars, damp by 0.9, floor at 0.
     * Rewards good play, dampens blow-ups. Null if no qualifying rounds.
     */
    fun getHandicap(player: String, courseId: String): HandicapInfo? {
        val full = courses.find { it.id == courseId }?.totalHoles ?: 18
        val rels = history
            .filter { it.isCounted && it.courseId == courseId }
            .sortedByDescending { it.id }
            .mapNotNull { g -> g.players.find { it.name == player }?.takeIf { it.scores.size == full }?.relPar }
            .take(20)
        if (rels.isEmpty()) return null
        val keep = kotlin.math.ceil(rels.size * 0.4).toInt().coerceAtLeast(1)
        val best = rels.sorted().take(keep)
        val hcp = Math.round(best.average().toFloat() * 0.9f).coerceAtLeast(0)
        return HandicapInfo(hcp, provisional = rels.size < 3, fromRounds = rels.size)
    }

    /** A player's win/loss record vs every opponent they've shared full normal rounds with. */
    fun getRivalries(player: String): List<RivalrySummary> {
        val games = history.filter {
            it.isCounted && it.players.any { p -> p.name == player }
        }
        val map = linkedMapOf<String, IntArray>() // [wins, losses, ties, meetings]
        games.forEach { g ->
            val me = g.players.find { it.name == player } ?: return@forEach
            g.players.forEach { opp ->
                if (opp.name != player) {
                    val a = map.getOrPut(opp.name) { IntArray(4) }
                    a[3]++
                    when {
                        me.total < opp.total -> a[0]++
                        me.total > opp.total -> a[1]++
                        else -> a[2]++
                    }
                }
            }
        }
        return map.map { (op, a) -> RivalrySummary(op, a[3], a[0], a[1], a[2]) }
            .sortedByDescending { it.meetings }
    }

    // Belts and the beer ledger ask for every pair; compute each pair once per engine.
    private val h2hCache = HashMap<Pair<String, String>, HeadToHead>()

    /** Full head-to-head from a's perspective vs b (gross totals in shared rounds). */
    fun getHeadToHead(a: String, b: String): HeadToHead = h2hCache.getOrPut(a to b) { computeHeadToHead(a, b) }

    private fun computeHeadToHead(a: String, b: String): HeadToHead {
        val games = history
            .filter { it.isCounted &&
                it.players.any { p -> p.name == a } && it.players.any { p -> p.name == b } }
            .sortedByDescending { it.id }
        var w = 0; var l = 0; var t = 0
        val meetings = games.mapNotNull { g ->
            val pa = g.players.find { it.name == a }; val pb = g.players.find { it.name == b }
            if (pa == null || pb == null) null else {
                when {
                    pa.total < pb.total -> w++
                    pa.total > pb.total -> l++
                    else -> t++
                }
                H2HMeeting(g.date, pa.total, pb.total, pa.relPar, pb.relPar)
            }
        }
        var streak = 0; var kind = ""
        for (m in meetings) { // newest first
            val res = if (m.aTotal < m.bTotal) "W" else if (m.aTotal > m.bTotal) "L" else "T"
            if (streak == 0) { kind = res; streak = 1 } else if (res == kind) streak++ else break
        }
        return HeadToHead(a, b, w, l, t, meetings, if (meetings.isEmpty()) "" else "$streak$kind")
    }

    /** Season leaderboard over a date range. Counts full normal rounds; per game,
     *  placement points = (#players − rank); a win = lowest gross total (ties share). */
    fun getLeaderboard(range: SeasonRange): List<LeaderboardEntry> {
        val minId = when (range) {
            SeasonRange.ALL -> 0L
            SeasonRange.LAST_90 -> now - 90L * 24 * 3600 * 1000
            SeasonRange.THIS_YEAR -> calendarNow().apply {
                set(Calendar.MONTH, 0); set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val games = history.filter {
            it.isCounted && it.id >= minId
        }
        class Acc { var rounds = 0; var wins = 0; var pts = 0; val dgrs = mutableListOf<Float>(); var best = Int.MAX_VALUE }
        val map = linkedMapOf<String, Acc>()
        games.forEach { g ->
            val ranked = g.players.sortedBy { it.total }
            val n = ranked.size
            val winTotal = ranked.firstOrNull()?.total
            // Award placement points (1st = n … last = 1); tied players share the average.
            var i = 0
            while (i < ranked.size) {
                val tied = ranked.subList(i, ranked.size).takeWhile { it.total == ranked[i].total }
                val avgPts = (i until i + tied.size).sumOf { n - it } / tied.size
                tied.forEach { p ->
                    val a = map.getOrPut(p.name) { Acc() }
                    a.rounds++; a.dgrs.add(p.rating.overall)
                    if (p.relPar < a.best) a.best = p.relPar
                    a.pts += avgPts
                    if (p.total == winTotal) a.wins++
                }
                i += tied.size
            }
        }
        return map.map { (name, a) ->
            LeaderboardEntry(name, a.rounds, a.wins,
                if (a.dgrs.isEmpty()) 0f else a.dgrs.average().toFloat(),
                if (a.best == Int.MAX_VALUE) 0 else a.best, a.pts)
        }
    }

    /**
     * The holes actually played in a game (with their pars/difficulties at the time).
     * Prefers the immutable snapshot stored on the record; falls back to reconstructing
     * from the current course for legacy records. Null if neither is available.
     */
    /** Public, half-round/snapshot-aware resolver so the edit grid matches editRoundScore. */
    fun holesForGame(game: GameRecord): List<HoleData>? = playingHolesFor(game)

    private fun playingHolesFor(game: GameRecord): List<HoleData>? {
        game.courseHoles?.takeIf { it.isNotEmpty() }?.let { return it }
        val course = courses.find { it.id == game.courseId } ?: return null
        val mid = course.totalHoles / 2
        return when (game.halfRound) {
            "first" -> course.holes.take(mid)
            "second" -> course.holes.drop(mid)
            "reverse" -> course.holes.drop(mid) + course.holes.take(mid)
            else -> course.holes
        }
    }

    /** Full detail for one player, built from their NORMAL games only (challenger excluded). */
    fun getPlayerDetail(name: String): PlayerDetail {
        // Every normal round (incl. front/back nines) is LISTED on the profile, newest first...
        val listed = history.filter { it.challengerMode == null }
            .sortedByDescending { it.id }
            .mapNotNull { g -> g.players.find { it.name == name }?.let { PlayerRoundEntry(g, it) } }
        // ...but only counted (full) rounds feed the numbers.
        val entries = listed.filter { it.game.isCounted }
        if (entries.isEmpty()) {
            return PlayerDetail(
                stats = PlayerStats(name, 0, 0f, 0f, 0, 0, 0f, 0f, null),
                rounds = listed, ratingTrend = emptyList(),
                distribution = ScoreDistribution(), worstRelPar = 0,
                holePerf = emptyList(), holeCourseName = null
            )
        }
        val results = entries.map { it.result }
        val statsAgg = getPlayerStats().find { it.name == name }
            ?: PlayerStats(name, results.size,
                results.map { it.total }.average().toFloat(),
                results.map { it.relPar }.average().toFloat(),
                results.minOf { it.total }, results.minOf { it.relPar },
                results.map { it.rating.overall }.average().toFloat(),
                results.maxOf { it.rating.overall }, null)

        // DGR trend, oldest → newest
        val trend = entries.asReversed().map { it.result.rating.overall }

        // Score distribution across every hole of every counted round
        var e = 0; var b = 0; var p = 0; var bo = 0; var d = 0
        entries.forEach { entry ->
            val holes = playingHolesFor(entry.game) ?: return@forEach
            val sc = entry.result.scores
            if (holes.size != sc.size) return@forEach
            sc.forEachIndexed { i, s ->
                when (s - holes[i].par) {
                    in Int.MIN_VALUE..-2 -> e++
                    -1 -> b++
                    0 -> p++
                    1 -> bo++
                    else -> d++
                }
            }
        }
        val dist = ScoreDistribution(e, b, p, bo, d)
        val worstRel = results.maxOf { it.relPar }

        // Per-hole performance on the course the player has the most FULL rounds on
        val fullByCourse = entries.filter { it.game.halfRound == null }.groupBy { it.game.courseId }
        val bestCourseId = fullByCourse.maxByOrNull { it.value.size }?.key
        var holePerf: List<PlayerHolePerf> = emptyList()
        var holeCourseName: String? = null
        if (bestCourseId != null) {
            val course = courses.find { it.id == bestCourseId }
            val games = fullByCourse[bestCourseId].orEmpty()
                .filter { course != null && it.result.scores.size == course.totalHoles }
            if (course != null && games.isNotEmpty()) {
                holePerf = course.holes.mapIndexed { i, h ->
                    val sc = games.map { it.result.scores[i] }
                    PlayerHolePerf(h.number, h.par, sc.size, sc.average().toFloat(), sc.min())
                }
                holeCourseName = course.name
            }
        }
        return PlayerDetail(statsAgg, listed, trend, dist, worstRel, holePerf, holeCourseName, bestCourseId)
    }

    /** Aggregate per-hole stats for a course, from full NORMAL rounds played on it. */
    fun getCourseStats(courseId: String): CourseStats? {
        val course = courses.find { it.id == courseId } ?: return null
        val n = course.totalHoles
        val games = history.filter {
            it.isCounted && it.courseId == courseId
        }
        // Per-hole-index: collect raw scores and each score's deviation from the par
        // that was actually in effect when it was played (snapshot-aware).
        val scoresByHole = List(n) { mutableListOf<Int>() }
        val vsParByHole = List(n) { mutableListOf<Int>() }
        var cards = 0
        var gamesCounted = 0
        games.forEach { g ->
            val snap = g.courseHoles
            val valid = g.players.filter { it.scores.size == n }
            if (valid.isNotEmpty()) gamesCounted++
            valid.forEach { card ->
                cards++
                for (i in 0 until n) {
                    val parAt = snap?.getOrNull(i)?.par ?: course.holes[i].par
                    scoresByHole[i].add(card.scores[i])
                    vsParByHole[i].add(card.scores[i] - parAt)
                }
            }
        }
        val holeStats = course.holes.mapIndexed { i, h ->
            val sc = scoresByHole[i]; val vp = vsParByHole[i]; val cnt = sc.size
            CourseHoleStat(
                hole = h,
                played = cnt,
                avgScore = if (cnt > 0) sc.average().toFloat() else h.par.toFloat(),
                avgVsPar = if (cnt > 0) vp.average().toFloat() else 0f,
                birdieRate = if (cnt > 0) vp.count { it < 0 } / cnt.toFloat() else 0f,
                parRate = if (cnt > 0) vp.count { it == 0 } / cnt.toFloat() else 0f,
                bogeyPlusRate = if (cnt > 0) vp.count { it > 0 } / cnt.toFloat() else 0f,
                bestScore = sc.minOrNull() ?: h.par,
                aces = sc.count { it == 1 }
            )
        }
        return CourseStats(course, gamesCounted, cards, holeStats)
    }

    /** Hall-of-fame records for a course, from full normal rounds. Empty if no data. */
    fun getCourseRecords(courseId: String): List<CourseRecord> {
        val course = courses.find { it.id == courseId } ?: return emptyList()
        val full = course.totalHoles
        // Oldest first: on an exact tie the record belongs to whoever set it first (as in
        // Wrapped), whatever order a sync or restore left the history in.
        val games = history.filter {
            it.isCounted && it.courseId == courseId
        }.sortedBy { it.id }
        fun fmtRel(r: Int) = if (r == 0) "E" else if (r > 0) "+$r" else "$r"
        fun longestPar(diffs: List<Int>): Int {
            var b = 0; var run = 0
            for (d in diffs) { if (d <= 0) { run++; if (run > b) b = run } else run = 0 }
            return b
        }
        data class Row(val date: String, val name: String, val total: Int, val relPar: Int,
                       val dgr: Float, val diffs: List<Int>, val birdies: Int)
        val rows = mutableListOf<Row>()
        var biggestWin: Triple<Int, String, String>? = null
        var firstAce: Triple<Long, String, String>? = null // id, name, "Hole N"
        games.forEach { g ->
            val holes = playingHolesFor(g) ?: return@forEach
            if (holes.size != full) return@forEach
            val cards = g.players.filter { it.scores.size == full }
            cards.forEach { p ->
                val diffs = p.scores.indices.map { p.scores[it] - holes[it].par }
                rows.add(Row(g.date, p.name, p.total, p.relPar, p.rating.overall, diffs, diffs.count { it <= -1 }))
                val aceIdx = p.scores.indexOfFirst { it == 1 }
                if (aceIdx >= 0 && (firstAce == null || g.id < firstAce!!.first)) {
                    firstAce = Triple(g.id, p.name, "${S.hole} ${holes[aceIdx].number}")
                }
            }
            if (cards.size >= 2) {
                val sorted = cards.sortedBy { it.total }
                val margin = sorted[1].total - sorted[0].total
                if (biggestWin == null || margin > biggestWin!!.first) biggestWin = Triple(margin, sorted[0].name, g.date)
            }
        }
        if (rows.isEmpty()) return emptyList()
        val out = mutableListOf<CourseRecord>()
        rows.minByOrNull { it.total }!!.let {
            out.add(CourseRecord("🏆", S.recLowestRound, "${it.total} (${fmtRel(it.relPar)})", it.name, it.date)) }
        firstAce?.let { out.add(CourseRecord("🌟", S.recFirstAce, it.third, it.second, "")) }
        rows.maxByOrNull { it.birdies }!!.let {
            if (it.birdies > 0) out.add(CourseRecord("🐦", S.recMostBirdies, "${it.birdies}", it.name, it.date)) }
        rows.maxByOrNull { longestPar(it.diffs) }!!.let {
            val s = longestPar(it.diffs)
            if (s > 0) out.add(CourseRecord("🚂", S.recLongestStreak, "$s", it.name, it.date)) }
        rows.maxByOrNull { it.dgr }!!.let {
            out.add(CourseRecord("⭐", S.recBestDgr, "%.2f".format(it.dgr), it.name, it.date)) }
        biggestWin?.let { if (it.first > 0) out.add(CourseRecord("💥", S.recBiggestWin, "+${it.first}", it.second, it.third)) }
        return out
    }

    /** Per-hole strokes gained vs the group: player's hole average minus the field's. */
    fun getStrokesGained(player: String, courseId: String): List<HoleSG> {
        val course = courses.find { it.id == courseId } ?: return emptyList()
        val full = course.totalHoles
        val stats = getCourseStats(courseId) ?: return emptyList()
        if (stats.holes.size != full) return emptyList()
        val byHole = List(full) { mutableListOf<Int>() }
        history
            .filter { it.isCounted && it.courseId == courseId }
            .forEach { g ->
                val res = g.players.find { it.name == player } ?: return@forEach
                if (res.scores.size != full) return@forEach
                res.scores.forEachIndexed { i, s -> if (i < full) byHole[i].add(s) }
            }
        if (byHole.all { it.isEmpty() }) return emptyList()
        return (0 until full).map { i ->
            val h = course.holes[i]
            val pAvg = if (byHole[i].isEmpty()) h.par.toFloat() else byHole[i].average().toFloat()
            HoleSG(h.number, h.par, pAvg, stats.holes[i].avgScore)
        }
    }

    /** Player's per-hole scores on a course (full normal rounds), index-aligned to course.holes. */
    private fun playerHoleScores(player: String, courseId: String): List<MutableList<Int>>? {
        val course = courses.find { it.id == courseId } ?: return null
        val full = course.totalHoles
        val byHole = List(full) { mutableListOf<Int>() }
        history
            .filter { it.isCounted && it.courseId == courseId }
            .forEach { g ->
                val res = g.players.find { it.name == player } ?: return@forEach
                if (res.scores.size != full) return@forEach
                res.scores.forEachIndexed { i, sc -> byHole[i].add(sc) }
            }
        return byHole
    }

    /** Volatility / front-9 vs back-9 profile across all of a player's counted rounds. */
    fun getConsistencyProfile(player: String): ConsistencyProfile? {
        val entries = history
            .filter { it.isCounted && it.players.any { p -> p.name == player } }
            .mapNotNull { g -> g.players.find { it.name == player }?.let { g to it } }
        if (entries.isEmpty()) return null
        val rels = entries.map { it.second.relPar }
        val avg = rels.average().toFloat()
        val sd = kotlin.math.sqrt(rels.map { (it - avg) * (it - avg) }.average()).toFloat()
        val f = mutableListOf<Int>(); val b = mutableListOf<Int>()
        entries.forEach { (g, res) ->
            if (g.halfRound != null) return@forEach
            val holes = playingHolesFor(g) ?: return@forEach
            if (res.scores.size != holes.size || holes.size < 18) return@forEach
            f.add((0 until 9).sumOf { res.scores[it] - holes[it].par })
            b.add((9 until 18).sumOf { res.scores[it] - holes[it].par })
        }
        return ConsistencyProfile(
            rounds = rels.size, avgRelPar = avg, stdDev = sd,
            bestRelPar = rels.min(), worstRelPar = rels.max(),
            front9Avg = if (f.isEmpty()) null else f.average().toFloat(),
            back9Avg = if (b.isEmpty()) null else b.average().toFloat()
        )
    }

    /** Best-ball "dream round": the player's lowest score on every hole, summed. */
    fun getDreamRound(player: String, courseId: String): DreamRound? {
        val course = courses.find { it.id == courseId } ?: return null
        val byHole = playerHoleScores(player, courseId) ?: return null
        if (byHole.any { it.isEmpty() }) return null
        val bests = byHole.map { it.min() }
        return DreamRound(bests.sum(), course.totalPar, bests, course.name)
    }

    /** Per-hole strategic targets (median, birdie %, blow-up %) for a player. */
    fun getHoleTargets(player: String, courseId: String): List<HoleTarget> {
        val course = courses.find { it.id == courseId } ?: return emptyList()
        val byHole = playerHoleScores(player, courseId) ?: return emptyList()
        if (byHole.all { it.isEmpty() }) return emptyList()
        return course.holes.mapIndexed { i, h ->
            val xs = byHole[i].sorted()
            if (xs.isEmpty()) HoleTarget(h.number, h.par, h.par, 0f, 0f, false)
            else {
                val median = if (xs.size % 2 == 1) xs[xs.size / 2]
                    else Math.round((xs[xs.size / 2 - 1] + xs[xs.size / 2]) / 2f)
                val birdie = xs.count { it < h.par } / xs.size.toFloat()
                val blow = xs.count { it - h.par >= 2 } / xs.size.toFloat()
                HoleTarget(h.number, h.par, median, birdie, blow, attack = birdie >= 0.25f && blow <= 0.2f)
            }
        }
    }

    /** Rule-based, bilingual scouting report (3–5 bullet talking points) for a player. */
    fun getScoutingReport(player: String, courseId: String): List<String> {
        val detail = getPlayerDetail(player)
        if (detail.rounds.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        out.add(S.coachOverall(detail.stats.avgRating))
        val hp = detail.holePerf
        if (hp.isNotEmpty()) {
            hp.minByOrNull { it.avgVsPar }?.let { if (it.avgVsPar < -0.1f) out.add(S.coachBestHole(it.number, it.avgVsPar)) }
            hp.maxByOrNull { it.avgVsPar }?.let { if (it.avgVsPar > 0.4f) out.add(S.coachWorstHole(it.number, it.avgVsPar)) }
            val worstPar = hp.groupBy { it.par }.entries.filter { it.value.size >= 2 }
                .maxByOrNull { e -> e.value.map { it.avgVsPar }.average() }
            if (worstPar != null) {
                val avg = worstPar.value.map { it.avgVsPar }.average().toFloat()
                if (avg > 0.3f) out.add(S.coachParWeak(worstPar.key, avg))
            }
        }
        getConsistencyProfile(player)?.let { cp ->
            if (cp.front9Avg != null && cp.back9Avg != null) {
                val d = cp.back9Avg - cp.front9Avg
                if (d >= 1.0f) out.add(S.coachFade(cp.front9Avg, cp.back9Avg))
                else if (d <= -1.0f) out.add(S.coachCharge(cp.front9Avg, cp.back9Avg))
            }
            if (cp.rounds >= 4) {
                if (cp.stdDev >= 4f) out.add(S.coachVolatile())
                else if (cp.stdDev <= 2f) out.add(S.coachSteady())
            }
        }
        val form = detail.stats.latestForm ?: 0f
        when {
            form >= 0.06f -> out.add(S.coachFormUp())
            form <= -0.06f -> out.add(S.coachFormDown())
        }
        return out.take(5)
    }

    /** The title belt between [a] and [b]: held by the winner of the most recent
     *  decisive meeting, with [Belt.defenses] = consecutive recent wins by that holder.
     *  A tied meeting is no result: the belt stays put and the streak carries on past it. */
    fun getBelt(a: String, b: String): Belt? {
        val h2h = getHeadToHead(a, b)
        val decisive = h2h.meetings.firstOrNull { it.aTotal != it.bTotal } ?: return null
        val holder = if (decisive.aTotal < decisive.bTotal) a else b
        var def = 0
        for (m in h2h.meetings) { // newest first
            val w = when { m.aTotal < m.bTotal -> a; m.bTotal < m.aTotal -> b; else -> continue }
            if (w == holder) def++ else break
        }
        return Belt(holder, if (holder == a) b else a, def)
    }

    /** All current title belts across the saved-player pool, longest reign first. */
    fun getBelts(): List<Belt> {
        val players = savedPlayers
        val out = mutableListOf<Belt>()
        for (i in players.indices) for (j in i + 1 until players.size) {
            getBelt(players[i], players[j])?.let { out.add(it) }
        }
        return out.sortedByDescending { it.defenses }
    }

    /** Net beer debts: a loser owes the winner one beer per defeat, netted per pair. */
    fun getBeerLedger(): List<BeerDebt> {
        val players = savedPlayers
        val out = mutableListOf<BeerDebt>()
        for (i in players.indices) for (j in i + 1 until players.size) {
            val a = players[i]; val b = players[j]
            val h2h = getHeadToHead(a, b) // a's perspective: wins = a beat b, losses = a lost to b
            val net = h2h.losses - h2h.wins // >0 → a owes b
            when {
                net > 0 -> out.add(BeerDebt(a, b, net))
                net < 0 -> out.add(BeerDebt(b, a, -net))
            }
        }
        return out.sortedByDescending { it.beers }
    }

    /** Season "oracle" accuracy from podium predictions across all rounds. When players tie
     *  for first (or last), naming any one of them is a correct call. */
    fun getOracleStandings(): List<OracleStanding> {
        val map = linkedMapOf<String, IntArray>() // [calls, correct]
        history.filter { it.isCounted }.forEach { g ->
            val preds = g.social?.predictions ?: return@forEach
            if (preds.isEmpty()) return@forEach
            if (g.players.size < 2) return@forEach
            val best = g.players.minOf { it.total }; val worst = g.players.maxOf { it.total }
            val winners = g.players.filter { it.total == best }.map { it.name }.toSet()
            val losers = g.players.filter { it.total == worst }.map { it.name }.toSet()
            preds.forEach { (predictor, pick) ->
                val a = map.getOrPut(predictor) { IntArray(2) }
                if (pick.winner.isNotBlank()) { a[0]++; if (pick.winner in winners) a[1]++ }
                if (pick.loser.isNotBlank()) { a[0]++; if (pick.loser in losers) a[1]++ }
            }
        }
        return map.map { (n, a) -> OracleStanding(n, a[0], a[1]) }
            .filter { it.calls > 0 }.sortedByDescending { it.pct }
    }

    /** Season MVP vote tally across all rounds. */
    fun getMvpTally(): List<MvpCount> {
        val counts = linkedMapOf<String, Int>()
        history.forEach { g ->
            g.social?.mvpVotes?.forEach { name -> counts[name] = (counts[name] ?: 0) + 1 }
        }
        return counts.map { (n, c) -> MvpCount(n, c) }.sortedByDescending { it.votes }
    }

    /** The "Wrapped" recap of the season in progress (the calendar year of [now]). */
    fun getSeasonWrapped(): List<WrapSlide> = getSeasonWrapped(Season.of(now))

    /** Swipeable "Wrapped" recap of one [season], every slide built from that season's
     *  counted rounds only. Empty if the season has none. */
    fun getSeasonWrapped(season: Season): List<WrapSlide> {
        // Oldest first, and names break ties: two phones holding the same rounds in a different
        // order (after a sync or restore) must name the same player on every slide. On an exact
        // tie for a record, the first to set it keeps it.
        val games = history.filter { it.isCounted && season.contains(it.id) }.sortedBy { it.id }
        if (games.isEmpty()) return emptyList()
        val mostThenName = compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key }
        fun fmtRel(r: Int) = if (r == 0) "E" else if (r > 0) "+$r" else "$r"
        val slides = mutableListOf<WrapSlide>()
        val totalThrows = games.sumOf { g -> g.players.sumOf { it.total } }
        slides.add(WrapSlide("🥏", SeasonStrings.wrapIntro(season.year),
            SeasonStrings.rounds(games.size), SeasonStrings.throwsTotal(totalThrows)))

        val byRounds = linkedMapOf<String, Int>()
        games.forEach { it.players.forEach { p -> byRounds[p.name] = (byRounds[p.name] ?: 0) + 1 } }
        byRounds.entries.maxWithOrNull(mostThenName)?.let {
            slides.add(WrapSlide("🏃", S.wrapMostActive, it.key, SeasonStrings.acrossRounds(it.value)))
        }
        val allCards = games.flatMap { g -> g.players.map { g to it } }
        // Totals only compare on one course: the lowest round comes from the most-played one.
        val mainCourse = games.groupingBy { it.courseId }.eachCount().entries.maxWithOrNull(mostThenName)?.key
        allCards.filter { it.first.courseId == mainCourse }.minByOrNull { it.second.total }?.let { (g, p) ->
            slides.add(WrapSlide("🏆", S.recLowestRound, "${p.total} (${fmtRel(p.relPar)})", "${p.name} · ${g.date}"))
        }
        allCards.maxByOrNull { it.second.rating.overall }?.let { (g, p) ->
            slides.add(WrapSlide("⭐", S.recBestDgr, "%.2f".format(p.rating.overall), "${p.name} · ${g.date}"))
        }
        // The fair table's leader (qualified players first, shared places split exactly).
        getSeasonTable(season).leader?.let {
            slides.add(WrapSlide("👑", S.wrapChampion, it.name, SeasonStrings.pointsAndWins(it.halfPoints, it.wins)))
        }
        val votes = linkedMapOf<String, Int>()
        games.forEach { g -> g.social?.mvpVotes?.forEach { name -> votes[name] = (votes[name] ?: 0) + 1 } }
        votes.entries.maxWithOrNull(mostThenName)?.let {
            slides.add(WrapSlide("🌟", S.wrapMvp, it.key, SeasonStrings.votes(it.value)))
        }
        slides.add(WrapSlide("🎉", S.wrapOutro, S.discGolf, ""))
        return slides
    }

    /** Seasons with counted rounds, newest first (see [seasonsIn]). */
    fun getSeasons(): List<Season> = seasonsIn(history)

    /** The fair table for [season] as of [now] (see [seasonTable]). */
    fun getSeasonTable(season: Season = Season.of(now), minRounds: Int = 3): SeasonTable =
        seasonTable(history, season, now, minRounds)

    /** Champions of every finished season, newest first (see [hallOfChampions]). */
    fun getHallOfChampions(minRounds: Int = 3): List<Champion> = hallOfChampions(history, now, minRounds)

    /** The lowest full-normal total ever shot on a course (the "ghost" to chase). */
    fun getCourseBestTotal(courseId: String): Int? =
        history
            .filter { it.isCounted && it.courseId == courseId }
            .flatMap { it.players }
            .minOfOrNull { it.total }

    /** A past round played on today's calendar day (≥ ~3 weeks ago), newest first. */
    fun getOnThisDay(): GameRecord? {
        val today = calendarNow()
        val m = today.get(Calendar.MONTH); val d = today.get(Calendar.DAY_OF_MONTH)
        return history
            .filter {
                val c = Calendar.getInstance().apply { timeInMillis = it.id }
                c.get(Calendar.MONTH) == m && c.get(Calendar.DAY_OF_MONTH) == d &&
                    (today.timeInMillis - it.id) > 20L * 24 * 3600 * 1000
            }
            .maxByOrNull { it.id }
    }

    /** Lifetime achievements for a player on a course (full normal rounds only).
     *  [excludeGameId] omits one round (used to diff "before vs after" this round). */
    fun getAchievements(player: String, courseId: String, excludeGameId: Long? = null): List<EarnedAchievement> {
        // The catalog's thresholds (absolute totals, signature hole numbers) were calibrated on
        // the default course; on any other course they would unlock nonsense.
        if (courseId != Achievements.courseId) return emptyList()
        val course = courses.find { it.id == courseId }
        val full = course?.totalHoles ?: 18
        val games = history.filter {
            it.isCounted && it.courseId == courseId && it.id != excludeGameId
        }
        val views = games.mapNotNull { g ->
            val res = g.players.find { it.name == player } ?: return@mapNotNull null
            val holes = playingHolesFor(g) ?: return@mapNotNull null
            if (res.scores.size != full || holes.size != full) return@mapNotNull null
            RoundView(g.date, res.total, res.relPar, res.rating.overall, res.scores, holes)
        }
        return Achievements.ALL.map { EarnedAchievement(it, it.metric(views)) }
    }

    /** Achievements a player unlocked specifically in the round [gameId] on [courseId]. */
    fun getNewlyUnlocked(player: String, courseId: String, gameId: Long): List<AchievementDef> {
        val before = getAchievements(player, courseId, excludeGameId = gameId)
            .filter { it.unlocked }.map { it.def.id }.toSet()
        return getAchievements(player, courseId)
            .filter { it.unlocked && it.def.id !in before }.map { it.def }
    }

    /** Match awards for a stored game (history detail). */
    fun getMatchAwardsFor(game: GameRecord): Map<String, List<MatchAwardDef>> {
        val holes = playingHolesFor(game) ?: return emptyMap()
        val views = game.players.mapNotNull { p ->
            if (p.scores.size != holes.size) null
            else MatchPlayerView(p.name, p.total, p.relPar, p.rating.overall, p.scores, holes)
        }
        val full = game.halfRound == null && game.players.all { it.scores.size == holes.size }
        val home = full && game.challengerMode == null && game.courseId == DEFAULT_COURSE.id && holes.size == 18
        return MatchAwards.assign(views, MatchRound(full = full, homeCourse = home))
    }
}
