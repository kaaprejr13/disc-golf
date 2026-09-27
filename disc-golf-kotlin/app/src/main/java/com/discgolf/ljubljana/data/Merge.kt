package com.discgolf.ljubljana.data

/**
 * Pure, deterministic merge of two [BackupData] snapshots for multi-device sync.
 *
 * The SAME function reconciles device⇄server and device⇄device. It is:
 *  - commutative:  merge(a, b) == merge(b, a)
 *  - idempotent:   merge(m, m) == m   (on any value that is itself a merge output)
 *  - associative:  merge(merge(a, b), c) == merge(a, merge(b, c))
 * so all devices converge regardless of who syncs first, and re-syncing is a no-op.
 *
 * Device-local fields (lang / handicap / strobe, and active_game which never enters the
 * blob) are NOT merged — they pass through from [local]. Only the shared data is
 * reconciled: courses, the saved-player roster (+ its added-at intent), game history and
 * trash (tombstones).
 *
 * Guiding bias: never silently lose a recorded round. A delete only wins over an
 * edit/restore when its timestamp is strictly newer; on an exact tie the entity survives.
 *
 * The merge takes [nowMs] explicitly (rather than reading the clock) so it stays pure and
 * deterministic — callers pass System.currentTimeMillis(); tests pass a fixed value.
 */
object Merge {

    /**
     * Tombstones older than this are garbage-collected (bounded growth, self-healing).
     * A full year, not a season: the TTL has to outlast the longest a phone can plausibly
     * stay offline, because a device that syncs after the tombstone is gone re-uploads its
     * copy of the deleted round and resurrects it for everyone.
     */
    const val TOMBSTONE_TTL_MS = 365L * 24 * 3600 * 1000

    fun merge(local: BackupData, remote: BackupData, nowMs: Long): BackupData {
        // ── Tombstones: latest delete per ENTITY key (not per TrashedItem.id, so the same
        //    logical delete from two phones collapses to one). ──
        val gameTombs = HashMap<String, TrashedItem>()
        val courseTombs = HashMap<String, TrashedItem>()
        val playerTombs = HashMap<String, TrashedItem>()
        for (t in local.trash + remote.trash) {
            when (t.type) {
                "game" -> t.gameRecord?.let { keepLatest(gameTombs, gameKey(it), t) }
                "course" -> t.courseData?.let { keepLatest(courseTombs, it.id, t) }
                "player" -> t.playerName?.let { keepLatest(playerTombs, it, t) }
            }
        }

        // ── Games: union by global key, field-merge duplicates, then apply delete-vs-edit. ──
        val gamesByKey = LinkedHashMap<String, GameRecord>()
        for (g in local.history + remote.history) {
            val k = gameKey(g)
            val prev = gamesByKey[k]
            gamesByKey[k] = if (prev == null) g else mergeGame(prev, g)
        }
        val mergedGames = gamesByKey.values
            .filter { g ->
                val tomb = gameTombs[gameKey(g)]
                tomb == null || gameAliveTs(g) > tomb.deletedAt
            }
            .sortedWith(compareByDescending<GameRecord> { it.id }.thenBy { gameKey(it) })
        val aliveGameKeys = mergedGames.mapTo(HashSet()) { gameKey(it) }

        // ── Courses: union by id, last-writer-wins by updatedAt; default always kept once. ──
        val coursesById = LinkedHashMap<String, CourseData>()
        for (c in local.courses + remote.courses) {
            val prev = coursesById[c.id]
            coursesById[c.id] = if (prev == null) c else pickCourse(prev, c)
        }
        var mergedCourses = coursesById.values.filter { c ->
            if (c.id == DEFAULT_COURSE.id) return@filter true
            val tomb = courseTombs[c.id]
            tomb == null || c.updatedAt > tomb.deletedAt
        }
        if (mergedCourses.none { it.id == DEFAULT_COURSE.id }) mergedCourses = mergedCourses + DEFAULT_COURSE
        mergedCourses = mergedCourses.sortedWith(
            compareByDescending<CourseData> { it.id == DEFAULT_COURSE.id }.thenBy { it.name }.thenBy { it.id }
        )
        val aliveCourseIds = mergedCourses.mapTo(HashSet()) { it.id }

        // ── Players: union by name; alive iff added/restored more recently than any delete. ──
        val mergedAddedAt = maxMergeLong(local.playerAddedAt, remote.playerAddedAt)
        val nameUnion = LinkedHashSet<String>().apply { addAll(local.players); addAll(remote.players) }
        val mergedPlayers = nameUnion.filter { name ->
            val tomb = playerTombs[name]
            tomb == null || (mergedAddedAt[name] ?: 0L) > tomb.deletedAt
        }.sorted()
        val alivePlayers = mergedPlayers.toHashSet()

        // ── Surviving tombstones: still-deleted entities within the GC horizon. ──
        val cutoff = nowMs - TOMBSTONE_TTL_MS
        val mergedTrash = ArrayList<TrashedItem>()
        gameTombs.forEach { (k, t) -> if (k !in aliveGameKeys && t.deletedAt >= cutoff) mergedTrash.add(t) }
        courseTombs.forEach { (id, t) -> if (id !in aliveCourseIds && t.deletedAt >= cutoff) mergedTrash.add(t) }
        playerTombs.forEach { (name, t) -> if (name !in alivePlayers && t.deletedAt >= cutoff) mergedTrash.add(t) }
        mergedTrash.sortWith(compareByDescending<TrashedItem> { it.deletedAt }.thenBy { it.id })

        // Device-local fields pass through from `local`; schema takes the higher marker.
        return local.copy(
            schema = maxOf(local.schema, remote.schema),
            courses = mergedCourses,
            players = mergedPlayers,
            history = mergedGames,
            trash = mergedTrash,
            playerAddedAt = mergedAddedAt
        )
    }

