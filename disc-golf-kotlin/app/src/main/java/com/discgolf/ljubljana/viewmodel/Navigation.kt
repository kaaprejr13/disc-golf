package com.discgolf.ljubljana.viewmodel

import com.discgolf.ljubljana.data.Screen

/** How a navigation step changes the back stack. */
internal enum class Nav {
    /** Add the screen — or, if it's already further down, pop back to it (so "up" never loops). */
    PUSH,
    /** Swap the top screen (a resumed round's hole screen becomes the tee order on back). */
    REPLACE,
    /** Start the tab over from its root with just this screen on top (a finished round). */
    RESET
}

// ── Bottom-bar tabs ──────────────────────────────────────────────────────────

/** The Stats tab's three views (canvas: Stats-Table, Stats-Rounds, Stats-Courses). */
enum class StatsTab { TABLE, ROUNDS, COURSES }

/** The four bottom-bar destinations. */
enum class Tab { HOME, PLAY, STATS, CREW }

/** The screen each tab starts on. */
internal val Tab.root: Screen
    get() = when (this) {
        Tab.HOME -> Screen.HOME
        Tab.PLAY -> Screen.NEW_ROUND
        // The canvas' Stats tab lands on the season table.
        Tab.STATS -> Screen.LEADERBOARD
        Tab.CREW -> Screen.CREW
    }

/**
 * The tab a screen belongs to when it's opened as a destination of its own. Null for detail
 * screens (a round, a player, a course, a head-to-head, the manage and trash pages): those open
 * on top of whichever tab you're in, so back returns to where you were.
 */
internal val Screen.homeTab: Tab?
    get() = when (this) {
        Screen.HOME, Screen.SETTINGS -> Tab.HOME
        Screen.NEW_ROUND, Screen.ORDER,
        Screen.PLAY, Screen.SUMMARY -> Tab.PLAY
        Screen.LEADERBOARD, Screen.BANTER, Screen.HALL_OF_CHAMPIONS, Screen.SEASON_WRAPPED -> Tab.STATS
        Screen.CREW -> Tab.CREW
        Screen.GAME_DETAIL, Screen.PLAYER_DETAIL, Screen.HEAD_TO_HEAD,
        Screen.MANAGE_PLAYERS, Screen.MANAGE_COURSES, Screen.EDIT_COURSE, Screen.TRASH -> null
    }

/**
 * Whether the bottom bar shows on a screen. Not while a round is being played (the tee order
 * and the hole screen: the round has its own way out) and not on the full-bleed Wrapped poster.
 */
internal val Screen.showsBottomBar: Boolean
    get() = this != Screen.ORDER && this != Screen.PLAY && this != Screen.SEASON_WRAPPED

/**
 * What a screen shows, for the screens that show one particular thing: whose profile, which
 * round, which course, which rival. Kept with the stack entry, so each tab comes back to the
 * player or round it was showing even after another tab opened a different one.
 */
data class DestArgs(
    val player: String? = null,
    val gameId: Long? = null,
    val courseId: String? = null,
    val opponent: String? = null,
)

/** One back-stack entry: a screen and what it shows. */
data class Dest(val screen: Screen, val args: DestArgs = DestArgs())

/** One back stack per tab; the visible screen is the top of the selected tab's stack. */
data class TabNav(
    val tab: Tab = Tab.HOME,
    val stacks: Map<Tab, List<Dest>> = Tab.entries.associateWith { listOf(Dest(it.root)) },
) {
    val stack: List<Dest> get() = stacks.getValue(tab)
    val dest: Dest get() = stack.last()
    val screen: Screen get() = dest.screen

    /** True on a tab's first screen, where there is no "up" (the bar is the way out). */
    val atTabRoot: Boolean get() = stack.size == 1
}

/**
 * Open [to] (showing [args]). A screen that belongs to another tab switches to that tab and
 * starts it from its root — a fresh destination, not whatever was left there — so "Leaderboard"
 * from Home or "History" from the match report land where the bar would. A detail screen is
 * pushed onto the current tab. Within a tab: RESET starts from the root, REPLACE swaps the top,
 * and PUSH of a screen already on the stack pops back to it (with the new args).
 */
internal fun TabNav.go(to: Screen, how: Nav = Nav.PUSH, args: DestArgs = DestArgs()): TabNav {
    val target = to.homeTab ?: tab
    val base = if (target == tab) stacks.getValue(target) else listOf(Dest(target.root))
    val entry = Dest(to, args)
    val next = when {
        to == target.root -> listOf(entry)
        how == Nav.RESET -> listOf(Dest(target.root), entry)
        how == Nav.REPLACE -> base.dropLast(1).ifEmpty { listOf(Dest(target.root)) } + entry
        else -> {
            val at = base.indexOfFirst { it.screen == to }
            if (at >= 0) base.subList(0, at) + entry else base + entry
        }
    }
    return copy(tab = target, stacks = stacks + (target to next))
}

/** Tapping a tab switches to it with its history intact; tapping the selected tab again goes to its root. */
internal fun TabNav.select(t: Tab): TabNav =
    if (t == tab) resetTab(t) else copy(tab = t)

/** Start [t] over from its root (e.g. Play after a finished round). */
internal fun TabNav.resetTab(t: Tab): TabNav = copy(stacks = stacks + (t to listOf(Dest(t.root))))

/** One step back: pop within the tab; at a tab's root, go Home; null at Home's root (leave the app). */
internal fun TabNav.back(): TabNav? = when {
    stack.size > 1 -> copy(stacks = stacks + (tab to stack.dropLast(1)))
    tab != Tab.HOME -> copy(tab = Tab.HOME)
    else -> null
}

/** What system back does. */
internal sealed interface BackStep {
    /** Move to this navigation state. */
    data class To(val nav: TabNav) : BackStep
    /** Nothing left to go back to: let Android close the app. */
    data object LeaveApp : BackStep
    /** The screen asks first (undoing a hole); the shell must not handle it. */
    data object ScreenHandlesIt : BackStep
}

/**
 * System back and every on-screen back arrow, as one pure rule so each case is tested. The round
 * keeps its own rules: after hole 1 the hole screen handles back itself (it offers to leave the
 * round); on hole 1 back returns to the tee order. From the match report back goes Home and
 * the Play tab starts over, so the next Play tap sets up a new round instead of showing the old
 * report. Everything else pops (see [TabNav.back]).
 */
internal fun TabNav.backFrom(currentHole: Int): BackStep = when (screen) {
    Screen.PLAY ->
        if (currentHole > 1) BackStep.ScreenHandlesIt
        else BackStep.To(if (stack.any { it.screen == Screen.ORDER }) go(Screen.ORDER) else go(Screen.ORDER, Nav.REPLACE))
    Screen.SUMMARY -> BackStep.To(resetTab(Tab.PLAY).go(Screen.HOME))
    else -> back()?.let { BackStep.To(it) } ?: BackStep.LeaveApp
}

/**
 * Whether the app shell takes system back here. Not at Home's root (Android closes the app) and
 * not where the screen asks first — its own BackHandler must be the only one listening there.
 */
internal fun TabNav.shellTakesBack(currentHole: Int): Boolean = backFrom(currentHole) is BackStep.To
