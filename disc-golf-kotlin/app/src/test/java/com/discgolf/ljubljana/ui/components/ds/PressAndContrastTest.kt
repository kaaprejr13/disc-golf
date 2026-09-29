package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.discgolf.ljubljana.ui.theme.ThemeMode
import com.discgolf.ljubljana.ui.theme.relParTenthsSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** The sticker press maths, and the contrast promises the score colours make in all three looks. */
class PressAndContrastTest {

    // ── Press button ────────────────────────────────────────────────────────

    /**
     * Any sink the spring can report — including values from an interrupted animation, and a
     * press released just as the button is disabled — gives non-negative paddings (Compose throws
     * on a negative one) that always add up to the full edge, so the button never changes size.
     */
    @Test fun pressInsetsNeverGoNegativeAndKeepTheSize() {
        val sinks: List<Dp> = listOf((-3).dp, (-0.01).dp, 0.dp, 0.5.dp, 1.dp, PressTravel, 2.5.dp, 4.dp, 10.dp)
        for (sink in sinks) {
            val (top, edge) = pressInsets(sink)
            assertTrue("top for $sink", top >= 0.dp)
            assertTrue("edge for $sink", edge >= PressOutline)
            assertEquals("size for $sink", PressEdge.value, (top + edge).value, 0.0001f)
        }
        assertEquals(0.dp to PressEdge, pressInsets(0.dp))           // at rest: the full edge
        assertEquals(PressTravel to PressOutline, pressInsets(PressTravel)) // pressed / disabled: flat
    }

    /**
     * Ink by day; on the dark grounds a darker shade of the face, which ink would vanish into.
     * The edge is a depth cue, not what identifies the button (its face and label do), so it only
     * has to stand clear of both the ground below and the face above — for every currency.
     */
    @Test fun pressEdgeIsInkByDayAndTheFaceDarkenedAtNight() {
        val day = ThemeMode.DAYLIGHT
        assertEquals(day.accents.ink, pressEdgeColor(day.accents.gold, day.accents.ink, ground = day.scheme.background))
        for (mode in listOf(ThemeMode.NEON, ThemeMode.SUN)) {
            val a = mode.accents
            for (face in listOf(a.gold, a.streak, a.beer, a.belt, Color.White)) {
                val edge = pressEdgeColor(face, a.ink, ground = mode.scheme.background)
                assertNotEquals(a.ink, edge)
                assertTrue("$mode ${hex(face)}: edge ${hex(edge)} vs ground ${contrast(edge, mode.scheme.background)}",
                    contrast(edge, mode.scheme.background) >= 2f)
                assertTrue("$mode ${hex(face)}: face vs edge ${contrast(face, edge)}", contrast(face, edge) >= 1.5f)
                assertTrue("$mode edge must be darker than the face", luminance(edge) < luminance(face))
            }
        }
    }

    // ── Score colours ───────────────────────────────────────────────────────

    /**
     * Every score hue as text: on its own container tint (a ScoreGlyph), on the card and on the
     * ground; and the pill text on every band fill. All at least 4.5:1, in every look.
     */
    @Test fun scoreColoursReadInEveryLook() {
        val failures = mutableListOf<String>()
        fun check(what: String, fg: Color, bg: Color) {
            val c = contrast(fg, bg)
            if (c < 4.5f) failures += "$what: ${hex(fg)} on ${hex(bg)} = ${"%.2f".format(c)}"
        }
        for (mode in ThemeMode.entries) {
            val s = mode.scores
            val scheme = mode.scheme
            val pairs = listOf(
                s.eagle to s.eagleContainer, s.birdie to s.birdieContainer, s.par to s.parContainer,
                s.bogey to s.bogeyContainer, s.double to s.doubleContainer,
            )
            for ((hue, container) in pairs) {
                for (surface in listOf(scheme.background, scheme.surfaceContainerLowest, scheme.surfaceContainer)) {
                    check("$mode on its container", hue, over(container, surface))
                    check("$mode on the surface", hue, surface)
                }
                check("$mode pill text", s.onPill, hue)
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** "0.0" is par-coloured: the sign is taken from the value as shown to one decimal. */
    @Test fun averageAgainstParTakesItsColourFromTheShownValue() {
        assertEquals(0, relParTenthsSign(0.03f))
        assertEquals(0, relParTenthsSign(-0.04f))
        assertEquals(1, relParTenthsSign(0.06f))
        assertEquals(-1, relParTenthsSign(-0.06f))
        assertEquals(1, relParTenthsSign(1.74f))
    }

    // ── WCAG helpers ────────────────────────────────────────────────────────

    /** [top] (possibly translucent) blended over opaque [bottom], as the screen draws it. */
    private fun over(top: Color, bottom: Color): Color {
        val a = top.alpha
        return Color(
            red = top.red * a + bottom.red * (1 - a),
            green = top.green * a + bottom.green * (1 - a),
            blue = top.blue * a + bottom.blue * (1 - a),
        )
    }

    private fun channel(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Float {
        val la = luminance(a)
        val lb = luminance(b)
        return ((max(la, lb) + 0.05) / (min(la, lb) + 0.05)).toFloat()
    }

    private fun hex(c: Color) = "#%02X%02X%02X".format((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
}
