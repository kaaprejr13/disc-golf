package com.discgolf.ljubljana.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.discgolf.ljubljana.data.*
import com.discgolf.ljubljana.data.stats.AcePot
import com.discgolf.ljubljana.data.stats.FeedItem
import com.discgolf.ljubljana.data.stats.MonthlyChallenge
import com.discgolf.ljubljana.data.stats.isSeeded
import com.discgolf.ljubljana.data.stats.markSeen
import com.discgolf.ljubljana.data.stats.monthlyChallenge
import com.discgolf.ljubljana.data.stats.sinceLastSeen
import com.discgolf.ljubljana.data.stats.unseenCount
import com.discgolf.ljubljana.data.stats.FunText
import com.discgolf.ljubljana.data.stats.Moment
import com.discgolf.ljubljana.data.stats.StatsEngine
import com.discgolf.ljubljana.data.stats.acePot
import com.discgolf.ljubljana.data.stats.holeIntel
import com.discgolf.ljubljana.data.stats.momentOf
import com.discgolf.ljubljana.util.AppNightMode
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * Outcome of a sync attempt, surfaced to the UI for a toast / status line.
 * [BUSY] = another sync was already running (the trigger is remembered and re-fired, so this
 * is not a failure). [OUTDATED] = the group is on a newer app version than this build.
 */
enum class SyncResult { SUCCESS, FAILED, NOT_CONFIGURED, BUSY, OUTDATED }

/** Whether a sync setup was accepted (and a connection test started), or why not. */
enum class SyncSetup { STARTED, BAD_CODE, INSECURE_URL }

