package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.BarlowCondensed
import com.discgolf.ljubljana.ui.theme.BarlowSemiCondensed
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.ui.theme.LocalSunMode
import com.discgolf.ljubljana.ui.theme.Motion
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.ScoreColors
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.ui.theme.formatRelPar
import com.discgolf.ljubljana.ui.theme.shownDgr
import kotlin.math.abs
import kotlin.math.sign

// Score notation, the score stepper, the DGR pill and the broadcast ranked row, as signed off
// on the canvas (Hole-Light/Dark/Sun, Hole-FinishReview, Foundations). All stateless: screens
// own the numbers, these only draw them and say them.

// ── Logic (JVM-tested) ──────────────────────────────────────────────────────

/**
 * Golf scorecard notation for a score against par. The shape carries the meaning as well as
 * the colour, so it survives glare and colour-blindness: two rings for eagle or better, one
 * circle for birdie, nothing for par, a square for bogey, two squares for double or worse.
 */
enum class ScoreNotation(val rings: Int, val round: Boolean) {
    DOUBLE_CIRCLE(2, true),
    CIRCLE(1, true),
    NONE(0, false),
    SQUARE(1, false),
    DOUBLE_SQUARE(2, false);

    companion object {
        /** Same cut-offs as [ScoreColors.forDiff], so shape and colour never disagree. */
        fun forDiff(diff: Int): ScoreNotation = when {
            diff <= -2 -> DOUBLE_CIRCLE
            diff == -1 -> CIRCLE
            diff == 0 -> NONE
            diff == 1 -> SQUARE
            else -> DOUBLE_SQUARE
        }
    }
}

/** DGR bands (1.00 = a typical group round); same cut-offs as [ScoreColors.forRating]. */
enum class RatingBand {
    EXCEPTIONAL, GREAT, SOLID, BELOW, ROUGH;

    companion object {
        /**
         * Picked from the rating as shown ([shownDgr]): a 1.149 reads "1.15", so it is
         * Exceptional, not Great. NaN (not rated yet) falls through to [ROUGH]; callers show
         * it as unrated instead.
         */
        fun of(rating: Float): RatingBand {
            val shown = shownDgr(rating)
            return when {
                shown >= 1.15f -> EXCEPTIONAL
                shown >= 1.05f -> GREAT
                shown >= 0.95f -> SOLID
                shown >= 0.85f -> BELOW
                else -> ROUGH
            }
        }
    }
}

/** The fill of a band: the score hue it shares (Exceptional = eagle … Rough = double). */
fun ScoreColors.forBand(band: RatingBand): Color = when (band) {
    RatingBand.EXCEPTIONAL -> eagle
    RatingBand.GREAT -> birdie
    RatingBand.SOLID -> par
    RatingBand.BELOW -> bogey
    RatingBand.ROUGH -> double
}

// ── Look (shared by the score and stat components) ──────────────────────────

/** The three looks on the canvas. Kept private to this pack; B1's structure pack has its own. */
internal enum class StatLook { DAYLIGHT, NEON, SUN }

/**
 * Read from the active scheme rather than the system setting, so a theme forced in Settings or
 * a preview and these components always agree.
 */
@Composable
@ReadOnlyComposable
internal fun statLook(): StatLook = when {
    LocalSunMode.current -> StatLook.SUN
    MaterialTheme.colorScheme.surface.luminance() > 0.5f -> StatLook.DAYLIGHT
    else -> StatLook.NEON
}

/** Neon and Sun set labels in condensed caps, the canvas' scoreboard voice. */
internal val StatLook.caps: Boolean get() = this != StatLook.DAYLIGHT

/** Notation and sticker outlines: 2 dp, 2.5 dp in Sun so the shape survives glare. */
internal val StatLook.stroke: Dp get() = if (this == StatLook.SUN) 2.5.dp else 2.dp

