package com.discgolf.ljubljana.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.discgolf.ljubljana.R
import com.discgolf.ljubljana.data.ChallengerMode
import com.discgolf.ljubljana.data.S
import java.util.concurrent.ConcurrentHashMap

/**
 * The app's one icon set: Material Symbols Rounded, weight 500, 24dp, shipped as vector drawables
 * (res/drawable/ic_sym_*.xml, Apache-2.0, see licenses/material-symbols.txt). It replaces the
 * material-icons-extended artifact, which is frozen at the 2022 glyphs and was the biggest thing
 * in the APK. Names say what an icon means in this app, so swapping a glyph is a one-line change.
 *
 * Directional glyphs (back, forward, chevrons, undo, swipe, trend, flag, copy) carry
 * android:autoMirrored and flip in RTL; play and pause never mirror. Getters are @Composable
 * because they read resources; each drawable is parsed once per process ([glyph]).
 */
object AppIcons {
    // ── Navigation ───────────────────────────────────────────────────────
    val Back: ImageVector @Composable get() = glyph(R.drawable.ic_sym_arrow_back)
    val Forward: ImageVector @Composable get() = glyph(R.drawable.ic_sym_arrow_forward)
    val ChevronRight: ImageVector @Composable get() = glyph(R.drawable.ic_sym_chevron_right)
    val ChevronLeft: ImageVector @Composable get() = glyph(R.drawable.ic_sym_chevron_left)
    val ExpandMore: ImageVector @Composable get() = glyph(R.drawable.ic_sym_expand_more)
    val ExpandLess: ImageVector @Composable get() = glyph(R.drawable.ic_sym_expand_less)
    val DropDown: ImageVector @Composable get() = glyph(R.drawable.ic_sym_arrow_drop_down)
    val Close: ImageVector @Composable get() = glyph(R.drawable.ic_sym_close)
    val Home: ImageVector @Composable get() = glyph(R.drawable.ic_sym_home)
    /** Selected tab: the filled form, so the active tab changes shape and not only colour. */
    val HomeFilled: ImageVector @Composable get() = glyph(R.drawable.ic_sym_home_fill)
    /** Sliders, as on the signed-off Home header (not the gear). */
    val Settings: ImageVector @Composable get() = glyph(R.drawable.ic_sym_tune)

