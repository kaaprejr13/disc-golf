package com.discgolf.ljubljana.ui.screens.wrapped

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.components.ds.PreviewLanguage
import com.discgolf.ljubljana.ui.components.ds.ShareFormat
import com.discgolf.ljubljana.ui.screens.crew.PhonePreviews
import com.discgolf.ljubljana.ui.theme.DiscGolfTheme

// Season Wrapped (canvas: Wrapped-1/2/3) and the share formats (Share-Formats).

private val slides = listOf(
    WrapSlide.Intro(2026, "Disc Golf Ljubljana", "Apr – Jun", 8, 7, 38, 2849, 75),
    WrapSlide.Record("Aleks", "18 Apr", 61, 3, 58, listOf(3, 3, 4, 3, 3, 2, 3, 4, 4, 3, 2, 3, 4, 4, 3, 4, 3, 4), listOf(3, 3, 3, 3, 3, 3, 3, 3, 4, 3, 3, 3, 3, 4, 3, 3, 4, 4)),
    WrapSlide.Champion(false, "Aleks", "38", "8 wins from 8 rounds", listOf(Triple(2, "Bodo", "18" to 1), Triple(3, "Ted", "18" to 1), Triple(4, "Bert", "18" to -2)), "20 points back", 2026),
)

@Composable
private fun Story(i: Int) {
    PreviewLanguage()
    DiscGolfTheme(ThemePref.LIGHT) { WrappedScreen(slides, i, {}, {}, {}) }
}

@PreviewTest @PhonePreviews @Composable fun WrappedIntro() = Story(0)
@PreviewTest @PhonePreviews @Composable fun WrappedRecord() = Story(1)
@PreviewTest @PhonePreviews @Composable fun WrappedChampion() = Story(2)

private val poster = RoundPosterUi("13 Jun", "Disc Golf Ljubljana", "Aleks", 62, 4, 12,
    listOf(Triple(1, "Aleks", 62), Triple(2, "Ted", 74), Triple(3, "Bodo", 78)), "Curb Stomp" to "Won by 8+ strokes",
    listOf(0, -1, 0, 1, 0, 0, 0, 0, 1, 0, 1, 0, 1, 1, 0, 1, 0, 0))

@Composable
private fun PosterAt(format: ShareFormat) {
    PreviewLanguage()
    DiscGolfTheme(ThemePref.LIGHT) { Box(Modifier.size(format.widthDp, format.heightDp)) { RoundPoster(poster, format) } }
}

@PreviewTest @Preview(widthDp = 360, heightDp = 360) @Composable fun PosterSquare() = PosterAt(ShareFormat.SQUARE)
@PreviewTest @Preview(widthDp = 360, heightDp = 450) @Composable fun PosterPortrait() = PosterAt(ShareFormat.PORTRAIT)
@PreviewTest @Preview(widthDp = 360, heightDp = 640) @Composable fun PosterStory() = PosterAt(ShareFormat.STORY)
