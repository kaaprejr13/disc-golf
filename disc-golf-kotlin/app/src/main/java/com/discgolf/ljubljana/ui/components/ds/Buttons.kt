package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Space

// ── Primary call to action ───────────────────────────────────────────────────

/**
 * The ONE call to action on a screen (Start round, Save hole). Disc orange by day, the volt
 * accent at night. A 16dp-radius slab in Daylight and a pill in Neon and Sun, 56dp tall (60dp
 * in Sun, for gloves and glare). It grows instead of clipping when the text is scaled up.
 */
@Composable
fun PrimaryCta(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val look = dsLook()
    val accents = DgTheme.accents
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ctaHeight(look)),
        enabled = enabled,
        shape = ctaShape(look),
        colors = ButtonDefaults.buttonColors(containerColor = accents.cta, contentColor = accents.onCta),
        contentPadding = PaddingValues(horizontal = Space.xl, vertical = Space.s),
    ) {
        ButtonLabel(text = text, icon = icon, look = look)
    }
}

/**
 * The quieter companion to [PrimaryCta] ("Leave — resume later"): same size and shape, an
 * outline instead of a fill, so the pair never competes for the one CTA slot.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ctaHeight(look)),
        enabled = enabled,
        shape = ctaShape(look),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSurface),
        border = BorderStroke(
            width = if (look == DsLook.SUN) 2.dp else 1.5.dp,
            color = if (enabled) scheme.onSurfaceVariant else scheme.onSurface.copy(alpha = 0.12f),
        ),
        contentPadding = PaddingValues(horizontal = Space.xl, vertical = Space.s),
    ) {
        ButtonLabel(text = text, icon = icon, look = look)
    }
}

private fun ctaHeight(look: DsLook): Dp = if (look == DsLook.SUN) 60.dp else Space.touchLarge

private fun ctaShape(look: DsLook): Shape =
    if (look == DsLook.DAYLIGHT) RoundedCornerShape(16.dp) else CircleShape

@Composable
private fun ButtonLabel(text: String, icon: ImageVector?, look: DsLook) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(if (look == DsLook.SUN) 26.dp else 24.dp))
        Spacer(Modifier.width(Space.m))
    }
    DsLabel(text = text, style = ctaTextStyle(look), caps = look.caps, textAlign = TextAlign.Center)
}

// ── Round icon button ────────────────────────────────────────────────────────

/**
 * The round header button from the canvas (settings, back, exit): 44dp with a hairline ring,
 * inside a 48dp touch target; 48dp with a 2dp ring in Sun. [contentDescription] is required,
 * because an icon-only button has no other name for TalkBack.
 */
@Composable
fun DgIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(if (look == DsLook.SUN) 48.dp else 44.dp)
            .clip(CircleShape)
            .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .border(look.hairline, scheme.outlineVariant, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f),
            modifier = Modifier.size(if (look == DsLook.SUN) 24.dp else 22.dp),
        )
    }
}

// ── Sticker-arcade press button ──────────────────────────────────────────────

internal val PressOutline = 2.dp
internal val PressEdge = 4.dp
private val PressCorner = 10.dp

/** How far the face travels when pressed: the edge shrinks from [PressEdge] to the outline. */
internal val PressTravel = PressEdge - PressOutline

/** The face sinks fast: a press has to feel physical, not animated. */
private val PressSpring = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)

/**
 * Where a face that has sunk by [sink] sits: the gap above the ink body and the ink edge below
 * the face. They always add up to [PressEdge], so the button's outer size never changes, and the
 * sink is clamped to [0, PressTravel] so no animation value — an interrupted spring, a press
 * released just as the button is disabled — can ever make a padding negative (Compose throws).
 */
internal fun pressInsets(sink: Dp): Pair<Dp, Dp> {
    val top = sink.coerceIn(0.dp, PressTravel)
    return top to (PressEdge - top)
}

/**
 * The sticker-arcade button: a 2dp ink outline with a 4dp bottom edge that collapses while
 * pressed, so the sticker visibly sinks under the thumb. Its colours are sticker currencies from
 * [DgTheme.accents], which carry their own ink and read the same on every theme; on the dark
 * grounds the edge is the face's own colour darkened (see [pressEdgeColor]), since ink would
 * disappear against the pitch.
 *
 * Never tilted: the owner's rule is that nothing carrying text or an icon is rotated.
 * Disabled, it lies flat (sunk, no edge) in neutral colours.
 */
@Composable
fun PressButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = DgTheme.accents.gold,
    contentColor: Color = DgTheme.accents.onGold,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    PressButtonFrame(
        pressed = pressed,
        onClick = onClick,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        enabled = enabled,
        interactionSource = source,
        content = content,
    )
}

/**
 * [PressButton] with the pressed state passed in rather than collected, so previews and
 * screenshot tests can show the sunk face without a real touch.
 */
@Composable
internal fun PressButtonFrame(
    pressed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = DgTheme.accents.gold,
    contentColor: Color = DgTheme.accents.onGold,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    // One animated value drives both paddings (see pressInsets): a disabled button rests sunk.
    val sink by animateDpAsState(
        targetValue = if (pressed || !enabled) PressTravel else 0.dp,
        animationSpec = PressSpring,
        label = "pressSink",
    )
    val (top, edge) = pressInsets(sink)
    val scheme = MaterialTheme.colorScheme
    val sun = DgTheme.sun
    val ink = DgTheme.accents.ink
    val face = if (enabled) containerColor else scheme.surfaceContainerHigh
    val onFace = if (enabled) contentColor else scheme.onSurface.copy(alpha = 0.38f)

    val outer = RoundedCornerShape(PressCorner + PressOutline)
    Box(
        modifier = modifier
            .sizeIn(minWidth = Space.touch, minHeight = if (sun) 52.dp else Space.touch)
            .clip(outer)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            // Pressing sinks the whole sticker by what its bottom edge loses: the ink body moves
            // down and the edge under it shrinks, like a key going down. The touch target and
            // the outer size never change, so nothing around it jumps.
            .padding(top = top)
            // The ink shows as a 2dp outline around the face and as the thicker edge below it.
            .pressFrame(
                ink = ink,
                edge = pressEdgeColor(face, ink, scheme.background),
                outline = PressOutline,
                bottom = edge,
                corner = PressCorner + PressOutline,
            ),
        propagateMinConstraints = true,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(PressCorner))
                .background(face)
                .padding(horizontal = Space.m, vertical = Space.xs),
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides onFace,
                LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (sun) 17.sp else 15.sp,
                    lineHeight = if (sun) 22.sp else 20.sp,
                ),
            ) { content() }
        }
    }
}

/** [PressButton] with a label and an optional leading icon. */
@Composable
fun PressButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = DgTheme.accents.gold,
    contentColor: Color = DgTheme.accents.onGold,
    enabled: Boolean = true,
) {
    PressButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        enabled = enabled,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        // One line: a squeezed label ends in "…" instead of breaking mid-word ("Clai" / "m").
        Text(text, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}
