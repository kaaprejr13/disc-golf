package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

/** The four top-level destinations. */
enum class DgTab { HOME, PLAY, STATS, CREW }

/**
 * Tab icons, in ONE place so the custom icon set can replace them without touching the bar.
 * Selected tabs use the filled glyph: a shape change, so the active tab is not told by colour
 * alone (Neon and Sun have no pill behind it).
 */
private class TabIcons(val selected: ImageVector, val unselected: ImageVector)

private val tabIcons: Map<DgTab, TabIcons> = mapOf(
    DgTab.HOME to TabIcons(Icons.Filled.Home, Icons.Outlined.Home),
    // A disc seen from above, like the target glyph on the canvas.
    DgTab.PLAY to TabIcons(Icons.Filled.Album, Icons.Outlined.Album),
    DgTab.STATS to TabIcons(Icons.Filled.BarChart, Icons.Outlined.BarChart),
    DgTab.CREW to TabIcons(Icons.Filled.Group, Icons.Outlined.Group),
)

private fun DgTab.label(): String = when (this) {
    DgTab.HOME -> DsStrings.tabHome
    DgTab.PLAY -> DsStrings.tabPlay
    DgTab.STATS -> DsStrings.tabStats
    DgTab.CREW -> DsStrings.tabCrew
}

/**
 * The app's bottom navigation, 80dp tall (a little taller in Sun). Daylight: white bar with a
 * top hairline, the active icon in a 56×32 fairway pill and a bold label. Neon and Sun: the bar
 * matches the ground and the active icon and label take the accent.
 *
 * Each item is a selectable tab, so TalkBack announces "Home, tab, selected". The bar grows with
 * large text; a label that still would not fit shrinks toward, but never below, its normal size.
 */
@Composable
fun DgBottomBar(
    selected: DgTab,
    onSelect: (DgTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    val barColor = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.background
    val hairlineColor = when (look) {
        DsLook.DAYLIGHT -> scheme.outlineVariant
        DsLook.NEON -> scheme.surfaceContainerHigh
        DsLook.SUN -> scheme.outlineVariant
    }
    Column(modifier.fillMaxWidth().background(barColor)) {
        Spacer(Modifier.fillMaxWidth().height(look.hairline).background(hairlineColor))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .heightIn(min = if (look == DsLook.SUN) 88.dp else 80.dp)
                .padding(Space.s)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DgTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    selected = tab == selected,
                    look = look,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TabItem(tab: DgTab, selected: Boolean, look: DsLook, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val contentColor = when {
        !selected -> scheme.onSurfaceVariant
        look == DsLook.DAYLIGHT -> scheme.onPrimaryContainer
        else -> scheme.primary
    }
    val icons = tabIcons.getValue(tab)
    Column(
        modifier = modifier
            .heightIn(min = if (look == DsLook.SUN) 72.dp else 64.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .then(
                    if (selected && look == DsLook.DAYLIGHT) {
                        Modifier.background(scheme.primaryContainer, CircleShape)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) icons.selected else icons.unselected,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (look == DsLook.SUN) 26.dp else 24.dp),
            )
        }
        TabLabel(text = tab.label(), style = tabLabelStyle(look, selected).copy(color = contentColor), caps = look.caps)
    }
}

private fun tabLabelStyle(look: DsLook, selected: Boolean): TextStyle = when (look) {
    DsLook.DAYLIGHT -> TextStyle(
        fontFamily = Manrope,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    DsLook.NEON -> NumberStyles.neonLabel.copy(
        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
        lineHeight = 16.sp,
    )
    DsLook.SUN -> NumberStyles.neonLabel.copy(
        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 18.sp,
    )
}

/**
 * One line, never clipped mid-letter: at large font scales "Statistika" would not fit a quarter
 * of the bar, so the label steps down until it does — but never below its size at 100 % text,
 * where an ellipsis is the last resort. TalkBack always reads the full label.
 */
@Composable
private fun TabLabel(text: String, style: TextStyle, caps: Boolean) {
    val fontScale = LocalDensity.current.fontScale
    val base = style.fontSize
    BasicText(
        text = if (caps) text.uppercase() else text,
        style = style.copy(textAlign = TextAlign.Center),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        // sp already includes the font scale, so dividing by it pins the floor to the 100 % size.
        autoSize = if (fontScale > 1f) {
            TextAutoSize.StepBased(minFontSize = (base.value / fontScale).sp, maxFontSize = base, stepSize = 0.5.sp)
        } else null,
        modifier = Modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
    )
}
