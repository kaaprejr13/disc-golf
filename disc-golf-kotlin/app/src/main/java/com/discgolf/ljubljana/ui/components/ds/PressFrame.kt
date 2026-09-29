package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp

// The sticker-arcade frame shared by PressButton and the stickers: an ink shape with the face
// inset by the outline on three sides and by a thicker press edge underneath.

/**
 * The colour of the press edge under a sticker face. By day it is the ink itself, as on the
 * canvas. On a dark ground ink is about 1.1:1 against the pitch, so the edge would vanish and the
 * sticker would look flat; there the edge is the face's own colour, darkened (30 % toward black,
 * mixed in Oklab), which still reads as the underside of the same sticker and stays clear of the
 * ground even for the darkest currency, the belt purple.
 */
internal fun pressEdgeColor(face: Color, ink: Color, ground: Color): Color =
    if (ground.luminance() > 0.5f) ink else lerp(face, Color.Black, 0.3f)

/**
 * Draws the ink frame behind this node and insets the content by [outline] on three sides and
 * by [bottom] underneath, where the face sits. [edge] fills the band under the face (the press
 * edge); where it equals the ink the frame is one solid shape. [corner] is the outer radius; the
 * edge band tucks in behind the face's rounded bottom corners so no ink shows through there.
 */
internal fun Modifier.pressFrame(ink: Color, edge: Color, outline: Dp, bottom: Dp, corner: Dp): Modifier =
    this
        .drawBehind {
            val outer = corner.toPx()
            drawRoundRect(ink, cornerRadius = CornerRadius(outer))
            val o = outline.toPx()
            val b = bottom.toPx()
            if (edge != ink && b > o) {
                val inner = (outer - o).coerceAtLeast(0f)
                val top = (size.height - b - inner).coerceAtLeast(o)
                drawRoundRect(
                    color = edge,
                    topLeft = Offset(o, top),
                    size = Size(size.width - 2 * o, size.height - o - top),
                    cornerRadius = CornerRadius(inner),
                )
            }
        }
        .padding(start = outline, top = outline, end = outline, bottom = bottom)