    // ── Actions ──────────────────────────────────────────────────────────
    val Add: ImageVector @Composable get() = glyph(R.drawable.ic_sym_add)
    val Remove: ImageVector @Composable get() = glyph(R.drawable.ic_sym_remove)
    val Check: ImageVector @Composable get() = glyph(R.drawable.ic_sym_check)
    val Edit: ImageVector @Composable get() = glyph(R.drawable.ic_sym_edit)
    val Delete: ImageVector @Composable get() = glyph(R.drawable.ic_sym_delete)
    val DeleteForever: ImageVector @Composable get() = glyph(R.drawable.ic_sym_delete_forever)
    val EmptyTrash: ImageVector @Composable get() = glyph(R.drawable.ic_sym_delete_sweep)
    val Restore: ImageVector @Composable get() = glyph(R.drawable.ic_sym_restore_from_trash)
    val Undo: ImageVector @Composable get() = glyph(R.drawable.ic_sym_undo)
    val Share: ImageVector @Composable get() = glyph(R.drawable.ic_sym_share)
    /** A file leaving the phone (backup export). */
    val Export: ImageVector @Composable get() = glyph(R.drawable.ic_sym_ios_share)
    /** A file coming in (backup import). */
    val Import: ImageVector @Composable get() = glyph(R.drawable.ic_sym_download)
    val Save: ImageVector @Composable get() = glyph(R.drawable.ic_sym_save)
    val Copy: ImageVector @Composable get() = glyph(R.drawable.ic_sym_content_copy)
    val Paste: ImageVector @Composable get() = glyph(R.drawable.ic_sym_content_paste)
    val Link: ImageVector @Composable get() = glyph(R.drawable.ic_sym_link)
    val Unlink: ImageVector @Composable get() = glyph(R.drawable.ic_sym_link_off)
    val Sync: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sync)
    /** Reroll the challenger / rematch. */
    val Reroll: ImageVector @Composable get() = glyph(R.drawable.ic_sym_refresh)
    val Shuffle: ImageVector @Composable get() = glyph(R.drawable.ic_sym_shuffle)
    val Play: ImageVector @Composable get() = glyph(R.drawable.ic_sym_play_arrow)
    val Pause: ImageVector @Composable get() = glyph(R.drawable.ic_sym_pause)

    // ── The game ─────────────────────────────────────────────────────────
    /** Ring and centre, the disc seen from above: the Play tab and "Start round". */
    val Disc: ImageVector @Composable get() = glyph(R.drawable.ic_sym_adjust)
    val DiscFilled: ImageVector @Composable get() = glyph(R.drawable.ic_sym_adjust_fill)
    /** A played round (history, trash rows). */
    val Round: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sports_golf)
    val Course: ImageVector @Composable get() = glyph(R.drawable.ic_sym_map)
    /** Flag in the hole: a full round of the course. */
    val Hole: ImageVector @Composable get() = glyph(R.drawable.ic_sym_golf_course)
    val Par: ImageVector @Composable get() = glyph(R.drawable.ic_sym_flag)
    val Distance: ImageVector @Composable get() = glyph(R.drawable.ic_sym_straighten)
    val Scorecard: ImageVector @Composable get() = glyph(R.drawable.ic_sym_table)
    val FirstHalf: ImageVector @Composable get() = glyph(R.drawable.ic_sym_looks_one)
    val SecondHalf: ImageVector @Composable get() = glyph(R.drawable.ic_sym_looks_two)
    /** Back nine first: the two halves swapped. */
    val Reverse: ImageVector @Composable get() = glyph(R.drawable.ic_sym_swap_vert)
    /** Birdie rate on the hole-strategy tiles. */
    val Birdie: ImageVector @Composable get() = glyph(R.drawable.ic_sym_raven)
    /** Challenger mode (a random rule for the round). */
    val Dice: ImageVector @Composable get() = glyph(R.drawable.ic_sym_casino)
    val Joker: ImageVector @Composable get() = glyph(R.drawable.ic_sym_playing_cards)
    /** Pairs formats (best/worst disc). */
    val Pairs: ImageVector @Composable get() = glyph(R.drawable.ic_sym_handshake)
    /** Challenger rules that have no other icon (the modes' emoji are gone). */
    val OffHand: ImageVector @Composable get() = glyph(R.drawable.ic_sym_back_hand)
    val ThumbUp: ImageVector @Composable get() = glyph(R.drawable.ic_sym_thumb_up)
    val WorstDisc: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sentiment_very_dissatisfied)
    val Alternate: ImageVector @Composable get() = glyph(R.drawable.ic_sym_swap_horiz)
    val UpsideDown: ImageVector @Composable get() = glyph(R.drawable.ic_sym_flip)
    val Hype: ImageVector @Composable get() = glyph(R.drawable.ic_sym_campaign)
    val Blind: ImageVector @Composable get() = glyph(R.drawable.ic_sym_visibility_off)
    val Baseball: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sports_baseball)
    val Flamingo: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sports_gymnastics)
    val Spin: ImageVector @Composable get() = glyph(R.drawable.ic_sym_360)
    /** Aim / goal: season goal, normal game, record pace, attack holes. */
    val Target: ImageVector @Composable get() = glyph(R.drawable.ic_sym_target)
    /** Sun theme (glare mode) toggle. */
    val Sun: ImageVector @Composable get() = glyph(R.drawable.ic_sym_light_mode)

    // ── Stats & people ───────────────────────────────────────────────────
    val Stats: ImageVector @Composable get() = glyph(R.drawable.ic_sym_bar_chart)
    val Insights: ImageVector @Composable get() = glyph(R.drawable.ic_sym_query_stats)
    /** Hollow podium bars: the Stats tab (the table is its first view). */
    val Standings: ImageVector @Composable get() = glyph(R.drawable.ic_sym_leaderboard)
    /** Solid bars: the selected Stats tab, so it changes shape and not only colour. */
    val StandingsFilled: ImageVector @Composable get() = glyph(R.drawable.ic_sym_leaderboard_fill)
    val TrendUp: ImageVector @Composable get() = glyph(R.drawable.ic_sym_trending_up)
    val TrendDown: ImageVector @Composable get() = glyph(R.drawable.ic_sym_trending_down)
    val TrendFlat: ImageVector @Composable get() = glyph(R.drawable.ic_sym_trending_flat)
    val Crew: ImageVector @Composable get() = glyph(R.drawable.ic_sym_group)
    val CrewFilled: ImageVector @Composable get() = glyph(R.drawable.ic_sym_group_fill)
    val Person: ImageVector @Composable get() = glyph(R.drawable.ic_sym_person)
    val PersonAdd: ImageVector @Composable get() = glyph(R.drawable.ic_sym_person_add)
    /** Coach / scouting report. */
    val Scouting: ImageVector @Composable get() = glyph(R.drawable.ic_sym_psychology)
    /** Podium predictions and the Oracle standings. */
    val Prediction: ImageVector @Composable get() = glyph(R.drawable.ic_sym_online_prediction)
    /** The "who comes last" pick. */
    val ThumbDown: ImageVector @Composable get() = glyph(R.drawable.ic_sym_thumb_down)
    val Handicap: ImageVector @Composable get() = glyph(R.drawable.ic_sym_balance)
    /** The rival who beats you most. */
    val Nemesis: ImageVector @Composable get() = glyph(R.drawable.ic_sym_skull)
    /** The rival you beat most (the smug grin). */
    val Victim: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sentiment_satisfied)

    // ── Rewards & sticker currencies ─────────────────────────────────────
    val Trophy: ImageVector @Composable get() = glyph(R.drawable.ic_sym_trophy)
    val Crown: ImageVector @Composable get() = glyph(R.drawable.ic_sym_crown)
    /** Rivalry title belts: a crown, as on the signed-off belt sticker. */
    val Belt: ImageVector @Composable get() = glyph(R.drawable.ic_sym_crown)
    /** Streaks. */
    val Flame: ImageVector @Composable get() = glyph(R.drawable.ic_sym_local_fire_department)
    val Beer: ImageVector @Composable get() = glyph(R.drawable.ic_sym_sports_bar)
    val Star: ImageVector @Composable get() = glyph(R.drawable.ic_sym_star)
    /** Season recap / wrapped. */
    val Sparkle: ImageVector @Composable get() = glyph(R.drawable.ic_sym_auto_awesome)
    val Celebrate: ImageVector @Composable get() = glyph(R.drawable.ic_sym_celebration)
    val Calendar: ImageVector @Composable get() = glyph(R.drawable.ic_sym_calendar_month)
    val Lock: ImageVector @Composable get() = glyph(R.drawable.ic_sym_lock)

    // ── System ───────────────────────────────────────────────────────────
    val Error: ImageVector @Composable get() = glyph(R.drawable.ic_sym_error)
    val Bell: ImageVector @Composable get() = glyph(R.drawable.ic_sym_notifications)
    val Language: ImageVector @Composable get() = glyph(R.drawable.ic_sym_language)
    /** Strobe mode. */
    val Bolt: ImageVector @Composable get() = glyph(R.drawable.ic_sym_bolt)
    val Swipe: ImageVector @Composable get() = glyph(R.drawable.ic_sym_swipe_left)
}

