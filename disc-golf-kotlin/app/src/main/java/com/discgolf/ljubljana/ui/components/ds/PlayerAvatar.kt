package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.BreakIterator

/**
 * A player's round badge with the first two letters of the name ("Al", "Bo", "Be"). Two
 * letters, not one, because the crew has Bodo and Bert. TalkBack reads the full [name].
 *
 * The letters scale with the circle, not with the font-size setting: the circle is fixed, and
 * the name is always available in full (to TalkBack, and usually as a label beside it).
 */
@Composable
fun PlayerAvatar(
    name: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val initials = remember(name) { avatarInitials(name) }
    val fontSize = with(LocalDensity.current) { (size / 3).toSp() }
    Box(
        modifier = modifier
            .size(size)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .clearAndSetSemantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                lineHeight = fontSize,
            ),
            maxLines = 1,
        )
    }
}

/**
 * First two user-perceived characters of [name], the first one capitalised: "aleks" → "Al",
 * "Čarli" → "Ča". Counts graphemes, not chars, so an accented or emoji first letter isn't cut
 * in half. Blank names get "?".
 */
internal fun avatarInitials(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val it = BreakIterator.getCharacterInstance().apply { setText(trimmed) }
    val firstEnd = it.next().takeIf { end -> end != BreakIterator.DONE } ?: trimmed.length
    val secondEnd = it.next().takeIf { end -> end != BreakIterator.DONE } ?: firstEnd
    val first = trimmed.substring(0, firstEnd).uppercase()
    val second = trimmed.substring(firstEnd, secondEnd).takeIf { s -> s.isNotBlank() }.orEmpty()
    return first + second
}
