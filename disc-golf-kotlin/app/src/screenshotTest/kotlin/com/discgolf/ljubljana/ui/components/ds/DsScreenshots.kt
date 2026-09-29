package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.ThemePref

// Reference images for the design-system structure components: every group in Daylight, Neon
// and Sun, each at normal size, at 200 % text and in Slovene.
//   record:  ./gradlew :app:updateDebugScreenshotTest
//   check:   ./gradlew :app:validateDebugScreenshotTest
// References live in src/screenshotTestDebug/reference.

@Preview(name = "Default", widthDp = 412, showBackground = true)
@Preview(name = "Large text", widthDp = 412, showBackground = true, fontScale = 2f)
@Preview(name = "Slovene", widthDp = 412, showBackground = true, locale = "sl")
annotation class DsScreenshotPreviews

@PreviewTest @DsScreenshotPreviews @Composable fun NavigationDaylight() = NavigationShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun NavigationNeon() = NavigationShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun NavigationSun() = NavigationShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun ScaffoldDaylight() = ScaffoldShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun ScaffoldNeon() = ScaffoldShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun ScaffoldSun() = ScaffoldShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun ButtonsDaylight() = ButtonsShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun ButtonsNeon() = ButtonsShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun ButtonsSun() = ButtonsShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun RowsDaylight() = RowsShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun RowsNeon() = RowsShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun RowsSun() = RowsShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun EmptyStateDaylight() = EmptyStateShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun EmptyStateNeon() = EmptyStateShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun EmptyStateSun() = EmptyStateShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun AvatarDaylight() = AvatarShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun AvatarNeon() = AvatarShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun AvatarSun() = AvatarShowcase(ThemePref.HIGH_CONTRAST)

@PreviewTest @DsScreenshotPreviews @Composable fun ConfirmDialogDaylight() = ConfirmDialogShowcase(ThemePref.LIGHT)
@PreviewTest @DsScreenshotPreviews @Composable fun ConfirmDialogNeon() = ConfirmDialogShowcase(ThemePref.DARK)
@PreviewTest @DsScreenshotPreviews @Composable fun ConfirmDialogSun() = ConfirmDialogShowcase(ThemePref.HIGH_CONTRAST)
