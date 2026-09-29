package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.components.DestructiveConfirmCard
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme
import com.discgolf.ljubljana.ui.theme.Space

// Showcases for the structure components: each renders one group of components in one look
// (Daylight = ThemePref.LIGHT, Neon = DARK, Sun = HIGH_CONTRAST). The Android Studio previews
// below and the screenshot tests in src/screenshotTest render the same showcases.

/** Default, large text (200 %) and Slovene: the three ways every showcase is recorded. */
@Preview(name = "Default", widthDp = 412, showBackground = true)
@Preview(name = "Large text", widthDp = 412, showBackground = true, fontScale = 2f)
@Preview(name = "Slovene", widthDp = 412, showBackground = true, locale = "sl")
internal annotation class DsPreviews

/** Sample copy in the showcase's language. */
private fun tr(en: String, si: String): String = if (S.lang == Lang.SI) si else en

/**
 * One showcase in one look. The in-app language follows the preview's locale ("sl" is
 * Slovene) and is set before anything reads it. Every showcase sets it, English included, so
 * one recording can't leak Slovene into the next.
 */
@Composable
internal fun DsShowcase(theme: ThemePref, content: @Composable ColumnScope.() -> Unit) {
    S.lang = if (LocalConfiguration.current.locales[0].language == "sl") Lang.SI else Lang.EN
    DiscGolfTheme(theme) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
            content = content,
        )
    }
}

/** A white (Daylight) or raised (Neon, Sun) card to set rows on, as the canvas does. */
@Composable
private fun ShowcaseCard(content: @Composable ColumnScope.() -> Unit) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(look.hairline, scheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(content = content)
    }
}

// ── Showcases ────────────────────────────────────────────────────────────────

@Composable
internal fun NavigationShowcase(theme: ThemePref) = DsShowcase(theme) {
    DgTopBar(
        title = tr("Tee order & predictions", "Vrstni red in napovedi"),
        subtitle = tr("Ljubljana · Full 18 · 4 players", "Ljubljana · Vseh 18 · 4 igralci"),
        onBack = {},
    )
    DgTopBar(
        title = S.settings,
        actions = {
            DgIconButton(Icons.Outlined.WbSunny, contentDescription = S.themeSun, onClick = {})
            DgIconButton(Icons.Outlined.TableChart, contentDescription = tr("Scorecard", "Kartica"), onClick = {})
        },
    )
    DgBottomBar(selected = DgTab.HOME, onSelect = {})
    DgBottomBar(selected = DgTab.STATS, onSelect = {})
}

