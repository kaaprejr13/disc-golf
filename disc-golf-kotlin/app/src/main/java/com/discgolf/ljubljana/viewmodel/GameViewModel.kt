package com.discgolf.ljubljana.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.discgolf.ljubljana.data.*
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

data class GameState(
    val screen: Screen = Screen.HOME,
    // Game
    val activeCourse: CourseData? = null,
    val players: List<String> = emptyList(),
    val throwOrder: List<String> = emptyList(),
    val scores: Map<String, List<Int>> = emptyMap(),
    val holeScores: Map<String, Int> = emptyMap(),
    val currentHole: Int = 1,
    val challengerMode: ChallengerMode? = null, // null = normal
    val jokerHoles: List<Int> = emptyList(), // for JOKER_HOLES mode
    val playingHoles: List<HoleData> = emptyList(), // actual holes being played
    val halfRound: String? = null, // null=full, "first", "second", "reverse"
    // Persistent data
    val courses: List<CourseData> = emptyList(),
    val savedPlayers: List<String> = emptyList(),
    val gameHistory: List<GameRecord> = emptyList(),
    val trash: List<TrashedItem> = emptyList(),
    // Editing
    val editingCourse: CourseData? = null,
    val selectedGame: GameRecord? = null,
    val selectedPlayer: String? = null, // for PLAYER_DETAIL
    val statsCourseId: String? = null,  // for COURSE_STATS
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
    val lastSyncedAt: Long = 0L
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GameRepository.get(application)
    private val gson = Gson()
    private val _state = MutableStateFlow(GameState())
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
            dataProblem = repo.hasLoadErrors()
        )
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
            savedAt = System.currentTimeMillis()
        ))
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
            resumable = null,
            screen = Screen.PLAY
        )
    }

    /** Throw away the offered interrupted round. */
    fun discardResumable() {
        repo.clearActiveGame()
        _state.value = _state.value.copy(resumable = null)
    }

    fun navigateTo(screen: Screen) {
        _state.value = _state.value.copy(screen = screen)
    }

    fun setLanguage(lang: Lang) {
        S.lang = lang
        repo.saveLang(lang)
        _state.value = _state.value.copy(lang = lang)
    }

    fun setThemePref(pref: ThemePref) {
        repo.saveThemePref(pref)
        _state.value = _state.value.copy(themePref = pref)
    }

    fun setPrimaryPlayer(name: String?) {
        repo.savePrimaryPlayer(name)
        _state.value = _state.value.copy(primaryPlayer = name)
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

    /** Current win streak: consecutive most-recent rounds the player won (lowest total). */
    fun getWinStreak(player: String): Int {
        val games = _state.value.gameHistory
            .filter { it.isCounted && it.players.any { p -> p.name == player } }
            .sortedByDescending { it.id }
        var streak = 0
        for (g in games) {
            val me = g.players.find { it.name == player } ?: break
            val minTotal = g.players.minOf { it.total }
            if (g.players.size >= 2 && me.total == minTotal) streak++ else break
        }
        return streak
    }

    /** Consecutive 7-day weeks (up to now, one week's grace) in which [player] logged a round. */
    fun getPlayStreak(player: String): Int {
        val weekMs = 7L * 24 * 3600 * 1000
        val weeks = _state.value.gameHistory
            .filter { g -> g.players.any { it.name == player } }
            .map { it.id / weekMs }.toHashSet()
        if (weeks.isEmpty()) return 0
        var w = System.currentTimeMillis() / weekMs
        if (w !in weeks) { if ((w - 1) in weeks) w -= 1 else return 0 } // grace: nothing yet this week
        var streak = 0
        while (w in weeks) { streak++; w-- }
        return streak
    }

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
            editingCourse = CourseData(id = CourseData.newId(), name = "", holes = (1..18).map { HoleData(it, 3, 100, 3) }),
            screen = Screen.EDIT_COURSE
        )
    }

    fun editCourse(course: CourseData) {
        _state.value = _state.value.copy(editingCourse = course, screen = Screen.EDIT_COURSE)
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
        _state.value = _state.value.copy(courses = courses, editingCourse = null, screen = Screen.MANAGE_COURSES)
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

    fun selectCourse(course: CourseData) {
        _state.value = _state.value.copy(
            activeCourse = course, players = emptyList(),
            challengerMode = null, jokerHoles = emptyList(),
            playingHoles = course.holes, halfRound = null,
            predictions = emptyMap(),
            // Choosing to set up a new game dismisses any stale resume offer, so a
            // later "Resume" can't load an older round over the one being started.
            resumable = null,
            screen = Screen.GAME_MODE
        )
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

    fun chooseNormalMode(half: String? = null) {
        val course = _state.value.activeCourse ?: return
        val mid = course.totalHoles / 2
        val holes = when (half) {
            "first" -> course.holes.take(mid)
            "second" -> course.holes.drop(mid)
            else -> course.holes
        }
        _state.value = _state.value.copy(
            challengerMode = null, jokerHoles = emptyList(),
            playingHoles = holes, halfRound = half,
            screen = Screen.SETUP
        )
    }

    fun chooseChallengerMode() {
        val course = _state.value.activeCourse ?: return
        val rolled = ChallengerMode.rollChallenger()
        val mid = course.totalHoles / 2
        val holes = if (rolled == ChallengerMode.REVERSE_NINE) {
            course.holes.drop(mid) + course.holes.take(mid)
        } else course.holes
        val jokers = if (rolled == ChallengerMode.JOKER_HOLES) {
            (1..holes.size).shuffled().take(3).sorted()
        } else emptyList()
        val half = if (rolled == ChallengerMode.REVERSE_NINE) "reverse" else null
        _state.value = _state.value.copy(
            challengerMode = rolled, jokerHoles = jokers,
            playingHoles = holes, halfRound = half,
            screen = Screen.SETUP
        )
    }

    fun rerollChallenger() {
        val course = _state.value.activeCourse ?: return
        val rolled = ChallengerMode.rollChallenger()
        val mid = course.totalHoles / 2
        val holes = if (rolled == ChallengerMode.REVERSE_NINE) {
            course.holes.drop(mid) + course.holes.take(mid)
        } else course.holes
        val jokers = if (rolled == ChallengerMode.JOKER_HOLES) {
            (1..holes.size).shuffled().take(3).sorted()
        } else emptyList()
        val half = if (rolled == ChallengerMode.REVERSE_NINE) "reverse" else null
        _state.value = _state.value.copy(
            challengerMode = rolled, jokerHoles = jokers,
            playingHoles = holes, halfRound = half
        )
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

    fun randomizeOrder() {
        val s = _state.value
        // In pair challenger modes, randomly group the players into teams of two
        // (one team of three if the count is odd) and play them as single units —
        // they share one score per hole. Otherwise just shuffle individuals.
        val units = if (s.challengerMode?.isPairs == true && s.players.size >= 2) {
            buildRandomPairs(s.players)
        } else {
            s.players.shuffled()
        }
        _state.value = s.copy(
            throwOrder = units,
            scores = units.associateWith { emptyList() },
            screen = Screen.ORDER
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
            screen = Screen.PLAY
        )
        persistActiveGame()
    }

    fun continueToHole() {
        _state.value = _state.value.copy(screen = Screen.PLAY)
    }

    fun goBackToHole() {
        val s = _state.value
        if (s.playingHoles.isEmpty()) return
        if (s.currentHole <= 1) return

        val revertedScores = s.throwOrder.associateWith { p ->
            val sc = s.scores[p] ?: emptyList()
            if (sc.isNotEmpty()) sc.dropLast(1) else sc
        }

        val prevHole = s.currentHole - 1
        val prevHoleScores = s.throwOrder.associateWith { p ->
            (s.scores[p] ?: emptyList()).lastOrNull() ?: s.playingHoles[prevHole - 1].par
        }

        _state.value = s.copy(
            scores = revertedScores,
            currentHole = prevHole,
            holeScores = prevHoleScores,
            screen = Screen.PLAY
        )
        persistActiveGame()
    }

    fun updateHoleScore(player: String, delta: Int) {
        val current = _state.value.holeScores[player] ?: 3
        _state.value = _state.value.copy(
            holeScores = _state.value.holeScores + (player to (current + delta).coerceAtLeast(1))
        )
        persistActiveGame()
    }

    /** Set a player's current-hole score directly (tap-to-pick entry). */
    fun setHoleScore(player: String, value: Int) {
        _state.value = _state.value.copy(
            holeScores = _state.value.holeScores + (player to value.coerceAtLeast(1))
        )
        persistActiveGame()
    }

    fun submitHole() {
        val s = _state.value
        val course = s.activeCourse ?: return
        val ph = s.playingHoles
        if (ph.isEmpty()) return
        val playingPar = ph.sumOf { it.par }

        val newScores = s.throwOrder.associateWith { p ->
            (s.scores[p] ?: emptyList()) + (s.holeScores[p] ?: 3)
        }

        if (s.currentHole >= ph.size) {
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
            autoBackup() // rolling safety net after each completed game
            _state.value = s.copy(scores = newScores, gameHistory = updated, finishedGameId = record.id,
                screen = Screen.SUMMARY)
            maybeSync() // share the finished round with the group (best-effort)
            return
        }

        val sorted = s.throwOrder.sortedWith(
            compareBy<String> { s.holeScores[it] ?: 99 }.thenBy { s.throwOrder.indexOf(it) }
        )
        val nextHole = s.currentHole + 1
        _state.value = s.copy(
            scores = newScores, throwOrder = sorted, currentHole = nextHole,
            holeScores = sorted.associateWith { ph[nextHole - 1].par },
            screen = Screen.ORDER_NEXT
        )
        persistActiveGame()
    }

    fun newGame() {
        repo.clearActiveGame()
        _state.value = _state.value.copy(
            screen = Screen.HOME, activeCourse = null, players = emptyList(),
            throwOrder = emptyList(), scores = emptyMap(), holeScores = emptyMap(),
            currentHole = 1, selectedGame = null, editingCourse = null,
            challengerMode = null, jokerHoles = emptyList(),
            playingHoles = emptyList(), halfRound = null,
            selectedPlayer = null, statsCourseId = null, h2hOpponent = null,
            resumable = null, predictions = emptyMap(), finishedGameId = null
        )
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
        return sorted
    }

    fun selectGame(game: GameRecord) {
        _state.value = _state.value.copy(selectedGame = game, screen = Screen.GAME_DETAIL)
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

    /** Per-player aggregates over counted rounds (see [playerStats] and [isCounted]). */
    fun getPlayerStats(): List<PlayerStats> = playerStats(_state.value.gameHistory)

    /**
     * Course handicap for a player: take their last ≤20 full normal rounds on the
     * course, average the best (lowest) ~40% of relPars, damp by 0.9, floor at 0.
     * Rewards good play, dampens blow-ups. Null if no qualifying rounds.
     */
    fun getHandicap(player: String, courseId: String): HandicapInfo? {
        val full = _state.value.courses.find { it.id == courseId }?.totalHoles ?: 18
        val rels = _state.value.gameHistory
            .filter { it.isCounted && it.courseId == courseId }
            .sortedByDescending { it.id }
            .mapNotNull { g -> g.players.find { it.name == player }?.takeIf { it.scores.size == full }?.relPar }
            .take(20)
        if (rels.isEmpty()) return null
        val keep = kotlin.math.ceil(rels.size * 0.4).toInt().coerceAtLeast(1)
        val best = rels.sorted().take(keep)
        val hcp = Math.round(best.average().toFloat() * 0.9f).coerceAtLeast(0)
        return HandicapInfo(hcp, provisional = rels.size < 3, fromRounds = rels.size)
    }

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
        _state.value = _state.value.copy(selectedPlayer = name, screen = Screen.PLAYER_DETAIL)
    }

    fun openCourseStats(courseId: String) {
        _state.value = _state.value.copy(statsCourseId = courseId, screen = Screen.COURSE_STATS)
    }

    fun openLeaderboard() {
        _state.value = _state.value.copy(screen = Screen.LEADERBOARD)
    }

    fun openH2H(opponent: String) {
        _state.value = _state.value.copy(h2hOpponent = opponent, screen = Screen.HEAD_TO_HEAD)
    }

    /** A player's win/loss record vs every opponent they've shared full normal rounds with. */
    fun getRivalries(player: String): List<RivalrySummary> {
        val games = _state.value.gameHistory.filter {
            it.isCounted && it.players.any { p -> p.name == player }
        }
        val map = linkedMapOf<String, IntArray>() // [wins, losses, ties, meetings]
        games.forEach { g ->
            val me = g.players.find { it.name == player } ?: return@forEach
            g.players.forEach { opp ->
                if (opp.name != player) {
                    val a = map.getOrPut(opp.name) { IntArray(4) }
                    a[3]++
                    when {
                        me.total < opp.total -> a[0]++
                        me.total > opp.total -> a[1]++
                        else -> a[2]++
                    }
                }
            }
        }
        return map.map { (op, a) -> RivalrySummary(op, a[3], a[0], a[1], a[2]) }
            .sortedByDescending { it.meetings }
    }

    /** Full head-to-head from a's perspective vs b (gross totals in shared rounds). */
    fun getHeadToHead(a: String, b: String): HeadToHead {
        val games = _state.value.gameHistory
            .filter { it.isCounted &&
                it.players.any { p -> p.name == a } && it.players.any { p -> p.name == b } }
            .sortedByDescending { it.id }
        var w = 0; var l = 0; var t = 0
        val meetings = games.mapNotNull { g ->
            val pa = g.players.find { it.name == a }; val pb = g.players.find { it.name == b }
            if (pa == null || pb == null) null else {
                when {
                    pa.total < pb.total -> w++
                    pa.total > pb.total -> l++
                    else -> t++
                }
                H2HMeeting(g.date, pa.total, pb.total, pa.relPar, pb.relPar)
            }
        }
        var streak = 0; var kind = ""
        for (m in meetings) { // newest first
            val res = if (m.aTotal < m.bTotal) "W" else if (m.aTotal > m.bTotal) "L" else "T"
            if (streak == 0) { kind = res; streak = 1 } else if (res == kind) streak++ else break
        }
        return HeadToHead(a, b, w, l, t, meetings, if (meetings.isEmpty()) "" else "$streak$kind")
    }

    /** Season leaderboard over a date range. Counts full normal rounds; per game,
     *  placement points = (#players − rank); a win = lowest gross total (ties share). */
    fun getLeaderboard(range: SeasonRange): List<LeaderboardEntry> {
        val minId = when (range) {
            SeasonRange.ALL -> 0L
            SeasonRange.LAST_90 -> System.currentTimeMillis() - 90L * 24 * 3600 * 1000
            SeasonRange.THIS_YEAR -> Calendar.getInstance().apply {
                set(Calendar.MONTH, 0); set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val games = _state.value.gameHistory.filter {
            it.isCounted && it.id >= minId
        }
        class Acc { var rounds = 0; var wins = 0; var pts = 0; val dgrs = mutableListOf<Float>(); var best = Int.MAX_VALUE }
        val map = linkedMapOf<String, Acc>()
        games.forEach { g ->
            val ranked = g.players.sortedBy { it.total }
            val n = ranked.size
            val winTotal = ranked.firstOrNull()?.total
            // Award placement points (1st = n … last = 1); tied players share the average.
            var i = 0
            while (i < ranked.size) {
                val tied = ranked.subList(i, ranked.size).takeWhile { it.total == ranked[i].total }
                val avgPts = (i until i + tied.size).sumOf { n - it } / tied.size
                tied.forEach { p ->
                    val a = map.getOrPut(p.name) { Acc() }
                    a.rounds++; a.dgrs.add(p.rating.overall)
                    if (p.relPar < a.best) a.best = p.relPar
                    a.pts += avgPts
                    if (p.total == winTotal) a.wins++
                }
                i += tied.size
            }
        }
        return map.map { (name, a) ->
            LeaderboardEntry(name, a.rounds, a.wins,
                if (a.dgrs.isEmpty()) 0f else a.dgrs.average().toFloat(),
                if (a.best == Int.MAX_VALUE) 0 else a.best, a.pts)
        }
    }

    /**
     * The holes actually played in a game (with their pars/difficulties at the time).
     * Prefers the immutable snapshot stored on the record; falls back to reconstructing
     * from the current course for legacy records. Null if neither is available.
     */
    /** Public, half-round/snapshot-aware resolver so the edit grid matches editRoundScore. */
    fun holesForGame(game: GameRecord): List<HoleData>? = playingHolesFor(game)

    private fun playingHolesFor(game: GameRecord): List<HoleData>? {
        game.courseHoles?.takeIf { it.isNotEmpty() }?.let { return it }
        val course = _state.value.courses.find { it.id == game.courseId } ?: return null
        val mid = course.totalHoles / 2
        return when (game.halfRound) {
            "first" -> course.holes.take(mid)
            "second" -> course.holes.drop(mid)
            "reverse" -> course.holes.drop(mid) + course.holes.take(mid)
            else -> course.holes
        }
    }

    /** Full detail for one player, built from their NORMAL games only (challenger excluded). */
    fun getPlayerDetail(name: String): PlayerDetail {
        // Every normal round (incl. front/back nines) is LISTED on the profile, newest first...
        val listed = _state.value.gameHistory.filter { it.challengerMode == null }
            .sortedByDescending { it.id }
            .mapNotNull { g -> g.players.find { it.name == name }?.let { PlayerRoundEntry(g, it) } }
        // ...but only counted (full) rounds feed the numbers.
        val entries = listed.filter { it.game.isCounted }
        if (entries.isEmpty()) {
            return PlayerDetail(
                stats = PlayerStats(name, 0, 0f, 0f, 0, 0, 0f, 0f, null),
                rounds = listed, ratingTrend = emptyList(),
                distribution = ScoreDistribution(), worstRelPar = 0,
                holePerf = emptyList(), holeCourseName = null
            )
        }
        val results = entries.map { it.result }
        val statsAgg = getPlayerStats().find { it.name == name }
            ?: PlayerStats(name, results.size,
                results.map { it.total }.average().toFloat(),
                results.map { it.relPar }.average().toFloat(),
                results.minOf { it.total }, results.minOf { it.relPar },
                results.map { it.rating.overall }.average().toFloat(),
                results.maxOf { it.rating.overall }, null)

        // DGR trend, oldest → newest
        val trend = entries.asReversed().map { it.result.rating.overall }

        // Score distribution across every hole of every counted round
        var e = 0; var b = 0; var p = 0; var bo = 0; var d = 0
        entries.forEach { entry ->
            val holes = playingHolesFor(entry.game) ?: return@forEach
            val sc = entry.result.scores
            if (holes.size != sc.size) return@forEach
            sc.forEachIndexed { i, s ->
                when (s - holes[i].par) {
                    in Int.MIN_VALUE..-2 -> e++
                    -1 -> b++
                    0 -> p++
                    1 -> bo++
                    else -> d++
                }
            }
        }
        val dist = ScoreDistribution(e, b, p, bo, d)
        val worstRel = results.maxOf { it.relPar }

        // Per-hole performance on the course the player has the most FULL rounds on
        val fullByCourse = entries.filter { it.game.halfRound == null }.groupBy { it.game.courseId }
        val bestCourseId = fullByCourse.maxByOrNull { it.value.size }?.key
        var holePerf: List<PlayerHolePerf> = emptyList()
        var holeCourseName: String? = null
        if (bestCourseId != null) {
            val course = _state.value.courses.find { it.id == bestCourseId }
            val games = fullByCourse[bestCourseId].orEmpty()
                .filter { course != null && it.result.scores.size == course.totalHoles }
            if (course != null && games.isNotEmpty()) {
                holePerf = course.holes.mapIndexed { i, h ->
                    val sc = games.map { it.result.scores[i] }
                    PlayerHolePerf(h.number, h.par, sc.size, sc.average().toFloat(), sc.min())
                }
                holeCourseName = course.name
            }
        }
        return PlayerDetail(statsAgg, listed, trend, dist, worstRel, holePerf, holeCourseName, bestCourseId)
    }

    /** Aggregate per-hole stats for a course, from full NORMAL rounds played on it. */
    fun getCourseStats(courseId: String): CourseStats? {
        val course = _state.value.courses.find { it.id == courseId } ?: return null
        val n = course.totalHoles
        val games = _state.value.gameHistory.filter {
            it.isCounted && it.courseId == courseId
        }
        // Per-hole-index: collect raw scores and each score's deviation from the par
        // that was actually in effect when it was played (snapshot-aware).
        val scoresByHole = List(n) { mutableListOf<Int>() }
        val vsParByHole = List(n) { mutableListOf<Int>() }
        var cards = 0
        var gamesCounted = 0
        games.forEach { g ->
            val snap = g.courseHoles
            val valid = g.players.filter { it.scores.size == n }
            if (valid.isNotEmpty()) gamesCounted++
            valid.forEach { card ->
                cards++
                for (i in 0 until n) {
                    val parAt = snap?.getOrNull(i)?.par ?: course.holes[i].par
                    scoresByHole[i].add(card.scores[i])
                    vsParByHole[i].add(card.scores[i] - parAt)
                }
            }
        }
        val holeStats = course.holes.mapIndexed { i, h ->
            val sc = scoresByHole[i]; val vp = vsParByHole[i]; val cnt = sc.size
            CourseHoleStat(
                hole = h,
                played = cnt,
                avgScore = if (cnt > 0) sc.average().toFloat() else h.par.toFloat(),
                avgVsPar = if (cnt > 0) vp.average().toFloat() else 0f,
                birdieRate = if (cnt > 0) vp.count { it < 0 } / cnt.toFloat() else 0f,
                parRate = if (cnt > 0) vp.count { it == 0 } / cnt.toFloat() else 0f,
                bogeyPlusRate = if (cnt > 0) vp.count { it > 0 } / cnt.toFloat() else 0f,
                bestScore = sc.minOrNull() ?: h.par,
                aces = sc.count { it == 1 }
            )
        }
        return CourseStats(course, gamesCounted, cards, holeStats)
    }

    /** Hall-of-fame records for a course, from full normal rounds. Empty if no data. */
    fun getCourseRecords(courseId: String): List<CourseRecord> {
        val course = _state.value.courses.find { it.id == courseId } ?: return emptyList()
        val full = course.totalHoles
        val games = _state.value.gameHistory.filter {
            it.isCounted && it.courseId == courseId
        }
        fun fmtRel(r: Int) = if (r == 0) "E" else if (r > 0) "+$r" else "$r"
        fun longestPar(diffs: List<Int>): Int {
            var b = 0; var run = 0
            for (d in diffs) { if (d <= 0) { run++; if (run > b) b = run } else run = 0 }
            return b
        }
        data class Row(val date: String, val name: String, val total: Int, val relPar: Int,
                       val dgr: Float, val diffs: List<Int>, val birdies: Int)
        val rows = mutableListOf<Row>()
        var biggestWin: Triple<Int, String, String>? = null
        var firstAce: Triple<Long, String, String>? = null // id, name, "Hole N"
        games.forEach { g ->
            val holes = playingHolesFor(g) ?: return@forEach
            if (holes.size != full) return@forEach
            val cards = g.players.filter { it.scores.size == full }
            cards.forEach { p ->
                val diffs = p.scores.indices.map { p.scores[it] - holes[it].par }
                rows.add(Row(g.date, p.name, p.total, p.relPar, p.rating.overall, diffs, diffs.count { it <= -1 }))
                val aceIdx = p.scores.indexOfFirst { it == 1 }
                if (aceIdx >= 0 && (firstAce == null || g.id < firstAce!!.first)) {
                    firstAce = Triple(g.id, p.name, "${S.hole} ${holes[aceIdx].number}")
                }
            }
            if (cards.size >= 2) {
                val sorted = cards.sortedBy { it.total }
                val margin = sorted[1].total - sorted[0].total
                if (biggestWin == null || margin > biggestWin!!.first) biggestWin = Triple(margin, sorted[0].name, g.date)
            }
        }
        if (rows.isEmpty()) return emptyList()
        val out = mutableListOf<CourseRecord>()
        rows.minByOrNull { it.total }!!.let {
            out.add(CourseRecord("🏆", S.recLowestRound, "${it.total} (${fmtRel(it.relPar)})", it.name, it.date)) }
        firstAce?.let { out.add(CourseRecord("🌟", S.recFirstAce, it.third, it.second, "")) }
        rows.maxByOrNull { it.birdies }!!.let {
            if (it.birdies > 0) out.add(CourseRecord("🐦", S.recMostBirdies, "${it.birdies}", it.name, it.date)) }
        rows.maxByOrNull { longestPar(it.diffs) }!!.let {
            val s = longestPar(it.diffs)
            if (s > 0) out.add(CourseRecord("🚂", S.recLongestStreak, "$s", it.name, it.date)) }
        rows.maxByOrNull { it.dgr }!!.let {
            out.add(CourseRecord("⭐", S.recBestDgr, "%.2f".format(it.dgr), it.name, it.date)) }
        biggestWin?.let { if (it.first > 0) out.add(CourseRecord("💥", S.recBiggestWin, "+${it.first}", it.second, it.third)) }
        return out
    }

    /** Per-hole strokes gained vs the group: player's hole average minus the field's. */
    fun getStrokesGained(player: String, courseId: String): List<HoleSG> {
        val course = _state.value.courses.find { it.id == courseId } ?: return emptyList()
        val full = course.totalHoles
        val stats = getCourseStats(courseId) ?: return emptyList()
        if (stats.holes.size != full) return emptyList()
        val byHole = List(full) { mutableListOf<Int>() }
        _state.value.gameHistory
            .filter { it.isCounted && it.courseId == courseId }
            .forEach { g ->
                val res = g.players.find { it.name == player } ?: return@forEach
                if (res.scores.size != full) return@forEach
                res.scores.forEachIndexed { i, s -> if (i < full) byHole[i].add(s) }
            }
        if (byHole.all { it.isEmpty() }) return emptyList()
        return (0 until full).map { i ->
            val h = course.holes[i]
            val pAvg = if (byHole[i].isEmpty()) h.par.toFloat() else byHole[i].average().toFloat()
            HoleSG(h.number, h.par, pAvg, stats.holes[i].avgScore)
        }
    }

    // ── Coaching & deeper analytics (Wave 2) ───────────────────────────────

    /** Player's per-hole scores on a course (full normal rounds), index-aligned to course.holes. */
    private fun playerHoleScores(player: String, courseId: String): List<MutableList<Int>>? {
        val course = _state.value.courses.find { it.id == courseId } ?: return null
        val full = course.totalHoles
        val byHole = List(full) { mutableListOf<Int>() }
        _state.value.gameHistory
            .filter { it.isCounted && it.courseId == courseId }
            .forEach { g ->
                val res = g.players.find { it.name == player } ?: return@forEach
                if (res.scores.size != full) return@forEach
                res.scores.forEachIndexed { i, sc -> byHole[i].add(sc) }
            }
        return byHole
    }

    /** Volatility / front-9 vs back-9 profile across all of a player's counted rounds. */
    fun getConsistencyProfile(player: String): ConsistencyProfile? {
        val entries = _state.value.gameHistory
            .filter { it.isCounted && it.players.any { p -> p.name == player } }
            .mapNotNull { g -> g.players.find { it.name == player }?.let { g to it } }
        if (entries.isEmpty()) return null
        val rels = entries.map { it.second.relPar }
        val avg = rels.average().toFloat()
        val sd = kotlin.math.sqrt(rels.map { (it - avg) * (it - avg) }.average()).toFloat()
        val f = mutableListOf<Int>(); val b = mutableListOf<Int>()
        entries.forEach { (g, res) ->
            if (g.halfRound != null) return@forEach
            val holes = playingHolesFor(g) ?: return@forEach
            if (res.scores.size != holes.size || holes.size < 18) return@forEach
            f.add((0 until 9).sumOf { res.scores[it] - holes[it].par })
            b.add((9 until 18).sumOf { res.scores[it] - holes[it].par })
        }
        return ConsistencyProfile(
            rounds = rels.size, avgRelPar = avg, stdDev = sd,
            bestRelPar = rels.min(), worstRelPar = rels.max(),
            front9Avg = if (f.isEmpty()) null else f.average().toFloat(),
            back9Avg = if (b.isEmpty()) null else b.average().toFloat()
        )
    }

    /** Best-ball "dream round": the player's lowest score on every hole, summed. */
    fun getDreamRound(player: String, courseId: String): DreamRound? {
        val course = _state.value.courses.find { it.id == courseId } ?: return null
        val byHole = playerHoleScores(player, courseId) ?: return null
        if (byHole.any { it.isEmpty() }) return null
        val bests = byHole.map { it.min() }
        return DreamRound(bests.sum(), course.totalPar, bests, course.name)
    }

    /** Per-hole strategic targets (median, birdie %, blow-up %) for a player. */
    fun getHoleTargets(player: String, courseId: String): List<HoleTarget> {
        val course = _state.value.courses.find { it.id == courseId } ?: return emptyList()
        val byHole = playerHoleScores(player, courseId) ?: return emptyList()
        if (byHole.all { it.isEmpty() }) return emptyList()
        return course.holes.mapIndexed { i, h ->
            val xs = byHole[i].sorted()
            if (xs.isEmpty()) HoleTarget(h.number, h.par, h.par, 0f, 0f, false)
            else {
                val median = if (xs.size % 2 == 1) xs[xs.size / 2]
                    else Math.round((xs[xs.size / 2 - 1] + xs[xs.size / 2]) / 2f)
                val birdie = xs.count { it < h.par } / xs.size.toFloat()
                val blow = xs.count { it - h.par >= 2 } / xs.size.toFloat()
                HoleTarget(h.number, h.par, median, birdie, blow, attack = birdie >= 0.25f && blow <= 0.2f)
            }
        }
    }

    /** Rule-based, bilingual scouting report (3–5 bullet talking points) for a player. */
    fun getScoutingReport(player: String, courseId: String): List<String> {
        val detail = getPlayerDetail(player)
        if (detail.rounds.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        out.add(S.coachOverall(detail.stats.avgRating))
        val hp = detail.holePerf
        if (hp.isNotEmpty()) {
            hp.minByOrNull { it.avgVsPar }?.let { if (it.avgVsPar < -0.1f) out.add(S.coachBestHole(it.number, it.avgVsPar)) }
            hp.maxByOrNull { it.avgVsPar }?.let { if (it.avgVsPar > 0.4f) out.add(S.coachWorstHole(it.number, it.avgVsPar)) }
            val worstPar = hp.groupBy { it.par }.entries.filter { it.value.size >= 2 }
                .maxByOrNull { e -> e.value.map { it.avgVsPar }.average() }
            if (worstPar != null) {
                val avg = worstPar.value.map { it.avgVsPar }.average().toFloat()
                if (avg > 0.3f) out.add(S.coachParWeak(worstPar.key, avg))
            }
        }
        getConsistencyProfile(player)?.let { cp ->
            if (cp.front9Avg != null && cp.back9Avg != null) {
                val d = cp.back9Avg - cp.front9Avg
                if (d >= 1.0f) out.add(S.coachFade(cp.front9Avg, cp.back9Avg))
                else if (d <= -1.0f) out.add(S.coachCharge(cp.front9Avg, cp.back9Avg))
            }
            if (cp.rounds >= 4) {
                if (cp.stdDev >= 4f) out.add(S.coachVolatile())
                else if (cp.stdDev <= 2f) out.add(S.coachSteady())
            }
        }
        val form = detail.stats.latestForm ?: 0f
        when {
            form >= 0.06f -> out.add(S.coachFormUp())
            form <= -0.06f -> out.add(S.coachFormDown())
        }
        return out.take(5)
    }

    // ── Social & rivalry (Wave 2) ──────────────────────────────────────────

    /** The title belt between [a] and [b]: held by the winner of the most recent
     *  decisive meeting, with [Belt.defenses] = consecutive recent wins by that holder. */
    fun getBelt(a: String, b: String): Belt? {
        val h2h = getHeadToHead(a, b)
        val decisive = h2h.meetings.firstOrNull { it.aTotal != it.bTotal } ?: return null
        val holder = if (decisive.aTotal < decisive.bTotal) a else b
        var def = 0
        for (m in h2h.meetings) { // newest first
            val w = when { m.aTotal < m.bTotal -> a; m.bTotal < m.aTotal -> b; else -> null }
            if (w == holder) def++ else break
        }
        return Belt(holder, if (holder == a) b else a, def)
    }

    /** All current title belts across the saved-player pool, longest reign first. */
    fun getBelts(): List<Belt> {
        val players = _state.value.savedPlayers
        val out = mutableListOf<Belt>()
        for (i in players.indices) for (j in i + 1 until players.size) {
            getBelt(players[i], players[j])?.let { out.add(it) }
        }
        return out.sortedByDescending { it.defenses }
    }

    /** Net beer debts: a loser owes the winner one beer per defeat, netted per pair. */
    fun getBeerLedger(): List<BeerDebt> {
        val players = _state.value.savedPlayers
        val out = mutableListOf<BeerDebt>()
        for (i in players.indices) for (j in i + 1 until players.size) {
            val a = players[i]; val b = players[j]
            val h2h = getHeadToHead(a, b) // a's perspective: wins = a beat b, losses = a lost to b
            val net = h2h.losses - h2h.wins // >0 → a owes b
            when {
                net > 0 -> out.add(BeerDebt(a, b, net))
                net < 0 -> out.add(BeerDebt(b, a, -net))
            }
        }
        return out.sortedByDescending { it.beers }
    }

    /** Season "oracle" accuracy from podium predictions across all rounds. */
    fun getOracleStandings(): List<OracleStanding> {
        val map = linkedMapOf<String, IntArray>() // [calls, correct]
        _state.value.gameHistory.filter { it.isCounted }.forEach { g ->
            val preds = g.social?.predictions ?: return@forEach
            if (preds.isEmpty()) return@forEach
            val ranked = g.players.sortedBy { it.total }
            if (ranked.size < 2) return@forEach
            val winner = ranked.first().name; val loser = ranked.last().name
            preds.forEach { (predictor, pick) ->
                val a = map.getOrPut(predictor) { IntArray(2) }
                if (pick.winner.isNotBlank()) { a[0]++; if (pick.winner == winner) a[1]++ }
                if (pick.loser.isNotBlank()) { a[0]++; if (pick.loser == loser) a[1]++ }
            }
        }
        return map.map { (n, a) -> OracleStanding(n, a[0], a[1]) }
            .filter { it.calls > 0 }.sortedByDescending { it.pct }
    }

    /** Season MVP vote tally across all rounds. */
    fun getMvpTally(): List<MvpCount> {
        val counts = linkedMapOf<String, Int>()
        _state.value.gameHistory.forEach { g ->
            g.social?.mvpVotes?.forEach { name -> counts[name] = (counts[name] ?: 0) + 1 }
        }
        return counts.map { (n, c) -> MvpCount(n, c) }.sortedByDescending { it.votes }
    }

    /** Cast one MVP vote on a saved round and re-persist history. */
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

    fun openWrapped() { _state.value = _state.value.copy(screen = Screen.SEASON_WRAPPED) }

    /** Swipeable season "Wrapped" recap built from full normal rounds (all-time). */
    fun getSeasonWrapped(): List<WrapSlide> {
        val games = _state.value.gameHistory.filter { it.isCounted }
        if (games.isEmpty()) return emptyList()
        fun fmtRel(r: Int) = if (r == 0) "E" else if (r > 0) "+$r" else "$r"
        val slides = mutableListOf<WrapSlide>()
        val totalThrows = games.sumOf { g -> g.players.sumOf { it.total } }
        slides.add(WrapSlide("🥏", S.wrapIntro, S.roundsValue(games.size), S.wrapThrows(totalThrows)))

        val byRounds = linkedMapOf<String, Int>()
        games.forEach { it.players.forEach { p -> byRounds[p.name] = (byRounds[p.name] ?: 0) + 1 } }
        byRounds.maxByOrNull { it.value }?.let {
            slides.add(WrapSlide("🏃", S.wrapMostActive, it.key, S.wrapRoundsSub(it.value)))
        }
        val allCards = games.flatMap { g -> g.players.map { g to it } }
        // Totals only compare on one course: the lowest round comes from the most-played one.
        val mainCourse = games.groupingBy { it.courseId }.eachCount().maxByOrNull { it.value }?.key
        allCards.filter { it.first.courseId == mainCourse }.minByOrNull { it.second.total }?.let { (g, p) ->
            slides.add(WrapSlide("🏆", S.recLowestRound, "${p.total} (${fmtRel(p.relPar)})", "${p.name} · ${g.date}"))
        }
        allCards.maxByOrNull { it.second.rating.overall }?.let { (g, p) ->
            slides.add(WrapSlide("⭐", S.recBestDgr, "%.2f".format(p.rating.overall), "${p.name} · ${g.date}"))
        }
        getLeaderboard(SeasonRange.ALL).maxByOrNull { it.points }?.let {
            slides.add(WrapSlide("👑", S.wrapChampion, it.name, "${it.points} ${S.points} · ${it.wins} ${S.wins}"))
        }
        getMvpTally().firstOrNull()?.let {
            slides.add(WrapSlide("🌟", S.wrapMvp, it.name, "${it.votes} ${S.votesLabel}"))
        }
        slides.add(WrapSlide("🎉", S.wrapOutro, S.discGolf, ""))
        return slides
    }

    /** The lowest full-normal total ever shot on a course (the "ghost" to chase). */
    fun getCourseBestTotal(courseId: String): Int? =
        _state.value.gameHistory
            .filter { it.isCounted && it.courseId == courseId }
            .flatMap { it.players }
            .minOfOrNull { it.total }

    /** A past round played on today's calendar day (≥ ~3 weeks ago), newest first. */
    fun getOnThisDay(): GameRecord? {
        val now = Calendar.getInstance()
        val m = now.get(Calendar.MONTH); val d = now.get(Calendar.DAY_OF_MONTH)
        return _state.value.gameHistory
            .filter {
                val c = Calendar.getInstance().apply { timeInMillis = it.id }
                c.get(Calendar.MONTH) == m && c.get(Calendar.DAY_OF_MONTH) == d &&
                    (now.timeInMillis - it.id) > 20L * 24 * 3600 * 1000
            }
            .maxByOrNull { it.id }
    }

    /** Lifetime achievements for a player on a course (full normal rounds only).
     *  [excludeGameId] omits one round (used to diff "before vs after" this round). */
    fun getAchievements(player: String, courseId: String, excludeGameId: Long? = null): List<EarnedAchievement> {
        // The catalog's thresholds (absolute totals, signature hole numbers) were calibrated on
        // the default course; on any other course they would unlock nonsense.
        if (courseId != Achievements.courseId) return emptyList()
        val course = _state.value.courses.find { it.id == courseId }
        val full = course?.totalHoles ?: 18
        val games = _state.value.gameHistory.filter {
            it.isCounted && it.courseId == courseId && it.id != excludeGameId
        }
        val views = games.mapNotNull { g ->
            val res = g.players.find { it.name == player } ?: return@mapNotNull null
            val holes = playingHolesFor(g) ?: return@mapNotNull null
            if (res.scores.size != full || holes.size != full) return@mapNotNull null
            RoundView(g.date, res.total, res.relPar, res.rating.overall, res.scores, holes)
        }
        return Achievements.ALL.map { EarnedAchievement(it, it.metric(views)) }
    }

    /** Achievements a player unlocked specifically in the round [gameId] on [courseId]. */
    fun getNewlyUnlocked(player: String, courseId: String, gameId: Long): List<AchievementDef> {
        val before = getAchievements(player, courseId, excludeGameId = gameId)
            .filter { it.unlocked }.map { it.def.id }.toSet()
        return getAchievements(player, courseId)
            .filter { it.unlocked && it.def.id !in before }.map { it.def }
    }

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

    /** Match awards for a stored game (history detail). */
    fun getMatchAwardsFor(game: GameRecord): Map<String, List<MatchAwardDef>> {
        val holes = playingHolesFor(game) ?: return emptyMap()
        val views = game.players.mapNotNull { p ->
            if (p.scores.size != holes.size) null
            else MatchPlayerView(p.name, p.total, p.relPar, p.rating.overall, p.scores, holes)
        }
        val full = game.halfRound == null && game.players.all { it.scores.size == holes.size }
        val home = full && game.challengerMode == null && game.courseId == DEFAULT_COURSE.id && holes.size == 18
        return MatchAwards.assign(views, MatchRound(full = full, homeCourse = home))
    }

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
        return true
    }

    // ── Group sync ────────────────────────────────────────────────────────

    /**
     * Apply a pasted group code (url+group+token). Returns false if it can't be decoded;
     * [onResult] then reports whether the connection actually WORKS (see [applySyncConfig]).
     */
    fun configureSync(code: String, onResult: (SyncResult) -> Unit = {}): Boolean {
        val (url, group, token) = SyncCode.decode(code) ?: return false
        return applySyncConfig(url, group, token, onResult)
    }

    /** Manual setup (the group owner): enter server URL, group id and token directly. */
    fun configureSyncManual(url: String, group: String, token: String, onResult: (SyncResult) -> Unit = {}): Boolean =
        applySyncConfig(url, group, token, onResult)

    /**
     * Save a sync config, then use the first sync as the connection test. A wrong token, a
     * URL typed without a scheme, or a phone that hasn't joined the tailnet yet all fail
     * silently and identically inside [SyncClient] — so without this a friend can sit on a
     * green "Connected" line for weeks while nothing they score ever reaches the group. On a
     * hard failure we roll the config back so the UI keeps offering the Connect box.
     */
    private fun applySyncConfig(url: String, group: String, token: String, onResult: (SyncResult) -> Unit): Boolean {
        if (url.isBlank() || group.isBlank() || token.isBlank()) return false
        // Without a scheme, URL() throws inside SyncClient and every sync fails forever.
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        repo.saveSyncConfig(url, group, token)
        _state.value = _state.value.copy(syncConfigured = true)
        syncNow { r ->
            if (r == SyncResult.FAILED) {
                repo.clearSyncConfig()
                _state.value = _state.value.copy(syncConfigured = false, lastSyncedAt = 0L)
            }
            onResult(r)
        }
        return true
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