    // ── Keys & timestamps ──────────────────────────────────────────────────
    /**
     * Global identity of a round: minting device + local id. Legacy rounds (no origin)
     * share the fixed "legacy" sentinel so a round previously shared via the file
     * backup/restore feature collapses by its id instead of duplicating on every device.
     */
    fun gameKey(g: GameRecord): String = "${g.originDeviceId ?: "legacy"}:${g.id}"

    /** Latest "this round is alive" signal: its last content edit, or its creation time. */
    private fun gameAliveTs(g: GameRecord): Long = maxOf(g.scorecardUpdatedAt, g.id)

    // ── Game field-merge ───────────────────────────────────────────────────
    /**
     * Merge two copies of the same round: keep the more-evolved scorecard verbatim and
     * union the social layer. A pure total-order winner pick keeps this commutative and
     * associative (folding any number of copies yields the global max + the union of socials).
     */
    private fun mergeGame(a: GameRecord, b: GameRecord): GameRecord {
        val winner = if (scorecardCompare(a, b) >= 0) a else b
        return winner.copy(social = mergeSocial(a.social, b.social))
    }

    /**
     * Total order on scorecard "recency": editSeq (count of edits → intent), then wall-clock,
     * then stable tiebreaks (origin id, then an immutable content signature). The final
     * tiebreak is a content signature — never sum-of-scores, which is order-unstable and
     * perversely favours the worse card.
     */
    private fun scorecardCompare(a: GameRecord, b: GameRecord): Int {
        if (a.editSeq != b.editSeq) return a.editSeq.compareTo(b.editSeq)
        if (a.scorecardUpdatedAt != b.scorecardUpdatedAt) return a.scorecardUpdatedAt.compareTo(b.scorecardUpdatedAt)
        val ao = a.originDeviceId ?: "legacy"; val bo = b.originDeviceId ?: "legacy"
        if (ao != bo) return ao.compareTo(bo)
        return playersSignature(a).compareTo(playersSignature(b))
    }

    private fun playersSignature(g: GameRecord): String =
        g.players.joinToString("|") { "${it.name}#${it.scores.joinToString(",")}#${it.total}#${it.relPar}" }

    private fun mergeSocial(a: GameSocialData?, b: GameSocialData?): GameSocialData? {
        if (a == null && b == null) return null
        val av = a ?: GameSocialData(); val bv = b ?: GameSocialData()
        // MVP votes: multiset-max union — idempotent under replay; a vote on either phone
        // survives. Best-effort (no voter id), so two identical votes for one player cast on
        // different phones may collapse to one.
        val votes = multisetMax(av.mvpVotes, bv.mvpVotes)
        // Predictions: union by predictor (pre-round & immutable; deterministic on conflict).
        val preds = LinkedHashMap<String, PodiumPick>()
        (av.predictions.keys + bv.predictions.keys).sorted().forEach { k ->
            val x = av.predictions[k]; val y = bv.predictions[k]
            preds[k] = when {
                x == null -> y!!
                y == null -> x
                pickStr(x) >= pickStr(y) -> x
                else -> y
            }
        }
        return GameSocialData(predictions = preds, mvpVotes = votes)
    }

    private fun pickStr(p: PodiumPick) = "${p.winner}>${p.loser}"

    private fun multisetMax(a: List<String>, b: List<String>): List<String> {
        val ca = a.groupingBy { it }.eachCount()
        val cb = b.groupingBy { it }.eachCount()
        val out = ArrayList<String>()
        (ca.keys + cb.keys).sorted().forEach { k ->
            repeat(maxOf(ca[k] ?: 0, cb[k] ?: 0)) { out.add(k) }
        }
        return out
    }

    // ── Course pick ────────────────────────────────────────────────────────
    private fun pickCourse(a: CourseData, b: CourseData): CourseData {
        if (a.updatedAt != b.updatedAt) return if (a.updatedAt > b.updatedAt) a else b
        return if (courseSignature(a) >= courseSignature(b)) a else b
    }

    private fun courseSignature(c: CourseData): String =
        "${c.name}|" + c.holes.joinToString(",") { "${it.number}:${it.par}:${it.distance}:${it.difficulty}" }

    // ── Small helpers ──────────────────────────────────────────────────────
    /**
     * Keep the latest tombstone per key; break deletedAt ties deterministically by id.
     * [TrashedItem.purged] is OR-ed across every copy rather than carried by the recency
     * winner, so "delete forever" on one phone hides the row on all of them no matter which
     * copy wins — and the fold stays commutative, associative and idempotent.
     */
    private fun keepLatest(map: HashMap<String, TrashedItem>, key: String, t: TrashedItem) {
        val cur = map[key]
        if (cur == null) { map[key] = t; return }
        val winner = if (t.deletedAt > cur.deletedAt ||
            (t.deletedAt == cur.deletedAt && t.id > cur.id)
        ) t else cur
        val purged = cur.purged || t.purged
        map[key] = if (winner.purged == purged) winner else winner.copy(purged = purged)
    }

    private fun maxMergeLong(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> {
        val out = HashMap<String, Long>(a)
        for ((k, v) in b) out[k] = maxOf(out[k] ?: Long.MIN_VALUE, v)
        return out
    }
}