/** Tile and table hairlines: 1 dp by day, none needed on Neon's raised surfaces, 2 dp in Sun. */
internal val StatLook.frame: Dp get() = when (this) {
    StatLook.DAYLIGHT -> 1.dp
    StatLook.NEON -> 0.dp
    StatLook.SUN -> 2.dp
}

/** Sun sizes up by about 10 %. */
internal fun StatLook.up(dp: Dp): Dp = if (this == StatLook.SUN) dp * 1.1f else dp
internal fun StatLook.up(sp: TextUnit): TextUnit = if (this == StatLook.SUN) sp * 1.1f else sp

/**
 * Barlow Semi Condensed is the Daylight number face; Neon and Sun set the same numbers in
 * Barlow Condensed ExtraBold. Other families (a caller's own style) are left alone.
 */
internal fun StatLook.numbers(style: TextStyle): TextStyle =
    if (this == StatLook.DAYLIGHT || style.fontFamily != BarlowSemiCondensed) style
    else style.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold)

/** Small labels: Manrope bold by day, condensed caps at night. */
@Composable
@ReadOnlyComposable
internal fun statLabelStyle(look: StatLook): TextStyle =
    if (look.caps) NumberStyles.neonLabel.copy(fontSize = look.up(14.sp))
    else MaterialTheme.typography.labelMedium

/**
 * Text that may be shown in caps. TalkBack still gets the original casing, so it reads words
 * instead of spelling out what looks like an acronym.
 */
@Composable
internal fun StatText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    caps: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign = TextAlign.Unspecified,
) {
    Text(
        text = if (caps) text.uppercase() else text,
        modifier = if (caps) modifier.clearAndSetSemantics { this.text = AnnotatedString(text) } else modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
    )
}

/** Digits sit in the optical middle of a glyph: no font padding above or below the line. */
private val CenteredLine = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

// ── ScoreGlyph ──────────────────────────────────────────────────────────────

/**
 * Space between the two rings of a doubled shape (the canvas' outline-offset): 2 dp, 1 dp on
 * scorecard-sized glyphs so the inner shape keeps room for its digit.
 */
internal fun ringGap(size: Dp): Dp = if (size < 32.dp) 1.dp else 2.dp

/**
 * A score in golf notation (see [ScoreNotation]), coloured by [DgTheme.scores] with a light
 * container fill. [size] is the whole footprint: single shapes fill it, doubled shapes draw the
 * outer ring on its edge, so glyphs of every kind line up in a column. The digit shrinks to fit
 * the shape (two digits smaller still) and never grows past [style]; tabular figures.
 *
 * TalkBack hears the score and its name ("4, par"), never the colour.
 */
@Composable
fun ScoreGlyph(
    score: Int,
    par: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    style: TextStyle = NumberStyles.score,
) {
    val description = ScoreStrings.scoreDescription(score, par)
    ScoreGlyphVisual(
        score = score,
        par = par,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        size = size,
        style = style,
    )
}

/**
 * The drawing only, without semantics: for hosts that describe the score in their own words
 * (a scorecard cell says the player and hole too). [fill] overrides the container tint.
 */
