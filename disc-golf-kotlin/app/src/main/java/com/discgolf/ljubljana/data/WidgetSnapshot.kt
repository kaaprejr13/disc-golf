package com.discgolf.ljubljana.data

import androidx.annotation.Keep
import com.discgolf.ljubljana.data.stats.SeasonTable
import com.discgolf.ljubljana.data.stats.SeasonStrings

// What the home-screen widgets show (canvas: Widget). The app writes this small snapshot to
// this phone's prefs whenever it changes (a hole saved, a round finished, a sync); the widgets
// only read it, so they never build a repository or run the stats engine themselves.

/** The round paused or in progress, for the Resume widget. */
@Keep
data class WidgetRound(
    val course: String = "",
    val hole: Int = 1,
    val position: Int = 1,
    val total: Int = 18,
    val par: Int = 3,
    val meters: Int = 0,
    val intel: String? = null,
)

/** One line of the Top 3 widget. */
@Keep
data class WidgetTopRow(val rank: Int = 0, val name: String = "", val points: String = "", val move: Int? = null)

@Keep
data class WidgetSnapshot(
    val season: Int = 0,
    val player: String? = null,
    val rank: Int? = null,
    val points: String? = null,
    val dgr: Float? = null,
    val form: Float? = null,
    val round: WidgetRound? = null,
    val top: List<WidgetTopRow> = emptyList(),
    val lang: String = "EN",
)

/**
 * The snapshot for [player] from this season's [table], the round on this phone ([active], null
 * when none is open) and its hole intel line. Pure; the ViewModel supplies the pieces.
 */
fun widgetSnapshot(
    table: SeasonTable,
    player: String?,
    form: Float?,
    active: ActiveGame?,
    intel: String?,
    lang: Lang,
): WidgetSnapshot {
    val me = table.rows.find { it.name == player }
    val round = active?.takeIf { it.playingHoles.isNotEmpty() }?.let { g ->
        val pos = g.currentHole.coerceIn(1, g.playingHoles.size)
        val h = g.playingHoles[pos - 1]
        WidgetRound(g.activeCourse.name, h.number, pos, g.playingHoles.size, h.par, h.distance, intel)
    }
    return WidgetSnapshot(
        season = table.season.year,
        player = player,
        rank = me?.rank,
        points = me?.let { SeasonStrings.pointsValue(it.halfPoints) },
        dgr = me?.avgDgr?.takeIf { !it.isNaN() },
        form = form,
        round = round,
        top = table.rows.take(3).map { WidgetTopRow(it.rank, it.name, SeasonStrings.pointsValue(it.halfPoints), it.movement) },
        lang = lang.name,
    )
}