data class GameState(
    // Where you are: one back stack per bottom-bar tab (see Navigation.kt). Screens still read
    // their arguments from selectedGame / selectedPlayer / …; each stack entry also keeps its
    // own copy, which is put back when a tab or a back step returns to it.
    val nav: TabNav = TabNav(),
    // Game
    val activeCourse: CourseData? = null,
    val players: List<String> = emptyList(),
    val throwOrder: List<String> = emptyList(),
    val scores: Map<String, List<Int>> = emptyMap(),
    val holeScores: Map<String, Int> = emptyMap(),
    val currentHole: Int = 1,
    val throwOrderHistory: List<List<String>> = emptyList(), // tee order per saved hole, for undo
    val challengerMode: ChallengerMode? = null, // null = normal
    val jokerHoles: List<Int> = emptyList(), // for JOKER_HOLES mode
    val playingHoles: List<HoleData> = emptyList(), // actual holes being played
    val halfRound: String? = null, // null=full, "first", "second", "reverse"
    val setupFormat: RoundFormat = RoundFormat.FULL, // the new-round screen's format choice
    // Persistent data
    val courses: List<CourseData> = emptyList(),
    val savedPlayers: List<String> = emptyList(),
    val gameHistory: List<GameRecord> = emptyList(),
    val trash: List<TrashedItem> = emptyList(),
    // Editing
    val editingCourse: CourseData? = null,
    val selectedGame: GameRecord? = null,
    val selectedPlayer: String? = null, // for PLAYER_DETAIL
    val statsCourseId: String? = null,  // the course the Stats › Courses tab shows
    val statsTab: StatsTab = StatsTab.TABLE,
    val statsSeason: Int? = null,       // null = the season in progress
    val lang: Lang = Lang.EN,
    val themePref: ThemePref = ThemePref.SYSTEM,
    val primaryPlayer: String? = null, // player who owns this phone (personalises Home)
    val seasonGoals: Map<String, SeasonGoal> = emptyMap(),
    val remindersEnabled: Boolean = false,
    val strobeMode: Boolean = false,
    val handicapEnabled: Boolean = false,
    val h2hOpponent: String? = null, // for HEAD_TO_HEAD
    val resumable: ActiveGame? = null, // an interrupted round offered for resume on the Home screen
    val predictions: Map<String, PodiumPick> = emptyMap(), // pre-round podium predictions (predictor → pick)
    // The round just saved by submitHole, for the Summary screen. History order can change under
    // it (a sync can slip in a newer round from another phone), so never use gameHistory.first().
    val finishedGameId: Long? = null,
    // Some stored data couldn't be read and was quarantined; sync and auto-backup are paused.
    val dataProblem: Boolean = false,
    // Group sync
    val syncConfigured: Boolean = false,
    val syncing: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val onboarded: Boolean = true,           // false until the first-run flow is done (this phone)
    val seenKeys: Set<String> = emptySet(),  // rounds the Home feed has already shown (this phone)
) {
    /** The screen on show: the top of the selected tab's stack. */
    val screen: Screen get() = nav.screen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GameRepository.get(application)
    private val gson = Gson()
    private val _state = MutableStateFlow(GameState())

    // Stats are computed by a pure engine over the stored data. One engine is reused while the
    // history, courses and roster are unchanged (and it's under a minute old, for date windows).
    private var statsCache: StatsEngine? = null
    private fun stats(): StatsEngine {
        val s = _state.value
        val c = statsCache
        if (c != null && c.history === s.gameHistory && c.courses === s.courses &&
            c.savedPlayers === s.savedPlayers && System.currentTimeMillis() - c.now < 60_000
        ) return c
        return StatsEngine(s.gameHistory, s.courses, s.savedPlayers).also { statsCache = it }
    }
    val state: StateFlow<GameState> = _state.asStateFlow()

    init {
        val savedLang = repo.loadLang()
        S.lang = savedLang
        _state.value = _state.value.copy(
            courses = repo.loadCourses(),
            savedPlayers = repo.loadPlayers(),
            gameHistory = repo.loadHistory(),
            trash = repo.loadTrash(),
            lang = savedLang,
            themePref = repo.loadThemePref(),
            primaryPlayer = repo.loadPrimaryPlayer(),
            seasonGoals = repo.loadGoals(),
            remindersEnabled = repo.loadRemindersEnabled(),
            handicapEnabled = repo.loadHandicapEnabled(),
            // A phone upgraded from 1.1 may have strobe saved as on without ever having seen
            // the flashing-lights warning; keep it off until the warning has been accepted.
            strobeMode = repo.loadStrobe() && repo.loadStrobeWarned(),
            resumable = repo.loadActiveGame(),
            syncConfigured = repo.isSyncConfigured(),
            lastSyncedAt = repo.loadLastSyncedAt(),
            dataProblem = repo.hasLoadErrors(),
            // A phone that already has its player picked skips the first run.
            onboarded = repo.loadOnboarded() || repo.loadPrimaryPlayer() != null,
        )
        // The feed announces rounds from other phones; everything already here is old news.
        val seen = repo.loadSeenKeys()
        _state.value = _state.value.copy(
            seenKeys = if (isSeeded(seen)) seen else markSeen(seen, _state.value.gameHistory).also { repo.saveSeenKeys(it) }
        )
        // Splash and window colours follow the saved theme. Re-applied on every start: after an
        // update, or a reinstall restored from Android backup, the preference exists but the
        // system's copy doesn't yet (a repeat of the stored value is a no-op).
        AppNightMode.apply(application, _state.value.themePref)
        publishWidgets()
        // No sync here: MainActivity's ON_START (onAppForeground) already fires one on launch,
        // and a second concurrent trigger only doubled the server's snapshot churn.
    }

    /** The user has seen the unreadable-data notice: resume sync and auto-backup. */
    fun acknowledgeDataProblem() {
        repo.acknowledgeLoadErrors()
        _state.value = _state.value.copy(dataProblem = false)
        maybeSync()
    }

    /** Copies of stored data that couldn't be read, for sharing with whoever can repair them. */
    fun quarantinedFiles(): List<java.io.File> = repo.quarantinedFiles()

    // ── Crash-safe resume ──────────────────────────────────────────────────
    /** Snapshot the live in-progress round to disk. No-op unless a round is underway. */
    private fun persistActiveGame() {
        val s = _state.value
        val course = s.activeCourse ?: return
        if (s.playingHoles.isEmpty() || s.throwOrder.isEmpty()) return
        repo.saveActiveGame(ActiveGame(
            activeCourse = course,
            players = s.players,
            throwOrder = s.throwOrder,
            scores = s.scores,
            holeScores = s.holeScores,
            currentHole = s.currentHole,
            challengerModeId = s.challengerMode?.id,
            jokerHoles = s.jokerHoles,
            playingHoles = s.playingHoles,
            halfRound = s.halfRound,
            predictions = s.predictions,
            savedAt = System.currentTimeMillis(),
            throwOrderHistory = s.throwOrderHistory
        ))
        publishWidgets()
    }

    /** Restore the offered interrupted round into live state and jump to the Play screen. */
    fun resumeGame() {
        val g = _state.value.resumable ?: return
        _state.value = _state.value.copy(
            activeCourse = g.activeCourse,
            players = g.players,
            throwOrder = g.throwOrder,
            scores = g.scores,
            holeScores = g.holeScores,
            currentHole = g.currentHole,
            challengerMode = ChallengerMode.fromId(g.challengerModeId),
            jokerHoles = g.jokerHoles,
            playingHoles = g.playingHoles,
            halfRound = g.halfRound,
            predictions = g.predictions,
            throwOrderHistory = g.throwOrderHistory,
            resumable = null
        ).goTo(Screen.PLAY)
    }

    /** Throw away the offered interrupted round. */
    fun discardResumable() {
        repo.clearActiveGame()
        publishWidgets()
        _state.value = _state.value.copy(resumable = null)
    }

    fun navigateTo(screen: Screen) {
        _state.value = _state.value.goTo(screen)
    }

    /** Open [to]; the entry remembers what it shows (the selected* fields just set by the caller). */
    private fun GameState.goTo(to: Screen, how: Nav = Nav.PUSH): GameState =
        copy(nav = nav.go(to, how, argsFor(to)))

    private fun GameState.argsFor(screen: Screen): DestArgs = when (screen) {
        Screen.PLAYER_DETAIL -> DestArgs(player = selectedPlayer)
        Screen.GAME_DETAIL -> DestArgs(gameId = selectedGame?.id)
        Screen.HEAD_TO_HEAD -> DestArgs(player = selectedPlayer, opponent = h2hOpponent)
        else -> DestArgs()
    }

    /**
     * Show [next], putting back what its top entry was showing: Stats' player page must still be
     * Bodo after Crew opened Aleks. A round that has since been edited is shown as edited (looked
     * up by id); one that is gone keeps the last copy the screen had.
     */
    private fun GameState.showing(next: TabNav): GameState {
        val a = next.dest.args
        return when (next.screen) {
            Screen.PLAYER_DETAIL -> copy(nav = next, selectedPlayer = a.player ?: selectedPlayer)
            Screen.GAME_DETAIL -> copy(nav = next, selectedGame = gameHistory.find { it.id == a.gameId } ?: selectedGame)
            Screen.HEAD_TO_HEAD -> copy(nav = next, selectedPlayer = a.player ?: selectedPlayer, h2hOpponent = a.opponent ?: h2hOpponent)
            else -> copy(nav = next)
        }
    }

    /** A bottom-bar tap: that tab as it was left, or its first screen when it is already selected. */
    fun selectTab(tab: Tab) {
        val s = _state.value
        _state.value = s.showing(s.nav.select(tab))
    }

    /**
     * System back and every on-screen back arrow ([backFrom] has the rules): pops within the
     * tab, so a player opened from the table goes back to the table; a tab's first screen goes
     * Home. Mid-round the hole and between-holes screens ask before undoing a hole themselves.
     */
    fun back() {
        val s = _state.value
        val step = s.nav.backFrom(s.currentHole)
        if (step is BackStep.To) _state.value = s.showing(step.nav)
    }

    fun setLanguage(lang: Lang) {
        S.lang = lang
        // The engine caches text it formats (head-to-head meeting dates), so it must not
        // outlive the language it was built in.
        statsCache = null
        repo.saveLang(lang)
        _state.value = _state.value.copy(lang = lang)
        publishWidgets()
    }

    fun setThemePref(pref: ThemePref) {
        repo.saveThemePref(pref)
        _state.value = _state.value.copy(themePref = pref)
        AppNightMode.apply(getApplication(), pref)
    }

    fun setPrimaryPlayer(name: String?) {
        repo.savePrimaryPlayer(name)
        _state.value = _state.value.copy(primaryPlayer = name)
        publishWidgets()
    }

    // ── Home-screen widgets ─────────────────────────────────────────────────
    private var widgetJob: kotlinx.coroutines.Job? = null

    /**
     * Save the widgets' snapshot and redraw them, at most once per burst of changes (a hole
     * saved, a round finished, a sync, the player or language changed).
     */
    private fun publishWidgets() {
        widgetJob?.cancel()
        widgetJob = viewModelScope.launch {
            kotlinx.coroutines.delay(400)
            val app = getApplication<Application>()
            val snapshot = try {
                val s = _state.value
                val active = repo.loadActiveGame()
                val intel = active?.let { g ->
                    val h = g.playingHoles.getOrNull(g.currentHole - 1) ?: return@let null
                    FunText.holeIntelLine(holeIntel(s.gameHistory, g.activeCourse.id, h.number, s.primaryPlayer))
                }
                val table = stats().getSeasonTable(com.discgolf.ljubljana.data.stats.Season.of(System.currentTimeMillis()))
                val form = s.primaryPlayer?.takeIf { it in s.savedPlayers }?.let { getPlayerDetail(it).stats.latestForm }
                widgetSnapshot(table, s.primaryPlayer, form, active, intel, s.lang)
            } catch (e: Exception) { return@launch }
            com.discgolf.ljubljana.widget.WidgetStore.save(app, snapshot)
            runCatching { com.discgolf.ljubljana.widget.WidgetStore.updateAll(app) }
        }
    }

    /** A widget was tapped: open the season table, the paused round, or a new round. */
    fun openFromWidget(target: String) {
        when (target) {
            "stats" -> openLeaderboard()
            "resume" -> when {
                _state.value.resumable != null -> resumeGame()
                repo.loadActiveGame() != null && _state.value.playingHoles.isNotEmpty() -> _state.value = _state.value.goTo(Screen.PLAY)
                else -> navigateTo(Screen.NEW_ROUND)
            }
            "play" -> navigateTo(Screen.NEW_ROUND)
        }
    }

    // ── Home ────────────────────────────────────────────────────────────────

    /** Rounds from other phones since Home last showed them, newest first. */
    fun homeFeed(): List<FeedItem> {
        val s = _state.value
        return sinceLastSeen(s.gameHistory, s.courses, s.savedPlayers, s.seenKeys, repo.deviceId(), System.currentTimeMillis())
    }

    fun unseenRounds(): Int = _state.value.let { unseenCount(it.gameHistory, it.seenKeys, repo.deviceId()) }

    /** Home was looked at: its feed items are no longer news. */
    fun markFeedSeen() {
        val s = _state.value
        val next = markSeen(s.seenKeys, s.gameHistory)
        if (next == s.seenKeys) return
        repo.saveSeenKeys(next)
        _state.value = s.copy(seenKeys = next)
    }

    /** This month's group challenge. */
    fun currentChallenge(): MonthlyChallenge {
        val s = _state.value
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
        return monthlyChallenge(s.gameHistory, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, now, s.courses)
    }

    /** The first run is done (or skipped): Home from now on. */
    fun finishOnboarding() {
        repo.saveOnboarded()
        _state.value = _state.value.copy(onboarded = true)
    }

    // ── Season goals ────────────────────────────────────────────────────────
    fun setGoal(player: String, target: Int) {
        val goals = _state.value.seasonGoals + (player to SeasonGoal(target.coerceAtLeast(1)))
        repo.saveGoals(goals)
        _state.value = _state.value.copy(seasonGoals = goals)
    }

    fun clearGoal(player: String) {
        val goals = _state.value.seasonGoals - player
        repo.saveGoals(goals)
        _state.value = _state.value.copy(seasonGoals = goals)
    }

    /** Progress on [player]'s season goal (rounds played this calendar year), or null if unset. */
    fun getGoalProgress(player: String): GoalProgress? {
        val goal = _state.value.seasonGoals[player] ?: return null
        val rounds = getLeaderboard(SeasonRange.THIS_YEAR).find { it.name == player }?.rounds ?: 0
        return GoalProgress(rounds, goal.target)
    }

    // ── Reminders ───────────────────────────────────────────────────────────
    fun setRemindersEnabled(on: Boolean) {
        repo.saveRemindersEnabled(on)
        _state.value = _state.value.copy(remindersEnabled = on)
        Reminders.applyEnabled(getApplication(), on)
    }

    fun toggleStrobe() {
        val on = !_state.value.strobeMode
        // Never switch it on without the photosensitivity warning having been accepted.
        if (on && !repo.loadStrobeWarned()) return
        repo.saveStrobe(on)
        _state.value = _state.value.copy(strobeMode = on)
    }

    /** True once the user has accepted the flashing-lights warning on this phone. */
    fun strobeWarned(): Boolean = repo.loadStrobeWarned()

    /** The user accepted the warning: remember that, then switch strobe on. */
    fun acceptStrobeWarning() {
        repo.saveStrobeWarned()
        if (!_state.value.strobeMode) toggleStrobe()
    }

    fun getWinStreak(player: String): Int = stats().getWinStreak(player)

    fun getPlayStreak(player: String): Int = stats().getPlayStreak(player)

    /** Aggregated data for the Home "season pulse" dashboard (safe when data is sparse). */
    fun getDashboard(): DashboardData {
        val s = _state.value
        val leader = getLeaderboard(SeasonRange.THIS_YEAR).maxByOrNull { it.points }
        val primary = s.primaryPlayer?.takeIf { it in s.savedPlayers }
        var form: Float? = null
        var trend: List<Float> = emptyList()
        var win = 0
        var weeks = 0
        var milestone: EarnedAchievement? = null
        if (primary != null) {
            val detail = getPlayerDetail(primary)
            if (detail.rounds.isNotEmpty()) {
                form = detail.stats.latestForm
                trend = detail.ratingTrend
                win = getWinStreak(primary)
                weeks = getPlayStreak(primary)
                val cid = detail.holeCourseId ?: s.courses.firstOrNull()?.id
                if (cid != null) {
                    val locked = getAchievements(primary, cid).filter { !it.unlocked }
                    milestone = locked.filter { it.current > 0 }.maxByOrNull { it.fraction }
                        ?: locked.firstOrNull()
                }
            }
        }
        return DashboardData(leader, primary, form, trend, win, weeks, milestone, s.gameHistory.size)
    }

    fun setHandicapEnabled(on: Boolean) {
        repo.saveHandicapEnabled(on)
        _state.value = _state.value.copy(handicapEnabled = on)
    }

    // ── Course Management ────────────────────────────────────────────────

    fun startNewCourse() {
        _state.value = _state.value.copy(
            editingCourse = CourseData(id = CourseData.newId(), name = "", holes = (1..18).map { HoleData(it, 3, 100, 3) })
        ).goTo(Screen.EDIT_COURSE)
    }

    fun editCourse(course: CourseData) {
        _state.value = _state.value.copy(editingCourse = course).goTo(Screen.EDIT_COURSE)
    }

    fun updateEditingCourseName(name: String) {
        _state.value.editingCourse?.let {
            _state.value = _state.value.copy(editingCourse = it.copy(name = name))
        }
    }

    fun updateEditingHoleCount(count: Int) {
        val course = _state.value.editingCourse ?: return
        val clamped = count.coerceIn(1, 36)
        val current = course.holes
        val newHoles = if (clamped > current.size) {
            current + ((current.size + 1)..clamped).map { HoleData(it, 3, 100, 3) }
        } else {
            current.take(clamped)
        }
        _state.value = _state.value.copy(editingCourse = course.copy(holes = newHoles))
    }

    fun updateEditingHole(index: Int, par: Int? = null, distance: Int? = null, difficulty: Int? = null) {
        val course = _state.value.editingCourse ?: return
        val holes = course.holes.toMutableList()
        val h = holes[index]
        holes[index] = h.copy(
            par = par ?: h.par,
            distance = distance ?: h.distance,
            difficulty = difficulty ?: h.difficulty
        )
        _state.value = _state.value.copy(editingCourse = course.copy(holes = holes))
    }

    fun saveCourse() {
        val edited = _state.value.editingCourse ?: return
        if (edited.name.isBlank()) return
        // Bump the course content version so an edit reconciles correctly across devices.
        val course = edited.copy(updatedAt = System.currentTimeMillis())
        val courses = _state.value.courses.toMutableList()
        val existingIdx = courses.indexOfFirst { it.id == course.id }
        if (existingIdx >= 0) courses[existingIdx] = course else courses.add(course)
        repo.saveCourses(courses)
        _state.value = _state.value.copy(courses = courses, editingCourse = null).goTo(Screen.MANAGE_COURSES)
        maybeSync()
    }

    fun deleteCourse(id: String) {
        if (id == "ljubljana-default") return
        val course = _state.value.courses.find { it.id == id } ?: return
        val trashed = TrashedItem(id = TrashedItem.newId(), type = "course", label = course.name,
            deletedAt = System.currentTimeMillis(), courseData = course, entityUpdatedAt = course.updatedAt)
        val courses = _state.value.courses.filter { it.id != id }
        val trash = _state.value.trash + trashed
        repo.saveCourses(courses)
        repo.saveTrash(trash)
        _state.value = _state.value.copy(courses = courses, trash = trash)
        maybeSync()
    }

    // ── Player Management ────────────────────────────────────────────────

    fun addSavedPlayer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed in _state.value.savedPlayers) return
        val updated = _state.value.savedPlayers + trimmed
        repo.savePlayers(updated)
        // Stamp alive-intent so a re-added player beats an older deletion when merging.
        repo.savePlayerAddedAt(repo.loadPlayerAddedAt() + (trimmed to System.currentTimeMillis()))
        // Adding back a name makes it alive again — drop any local "deleted player" tombstone.
        val trash = _state.value.trash.filterNot { it.type == "player" && it.playerName == trimmed }
        if (trash.size != _state.value.trash.size) repo.saveTrash(trash)
        _state.value = _state.value.copy(savedPlayers = updated, trash = trash)
    }

    fun removeSavedPlayer(name: String) {
        val trashed = TrashedItem(id = TrashedItem.newId(), type = "player", label = name,
            deletedAt = System.currentTimeMillis(), playerName = name)
        val updated = _state.value.savedPlayers - name
        val trash = _state.value.trash + trashed
        repo.savePlayers(updated)
        repo.saveTrash(trash)
        _state.value = _state.value.copy(savedPlayers = updated, trash = trash)
        maybeSync()
    }

    fun renameSavedPlayer(old: String, new: String) {
        val trimmed = new.trim()
        if (trimmed.isEmpty() || trimmed == old || trimmed in _state.value.savedPlayers) return
        val now = System.currentTimeMillis()
        val updated = (_state.value.savedPlayers - old) + trimmed
        // Model a rename as delete-old-name + add-new-name so it converges across devices:
        // a tombstone for the old roster entry (else set-union would resurrect it) plus an
        // added-at stamp for the new name. Historical game lines keep the old name untouched.
        val trash = _state.value.trash + TrashedItem(id = TrashedItem.newId(), type = "player", label = old,
            playerName = old, deletedAt = now)
        repo.savePlayers(updated)
        repo.saveTrash(trash)
        repo.savePlayerAddedAt(repo.loadPlayerAddedAt() + (trimmed to now))
        _state.value = _state.value.copy(savedPlayers = updated, trash = trash)
        maybeSync()
    }

    // ── Game Setup ───────────────────────────────────────────────────────

    // The new-round screen edits a draft: course, format, challenger rule and players. The
    // rules are pure (data/RoundSetup.kt); the draft lives in the same fields the round uses,
    // and randomizeOrder/startGame turn it into the round.

    /** Give the new-round screen a draft when there is none (or its course is gone). */
    fun prepareNewRound() {
        val s = _state.value
        if (s.activeCourse != null && s.courses.any { it.id == s.activeCourse.id }) return
        val course = defaultCourse(s.gameHistory, s.courses) ?: return
        _state.value = s.copy(
            activeCourse = course, setupFormat = RoundFormat.FULL, challengerMode = null,
            players = listOfNotNull(s.primaryPlayer?.takeIf { it in s.savedPlayers }),
            predictions = emptyMap(),
        ).replanned()
    }

    /** Re-derive the holes (and joker holes) from the draft's course, format and rule. */
    private fun GameState.replanned(): GameState {
        val course = activeCourse ?: return this
        val plan = planRound(course, setupFormat, challengerMode)
        return copy(playingHoles = plan.holes, halfRound = plan.halfRound, jokerHoles = plan.jokerHoles)
    }

    fun setSetupCourse(course: CourseData) {
        val s = _state.value
        val format = if (s.setupFormat in formatsFor(course)) s.setupFormat else RoundFormat.FULL
        _state.value = s.copy(activeCourse = course, setupFormat = format).replanned()
    }

    fun setFormat(format: RoundFormat) {
        _state.value = _state.value.copy(setupFormat = format).replanned()
    }

    /** The challenger switch: on rolls a random rule, off plays a normal round. */
    fun setChallenger(on: Boolean) {
        _state.value = _state.value.copy(challengerMode = if (on) ChallengerMode.rollChallenger() else null).replanned()
    }

    /** Roll a different rule than the one showing. */
    fun rerollChallenger() {
        val s = _state.value
        val pool = ChallengerMode.CHALLENGER_POOL - listOfNotNull(s.challengerMode)
        _state.value = s.copy(challengerMode = pool.random()).replanned()
    }

    fun togglePlayer(name: String) {
        val s = _state.value
        _state.value = s.copy(players = if (name in s.players) s.players - name else s.players + name)
    }

    /** "Same as last time": the newest round's course and players, a normal full round. */
    fun rematchLineup(): Rematch? = _state.value.let { lastRematch(it.gameHistory, it.savedPlayers) }

    fun rematch() {
        val s = _state.value
        val r = lastRematch(s.gameHistory, s.savedPlayers) ?: return
        val course = s.courses.find { it.id == r.courseId } ?: s.activeCourse ?: return
        // From the match report too: Play starts over, so back from the tee order is the setup.
        _state.value = s.copy(
            activeCourse = course, players = r.players, setupFormat = RoundFormat.FULL, challengerMode = null,
            nav = s.nav.resetTab(Tab.PLAY),
        ).replanned()
        randomizeOrder()
    }

    /** Record/clear a player's pre-round podium prediction (winner + last place). */
    fun setPrediction(predictor: String, winner: String, loser: String) {
        if (winner.isBlank() && loser.isBlank()) {
            _state.value = _state.value.copy(predictions = _state.value.predictions - predictor)
        } else {
            val cur = _state.value.predictions.toMutableMap()
            cur[predictor] = PodiumPick(winner, loser)
            _state.value = _state.value.copy(predictions = cur)
        }
    }

    fun addPlayer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty() && trimmed !in _state.value.players) {
            _state.value = _state.value.copy(players = _state.value.players + trimmed)
            // Also save to saved players if new
            if (trimmed !in _state.value.savedPlayers) {
                addSavedPlayer(trimmed)
            }
        }
    }

    fun removePlayer(name: String) {
        _state.value = _state.value.copy(players = _state.value.players - name)
    }

    /** "Next: tee order": a random tee order for the draft's players. */
    fun randomizeOrder() {
        val s = _state.value
        if (s.activeCourse == null || s.playingHoles.isEmpty() || s.players.size < minPlayers(s.challengerMode)) return
        _state.value = s.withShuffledOrder().goTo(Screen.ORDER)
    }

    /** "Shuffle again" on the tee order. */
    fun reshuffle() {
        _state.value = _state.value.withShuffledOrder()
    }

    // In pair challenger modes, randomly group the players into teams of two (one team of three
    // if the count is odd) and play them as single units — they share one score per hole.
    // Otherwise just shuffle individuals. Predictions only survive among the same players.
    private fun GameState.withShuffledOrder(): GameState {
        val units = if (challengerMode?.isPairs == true && players.size >= 2) buildRandomPairs(players) else players.shuffled()
        val keep = predictions.filter { (who, pick) ->
            who in players && (pick.winner.isBlank() || pick.winner in players) && (pick.loser.isBlank() || pick.loser in players)
        }
        return copy(
            throwOrder = units,
            scores = units.associateWith { emptyList() },
            throwOrderHistory = emptyList(),
            predictions = keep,
        )
    }

    /** Randomly partition players into teams of two ("A & B"), with one trio if odd. */
    private fun buildRandomPairs(players: List<String>): List<String> {
        val shuffled = players.shuffled()
        val teams = mutableListOf<List<String>>()
        var i = 0
        while (i < shuffled.size) {
            // Leaving 3 would otherwise produce a lone player — keep them as a trio instead.
            val take = if (shuffled.size - i == 3) 3 else minOf(2, shuffled.size - i)
            teams.add(shuffled.subList(i, i + take).toList())
            i += take
        }
        return teams.map { it.joinToString(" & ") }
    }

    fun startGame() {
        val s = _state.value
        if (s.playingHoles.isEmpty()) return
        val par = s.playingHoles[0].par
        _state.value = s.copy(
            currentHole = 1,
            holeScores = s.throwOrder.associateWith { par },
            throwOrderHistory = emptyList()
        ).goTo(Screen.PLAY)
        persistActiveGame()
    }

    // ── The hole screen ──────────────────────────────────────────────────
    // The rules live in data/LiveRound.kt (pure, tested); these apply them to the live state
    // and keep the round-in-progress snapshot on disk after every change.

    private fun GameState.progress() = RoundProgress(throwOrder, scores, holeScores, currentHole, throwOrderHistory)

    private fun GameState.with(p: RoundProgress) = copy(
        throwOrder = p.order, scores = p.scores, holeScores = p.entries,
        currentHole = p.hole, throwOrderHistory = p.orderHistory
    )

    fun updateHoleScore(player: String, delta: Int) {
        val s = _state.value
        val current = s.holeScores[player] ?: s.playingHoles.getOrNull(s.currentHole - 1)?.par ?: 3
        setHoleScore(player, current + delta)
    }

    /** Set a player's current-hole score directly (tap-to-pick entry, a confirmed ace). */
    fun setHoleScore(player: String, value: Int) {
        _state.value = _state.value.copy(
            holeScores = _state.value.holeScores + (player to value.coerceIn(1, MAX_HOLE_SCORE))
        )
        persistActiveGame()
    }

    /**
     * Save the current hole and start the next one right here: the tee order re-sorts in place
     * (best on the hole throws first). Returns the saved hole's course number, for the "saved ·
     * undo" message; null on the last hole, which is finished through the review instead.
     */
    fun saveHole(): Int? {
        val s = _state.value
        val holes = s.playingHoles
        if (s.currentHole !in 1 until holes.size) return null
        val savedNumber = holes[s.currentHole - 1].number
        _state.value = s.with(s.progress().saveHole(holes))
        persistActiveGame()
        return savedNumber
    }

    /**
     * Take back the last saved hole (the undo on the "saved" message): its scores become the
     * entries again and the tee order goes back to how it was played. Only while [afterHole] is
     * still the current position, so a late tap can't undo a different hole.
     */
    fun undoLastHole(afterHole: Int) {
        val s = _state.value
        if (s.currentHole != afterHole) return
        val undone = s.progress().undoLastHole(s.playingHoles) ?: return
        _state.value = s.with(undone)
        persistActiveGame()
    }

    /** Correct one saved hole from the scorecard; nothing else changes, not even the tee order. */
    fun fixScore(player: String, holeIndex: Int, value: Int) {
        val s = _state.value
        _state.value = s.with(s.progress().fixScore(player, holeIndex, value))
        persistActiveGame()
    }

    /** The finish review's table: every card complete, best first. */
    fun finishLines(): List<FinishLine> {
        val s = _state.value
        if (s.playingHoles.isEmpty()) return emptyList()
        return s.progress().finishLines(s.playingHoles, s.activeCourse?.name ?: "")
    }

    /**
     * "Leave — resume later": the round stays saved on this phone, Home offers it back, and the
     * Play tab starts fresh (a new round there asks before discarding this one).
     */
    fun leaveRound() {
        persistActiveGame()
        val saved = repo.loadActiveGame()
        _state.value = _state.value.copy(resumable = saved)
            .let { it.copy(nav = it.nav.resetTab(Tab.PLAY)) }
            .goTo(Screen.HOME)
    }

    /** "Discard round": the round in progress is thrown away and Play starts fresh. */
    fun discardRound() = newGame()

    // The theme to go back to when Sun is switched off from the hole screen.
    private var beforeSun = ThemePref.SYSTEM

    /** The hole screen's sun button: Sun for glare, and back to the previous theme. */
    fun toggleSun() {
        val current = _state.value.themePref
        if (current == ThemePref.HIGH_CONTRAST) {
            setThemePref(beforeSun)
        } else {
            beforeSun = current
            setThemePref(ThemePref.HIGH_CONTRAST)
        }
    }

    /** What the group knows about the hole on the tee ("Group avg 5.1 · Your best 3 · …"). */
    fun holeIntelLine(): String? {
        val s = _state.value
        val course = s.activeCourse ?: return null
        val hole = s.playingHoles.getOrNull(s.currentHole - 1) ?: return null
        return FunText.holeIntelLine(holeIntel(s.gameHistory, course.id, hole.number, s.primaryPlayer))
    }

    /** The banter line after the last saved hole, if anything is worth saying. */
    fun liveBanter(): Moment? {
        val s = _state.value
        val course = s.activeCourse ?: return null
        // Only a round that will count can be on record pace.
        val courseId = if (s.challengerMode == null && s.halfRound == null) course.id else null
        val input = s.progress().liveMoment(s.playingHoles, courseId) ?: return null
        return momentOf(input, stats())
    }

    /** The ace pot as it stands, for the ace confirmation. */
    fun currentAcePot(): AcePot = acePot(_state.value.gameHistory, System.currentTimeMillis())

    /**
     * "Save round" on the finish review: the last hole's entries complete every card and the
     * round is minted as a GameRecord (only now — the review is the last chance to fix it).
     */
    fun finishRound() {
        val s = _state.value
        val course = s.activeCourse ?: return
        val ph = s.playingHoles
        if (ph.isEmpty() || s.currentHole != ph.size) return
        val playingPar = ph.sumOf { it.par }
        val newScores = s.progress().finalScores(ph)
        val now = System.currentTimeMillis()
        val record = GameRecord(
            id = now,
            date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date()),
            courseId = course.id,
            courseName = course.name,
            players = s.throwOrder.map { p ->
                val sc = newScores[p] ?: emptyList()
                val total = sc.sum()
                PlayerGameResult(p, sc, total, total - playingPar,
                    RatingCalculator.calculate(sc, CourseData(name = course.name, holes = ph)))
            },
            challengerMode = s.challengerMode?.id,
            halfRound = s.halfRound,
            courseHoles = ph, // snapshot the holes exactly as played
            social = if (s.challengerMode == null && s.halfRound == null) {
                val picks = s.predictions.filterValues { it.winner.isNotBlank() || it.loser.isNotBlank() }
                if (picks.isNotEmpty()) GameSocialData(predictions = picks) else null
            } else null,
            // Sync provenance: stamp the content version (= creation time) and the
            // minting device so this round merges cleanly across phones.
            scorecardUpdatedAt = now,
            editSeq = 0L,
            originDeviceId = repo.deviceId()
        )
        val updated = commitHistory(listOf(record) + s.gameHistory)
        repo.clearActiveGame() // round is safely persisted as a GameRecord now
        publishWidgets()
        autoBackup() // rolling safety net after each completed game
        _state.value = s.copy(scores = newScores, gameHistory = updated, finishedGameId = record.id).goTo(Screen.SUMMARY, Nav.RESET)
        maybeSync() // share the finished round with the group (best-effort)
    }

    fun newGame() {
        repo.clearActiveGame()
        publishWidgets()
        _state.value = _state.value.copy(
            activeCourse = null, players = emptyList(),
            throwOrder = emptyList(), scores = emptyMap(), holeScores = emptyMap(),
            currentHole = 1, throwOrderHistory = emptyList(), selectedGame = null, editingCourse = null,
            challengerMode = null, jokerHoles = emptyList(),
            playingHoles = emptyList(), halfRound = null,
            selectedPlayer = null, statsCourseId = null, h2hOpponent = null,
            resumable = null, predictions = emptyMap(), finishedGameId = null
        ).let { it.copy(nav = it.nav.resetTab(Tab.PLAY)) }.goTo(Screen.HOME) // the next Play tap sets up a new round
    }

    // ── History ──────────────────────────────────────────────────────────

    /**
     * The single way history is written: sorted newest-first (by id) before saving, so form,
     * trends and "latest round" logic never see an old round at the top after a restore.
     * Returns the list as saved, for the caller to put in state.
     */
    private fun commitHistory(history: List<GameRecord>): List<GameRecord> {
        val sorted = history.sortedByDescending { it.id }
        repo.saveHistory(sorted)
        publishWidgets()
        return sorted
    }

    fun selectGame(game: GameRecord) {
        _state.value = _state.value.copy(selectedGame = game).goTo(Screen.GAME_DETAIL)
    }

    /**
     * Fix a mis-entered hole on a saved round and recompute that player's total,
     * relPar and DGR from the corrected card (using the holes as they were played).
     * Re-saves history and refreshes the open detail view; all downstream stats,
     * leaderboard and records derive from history and self-correct.
     */
    fun editRoundScore(gameId: Long, playerName: String, holeIndex: Int, newValue: Int) {
        val value = newValue.coerceAtLeast(1)
        val history = _state.value.gameHistory.toMutableList()
        val gi = history.indexOfFirst { it.id == gameId }
        if (gi < 0) return
        val game = history[gi]
        val holes = playingHolesFor(game) ?: return
        val pi = game.players.indexOfFirst { it.name == playerName }
        if (pi < 0) return
        val p = game.players[pi]
        if (holeIndex !in p.scores.indices) return
        if (p.scores[holeIndex] == value) return
        val newScores = p.scores.toMutableList().also { it[holeIndex] = value }
        val total = newScores.sum()
        // Par is invariant under a score edit — derive it from the stored line so a
        // legacy record whose course was later resized can't yield a garbage relPar.
        val par = p.total - p.relPar
        val rating = if (newScores.size == holes.size)
            RatingCalculator.calculate(newScores, CourseData(name = game.courseName, holes = holes))
        else p.rating
        val newPlayers = game.players.toMutableList().also {
            it[pi] = p.copy(scores = newScores, total = total, relPar = total - par, rating = rating)
        }
        // Bump the scorecard's content version + edit counter so this correction wins
        // last-writer-wins on merge (and an MVP vote elsewhere never reverts it).
        val newGame = game.copy(
            players = newPlayers,
            scorecardUpdatedAt = System.currentTimeMillis(),
            editSeq = game.editSeq + 1
        )
        history[gi] = newGame
        val saved = commitHistory(history)
        autoBackup()
        _state.value = _state.value.copy(
            gameHistory = saved,
            selectedGame = if (_state.value.selectedGame?.id == gameId) newGame else _state.value.selectedGame
        )
        maybeSync()
    }

    fun deleteGame(id: Long) {
        val game = _state.value.gameHistory.find { it.id == id }
        val updated = _state.value.gameHistory.filter { it.id != id }
        val trash = if (game != null) {
            val winner = game.players.minByOrNull { it.total }
            val trashed = TrashedItem(
                id = TrashedItem.newId(),
                deletedAt = System.currentTimeMillis(),
                type = "game",
                label = "${game.date} — ${game.courseName} — ${winner?.name ?: ""}",
                gameRecord = game,
                entityUpdatedAt = game.scorecardUpdatedAt
            )
            _state.value.trash + trashed
        } else _state.value.trash
        val saved = commitHistory(updated)
        repo.saveTrash(trash)
        _state.value = _state.value.copy(
            gameHistory = saved, trash = trash,
            selectedGame = if (_state.value.selectedGame?.id == id) null else _state.value.selectedGame
        )
        maybeSync() // propagate the deletion to the group
    }

    fun clearHistory() {
        // Trash all games
        val now = System.currentTimeMillis()
        val trashedGames = _state.value.gameHistory.map { game ->
            val winner = game.players.minByOrNull { it.total }
            TrashedItem(
                id = TrashedItem.newId(),
                deletedAt = now,
                type = "game",
                label = "${game.date} — ${game.courseName} — ${winner?.name ?: ""}",
                gameRecord = game,
                entityUpdatedAt = game.scorecardUpdatedAt
            )
        }
        val trash = _state.value.trash + trashedGames
        repo.clearHistory()
        repo.saveTrash(trash)
        _state.value = _state.value.copy(gameHistory = emptyList(), selectedGame = null, trash = trash)
        maybeSync() // the tombstones have to reach the group, or the rounds come straight back
    }

    // ── Trash ─────────────────────────────────────────────────────────

    fun restoreFromTrash(itemId: String) {
        val item = _state.value.trash.find { it.id == itemId } ?: return
        val remainingTrash = _state.value.trash.filter { it.id != itemId }
        // Restore is an "alive intent": stamp a fresh timestamp on the restored entity so it
        // beats any older delete still held by another device when the two next merge.
        val now = System.currentTimeMillis()

        when (item.type) {
            "player" -> {
                val name = item.playerName ?: return
                val players = if (name in _state.value.savedPlayers) _state.value.savedPlayers
                    else _state.value.savedPlayers + name
                repo.savePlayers(players)
                repo.savePlayerAddedAt(repo.loadPlayerAddedAt() + (name to now))
                repo.saveTrash(remainingTrash)
                _state.value = _state.value.copy(savedPlayers = players, trash = remainingTrash)
            }
            "game" -> {
                val game = (item.gameRecord ?: return).copy(scorecardUpdatedAt = now)
                val history = commitHistory(listOf(game) + _state.value.gameHistory)
                repo.saveTrash(remainingTrash)
                _state.value = _state.value.copy(gameHistory = history, trash = remainingTrash)
            }
            "course" -> {
                val course = (item.courseData ?: return).copy(updatedAt = now)
                val courses = if (_state.value.courses.any { it.id == course.id }) _state.value.courses
                    else _state.value.courses + course
                repo.saveCourses(courses)
                repo.saveTrash(remainingTrash)
                _state.value = _state.value.copy(courses = courses, trash = remainingTrash)
            }
        }
        maybeSync() // propagate the restore to the group
    }

    /**
     * "Delete forever" marks the tombstone [TrashedItem.purged] instead of dropping it.
     * Dropping it would undo the delete: merge only knows an entity is dead while a tombstone
     * for it exists, so on the next sync the group's still-live copy is unioned straight back
     * into history — the round reappears, and no amount of deleting gets rid of it. Purged
     * rows are hidden from the Trash screen and reaped later by the normal TTL.
     */
    fun permanentlyDelete(itemId: String) {
        val trash = _state.value.trash.map { if (it.id == itemId) it.copy(purged = true) else it }
        repo.saveTrash(trash)
        _state.value = _state.value.copy(trash = trash)
        maybeSync() // tell the group the item is gone for good
    }

    fun emptyTrash() {
        val trash = _state.value.trash.map { it.copy(purged = true) }
        repo.saveTrash(trash)
        _state.value = _state.value.copy(trash = trash)
        maybeSync()
    }

    /** Trash rows to show: purged tombstones live on for the merge but are no longer listed. */
    fun visibleTrash(): List<TrashedItem> = _state.value.trash.filterNot { it.purged }

    // ── Computed ─────────────────────────────────────────────────────────

    fun totalScore(player: String): Int = (_state.value.scores[player] ?: emptyList()).sum()
    fun parUpTo(holes: Int): Int = _state.value.playingHoles.take(holes).sumOf { it.par }
    fun playingTotalPar(): Int = _state.value.playingHoles.sumOf { it.par }
    fun getRankings(): List<String> = _state.value.throwOrder.sortedBy { totalScore(it) }

    fun getRating(player: String): PlayerRating {
        val ph = _state.value.playingHoles
        if (ph.isEmpty()) return PlayerRating()
        return RatingCalculator.calculate(
            _state.value.scores[player] ?: emptyList(),
            CourseData(name = _state.value.activeCourse?.name ?: "", holes = ph)
        )
    }

    fun getPlayerStats(): List<PlayerStats> = stats().getPlayerStats()

    fun getHandicap(player: String, courseId: String): HandicapInfo? = stats().getHandicap(player, courseId)

    /** Gross & net standings for the current (full, normal) game, lowest net first. */
    fun getNetStandings(): List<NetStanding> {
        val s = _state.value
        val ph = s.playingHoles
        val course = s.activeCourse
        if (ph.isEmpty() || course == null) return emptyList()
        val par = ph.sumOf { it.par }
        return s.throwOrder.map { p ->
            val gross = (s.scores[p] ?: emptyList()).sum() - par
            val hcp = getHandicap(p, course.id)?.strokes ?: 0
            NetStanding(p, gross, hcp, gross - hcp)
        }.sortedBy { it.netRelPar }
    }

    /** Form for a player in the current game: current DGR vs their historical avg DGR */
    fun getPlayerForm(player: String): Float? {
        val prevResults = _state.value.gameHistory
            .filter { it.isCounted && it.id != _state.value.finishedGameId }
            .flatMap { g -> g.players.filter { it.name == player } }
        if (prevResults.isEmpty()) return null
        val currentRating = getRating(player).overall
        val historicalAvg = prevResults.map { it.rating.overall }.average().toFloat()
        return currentRating - historicalAvg
    }

    // ── Detailed stats ─────────────────────────────────────────────────────

    fun selectPlayer(name: String) {
        _state.value = _state.value.copy(selectedPlayer = name).goTo(Screen.PLAYER_DETAIL)
    }

    fun openCourseStats(courseId: String) {
        _state.value = _state.value.copy(statsCourseId = courseId, statsTab = StatsTab.COURSES).goTo(Screen.LEADERBOARD)
    }

    // ── Stats tab ───────────────────────────────────────────────────────────
    fun setStatsTab(tab: StatsTab) { _state.value = _state.value.copy(statsTab = tab) }
    fun setStatsSeason(year: Int?) { _state.value = _state.value.copy(statsSeason = year) }
    fun setStatsCourse(courseId: String) { _state.value = _state.value.copy(statsCourseId = courseId) }
    fun openRounds() { _state.value = _state.value.copy(statsTab = StatsTab.ROUNDS).goTo(Screen.LEADERBOARD) }
    fun openBanter() { _state.value = _state.value.goTo(Screen.BANTER) }
    fun openHallOfChampions() { _state.value = _state.value.goTo(Screen.HALL_OF_CHAMPIONS) }

    fun getSeasons(): List<com.discgolf.ljubljana.data.stats.Season> = stats().getSeasons()
    fun getSeasonTable(season: com.discgolf.ljubljana.data.stats.Season): com.discgolf.ljubljana.data.stats.SeasonTable = stats().getSeasonTable(season)
    fun getHallOfChampions(): List<com.discgolf.ljubljana.data.stats.Champion> = stats().getHallOfChampions()
    fun holeKingsOf(courseId: String): Map<Int, String> = com.discgolf.ljubljana.data.stats.holeKings(_state.value.gameHistory, courseId)

    /** The one line worth showing for a saved round (a belt taken, a PB…), or null. */
    fun roundHeadline(game: GameRecord): com.discgolf.ljubljana.data.stats.Consequence? {
        val s = _state.value
        return com.discgolf.ljubljana.data.stats.roundConsequences(s.gameHistory, s.courses, s.savedPlayers, game.id, System.currentTimeMillis(), maxItems = 1).headline
    }

    /** What the group knows about a hole, as shown on the tee. */
    fun holeIntelFor(courseId: String, holeNumber: Int): String? =
        FunText.holeIntelLine(holeIntel(_state.value.gameHistory, courseId, holeNumber, _state.value.primaryPlayer))

    /** Next month's challenge kind, for the teaser under this month's. */
    fun nextChallengeKind(): com.discgolf.ljubljana.data.stats.ChallengeKind {
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, 1) }
        return com.discgolf.ljubljana.data.stats.challengeKindFor(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
    }

    fun isUnseen(game: GameRecord): Boolean {
        val s = _state.value
        return game.originDeviceId != null && game.originDeviceId != repo.deviceId() &&
            com.discgolf.ljubljana.data.stats.gameKey(game) !in s.seenKeys
    }

    fun openLeaderboard() {
        _state.value = _state.value.copy(statsTab = StatsTab.TABLE).goTo(Screen.LEADERBOARD)
    }

    /** A head-to-head from outside a profile (Home's rival tile). */
    fun openRival(me: String, opponent: String) {
        _state.value = _state.value.copy(selectedPlayer = me, h2hOpponent = opponent).goTo(Screen.HEAD_TO_HEAD)
    }

    fun openH2H(opponent: String) {
        _state.value = _state.value.copy(h2hOpponent = opponent).goTo(Screen.HEAD_TO_HEAD)
    }

    fun getRivalries(player: String): List<RivalrySummary> = stats().getRivalries(player)

    fun getHeadToHead(a: String, b: String): HeadToHead = stats().getHeadToHead(a, b)

    fun getLeaderboard(range: SeasonRange): List<LeaderboardEntry> = stats().getLeaderboard(range)

    fun holesForGame(game: GameRecord): List<HoleData>? = stats().holesForGame(game)

    private fun playingHolesFor(game: GameRecord): List<HoleData>? = stats().holesForGame(game)

    fun getPlayerDetail(name: String): PlayerDetail = stats().getPlayerDetail(name)

    fun getCourseStats(courseId: String): CourseStats? = stats().getCourseStats(courseId)

    fun getCourseRecords(courseId: String): List<CourseRecord> = stats().getCourseRecords(courseId)

    fun getStrokesGained(player: String, courseId: String): List<HoleSG> = stats().getStrokesGained(player, courseId)

    // ── Coaching & deeper analytics (Wave 2) ───────────────────────────────


    fun getConsistencyProfile(player: String): ConsistencyProfile? = stats().getConsistencyProfile(player)

    fun getDreamRound(player: String, courseId: String): DreamRound? = stats().getDreamRound(player, courseId)

    fun getHoleTargets(player: String, courseId: String): List<HoleTarget> = stats().getHoleTargets(player, courseId)

    fun getScoutingReport(player: String, courseId: String): List<String> = stats().getScoutingReport(player, courseId)

    // ── Social & rivalry (Wave 2) ──────────────────────────────────────────

    fun getBelt(a: String, b: String): Belt? = stats().getBelt(a, b)

    fun getBelts(): List<Belt> = stats().getBelts()

    fun getBeerLedger(): List<BeerDebt> = stats().getBeerLedger()

    fun getOracleStandings(): List<OracleStanding> = stats().getOracleStandings()

    fun getMvpTally(): List<MvpCount> = stats().getMvpTally()

    /** Cast one MVP vote on a saved round and re-persist history. */
    /** This phone's MVP vote for [gameId], if it has voted. */
    fun myMvpVote(gameId: Long): String? = repo.loadMyMvpVotes()[gameId]

    /**
     * One vote per phone: voting again moves this phone's vote to [votedFor] (the old one is
     * taken back) instead of adding a second.
     */
    fun voteMvp(gameId: Long, votedFor: String) {
        val mine = repo.loadMyMvpVotes()
        val previous = mine[gameId]
        if (previous == votedFor) return
        val history = _state.value.gameHistory.toMutableList()
        val gi = history.indexOfFirst { it.id == gameId }
        if (gi < 0) return
        val g = history[gi]
        val social = g.social ?: GameSocialData()
        val votes = social.mvpVotes.toMutableList().apply { if (previous != null) remove(previous) } + votedFor
        val newGame = g.copy(social = social.copy(mvpVotes = votes))
        history[gi] = newGame
        repo.saveMyMvpVotes(mine + (gameId to votedFor))
        val saved = commitHistory(history)
        _state.value = _state.value.copy(
            gameHistory = saved,
            selectedGame = if (_state.value.selectedGame?.id == gameId) newGame else _state.value.selectedGame
        )
        autoBackup()
        maybeSync()
    }

    /** What this round changed (belts, PBs, beers, the table…), most important first. */
    fun consequencesOf(game: GameRecord): List<com.discgolf.ljubljana.data.stats.Consequence> {
        val s = _state.value
        return com.discgolf.ljubljana.data.stats.roundConsequences(s.gameHistory, s.courses, s.savedPlayers, game.id, System.currentTimeMillis()).items
    }

    fun addMvpVote(gameId: Long, votedFor: String) {
        val history = _state.value.gameHistory.toMutableList()
        val gi = history.indexOfFirst { it.id == gameId }
        if (gi < 0) return
        val g = history[gi]
        val social = g.social ?: GameSocialData()
        val newGame = g.copy(social = social.copy(mvpVotes = social.mvpVotes + votedFor))
        history[gi] = newGame
        val saved = commitHistory(history)
        _state.value = _state.value.copy(
            gameHistory = saved,
            selectedGame = if (_state.value.selectedGame?.id == gameId) newGame else _state.value.selectedGame
        )
        autoBackup()
        maybeSync()
    }

    fun openWrapped() { _state.value = _state.value.goTo(Screen.SEASON_WRAPPED) }

    fun getSeasonWrapped(): List<WrapSlide> = stats().getSeasonWrapped()

    fun getCourseBestTotal(courseId: String): Int? = stats().getCourseBestTotal(courseId)

    fun getOnThisDay(): GameRecord? = stats().getOnThisDay()

    fun getAchievements(player: String, courseId: String, excludeGameId: Long? = null): List<EarnedAchievement> = stats().getAchievements(player, courseId, excludeGameId)

    fun getNewlyUnlocked(player: String, courseId: String, gameId: Long): List<AchievementDef> = stats().getNewlyUnlocked(player, courseId, gameId)

    /** Per-player achievements newly unlocked by the just-finished round (Summary screen). */
    fun getRoundUnlocks(): Map<String, List<AchievementDef>> {
        val s = _state.value
        val course = s.activeCourse ?: return emptyMap()
        if (s.challengerMode != null || s.halfRound != null) return emptyMap()
        val latest = finishedGame() ?: return emptyMap()
        if (latest.courseId != course.id) return emptyMap()
        val result = linkedMapOf<String, List<AchievementDef>>()
        latest.players.forEach { p ->
            val newly = getNewlyUnlocked(p.name, course.id, latest.id)
            if (newly.isNotEmpty()) result[p.name] = newly
        }
        return result
    }

    /** Funny end-of-match awards for the round just finished (built from live state). */
    fun getMatchAwards(): Map<String, List<MatchAwardDef>> {
        val ph = _state.value.playingHoles
        if (ph.isEmpty()) return emptyMap()
        val views = _state.value.throwOrder.mapNotNull { p ->
            val sc = _state.value.scores[p] ?: return@mapNotNull null
            if (sc.size != ph.size) return@mapNotNull null
            MatchPlayerView(p, sc.sum(), sc.sum() - ph.sumOf { it.par }, getRating(p).overall, sc, ph)
        }
        val s = _state.value
        val full = s.halfRound == null && ph.size == (s.activeCourse?.totalHoles ?: ph.size)
        val home = full && s.challengerMode == null && s.activeCourse?.id == DEFAULT_COURSE.id && ph.size == 18
        return MatchAwards.assign(views, MatchRound(full = full, homeCourse = home))
    }

    /** The round submitHole just saved (for the Summary screen), or null. */
    fun finishedGame(): GameRecord? {
        val id = _state.value.finishedGameId ?: return null
        return _state.value.gameHistory.find { it.id == id }
    }

    /**
     * Players who beat their previous best total on this course in the round just finished.
     * A first-ever round isn't a "personal best" — there must be a previous counted round.
     */
    fun getRoundPersonalBests(): List<String> {
        val game = finishedGame() ?: return emptyList()
        if (!game.isCounted) return emptyList()
        val history = _state.value.gameHistory
        return game.players.filter { p ->
            val before = personalBest(history, p.name, game.courseId, excludeGameId = game.id)
            before != null && p.total < before
        }.map { it.name }
    }

    fun getMatchAwardsFor(game: GameRecord): Map<String, List<MatchAwardDef>> = stats().getMatchAwardsFor(game)

    // ── Backup & Restore ─────────────────────────────────────────────────

    private fun appVersionName(): String = try {
        val ctx = getApplication<Application>()
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (e: Exception) { "" }

    /** "1.2 (3)" — version name and code, for the Settings header. */
    fun appVersionLabel(): String = try {
        val ctx = getApplication<Application>()
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        "${info.versionName ?: "?"} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
    } catch (e: Exception) { "?" }

    /** Build the JSON blob to write to an export file. */
    fun buildBackupJson(): String = repo.exportJson(appVersionName())

    /** Best-effort rolling backup, called after each completed game. */
    fun autoBackup() = repo.autoBackup(appVersionName())

    /**
     * Restore all app data from a backup file's contents. Re-loads everything
     * into _state and updates S.lang so the UI reflects it live (no restart).
     * Returns false on failure, leaving existing data untouched.
     */
    fun restoreFromBackup(json: String): Boolean {
        val backup = repo.importJson(json) ?: return false
        val lang = try { Lang.valueOf(backup.lang) } catch (e: Exception) { Lang.EN }
        S.lang = lang
        _state.value = _state.value.copy(
            courses = repo.loadCourses(),
            savedPlayers = repo.loadPlayers(),
            gameHistory = repo.loadHistory(),
            trash = repo.loadTrash(),
            lang = lang,
            themePref = repo.loadThemePref(),
            primaryPlayer = repo.loadPrimaryPlayer(),
            seasonGoals = repo.loadGoals(),
            remindersEnabled = repo.loadRemindersEnabled(),
            handicapEnabled = repo.loadHandicapEnabled(),
            strobeMode = repo.loadStrobe() && repo.loadStrobeWarned(),
            selectedGame = null,
            editingCourse = null,
            selectedPlayer = null,
            statsCourseId = null,
            h2hOpponent = null
        )
        Reminders.applyEnabled(getApplication(), repo.loadRemindersEnabled())
        AppNightMode.apply(getApplication(), _state.value.themePref)
        return true
    }

    // ── Group sync ────────────────────────────────────────────────────────

    /**
     * Apply a pasted group code (url+group+token). Returns false if it can't be decoded;
     * [onResult] then reports whether the connection actually WORKS (see [applySyncConfig]).
     */
    fun configureSync(code: String, onResult: (SyncResult) -> Unit = {}): SyncSetup {
        val (url, group, token) = SyncCode.decode(code) ?: return SyncSetup.BAD_CODE
        return applySyncConfig(url, group, token, onResult)
    }

    /** Manual setup (the group owner): enter server URL, group id and token directly. */
    fun configureSyncManual(url: String, group: String, token: String, onResult: (SyncResult) -> Unit = {}): SyncSetup =
        applySyncConfig(url, group, token, onResult)

    /**
     * Save a sync config, then use the first sync as the connection test. A wrong token, a
     * URL typed without a scheme, or a phone that hasn't joined the tailnet yet all fail
     * silently and identically inside [SyncClient] — so without this a friend can sit on a
     * green "Connected" line for weeks while nothing they score ever reaches the group. On a
     * hard failure we roll the config back so the UI keeps offering the Connect box.
     */
    private fun applySyncConfig(url: String, group: String, token: String, onResult: (SyncResult) -> Unit): SyncSetup {
        if (url.isBlank() || group.isBlank() || token.isBlank()) return SyncSetup.BAD_CODE
        // Without a scheme, URL() throws inside SyncClient and every sync fails forever.
        if (!url.startsWith("http://") && !url.startsWith("https://")) return SyncSetup.BAD_CODE
        if (!SyncUrls.isAllowed(url)) return SyncSetup.INSECURE_URL
        repo.saveSyncConfig(url, group, token)
        _state.value = _state.value.copy(syncConfigured = true)
        syncNow { r ->
            if (r == SyncResult.FAILED) {
                repo.clearSyncConfig()
                _state.value = _state.value.copy(syncConfigured = false, lastSyncedAt = 0L)
            }
            onResult(r)
        }
        return SyncSetup.STARTED
    }

    /** The single shareable group code for the current config (to hand to friends). */
    fun groupCode(): String? =
        if (repo.isSyncConfigured()) SyncCode.encode(repo.loadSyncUrl(), repo.loadSyncGroup(), repo.loadSyncToken())
        else null

    /** Stop syncing on this device (keeps all local data). */
    fun disconnectSync() {
        repo.clearSyncConfig()
        _state.value = _state.value.copy(syncConfigured = false, lastSyncedAt = 0L)
    }

    /**
     * Push this device's data and pull everyone else's, merging via [Merge]. Runs on IO;
     * safe to call from anywhere. The scoring flow never calls this on its own thread, so
     * offline play is unaffected — a failed sync just leaves local data intact.
     */
    fun syncNow(onResult: (SyncResult) -> Unit = {}) {
        val url = repo.loadSyncUrl(); val group = repo.loadSyncGroup(); val token = repo.loadSyncToken()
        if (url.isBlank() || group.isBlank() || token.isBlank()) { onResult(SyncResult.NOT_CONFIGURED); return }
        // Some stored data couldn't be read: its empty stand-in must not be merged into the
        // group. Sync stays off until the user has seen the notice (acknowledgeDataProblem).
        if (repo.hasLoadErrors()) { onResult(SyncResult.FAILED); return }
        if (_state.value.syncing) {
            // Remember the trigger instead of dropping it: finishing a round while a sync is
            // already in flight used to mean that round was never pushed at all.
            pendingSync = true
            onResult(SyncResult.BUSY)
            return
        }
        _state.value = _state.value.copy(syncing = true)
        viewModelScope.launch {
            val step = withContext(Dispatchers.IO) {
                try {
                    runSync(url, group, token)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Runs on every launch: an unexpected blob must never crash-loop the app.
                    SyncStep.Done(SyncResult.FAILED)
                }
            }
            val result = when (step) {
                is SyncStep.Done -> step.result
                is SyncStep.Apply -> try {
                    applyAccepted(step)
                    SyncResult.SUCCESS
                } catch (e: Exception) {
                    SyncResult.FAILED
                }
            }
            _state.value = _state.value.copy(
                syncing = false,
                syncConfigured = repo.isSyncConfigured(),
                lastSyncedAt = repo.loadLastSyncedAt()
            )
            onResult(result)
            if (pendingSync) { pendingSync = false; maybeSync() }
        }
    }

    /** Set when a sync trigger arrives mid-sync; re-fired once the running one finishes. */
    private var pendingSync = false

    /** What the network half of a sync hands back to the main thread. */
    private sealed class SyncStep {
        data class Done(val result: SyncResult) : SyncStep()
        /** The group now holds [accepted] at [version]; fold it into the local store. */
        data class Apply(val accepted: BackupData, val version: Long) : SyncStep()
    }

    private fun parseBlob(json: String): BackupData? =
        try { gson.fromJson(json, BackupData::class.java)?.normalized() } catch (e: Exception) { null }

    /**
     * GET → merge → POST on the IO thread, retrying through the server's compare-and-set on a
     * 409. Never writes to the local store: that happens in [applyAccepted] on the main thread.
     */
    private fun runSync(url: String, group: String, token: String): SyncStep {
        // Re-checked on every sync, not only at setup: a config saved by a build from before
        // the allowlist existed could still point the token at a plain-HTTP LAN address.
        if (!SyncUrls.isAllowed(url)) return SyncStep.Done(SyncResult.FAILED)
        val appVersion = appVersionName()
        var pulled = SyncClient.pull(url, group, token) ?: return SyncStep.Done(SyncResult.FAILED)
        repeat(4) {
            val localBackup = parseBlob(repo.exportJson(appVersion)) ?: return SyncStep.Done(SyncResult.FAILED)
            val blobJson = pulled.blobJson
            val canonical = blobJson?.let { parseBlob(it) }
            // The group has a file we can't read. Pushing now would replace everyone's data
            // with just this phone's — stop and leave the server copy alone.
            if (blobJson != null && canonical == null) return SyncStep.Done(SyncResult.FAILED)
            // Someone in the group is on a newer build. Our Gson would drop every field it
            // doesn't know about and push the amputated blob back under the higher schema
            // marker, destroying their data. Stop instead — nothing local is lost.
            if (canonical != null && canonical.schema > BackupData.BACKUP_SCHEMA) return SyncStep.Done(SyncResult.OUTDATED)
            // Only shared data goes up: this phone's theme, player, goals… stay on this phone.
            val merged = (if (canonical == null) localBackup
                else Merge.merge(localBackup, canonical, System.currentTimeMillis())).sharedOnly()
            // Nothing new to share: skip the write, so the server's short undo history isn't
            // spent on no-op versions every time someone opens the app.
            if (canonical != null && merged.sameSharedData(canonical)) return SyncStep.Apply(canonical, pulled.version)
            val mergedJson = gson.toJson(merged)
            val pushed = SyncClient.push(url, group, token, pulled.version, mergedJson)
                ?: return SyncStep.Done(SyncResult.FAILED)
            if (pushed.ok) return SyncStep.Apply(pushed.blobJson?.let { parseBlob(it) } ?: merged, pushed.version)
            // Stale base version: adopt the server's current state and retry the merge.
            pulled = SyncClient.Pulled(pushed.version, pushed.blobJson)
        }
        return SyncStep.Done(SyncResult.FAILED)
    }

    /**
     * Fold the group's accepted state into the store and the UI. Runs on the main thread — the
     * thread every other writer (scoring, edits, deletes) uses — with no suspension point, so a
     * round finished while the request was in flight can't be overwritten: it's re-read here
     * and merged, and goes up on the next sync. Merge is idempotent and commutative.
     */
    private fun applyAccepted(step: SyncStep.Apply) {
        val fresh = parseBlob(repo.exportJson(appVersionName())) ?: return
        val merged = Merge.merge(fresh, step.accepted, System.currentTimeMillis())
        if (!repo.applyMergedBlob(gson.toJson(merged))) return
        repo.saveLastSynced(step.version, System.currentTimeMillis())
        refreshSharedDataFromRepo()
        publishWidgets()
    }

    /** Best-effort background sync when configured and online (used by opportunistic triggers). */
    private fun maybeSync() {
        if (repo.isSyncConfigured() && isOnline()) syncNow {}
    }

    /** Re-read the shared data into UI state after a sync (leaves lang/settings/active game alone). */
    private fun refreshSharedDataFromRepo() {
        val history = repo.loadHistory()
        val selected = _state.value.selectedGame?.let { sel -> history.find { it.id == sel.id } ?: sel }
        _state.value = _state.value.copy(
            courses = repo.loadCourses(),
            savedPlayers = repo.loadPlayers(),
            gameHistory = history,
            trash = repo.loadTrash(),
            selectedGame = selected
        )
    }

    private fun isOnline(): Boolean = try {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (e: Exception) { true } // if we can't tell, let the attempt fail fast on its own

    /** Called when the app returns to the foreground (wired from MainActivity). */
    fun onAppForeground() = maybeSync()
}
