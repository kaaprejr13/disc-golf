package com.discgolf.ljubljana.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner radii: chips 8, inner elements 12, tiles and cards 20, sheets 28. */
internal val DgShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** The spacing scale. Nothing in the redesign uses a value off this list. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    /** Minimum touch target (bigger on the Hole screen, where hands are busy). */
    val touch = 48.dp
    val touchLarge = 56.dp
}

/** Motion: fast, low-bounce springs; count-ups on hero numbers; celebrations only for rare moments. */
object Motion {
    /** Score digits and steppers. */
    fun <T> scoreSpring() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    /** Tiles and sheets entering. */
    fun <T> enterSpring() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    const val COUNT_UP_MS = 400
}
