package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// Surfaces and choices shared by the setup, stats and settings screens (canvas: Play-Setup-1/2,
// Settings): the card, a toggle chip, a segmented choice and a small tonal button.

/** The card surface: white with a hairline by day, one step raised at night. Radius 20. */
@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Space.m),
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .then(if (look != DsLook.NEON) Modifier.border(look.hairline, scheme.outlineVariant, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/** Card titles ("Format", "Players"): Manrope 800 16 sp by day, condensed caps at night. */
@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier) {
    val look = dsLook()
    DsLabel(
        text = text,
        style = cardTitleStyle(look),
        caps = look.caps,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

internal fun cardTitleStyle(look: DsLook): TextStyle =
    if (look.caps) NumberStyles.neonLabel.copy(fontSize = if (look == DsLook.SUN) 20.sp else 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 24.sp)

/** Secondary text under titles and in rows: 14 sp, onSurfaceVariant. */
@Composable
fun CardCaption(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    val sun = dsLook() == DsLook.SUN
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = if (sun) 15.sp else 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * A chip that is on or off (a player in the round, a pick). Fairway fill with a check when on,
 * a hairline outline when off, so the state never rests on colour alone. 48 dp tall; TalkBack
 * hears a checkbox with the [text].
 */
@Composable
fun ToggleChip(
    text: String,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    val bg = if (selected) scheme.primary else if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer
    val fg = if (selected) scheme.onPrimary else scheme.onSurface
    Row(
        modifier = modifier
            .heightIn(min = Space.touch)
            .clip(CircleShape)
            .background(bg)
            .border(look.hairline, if (selected) scheme.primary else scheme.outlineVariant, CircleShape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = if (selected || icon != null) Space.m else Space.l, end = Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val shown = if (selected) AppIcons.Check else icon
        if (shown != null) Icon(shown, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        DsLabel(
            text = text,
            style = chipTextStyle(look),
            caps = look.caps,
            color = fg,
            maxLines = 1,
        )
    }
}

/** A chip that does something ("Add player"): tonal, with an icon. */
@Composable
fun ActionChip(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = Space.touch)
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = Space.m, end = Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
        DsLabel(text = text, style = chipTextStyle(look), caps = look.caps, color = scheme.onSurface, maxLines = 1)
    }
}

internal fun chipTextStyle(look: DsLook): TextStyle =
    if (look.caps) NumberStyles.neonLabel.copy(fontSize = if (look == DsLook.SUN) 18.sp else 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)

/** One option of a [SegmentedChoice]: a title and an optional line under it ("Front 9" / "par 28"). */
data class Segment(val title: String, val sub: String? = null)

/**
 * A row of mutually exclusive options in one card (canvas: the Format picker). The chosen one
 * is filled; each option is a radio button for TalkBack. Options share the width and grow with
 * large text instead of cutting their words.
 */
@Composable
fun SegmentedChoice(
    options: List<Segment>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    val outer = RoundedCornerShape(16.dp)
    // Large text: two per row, so no option has to break a word ("Rever se").
    val perRow = if (LocalDensity.current.fontScale > 1.3f && options.size > 2) 2 else options.size
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(outer)
            .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .border(look.hairline, scheme.outlineVariant, outer)
            .padding(4.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.indices.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { i ->
                    val option = options[i]
                    val on = i == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) scheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                            .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(i) })
                            .padding(horizontal = 4.dp, vertical = Space.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        DsLabel(
                            text = option.title,
                            style = chipTextStyle(look),
                            caps = look.caps,
                            color = if (on) scheme.onPrimary else scheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        option.sub?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                color = if (on) scheme.onPrimary else scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A small tonal button inside a card ("Shuffle again", "Reroll"): 48 dp, radius 12. */
@Composable
fun TonalButton(
    text: String?,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = Space.touch)
            .then(if (text == null) Modifier.size(Space.touch) else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClickLabel = null, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .padding(horizontal = if (text == null) 0.dp else Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(20.dp))
        if (text != null) DsLabel(text = text, style = chipTextStyle(look), caps = look.caps, color = scheme.onSurface, maxLines = 1)
    }
}

/** A quiet text link in a header ("Change course"): fairway by day, the accent at night. */
@Composable
fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = dsLook()
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .heightIn(min = Space.touch)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.s),
        contentAlignment = Alignment.Center,
    ) {
        DsLabel(
            text = text,
            style = chipTextStyle(look).copy(fontWeight = FontWeight.ExtraBold),
            caps = look.caps,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

/**
 * Tabs as a scrolling row of pills (a profile's Overview · Holes · Rivals · Trophies · Rounds):
 * the chosen one filled, each a tab for TalkBack. Scrolls sideways when the labels don't fit.
 */
@Composable
fun PillTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(if (on) scheme.primary else if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
                    .border(look.hairline, if (on) scheme.primary else scheme.outlineVariant, CircleShape)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = Space.l),
                contentAlignment = Alignment.Center,
            ) {
                DsLabel(text = label, style = chipTextStyle(look), caps = look.caps, color = if (on) scheme.onPrimary else scheme.onSurface, maxLines = 1)
            }
        }
    }
}
