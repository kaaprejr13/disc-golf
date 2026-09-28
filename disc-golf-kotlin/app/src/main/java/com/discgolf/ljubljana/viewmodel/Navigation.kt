package com.discgolf.ljubljana.viewmodel

import com.discgolf.ljubljana.data.Screen

/** How a navigation step changes the back stack. */
internal enum class Nav {
    /** Add the screen — or, if it's already further down, pop back to it (so "up" never loops). */
    PUSH,
    /** Swap the top screen (the in-round PLAY ⇄ ORDER_NEXT hops). */
    REPLACE,
    /** Start over from Home with just this screen on top (a finished round). */
    RESET
}

/** The back stack after moving to [to]. Always starts with HOME and ends with [to]. */
internal fun List<Screen>.navigate(to: Screen, how: Nav = Nav.PUSH): List<Screen> = when {
    to == Screen.HOME -> listOf(Screen.HOME)
    how == Nav.RESET -> listOf(Screen.HOME, to)
    how == Nav.REPLACE -> dropLast(1).ifEmpty { listOf(Screen.HOME) } + to
    to in this -> subList(0, indexOf(to) + 1)
    else -> this + to
}

/** The back stack after one step back; never empty (HOME stays). */
internal fun List<Screen>.popped(): List<Screen> = dropLast(1).ifEmpty { listOf(Screen.HOME) }
