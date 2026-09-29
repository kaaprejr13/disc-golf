package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.Space

/**
 * The frame every redesigned screen sits in: a pinned top bar, an optional bottom bar and a
 * snackbar host, edge to edge.
 *
 * Insets: the bars pad themselves for the status and navigation bars, and [content] receives
 * padding that clears both bars, the display cutout and the keyboard. When the keyboard is up
 * it covers the bottom bar, so the bottom padding becomes whichever is taller — bar or keyboard
 * — and a form's focused field is never hidden. Apply the padding once (for lists, as
 * contentPadding) and don't add imePadding again inside.
 *
 * The top bar is shown when there is a [title] or an [onBack]; pass neither for screens like
 * Home that draw their own header.
 */
@Composable
fun AppScaffold(
    title: String?,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            if (title != null || onBack != null) {
                DgTopBar(title = title, subtitle = subtitle, onBack = onBack, actions = actions)
            }
        },
        bottomBar = bottomBar,
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { inner ->
        val ime = WindowInsets.ime.asPaddingValues()
        content(KeyboardAwarePadding(inner, ime))
    }
}

/**
 * Scaffold's padding, except the bottom is at least the keyboard's height. Scaffold itself
 * uses the bottom bar's height whenever there is one and ignores the keyboard.
 */
@Stable
private class KeyboardAwarePadding(private val base: PaddingValues, private val ime: PaddingValues) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = base.calculateLeftPadding(layoutDirection)
    override fun calculateTopPadding(): Dp = base.calculateTopPadding()
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = base.calculateRightPadding(layoutDirection)
    override fun calculateBottomPadding(): Dp = maxOf(base.calculateBottomPadding(), ime.calculateBottomPadding())

    override fun equals(other: Any?): Boolean =
        other is KeyboardAwarePadding && other.base == base && other.ime == ime

    override fun hashCode(): Int = 31 * base.hashCode() + ime.hashCode()
}

/**
 * The pinned small top bar from the canvas (Play setup): an optional round back button, a
 * Manrope 800 title with an optional subtitle, and trailing [actions]. It stays at the top
 * while content scrolls, and grows with large text rather than clipping the title.
 */
@Composable
fun DgTopBar(
    title: String?,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val look = dsLook()
    val sun = look == DsLook.SUN
    // Line the back button's ring up with the 16dp page gutter: the ring sits centred in a
    // 48dp touch target, so the row starts that much earlier.
    val ringInset = if (sun) 0.dp else (Space.touch - 44.dp) / 2
    Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = if (sun) 72.dp else 64.dp)
                .padding(
                    start = if (onBack != null) Space.l - ringInset else Space.l,
                    end = Space.l - ringInset,
                    top = Space.s,
                    bottom = Space.s,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            if (onBack != null) {
                DgIconButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = DsStrings.back,
                    onClick = onBack,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { heading() },
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (sun) 22.sp else 20.sp,
                            lineHeight = if (sun) 28.sp else 26.sp,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (sun) 16.sp else 14.sp,
                            lineHeight = if (sun) 22.sp else 20.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}
