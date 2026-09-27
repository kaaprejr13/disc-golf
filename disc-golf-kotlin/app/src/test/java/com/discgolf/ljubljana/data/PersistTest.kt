package com.discgolf.ljubljana.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parsing, null-safety and shared-blob rules for stored and synced JSON (v1.2 hardening). */
class PersistTest {
    private val gson = Gson()
    private val historyType = object : TypeToken<List<GameRecord>>() {}.type

    @Test fun everyPersistedClassHasANoArgConstructor() {
        // Without one Gson builds the object through Unsafe and skips every Kotlin default.
        listOf(
            HoleData::class, CourseData::class, PlayerRating::class, PlayerGameResult::class,
            GameRecord::class, PodiumPick::class, GameSocialData::class, TrashedItem::class,
            ActiveGame::class, SeasonGoal::class, BackupData::class
        ).forEach { k -> k.java.getDeclaredConstructor() }
    }

    @Test fun parseReportsMissingOkAndCorruptSeparately() {
        assertEquals(Parsed.Missing, parseStored<List<GameRecord>>(gson, null, historyType) { it })
        assertEquals(Parsed.Missing, parseStored<List<GameRecord>>(gson, "null", historyType) { it })
        assertTrue(parseStored<List<GameRecord>>(gson, "[]", historyType) { it } is Parsed.Ok)
        val bad = parseStored<List<GameRecord>>(gson, "[{\"id\": ", historyType) { it }
        assertTrue(bad is Parsed.Corrupt)
        assertEquals("[{\"id\": ", (bad as Parsed.Corrupt).raw)
    }

    @Test fun oldActiveGameWithoutPredictionsKeepsItsDefaults() {
        // Written by a build before predictions existed: the key is simply absent.
        val json = """{"activeCourse":{"id":"ljubljana-default","name":"L","holes":[{"number":1,"par":3,"distance":64,"difficulty":2}]},
            "players":["A"],"throwOrder":["A"],"scores":{"A":[]},"holeScores":{"A":3},"currentHole":1,
            "playingHoles":[{"number":1,"par":3,"distance":64,"difficulty":2}]}"""
        val g = gson.fromJson(json, ActiveGame::class.java).normalized()
        assertEquals(emptyMap<String, PodiumPick>(), g.predictions)
        assertEquals(emptyList<Int>(), g.jokerHoles)
        g.copy(predictions = g.predictions) // must not throw (it did with a null field)
    }

    @Test fun explicitNullsAreNormalizedAway() {
        val json = """[{"id":5,"date":null,"courseId":"c","courseName":null,
            "players":[null,{"name":"A","scores":[3,null,4],"total":7,"relPar":1,"rating":null}],
            "social":{"predictions":{"A":null},"mvpVotes":[null,"A"]}}]"""
        val r = parseStored<List<GameRecord>>(gson, json, historyType) { l -> l.map { it.normalized() } }
        val g = (r as Parsed.Ok).value.single()
        assertEquals("", g.date)
        assertEquals(listOf("A"), g.players.map { it.name })
        assertEquals(listOf(3, 4), g.players.single().scores)
        assertEquals(PlayerRating(), g.players.single().rating)
        assertEquals(emptyMap<String, PodiumPick>(), g.social!!.predictions)
        assertEquals(listOf("A"), g.social!!.mvpVotes)
    }

    @Test fun legacyTombstoneParsesTheSameEveryTime() {
        // A tombstone from before `purged`/`entityUpdatedAt` existed. Constructor defaults must be
        // constants, or two parses would differ and the merge would never settle.
        val json = """{"schema":6,"history":[],"trash":[{"id":"t1","type":"player","label":"Bo","deletedAt":100,"playerName":"Bo"}]}"""
        val a = gson.fromJson(json, BackupData::class.java).normalized()
        val b = gson.fromJson(json, BackupData::class.java).normalized()
        assertEquals(a, b)
        assertEquals(0L, a.trash.single().entityUpdatedAt)
        assertFalse(a.trash.single().purged)
        assertEquals(a.trash, Merge.merge(a, b, 1_000L).trash)
    }

    @Test fun pushedBlobCarriesNoDeviceLocalSettings() {
        val local = BackupData(
            appVersion = "1.2", lang = "SI", handicapEnabled = true, strobeMode = true,
            themePref = ThemePref.DARK.name, primaryPlayer = "Aleks", remindersEnabled = true,
            seasonGoals = mapOf("Aleks" to SeasonGoal(20)), exportedAt = "2026-09-27T10:00:00",
            players = listOf("Aleks")
        )
        val shared = local.sharedOnly()
        val json = gson.toJson(shared)
        assertFalse(json.contains("Aleks\",\"remindersEnabled"))
        assertNull(shared.primaryPlayer)
        assertEquals(emptyMap<String, SeasonGoal>(), shared.seasonGoals)
        assertEquals(ThemePref.SYSTEM.name, shared.themePref)
        assertEquals("", shared.exportedAt)
        assertEquals("1.2", shared.appVersion)          // the server gates on it
        assertEquals(listOf("Aleks"), shared.players)   // shared data survives
        assertTrue(shared.sameSharedData(local))
    }
}
