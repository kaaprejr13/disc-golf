package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.Space

/**
 * An invitation, not an error (canvas Home-Empty): a soft panel with a quiet illustration, one
 * friendly line saying what will appear here and how, and optionally the action that gets it
 * there. The title is a heading so TalkBack users land on it; the [action] stays its own stop.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val look = dsLook()
    val sun = look == DsLook.SUN
    val scheme = MaterialTheme.colorScheme
    val panel = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerHigh else scheme.surfaceContainer
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(panel, MaterialTheme.shapes.medium)
            .then(if (sun) Modifier.border(look.hairline, scheme.outlineVariant, MaterialTheme.shapes.medium) else Modifier)
            .padding(Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        // Decorative: the title says it all.
        Box(
            modifier = Modifier
                .size(if (sun) 104.dp else 96.dp)
                .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        }
        Column(
            modifier = Modifier.widthIn(max = 256.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (sun) 18.sp else 16.sp,
                    lineHeight = if (sun) 26.sp else 24.sp,
                ),
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (sun) 16.sp else 14.sp,
                    lineHeight = if (sun) 22.sp else 20.sp,
                ),
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Box(Modifier.padding(top = Space.xs)) { action() }
        }
    }
}