@Composable
internal fun ScoreGlyphVisual(
    score: Int,
    par: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    style: TextStyle = NumberStyles.score,
    fill: Color = Color.Unspecified,
) {
    val look = statLook()
    val diff = score - par
    val notation = ScoreNotation.forDiff(diff)
    val scores = DgTheme.scores
    val ink = scores.forDiff(diff)
    val fillColor = if (fill.isSpecified) fill else scores.containerForDiff(diff)
    val stroke = look.stroke
    val text = score.toString()

    // The digit's line box fits the space inside the innermost ring (par keeps a single
    // ring's room so its digit matches a birdie's); two digits step down so they clear a
    // circle's curve. Capped in pixels, so a large font scale can't overflow the shape.
    val gap = ringGap(size)
    val rings = notation.rings
    val inset = stroke * maxOf(rings, 1) + gap * maxOf(rings - 1, 0)
    val interior = size - inset * 2
    val fit = interior * if (text.length >= 2) 0.8f else 1f
    val base = look.numbers(style)
    val fontSize = with(LocalDensity.current) {
        val fitPx = fit.toPx()
        val wantedPx = if (base.fontSize.isSp) base.fontSize.toPx() else fitPx
        minOf(wantedPx, fitPx).toSp()
    }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind { drawScoreNotation(notation, ink, fillColor, stroke.toPx(), gap.toPx()) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = base.copy(fontSize = fontSize, lineHeight = fontSize, lineHeightStyle = CenteredLine),
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Draws [notation] to fill this scope: container fill inside the innermost ring, then the
 * ring(s) in [ink]. A doubled shape's outer ring follows the inner one's curve, like a CSS
 * outline with an offset.
 */
internal fun DrawScope.drawScoreNotation(
    notation: ScoreNotation,
    ink: Color,
    fill: Color,
    stroke: Float,
    gap: Float,
) {
    if (notation.rings == 0) return
    val step = stroke + gap
    val innerEdge = if (notation.rings == 2) step else 0f
    val innerSide = size.minDimension - 2 * innerEdge
    val corner = (innerSide * 0.1f).coerceIn(2.dp.toPx(), 4.dp.toPx())
    notationShape(notation.round, innerEdge, corner, fill, Fill)
    notationShape(notation.round, innerEdge, corner, ink, Stroke(stroke))
    if (notation.rings == 2) notationShape(notation.round, 0f, corner + step, ink, Stroke(stroke))
}

private fun DrawScope.notationShape(round: Boolean, edge: Float, corner: Float, color: Color, style: DrawStyle) {
    if (color.alpha == 0f) return
    val half = (style as? Stroke)?.width?.div(2f) ?: 0f
    val inset = edge + half
    val box = Size(size.width - 2 * inset, size.height - 2 * inset)
    if (box.width <= 0f || box.height <= 0f) return
    val topLeft = Offset(inset, inset)
    if (round) drawOval(color, topLeft, box, style = style)
    else drawRoundRect(color, topLeft, box, CornerRadius((corner - half).coerceAtLeast(0f)), style = style)
}

// ── ScoreStepper ────────────────────────────────────────────────────────────

/**
 * The Hole screen's − score + control. The ± targets are 56 dp (60 dp in Sun) and never move:
 * the glyph sits in a fixed slot the size of a button, and a changed score only springs inside
 * it (a small lift in the direction of the change, [Motion.scoreSpring]).
 *
 * TalkBack: the slot says whose score it is ("Bodo: 5, bogey") and becomes a live region once
 * its own − or + has been used, so it confirms the player's changes but stays quiet when the
 * screen swaps in the next hole's scores. Key each stepper by hole and player so a new hole
 * starts a fresh, quiet stepper.
 *
 * [name] is only spoken; the row around the stepper shows it. With [onScoreClick] the glyph
 * becomes a button too (e.g. to open a number pad).
 */
@Composable
fun ScoreStepper(
    name: String,
    score: Int,
    par: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    onScoreClick: (() -> Unit)? = null,
    minScore: Int = 1,
    maxScore: Int = 99,
) {
    val look = statLook()
    val sun = look == StatLook.SUN
    val button = if (sun) 60.dp else Space.touchLarge
    val glyph = if (sun) 52.dp else 48.dp
    val glyphStyle = if (sun) NumberStyles.score.copy(fontSize = 44.sp, lineHeight = 44.sp) else NumberStyles.score

    // −1 or +1 right after a change, springing back to 0. `shown` is read only in the effect.
    val bump = remember { Animatable(0f) }
    var shown by remember { mutableIntStateOf(score) }
    LaunchedEffect(score) {
        val direction = (score - shown).sign
        shown = score
        if (direction != 0) {
            bump.snapTo(direction.toFloat())
            bump.animateTo(0f, Motion.scoreSpring())
        }
    }

    // Set by this stepper's own buttons, before the new score arrives, so the very first change
    // is already announced.
    var announce by remember { mutableStateOf(false) }
    val description = ScoreStrings.playerScoreDescription(name, score, par)
    val enterScore = ScoreStrings.enterScore
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        StepButton(AppIcons.Remove, ScoreStrings.decreaseScore(name), score > minScore, { announce = true; onDecrease() }, look, button)
        Box(
            modifier = Modifier
                .size(button)
                .clearAndSetSemantics {
                    contentDescription = description
                    if (announce) liveRegion = LiveRegionMode.Polite
                    if (onScoreClick != null) {
                        role = Role.Button
                        onClick(label = enterScore) { onScoreClick(); true }
                    }
                }
                .then(
                    if (onScoreClick == null) Modifier
                    else Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onScoreClick)
                ),
            contentAlignment = Alignment.Center,
        ) {
            ScoreGlyphVisual(
                score = score,
                par = par,
                size = glyph,
                style = glyphStyle,
                modifier = Modifier.graphicsLayer {
                    val t = bump.value
                    translationY = -t * 6.dp.toPx()
                    val s = 1f - 0.12f * abs(t)
                    scaleX = s
                    scaleY = s
                },
            )
        }
        StepButton(AppIcons.Add, ScoreStrings.increaseScore(name), score < maxScore, { announce = true; onIncrease() }, look, button)
    }
}

