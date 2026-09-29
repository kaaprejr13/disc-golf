package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Space

/** The DGR band as a word on its colour ("Great"), beside a big DGR number that already shows the value. */
@Composable
fun BandChip(dgr: Float, modifier: Modifier = Modifier) {
    if (dgr.isNaN()) return
    val band = RatingBand.of(dgr)
    val scores = DgTheme.scores
    Text(
        ScoreStrings.bandName(band),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = scores.onPill,
        modifier = modifier.background(scores.forBand(band), RoundedCornerShape(6.dp)).padding(horizontal = Space.s, vertical = 2.dp),
    )
}
