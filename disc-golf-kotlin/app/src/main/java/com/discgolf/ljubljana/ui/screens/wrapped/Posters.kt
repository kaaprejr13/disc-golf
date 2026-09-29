package com.discgolf.ljubljana.ui.screens.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.ShareFormat
import com.discgolf.ljubljana.ui.theme.BarlowCondensed
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles

// The Wrapped poster look (canvas: Wrapped-1/2/3, Share-Formats): black paper, white type, one
// pop colour per poster, Anton for the giant words. The same in every theme — a poster is
// shared, so it must not depend on the sender's settings.

internal object Poster {
    val ground = Color(0xFF000000)
    val ink = Color(0xFFFFFFFF)
    val soft = Color(0xFFE0E6E0)
    val dim = Color(0xFF9E9E9E)
    val track = Color(0xFF4D4D4D)
    val volt = Color(0xFFD4FF3A)
    val orange = Color(0xFFFF6116)
    val gold = Color(0xFFFFC800)
}

internal fun kicker(size: TextUnit = 14.sp) = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.2f, letterSpacing = 0.12.sp * 10)
internal fun condensed(size: TextUnit, weight: FontWeight = FontWeight.ExtraBold) = TextStyle(fontFamily = BarlowCondensed, fontWeight = weight, fontSize = size, lineHeight = size * 1.05f)
internal fun giant(size: TextUnit) = NumberStyles.poster.copy(fontSize = size, lineHeight = size * 0.98f)

/** What a round's share card shows. */
data class RoundPosterUi(
    val date: String,
    val course: String,
    val winner: String,
    val total: Int,
    val relPar: Int,
    val margin: Int?,
    val top: List<Triple<Int, String, Int>>,
    val award: Pair<String, String>?,
    val winnerDiffs: List<Int>,
)

/**
 * The match report as a poster, laid out for [format] (360 dp wide; 360, 450 or 640 tall): the
 * winner huge, the score in volt, the top three and the headline award. The story format adds
 * the winner's card.
 */
@Composable
fun RoundPoster(ui: RoundPosterUi, format: ShareFormat, modifier: Modifier = Modifier) {
    val tall = format == ShareFormat.STORY
    val square = format == ShareFormat.SQUARE
    val spoken = "${S.matchReportKicker(ui.date)}. ${ui.winner} ${ui.total} ${Fmt.relPar(ui.relPar)}" +
        (ui.margin?.let { ", ${S.winsByShort(it)}" } ?: "")
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Poster.ground)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = 24.dp, vertical = if (square) 18.dp else 26.dp),
        verticalArrangement = Arrangement.spacedBy(if (square) 6.dp else 12.dp),
    ) {
        Text(S.matchReportKicker(ui.date).uppercase(), style = kicker(12.sp), color = Poster.soft)
        val nameSize = when (format) { ShareFormat.SQUARE -> 44.sp; ShareFormat.PORTRAIT -> 50.sp; ShareFormat.STORY -> 84.sp }
        val scoreSize = when (format) { ShareFormat.SQUARE -> 52.sp; ShareFormat.PORTRAIT -> 58.sp; ShareFormat.STORY -> 96.sp }
        val rowSize = if (square) 16.sp else 20.sp
        Text(ui.winner.uppercase(), style = giant(nameSize), color = Poster.ink, maxLines = 1, overflow = TextOverflow.Clip)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(ui.total.toString(), style = giant(scoreSize), color = Poster.volt)
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(Fmt.relPar(ui.relPar), style = condensed(28.sp), color = Poster.ink)
                ui.margin?.let { Text(S.winsByShort(it).uppercase(), style = kicker(13.sp), color = Poster.soft) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(if (square) 2.dp else 4.dp)) {
            ui.top.forEach { (place, name, total) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(place.toString(), style = condensed(rowSize), color = Poster.dim, modifier = Modifier.width(24.dp))
                    Text(name.uppercase(), style = condensed(rowSize), color = Poster.ink, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(total.toString(), style = condensed(rowSize), color = Poster.ink)
                }
            }
        }
        if (tall && ui.winnerDiffs.isNotEmpty()) CardMarks(ui.winnerDiffs)
        Box(Modifier.weight(1f))
        ui.award?.let { (name, why) ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Poster.volt).padding(horizontal = 14.dp, vertical = if (square) 6.dp else 10.dp),
            ) {
                Text("${S.award.uppercase()} · ${name.uppercase()}", style = condensed(if (square) 18.sp else 22.sp), color = Color.Black, maxLines = 1)
                if (!square) Text(why, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = Color.Black)
            }
        }
        Text(ui.course, style = kicker(11.sp), color = Poster.dim)
    }
}

/** The card as marks: volt circle birdie, grey dot par, orange square bogey, white square double+. */
@Composable
internal fun CardMarks(diffs: List<Int>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        diffs.chunked(9).forEach { nine ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                nine.forEach { d ->
                    when {
                        d < 0 -> Box(Modifier.size(16.dp).clip(CircleShape).background(Poster.volt))
                        d == 0 -> Box(Modifier.size(16.dp).clip(CircleShape).background(Poster.track))
                        d == 1 -> Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Poster.orange))
                        else -> Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Poster.ink))
                    }
                }
            }
        }
    }
}
