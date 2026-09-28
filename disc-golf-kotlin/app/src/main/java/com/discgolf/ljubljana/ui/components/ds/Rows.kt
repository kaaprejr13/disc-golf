package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Space

// ── Section header ───────────────────────────────────────────────────────────

/**
 * An H2 (Manrope 800, 20sp; 22sp in Sun) with an optional trailing [action] such as "See all".
 * Marked as a heading so TalkBack users can jump between sections.
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val sun = DgTheme.sun
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (sun) 22.sp else 20.sp,
                lineHeight = if (sun) 26.sp else 24.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (action != null) action()
    }
}

// ── List rows ────────────────────────────────────────────────────────────────

/**
 * A settings/list row that opens something: icon tile, title, optional subtitle, chevron. The
 * whole row is one button (56dp+, 64dp+ in Sun), so TalkBack reads it as a single item.
 */
@Composable
fun SettingsRow(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RowFrame(
        icon = icon,
        title = title,
        subtitle = subtitle,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * A row with an on/off switch. The whole row toggles (not just the switch), and it is exposed
 * as one switch with the title as its name. The thumb shows a check when on, so the state never
 * rests on colour alone.
 */
@Composable
fun SwitchRow(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    RowFrame(
        icon = icon,
        title = title,
        subtitle = subtitle,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    ) {
        Switch(
            checked = checked,
            // The row handles the toggle; a second clickable here would split the semantics.
            onCheckedChange = null,
            enabled = enabled,
            thumbContent = if (checked) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else null,
        )
    }
}

@Composable
private fun RowFrame(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    modifier: Modifier,
    trailing: @Composable RowScope.() -> Unit,
) {
    val look = dsLook()
    val sun = look == DsLook.SUN
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (sun) 64.dp else Space.touchLarge)
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(if (sun) 44.dp else 40.dp)
                    .background(
                        if (look == DsLook.DAYLIGHT) scheme.surfaceContainerHigh else scheme.surfaceContainerHighest,
                        MaterialTheme.shapes.small,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(if (sun) 24.dp else 22.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (sun) 17.sp else 15.sp,
                    lineHeight = if (sun) 22.sp else 20.sp,
                ),
                color = scheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (sun) 15.sp else 13.sp,
                        lineHeight = if (sun) 20.sp else 18.sp,
                    ),
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        trailing()
    }
}