/** Rounded square by day, round at night (as on the canvas); Sun adds a 2 dp rim. */
@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    look: StatLook,
    size: Dp,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = if (look == StatLook.DAYLIGHT) MaterialTheme.shapes.small else CircleShape
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .then(if (look == StatLook.SUN) Modifier.border(2.dp, scheme.outlineVariant, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurface,
            modifier = Modifier.size(if (look == StatLook.SUN) 26.dp else 24.dp),
        )
    }
}

// ── RatingPill ──────────────────────────────────────────────────────────────

/**
 * A DGR value on its band's fill ("1.14" on birdie green), radius 6, text in [ScoreColors.onPill].
 * The band is also spoken ("DGR 1.14, Great"), so the colour is never the only signal. NaN means
 * not rated yet and shows a neutral dash.
 */
@Composable
fun RatingPill(rating: Float, modifier: Modifier = Modifier) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    val unrated = rating.isNaN()
    val fill = if (unrated) scheme.surfaceContainerHigh else DgTheme.scores.forRating(rating)
    val ink = if (unrated) scheme.onSurfaceVariant else DgTheme.scores.onPill
    val description = ScoreStrings.ratingDescription(rating)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = look.up(56.dp), minHeight = look.up(28.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(fill)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = Space.s, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Never wrap: squeezed, "1.14" would break per character and maxLines would show "1.1".
        Text(
            text = ScoreStrings.ratingText(rating),
            style = look.numbers(NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = look.up(16.sp))),
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

// ── RankedRow ───────────────────────────────────────────────────────────────

/**
 * One line of a broadcast results table (Hole-FinishReview): rank chip, name over an optional
 * supporting line, then [trailing] (a score, a [RatingPill]…). The leader's chip is gold. The
 * row is one TalkBack node ("Rank 1, leader, Aleks, Exceptional, …") and at least 60 dp tall.
 * Dividers between rows are the table's job.
 *
 * [supportingColor] can tint the supporting line (e.g. the band's hue); every score colour
 * reaches 4.5:1 on the Daylight card.
 */
@Composable
fun RankedRow(
    rank: Int,
    name: String,
    supporting: String?,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leader: Boolean = false,
    onClick: (() -> Unit)? = null,
    supportingColor: Color = Color.Unspecified,
) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    val accents = DgTheme.accents
    val rankDescription = ScoreStrings.rankDescription(rank, leader)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = look.up(60.dp))
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.semantics(mergeDescendants = true) {}
            )
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        // At least 32 dp square, growing with the number: a fixed box would split "12" per
        // character at large text and show only "1".
        Box(
            modifier = Modifier
                .heightIn(min = look.up(32.dp))
                .widthIn(min = look.up(32.dp))
                .clip(MaterialTheme.shapes.extraSmall)
                .background(if (leader) accents.gold else scheme.surfaceContainerHigh)
                .clearAndSetSemantics { contentDescription = rankDescription }
                .padding(horizontal = Space.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = rank.toString(),
                style = look.numbers(NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = look.up(18.sp), lineHeight = look.up(18.sp))),
                color = if (leader) accents.onGold else scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = look.up(16.sp)),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = look.up(12.sp)),
                    color = if (supportingColor.isSpecified) supportingColor else scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

