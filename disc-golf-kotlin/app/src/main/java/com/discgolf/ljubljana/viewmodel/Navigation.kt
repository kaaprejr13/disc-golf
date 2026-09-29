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

// ── Bottom-bar tabs (Phase 5 app shell) ──────────────────────────────────────

/** The four bottom-bar destinations. */
enum class Tab { HOME, PLAY, STATS, CREW }

/** The screen each tab starts on. */
internal val Tab.root: Screen
    get() = when (this) {
        Tab.HOME -> Screen.HOME
        Tab.PLAY -> Screen.SELECT_COURSE
        Tab.STATS -> Screen.HISTORY
        Tab.CREW -> Screen.PLAYER_DETAIL
    }

/**
 * The tab a screen belongs to when it's opened as a destination of its own. Null for detail
 * screens (a round, a player, a course, a head-to-head): those open on top of whichever tab
 * you're in, so back returns to where you were.
 */
internal val Screen.homeTab: Tab?
    get() = when (this) {
        Screen.HOME, Screen.SETTINGS, Screen.MANAGE_COURSES, Screen.EDIT_COURSE,
        Screen.MANAGE_PLAYERS, Screen.TRASH -> Tab.HOME
        Screen.SELECT_COURSE, Screen.GAME_MODE, Screen.SETUP, Screen.ORDER, Screen.ORDER_NEXT,
        Screen.PLAY, Screen.SUMMARY -> Tab.PLAY
        Screen.HISTORY, Screen.LEADERBOARD, Screen.SEASON_WRAPPED -> Tab.STATS
        Screen.GAME_DETAIL, Screen.PLAYER_DETAIL, Screen.HEAD_TO_HEAD, Screen.COURSE_STATS -> null
    }

/** One back stack per tab; the visible screen is the top of the selected tab's stack. */
data class TabNav(
    val tab: Tab = Tab.HOME,
    val stacks: Map<Tab, List<Screen>> = Tab.entries.associateWith { listOf(it.root) }
) {
    val stack: List<Screen> get() = stacks.getValue(tab)
    val screen: Screen get() = stack.last()
}

/**
 * Open [to]. A screen that belongs to another tab switches to that tab first (Resume round on
 * Home lands in Play); a detail screen is pushed onto the current tab. The [Nav] rules are the
 * single-stack ones, applied within the tab.
 */
internal fun TabNav.go(to: Screen, how: Nav = Nav.PUSH): TabNav {
    val target = to.homeTab ?: tab
    val base = stacks.getValue(target)
    val next = when {
        to == target.root -> listOf(target.root)
        how == Nav.RESET -> listOf(target.root, to)
        how == Nav.REPLACE -> base.dropLast(1).ifEmpty { listOf(target.root) } + to
        to in base -> base.subList(0, base.indexOf(to) + 1)
        else -> base + to
    }
    return copy(tab = target, stacks = stacks + (target to next))
}

/** Tapping a tab switches to it with its history intact; tapping the selected tab again goes to its root. */
internal fun TabNav.select(t: Tab): TabNav =
    if (t == tab) copy(stacks = stacks + (t to listOf(t.root))) else copy(tab = t)

/** Start [t] over from its root (e.g. Play after a finished round). */
internal fun TabNav.resetTab(t: Tab): TabNav = copy(stacks = stacks + (t to listOf(t.root)))

/** One step back: pop within the tab; at a tab's root, go Home; null at Home's root (leave the app). */
internal fun TabNav.back(): TabNav? = when {
    stack.size > 1 -> copy(stacks = stacks + (tab to stack.dropLast(1)))
    tab != Tab.HOME -> copy(tab = Tab.HOME)
    else -> null
}
