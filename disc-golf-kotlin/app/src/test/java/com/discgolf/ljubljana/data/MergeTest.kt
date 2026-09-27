package com.discgolf.ljubljana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [Merge] — the heart of multi-device sync. Covers the algebraic laws that make
 * convergence work (commutativity / idempotence / associativity) plus every concrete
 * data-loss trap surfaced in the design's adversarial review.
 *
 * Timestamps are kept small and NOW is small so the tombstone GC horizon (Merge.TOMBSTONE_TTL_MS, one year) doesn't kick in
 * except in the dedicated GC test.
 */
class MergeTest {

    private val NOW = 1_000_000L

    // ── builders ────────────────────────────────────────────────────────────
    private fun pr(name: String, total: Int) =
        PlayerGameResult(name = name, scores = listOf(total), total = total, relPar = total - 3)

    private fun game(
        id: Long,
        origin: String? = "A",
        scUpd: Long = id,
        editSeq: Long = 0,
        players: List<PlayerGameResult> = listOf(pr("Ann", 3)),
        social: GameSocialData? = null,
        courseId: String = "c1"
    ) = GameRecord(
        id = id, date = "1 Jan 2026", courseId = courseId, courseName = "C",
        players = players, social = social,
        scorecardUpdatedAt = scUpd, editSeq = editSeq, originDeviceId = origin
    )

    private fun gameTomb(g: GameRecord, deletedAt: Long) = TrashedItem(
        id = "t-${g.originDeviceId}-${g.id}-$deletedAt", type = "game", label = "g",
        deletedAt = deletedAt, gameRecord = g, entityUpdatedAt = g.scorecardUpdatedAt
    )

    private fun playerTomb(name: String, deletedAt: Long) = TrashedItem(
        id = "tp-$name-$deletedAt", type = "player", label = name, deletedAt = deletedAt, playerName = name
    )

    private fun bd(
        courses: List<CourseData> = emptyList(),
        players: List<String> = emptyList(),
        history: List<GameRecord> = emptyList(),
        trash: List<TrashedItem> = emptyList(),
        playerAddedAt: Map<String, Long> = emptyMap(),
        lang: String = "EN"
    ) = BackupData(
        courses = courses, players = players, history = history, trash = trash,
        playerAddedAt = playerAddedAt, lang = lang
    )

    /** The shared collections we assert on (ignoring device-local scalar fields). */
    private fun core(b: BackupData) = listOf(b.courses, b.players, b.history, b.trash, b.playerAddedAt)

    // ── algebraic laws ───────────────────────────────────────────────────────
    private fun richA() = bd(
        courses = listOf(CourseData(id = "c2", name = "Maribor", holes = DEFAULT_COURSE.holes, updatedAt = 500)),
        players = listOf("Ann", "Bob"),
        history = listOf(game(100, "A"), game(200, "A", scUpd = 250, editSeq = 1)),
        trash = listOf(gameTomb(game(300, "A"), deletedAt = 400)),
        playerAddedAt = mapOf("Ann" to 10, "Bob" to 20)
    )

    private fun richB() = bd(
        courses = listOf(CourseData(id = "c2", name = "Maribor Updated", holes = DEFAULT_COURSE.holes, updatedAt = 600)),
        players = listOf("Cy", "Ann"),
        history = listOf(game(100, "B"), game(200, "A", scUpd = 200, social = GameSocialData(mvpVotes = listOf("Ann")))),
        trash = listOf(playerTomb("Bob", deletedAt = 5)),
        playerAddedAt = mapOf("Cy" to 30)
    )

    private fun richC() = bd(
        players = listOf("Dee"),
        history = listOf(game(400, "C"), game(200, "A", scUpd = 300, editSeq = 2)),
        playerAddedAt = mapOf("Dee" to 40)
    )

    @Test fun commutative() {
        assertEquals(core(Merge.merge(richA(), richB(), NOW)), core(Merge.merge(richB(), richA(), NOW)))
    }

    @Test fun idempotentOnOutput() {
        val m = Merge.merge(richA(), richB(), NOW)
        assertEquals(core(m), core(Merge.merge(m, m, NOW)))
    }

    @Test fun associative() {
        val left = Merge.merge(Merge.merge(richA(), richB(), NOW), richC(), NOW)
        val right = Merge.merge(richA(), Merge.merge(richB(), richC(), NOW), NOW)
        assertEquals(core(left), core(right))
    }

    @Test fun deviceLocalSettingsPassThroughFromLocal() {
        val a = bd(lang = "SI"); val b = bd(lang = "EN")
        assertEquals("SI", Merge.merge(a, b, NOW).lang)
        assertEquals("EN", Merge.merge(b, a, NOW).lang)
    }

    // ── concrete scenarios from the adversarial review ───────────────────────
    @Test fun sameMillisDifferentDevices_bothKept() {
        val m = Merge.merge(bd(history = listOf(game(100, "A"))), bd(history = listOf(game(100, "B"))), NOW)
        assertEquals(2, m.history.size)
    }

