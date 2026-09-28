package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.LocalSunMode
import com.discgolf.ljubljana.ui.theme.NumberStyles

// Shared by the structure components only: which look is active, and the few type/border
// decisions that differ between the three. Screens keep reading MaterialTheme and DgTheme.

/** The three looks from the canvas: Daylight field card, Neon pitch, Sun. */
internal enum class DsLook { DAYLIGHT, NEON, SUN }

/**
 * Read from the active scheme rather than the system setting, so a theme forced in Settings
 * (or in a preview) and the components always agree.
 */
@Composable
@ReadOnlyComposable
internal fun dsLook(): DsLook = when {
    LocalSunMode.current -> DsLook.SUN
    MaterialTheme.colorScheme.surface.luminance() > 0.5f -> DsLook.DAYLIGHT
    else -> DsLook.NEON
}

/** Neon and Sun set labels in condensed caps (the canvas' scoreboard voice). */
internal val DsLook.caps: Boolean get() = this != DsLook.DAYLIGHT

/** Hairlines and outlines thicken in Sun so edges survive glare. */
internal val DsLook.hairline: Dp get() = if (this == DsLook.SUN) 2.dp else 1.dp

/** The call-to-action label: Manrope 800 by day, condensed caps at night, one step bigger in Sun. */
@Composable
@ReadOnlyComposable
internal fun ctaTextStyle(look: DsLook): TextStyle = when (look) {
    DsLook.DAYLIGHT -> MaterialTheme.typography.bodyLarge.copy(
        fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.01.em
    )
    DsLook.NEON -> NumberStyles.neonLabel.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 24.sp)
    DsLook.SUN -> NumberStyles.neonLabel.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 26.sp)
}

/**
 * Text that may be shown in caps. TalkBack still gets the original casing, so it reads the
 * words instead of spelling out what looks like an acronym.
 */
@Composable
internal fun DsLabel(
    text: String,
    style: TextStyle,
    caps: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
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