/**
 * Parsed glyphs, one per drawable for the whole process. The composable vectorResource only
 * remembers per call site, so every list row would parse its XML again; these glyphs don't
 * depend on the theme or configuration (white paths tinted by Icon, mirroring applied at draw
 * time), so one copy serves every screen.
 */
private val glyphs = ConcurrentHashMap<Int, ImageVector>()

@Composable
private fun glyph(@DrawableRes id: Int): ImageVector {
    val res = LocalResources.current
    return glyphs.getOrPut(id) { ImageVector.vectorResource(theme = null, res = res, resId = id) }
}

/**
 * An icon in front of a short label: the replacement for the old emoji-prefixed strings
 * ("[target] Season goal"). When the label already says what the icon shows, the icon stays out of
 * TalkBack; when the label is only a number ("3", "45%"), pass [iconDescription] so the meaning is
 * spoken and never carried by the glyph alone.
 */
@Composable
fun IconLabel(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    iconSize: Dp = 18.dp,
    iconTint: Color = Color.Unspecified,
    gap: Dp = 6.dp,
    maxLines: Int = Int.MAX_VALUE,
    iconDescription: String? = null,
) {
    // With a spoken icon the pair is one TalkBack stop ("Win streak, 3"), not two.
    val merged = if (iconDescription != null) modifier.semantics(mergeDescendants = true) {} else modifier
    Row(merged, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
        val tint = when {
            iconTint != Color.Unspecified -> iconTint
            color != Color.Unspecified -> color
            else -> style.color.takeOrElse { LocalContentColor.current }
        }
        Icon(icon, iconDescription, Modifier.size(iconSize), tint = tint)
        Text(text, Modifier.weight(1f, fill = false), style = style, color = color, fontWeight = fontWeight,
            maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Podium marker that replaced the gold/silver/bronze medal emoji: a medal-coloured disc with the
 * place on it, so the rank reads from the digit and never from the colour alone. The medal tones
 * are light in every theme, so the digit is always dark ink. Past third place it is just the
 * number. TalkBack says the place ("1st place" / "1. mesto").
 *
 * The digit is sized from the disc in dp, not scaled with the font: the disc can't grow with
 * the text without turning into an oval, and the place is also spoken.
 */
@Composable
fun PlaceMedal(place: Int, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val accents = DgTheme.accents
    val fill = when (place) {
        1 -> accents.medalGold
        2 -> accents.medalSilver
        3 -> accents.medalBronze
        else -> null
    }
    val density = LocalDensity.current
    val digit = with(density) { (size * 0.5f).toSp() }
    val digitStyle = NumberStyles.inline.copy(fontSize = digit, lineHeight = digit, fontWeight = FontWeight.Bold)
    val description = S.place(place)
    Box(
        modifier
            .size(size)
            .then(if (fill != null) Modifier.clip(CircleShape).background(fill) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (fill != null) Text("$place", style = digitStyle, color = accents.ink, maxLines = 1, softWrap = false)
        else Text("$place.", style = digitStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
    }
}

/** The icon for a challenger rule, in place of the mode's emoji. */
val ChallengerMode.icon: ImageVector
    @Composable get() = when (this) {
        ChallengerMode.NORMAL -> AppIcons.Target
        ChallengerMode.PUTTERS_ONLY -> AppIcons.Disc
        ChallengerMode.OFF_HAND -> AppIcons.OffHand
        ChallengerMode.BEST_DISC -> AppIcons.ThumbUp
        ChallengerMode.WORST_DISC -> AppIcons.WorstDisc
        ChallengerMode.ALTERNATING -> AppIcons.Alternate
        ChallengerMode.ONE_DISC -> AppIcons.FirstHalf
        ChallengerMode.DOUBLES_OR_NOTHING -> AppIcons.Dice
        ChallengerMode.JOKER_HOLES -> AppIcons.Joker
        ChallengerMode.REVERSE_NINE -> AppIcons.Reverse
        ChallengerMode.UPSIDE_DOWN -> AppIcons.UpsideDown
        ChallengerMode.HYPE_MAN -> AppIcons.Hype
        ChallengerMode.BLIND_LEAD -> AppIcons.Blind
        ChallengerMode.BASEBALL_START -> AppIcons.Baseball
        ChallengerMode.FLAMINGO -> AppIcons.Flamingo
        ChallengerMode.THREE_SIXTY -> AppIcons.Spin
    }