@Composable
internal fun ScaffoldShowcase(theme: ThemePref) = DsShowcase(theme) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(520.dp)
            .clip(MaterialTheme.shapes.medium)
            .border(dsLook().hairline, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        AppScaffold(
            title = tr("New round", "Nova igra"),
            subtitle = tr("Ljubljana · 18 holes · par 58", "Ljubljana · 18 košev · par 58"),
            onBack = {},
            actions = { DgIconButton(Icons.Outlined.Tune, contentDescription = S.settings, onClick = {}) },
            bottomBar = { DgBottomBar(selected = DgTab.PLAY, onSelect = {}) },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = Space.l, vertical = Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                SectionHeader(tr("Who's playing", "Kdo igra"))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    listOf("Aleks", "Bodo", "Bert", "Jesse").forEach { PlayerAvatar(it) }
                }
                PrimaryCta(
                    text = tr("Start round", "Začni igro"),
                    onClick = {},
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun ButtonsShowcase(theme: ThemePref) = DsShowcase(theme) {
    PrimaryCta(
        text = tr("Start round", "Začni igro"),
        onClick = {},
        icon = Icons.Rounded.PlayArrow,
        modifier = Modifier.fillMaxWidth(),
    )
    PrimaryCta(
        text = tr("Save hole 9 · next", "Shrani koš 9 · naprej"),
        onClick = {},
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        enabled = false,
        modifier = Modifier.fillMaxWidth(),
    )
    SecondaryButton(
        text = tr("Leave — resume later", "Zapusti — nadaljuj kasneje"),
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        DgIconButton(Icons.Outlined.Close, contentDescription = tr("Exit round", "Zapusti igro"), onClick = {})
        DgIconButton(Icons.Outlined.Tune, contentDescription = S.settings, onClick = {})
        DgIconButton(Icons.Outlined.WbSunny, contentDescription = S.themeSun, onClick = {}, enabled = false)
    }
    val accents = DgTheme.accents
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        PressButton(
            text = tr("3 wins", "3 zmage"),
            onClick = {},
            icon = Icons.Outlined.LocalFireDepartment,
            containerColor = accents.streak,
            contentColor = accents.onStreak,
        )
        // The same button held down: the face has sunk onto the ink.
        PressButtonFrame(pressed = true, onClick = {}) {
            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(tr("Ace", "As"))
        }
        PressButton(text = tr("Claim", "Prevzemi"), onClick = {}, enabled = false)
    }
}

@Composable
internal fun RowsShowcase(theme: ThemePref) = DsShowcase(theme) {
    SectionHeader(
        text = S.settings,
        action = { TextButton(onClick = {}) { Text(tr("See all", "Vse")) } },
    )
    ShowcaseCard {
        SettingsRow(
            icon = Icons.Outlined.Language,
            title = S.language,
            subtitle = if (S.lang == Lang.SI) S.slovenian else S.english,
            onClick = {},
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SwitchRow(
            icon = Icons.Outlined.WbSunny,
            title = S.themeSun,
            subtitle = S.themeDesc,
            checked = true,
            onCheckedChange = {},
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SwitchRow(
            icon = Icons.Outlined.Notifications,
            title = tr("Round reminders", "Opomniki za igro"),
            checked = false,
            onCheckedChange = {},
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsRow(icon = Icons.Outlined.Delete, title = S.trash, onClick = {})
    }
}

@Composable
internal fun EmptyStateShowcase(theme: ThemePref) = DsShowcase(theme) {
    EmptyState(
        icon = Icons.Outlined.Flag,
        title = tr("Your rounds land here", "Tu bodo tvoje igre"),
        body = tr(
            "No rounds yet on this phone — finish one and it appears here.",
            "Na tem telefonu še ni iger — končaj eno in pojavila se bo tukaj.",
        ),
        action = { SecondaryButton(text = tr("Start round", "Začni igro"), onClick = {}, icon = Icons.Rounded.PlayArrow) },
    )
    EmptyState(icon = Icons.Outlined.Delete, title = S.trashIsEmpty, body = S.trashDescription)
}

@Composable
internal fun AvatarShowcase(theme: ThemePref) = DsShowcase(theme) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        listOf("Aleks", "Bodo", "Bert", "Jesse", "Čarli").forEach { name ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                PlayerAvatar(name)
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        listOf(32.dp, 40.dp, 56.dp, 72.dp).forEach { PlayerAvatar("Aleks", size = it) }
    }
}

@Composable
internal fun ConfirmDialogShowcase(theme: ThemePref) = DsShowcase(theme) {
    // The dialog's face on the scrim it sits on in the app.
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .padding(Space.xl),
    ) {
        DestructiveConfirmCard(
            title = S.confirmEmptyTrashTitle,
            body = S.confirmEmptyTrashBody(3),
            confirmLabel = S.permanentlyDeleteAll,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

// ── Android Studio previews ──────────────────────────────────────────────────

@DsPreviews @Composable private fun NavigationDaylightPreview() = NavigationShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun NavigationNeonPreview() = NavigationShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun NavigationSunPreview() = NavigationShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun ScaffoldDaylightPreview() = ScaffoldShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun ScaffoldNeonPreview() = ScaffoldShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun ScaffoldSunPreview() = ScaffoldShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun ButtonsDaylightPreview() = ButtonsShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun ButtonsNeonPreview() = ButtonsShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun ButtonsSunPreview() = ButtonsShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun RowsDaylightPreview() = RowsShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun RowsNeonPreview() = RowsShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun RowsSunPreview() = RowsShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun EmptyStateDaylightPreview() = EmptyStateShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun EmptyStateNeonPreview() = EmptyStateShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun EmptyStateSunPreview() = EmptyStateShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun AvatarDaylightPreview() = AvatarShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun AvatarNeonPreview() = AvatarShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun AvatarSunPreview() = AvatarShowcase(ThemePref.HIGH_CONTRAST)

@DsPreviews @Composable private fun ConfirmDialogDaylightPreview() = ConfirmDialogShowcase(ThemePref.LIGHT)
@DsPreviews @Composable private fun ConfirmDialogNeonPreview() = ConfirmDialogShowcase(ThemePref.DARK)
@DsPreviews @Composable private fun ConfirmDialogSunPreview() = ConfirmDialogShowcase(ThemePref.HIGH_CONTRAST)
