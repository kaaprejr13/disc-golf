package com.discgolf.ljubljana.data

import com.discgolf.ljubljana.data.stats.Season
import com.discgolf.ljubljana.data.stats.seasonTable
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

/** What the widgets read. */
class WidgetSnapshotTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private fun day(d: Int) = GregorianCalendar(utc).apply { clear(); set(2026, 5, d, 12, 0) }.timeInMillis
    private val holes = listOf(3, 3, 3, 4).mapIndexed { i, p -> HoleData(i + 1, p, 60 + i, 3) }
    private fun card(n: String, s: List<Int>) = PlayerGameResult(n, s, s.sum(), s.sum() - 13, PlayerRating(overall = 1f))
    private val history = (1..4).map { d ->
        GameRecord(id = day(d), courseId = "lj", players = listOf(card("Aleks", listOf(3, 3, 3, 4)), card("Bodo", listOf(3, 4, 3, 4)), card("Ted", listOf(4, 4, 4, 4))), courseHoles = holes)
    }

    @Test fun seasonTopAndRoundAreFilled() {
        val table = seasonTable(history, Season(2026), now = day(10), zone = utc)
        val active = ActiveGame(activeCourse = CourseData("lj", "Ljubljana", holes), playingHoles = holes, currentHole = 4)
        val s = widgetSnapshot(table, "Aleks", 0.02f, active, "Group avg 5.2", Lang.SI)
        assertEquals(2026, s.season)
        assertEquals(1, s.rank)
        assertEquals("12", s.points)          // 3 pts × 4 rounds
        assertEquals(listOf("Aleks", "Bodo", "Ted"), s.top.map { it.name })
        assertEquals(WidgetRound("Ljubljana", 4, 4, 4, 4, 63, "Group avg 5.2"), s.round)
        assertEquals("SI", s.lang)
    }

    @Test fun noRoundNoPlayerStillHasTheTable() {
        val table = seasonTable(history, Season(2026), now = day(10), zone = utc)
        val s = widgetSnapshot(table, null, null, null, null, Lang.EN)
        assertNull(s.round); assertNull(s.rank)
        assertEquals(3, s.top.size)
    }

    @Test fun roundTripsThroughGson() {
        val s = WidgetSnapshot(2026, "Aleks", 1, "38", 1.14f, 0.02f, WidgetRound("Ljubljana", 9, 9, 18, 4, 148, null), listOf(WidgetTopRow(1, "Aleks", "38", 0)))
        assertEquals(s, Gson().fromJson(Gson().toJson(s), WidgetSnapshot::class.java))
    }
}