    @Test fun legacySameId_doesNotDuplicate() {
        val legacy = game(100, origin = null)
        val m = Merge.merge(bd(history = listOf(legacy)), bd(history = listOf(legacy.copy())), NOW)
        assertEquals(1, m.history.size)
    }

    @Test fun mvpVoteDoesNotRevertScoreEdit() {
        // Same round (A:100). One device corrects a score (editSeq bumps); the other only adds a vote.
        val edited = game(100, "A", scUpd = 200, editSeq = 1, players = listOf(pr("Ann", 5)))
        val voted = game(100, "A", scUpd = 100, editSeq = 0, players = listOf(pr("Ann", 3)),
            social = GameSocialData(mvpVotes = listOf("Ann")))
        val m = Merge.merge(bd(history = listOf(edited)), bd(history = listOf(voted)), NOW)
        assertEquals(1, m.history.size)
        val g = m.history.first()
        assertEquals(5, g.players.first().total)                  // the edit survived
        assertEquals(listOf("Ann"), g.social?.mvpVotes)           // and the vote survived
    }

    @Test fun deletePropagatesAcrossDevices() {
        val g = game(100, "A")
        val m = Merge.merge(bd(history = listOf(g)), bd(trash = listOf(gameTomb(g, deletedAt = 200))), NOW)
        assertTrue(m.history.isEmpty())
        assertEquals(1, m.trash.size)
    }

    @Test fun editAfterDeleteResurrects() {
        val g = game(100, "A")
        val edited = g.copy(scorecardUpdatedAt = 300, editSeq = 1, players = listOf(pr("Ann", 4)))
        val m = Merge.merge(bd(history = listOf(edited)), bd(trash = listOf(gameTomb(g, deletedAt = 150))), NOW)
        assertEquals(1, m.history.size)                            // survived (edit newer than delete)
        assertTrue(m.trash.isEmpty())
    }

    @Test fun restoreThenNewerDeleteStaysDeleted() {
        val g = game(100, "A")
        val restored = g.copy(scorecardUpdatedAt = 300)            // a restore bumps the alive ts to 300
        val m = Merge.merge(bd(history = listOf(restored)), bd(trash = listOf(gameTomb(g, deletedAt = 400))), NOW)
        assertTrue(m.history.isEmpty())                            // delete at 400 beats restore at 300
        assertEquals(1, m.trash.size)
    }

    @Test fun playerDeletePropagates_thenReAddWins() {
        // Bob deleted on B (deletedAt 200), still in A's roster but added long ago (50).
        val afterDelete = Merge.merge(
            bd(players = listOf("Bob"), playerAddedAt = mapOf("Bob" to 50)),
            bd(trash = listOf(playerTomb("Bob", 200))), NOW
        )
        assertFalse(afterDelete.players.contains("Bob"))
        assertEquals(1, afterDelete.trash.size)

        // Now Bob is re-added on A (addedAt 300) — beats the older deletion.
        val afterReAdd = Merge.merge(
            bd(players = listOf("Bob"), playerAddedAt = mapOf("Bob" to 300)),
            bd(trash = listOf(playerTomb("Bob", 200))), NOW
        )
        assertTrue(afterReAdd.players.contains("Bob"))
        assertTrue(afterReAdd.trash.isEmpty())                     // tombstone cleared (entity alive)
    }

    @Test fun tombstonesGarbageCollectedAfterHorizon() {
        val now = 5_000_000_000_000L                               // far future
        val old = gameTomb(game(100, "A"), deletedAt = now - Merge.TOMBSTONE_TTL_MS - 1)
        val m = Merge.merge(bd(trash = listOf(old)), bd(), now)
        assertTrue(m.trash.isEmpty())                              // GC'd
        assertTrue(m.history.isEmpty())                            // and no live copy to resurrect
    }

    @Test fun defaultCourseAlwaysPresentExactlyOnce() {
        val m = Merge.merge(bd(courses = listOf(DEFAULT_COURSE)), bd(courses = listOf(DEFAULT_COURSE)), NOW)
        assertEquals(1, m.courses.count { it.id == DEFAULT_COURSE.id })
        // Even when neither side carried it.
        val m2 = Merge.merge(bd(), bd(), NOW)
        assertEquals(1, m2.courses.count { it.id == DEFAULT_COURSE.id })
    }

    @Test fun courseEditLastWriterWins() {
        val older = CourseData(id = "c2", name = "Old", holes = DEFAULT_COURSE.holes, updatedAt = 100)
        val newer = CourseData(id = "c2", name = "New", holes = DEFAULT_COURSE.holes, updatedAt = 200)
        val m = Merge.merge(bd(courses = listOf(older)), bd(courses = listOf(newer)), NOW)
        assertEquals("New", m.courses.first { it.id == "c2" }.name)
    }
}