// ── Previews ────────────────────────────────────────────────────────────────

/** Default, large text (200 %) and Slovene: how every score/stat component is previewed. */
@Preview(name = "Default", widthDp = 412, showBackground = true)
@Preview(name = "Large text", widthDp = 412, showBackground = true, fontScale = 2f)
@Preview(name = "Slovene", widthDp = 412, showBackground = true, locale = "sl")
internal annotation class StatPreviews

/**
 * Renders [content] once per look: Daylight (LIGHT), Neon (DARK) and Sun (HIGH_CONTRAST), in
 * the preview's language ([PreviewLanguage]).
 */
@Composable
internal fun StatShowcase(content: @Composable ColumnScope.() -> Unit) {
    PreviewLanguage()
    Column {
        for (pref in listOf(ThemePref.LIGHT, ThemePref.DARK, ThemePref.HIGH_CONTRAST)) {
            DiscGolfTheme(pref) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(Space.l),
                    verticalArrangement = Arrangement.spacedBy(Space.m),
                    content = content,
                )
            }
        }
    }
}

/** Sample copy in the preview's language. */
internal fun statSample(en: String, si: String): String = if (S.lang == Lang.SI) si else en

@StatPreviews
@Composable
private fun ScoreGlyphPreview() = StatShowcase {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        for (score in listOf(1, 2, 3, 4, 5, 6, 11)) ScoreGlyph(score = score, par = 4, size = 48.dp)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        for (score in listOf(2, 3, 4, 5, 6, 10)) ScoreGlyph(score = score, par = 4, size = 24.dp, style = NumberStyles.inline)
    }
}

@StatPreviews
@Composable
private fun ScoreStepperPreview() = StatShowcase {
    ScoreStepper("Aleks", score = 4, par = 4, onDecrease = {}, onIncrease = {})
    ScoreStepper("Bodo", score = 1, par = 3, onDecrease = {}, onIncrease = {}, onScoreClick = {})
    ScoreStepper("Jesse", score = 6, par = 4, onDecrease = {}, onIncrease = {})
}

@StatPreviews
@Composable
private fun RatingPillPreview() = StatShowcase {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        for (r in listOf(1.25f, 1.13f, 0.98f, 0.91f, 0.79f, Float.NaN)) RatingPill(r)
    }
}

@StatPreviews
@Composable
private fun RankedRowPreview() = StatShowcase {
    val scheme = MaterialTheme.colorScheme
    val look = statLook()
    val results = listOf(
        Triple("Aleks", 61, 1.25f), Triple("Bodo", 67, 1.13f), Triple("Bert", 77, 0.98f), Triple("Jesse", 89, 0.80f),
    )
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (look == StatLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .border(look.frame, scheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        results.forEachIndexed { i, (name, strokes, dgr) ->
            if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
            RankedRow(
                rank = i + 1,
                name = name,
                supporting = ScoreStrings.bandName(RatingBand.of(dgr)),
                supportingColor = DgTheme.scores.forRating(dgr),
                leader = i == 0,
                onClick = {},
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Text(
                            "$strokes ${formatRelPar(strokes - 58)}",
                            style = look.numbers(NumberStyles.inline.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)),
                            color = scheme.onSurface,
                        )
                        RatingPill(dgr)
                    }
                },
            )
        }
    }
}
