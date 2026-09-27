package com.discgolf.ljubljana.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Single-file backup wrapper written to / read from a user-chosen file outside
 * the app sandbox. `schema` lets a future version detect and migrate old backups.
 */
data class BackupData(
    val schema: Int = BACKUP_SCHEMA,
    val exportedAt: String = "",
    val appVersion: String = "",
    val courses: List<CourseData> = emptyList(),
    val players: List<String> = emptyList(),
    val history: List<GameRecord> = emptyList(),
    val trash: List<TrashedItem> = emptyList(),
    val lang: String = Lang.EN.name,
    val handicapEnabled: Boolean = false,
    val strobeMode: Boolean = false,
    // Per-name "last added/restored" time for the saved-player roster, so a deleted
    // player can be re-added and have it propagate across devices (a name is alive iff
    // its addedAt is newer than any tombstone for it). Absent on legacy => empty.
    val playerAddedAt: Map<String, Long> = emptyMap(),
    // Device-local personalisation (schema 7). Carried by file backup/restore, but NOT by
    // group sync — they describe this phone, not the shared group data (see applyMergedBlob).
    val themePref: String = ThemePref.SYSTEM.name,
    val primaryPlayer: String? = null,
    val remindersEnabled: Boolean = false,
    val seasonGoals: Map<String, SeasonGoal> = emptyMap()
) {
    companion object {
        // 2: ratings stored under the new DGR display scale (+9 ≈ 1.00).
        // 3: added handicapEnabled setting.
        // 4: added strobeMode setting.
        // 5: GameRecord.social (podium predictions + MVP votes) — nested, nullable.
        // 6: multi-device sync fields (GameRecord.scorecardUpdatedAt/editSeq/originDeviceId,
        //    CourseData.updatedAt, TrashedItem.entityUpdatedAt) — all additive/defaulted.
        // 7: device-local personalisation (themePref, primaryPlayer, remindersEnabled, seasonGoals).
        const val BACKUP_SCHEMA = 7
    }
}

class GameRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("disc_golf_v2", Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        migrateRatingScaleIfNeeded()
    }

    // ── Rating scale migration ───────────────────────────────────────────
    /**
     * One-time migration that brings stored ratings onto the current DGR scale.
     * Ratings are recomputed from each player's stored per-hole scores, so it does
     * not matter what scale they were saved under — see [withRecomputedRatings].
     */
    private fun migrateRatingScaleIfNeeded() {
        if (prefs.getInt(KEY_RATING_SCALE, 0) >= RATING_SCALE_VERSION) return
        try {
            val courses = loadCourses().associateBy { it.id }
            loadHistory().takeIf { it.isNotEmpty() }
                ?.map { it.withRecomputedRatings(courses) }
                ?.let { saveHistory(it) }
            loadTrash().takeIf { it.isNotEmpty() }
                ?.map { item ->
                    item.gameRecord?.let { item.copy(gameRecord = it.withRecomputedRatings(courses)) } ?: item
                }
                ?.let { saveTrash(it) }
        } finally {
            // Mark done even on a no-op (fresh install) so we never re-run.
            prefs.edit().putInt(KEY_RATING_SCALE, RATING_SCALE_VERSION).apply()
        }
    }

    /**
     * Recompute every player's rating from their stored per-hole scores using the
     * current DGR scale. Scale-agnostic and idempotent: whatever scale a rating was
     * saved under (raw, or any previously-shipped remap), we derive it fresh from
     * the scores and the hole pars/difficulties — matching how a live game scores.
     * Falls back to the stored rating only when the course can't be reconstructed
     * (e.g. a custom course was permanently deleted) or the scorecard is incomplete.
     */
    private fun GameRecord.withRecomputedRatings(courses: Map<String, CourseData>): GameRecord {
        // Prefer the holes snapshotted on the record (immune to course edits/deletion);
        // fall back to reconstructing from the current course for legacy records.
        val holes = courseHoles?.takeIf { it.isNotEmpty() } ?: run {
            val course = courses[courseId] ?: return this
            val mid = course.totalHoles / 2
            when (halfRound) {
                "first" -> course.holes.take(mid)
                "second" -> course.holes.drop(mid)
                "reverse" -> course.holes.drop(mid) + course.holes.take(mid)
                else -> course.holes
            }
        }
        val playCourse = CourseData(name = courseName, holes = holes)
        return copy(players = players.map { p ->
            if (p.scores.size == holes.size)
                p.copy(rating = RatingCalculator.calculate(p.scores, playCourse))
            else p
        })
    }

    // ── Courses ──────────────────────────────────────────────────────────
    fun loadCourses(): List<CourseData> {
        val json = prefs.getString("courses", null)
        if (json != null) {
            val type = object : TypeToken<List<CourseData>>() {}.type
            return try { gson.fromJson(json, type) } catch (e: Exception) { listOf(DEFAULT_COURSE) }
        }
        // First run: seed with default
        val defaults = listOf(DEFAULT_COURSE)
        saveCourses(defaults)
        return defaults
    }

    fun saveCourses(courses: List<CourseData>) {
        prefs.edit().putString("courses", gson.toJson(courses)).apply()
    }

    // ── Players ──────────────────────────────────────────────────────────
    fun loadPlayers(): List<String> {
        val json = prefs.getString("players", null) ?: return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        return try { gson.fromJson(json, type) } catch (e: Exception) { emptyList() }
    }

    fun savePlayers(players: List<String>) {
        prefs.edit().putString("players", gson.toJson(players)).apply()
    }

    /** Per-name last-added/restored timestamps (roster alive-intent for sync). */
    fun loadPlayerAddedAt(): Map<String, Long> {
        val json = prefs.getString("player_added_at", null) ?: return emptyMap()
        val type = object : TypeToken<Map<String, Long>>() {}.type
        return try { gson.fromJson(json, type) } catch (e: Exception) { emptyMap() }
    }

    fun savePlayerAddedAt(map: Map<String, Long>) {
        prefs.edit().putString("player_added_at", gson.toJson(map)).apply()
    }

    // ── Game History ─────────────────────────────────────────────────────
    fun loadHistory(): List<GameRecord> {
        val json = prefs.getString("history", null) ?: return emptyList()
        val type = object : TypeToken<List<GameRecord>>() {}.type
        return try { gson.fromJson(json, type) } catch (e: Exception) { emptyList() }
    }

    fun saveHistory(history: List<GameRecord>) {
        prefs.edit().putString("history", gson.toJson(history)).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    // ── Trash ────────────────────────────────────────────────────────────
    fun loadTrash(): List<TrashedItem> {
        val json = prefs.getString("trash", null) ?: return emptyList()
        val type = object : TypeToken<List<TrashedItem>>() {}.type
        return try { gson.fromJson(json, type) } catch (e: Exception) { emptyList() }
    }

    fun saveTrash(trash: List<TrashedItem>) {
        prefs.edit().putString("trash", gson.toJson(trash)).apply()
    }

    // ── Language ──────────────────────────────────────────────────────────
    fun loadLang(): Lang {
        val code = prefs.getString("lang", "EN") ?: "EN"
        return try { Lang.valueOf(code) } catch (e: Exception) { Lang.EN }
    }

    fun saveLang(lang: Lang) {
        prefs.edit().putString("lang", lang.name).apply()
    }

    // ── Theme ─────────────────────────────────────────────────────────────
    fun loadThemePref(): ThemePref {
        val code = prefs.getString("theme_pref", ThemePref.SYSTEM.name) ?: ThemePref.SYSTEM.name
        return try { ThemePref.valueOf(code) } catch (e: Exception) { ThemePref.SYSTEM }
    }

    fun saveThemePref(pref: ThemePref) {
        prefs.edit().putString("theme_pref", pref.name).apply()
    }

    // ── Primary player (who owns this phone) ──────────────────────────────
    fun loadPrimaryPlayer(): String? = prefs.getString("primary_player", null)?.takeIf { it.isNotBlank() }
    fun savePrimaryPlayer(name: String?) {
        if (name.isNullOrBlank()) prefs.edit().remove("primary_player").apply()
        else prefs.edit().putString("primary_player", name).apply()
    }

    // ── Season goals (per player) ─────────────────────────────────────────
    fun loadGoals(): Map<String, SeasonGoal> {
        val json = prefs.getString("season_goals", null) ?: return emptyMap()
        val type = object : TypeToken<Map<String, SeasonGoal>>() {}.type
        return try { gson.fromJson(json, type) } catch (e: Exception) { emptyMap() }
    }

    fun saveGoals(map: Map<String, SeasonGoal>) {
        prefs.edit().putString("season_goals", gson.toJson(map)).apply()
    }

    // ── Reminders ─────────────────────────────────────────────────────────
    fun loadRemindersEnabled(): Boolean = prefs.getBoolean("reminders_enabled", false)
    fun saveRemindersEnabled(on: Boolean) { prefs.edit().putBoolean("reminders_enabled", on).apply() }
    fun loadLastReminderAt(): Long = prefs.getLong("last_reminder_at", 0L)
    fun saveLastReminderAt(at: Long) { prefs.edit().putLong("last_reminder_at", at).apply() }

    // ── Settings ──────────────────────────────────────────────────────────
    fun loadHandicapEnabled(): Boolean = prefs.getBoolean("handicap_enabled", false)
    fun saveHandicapEnabled(on: Boolean) {
        prefs.edit().putBoolean("handicap_enabled", on).apply()
    }

    fun loadStrobe(): Boolean = prefs.getBoolean("strobe_mode", false)
    fun saveStrobe(on: Boolean) {
        prefs.edit().putBoolean("strobe_mode", on).apply()
    }

    // ── Device identity (multi-device sync) ───────────────────────────────
    /**
     * Stable per-install id, generated once and persisted. Stamped onto rounds this
     * device mints so the merge can tell two devices' rounds apart even when their
     * millisecond [GameRecord.id]s collide. Never synced as shared data.
     */
    fun deviceId(): String {
        prefs.getString("device_id", null)?.let { return it }
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("device_id", id).apply()
        return id
    }

    // ── Group sync configuration ──────────────────────────────────────────
    fun loadSyncUrl(): String = prefs.getString("sync_url", "") ?: ""
    fun loadSyncGroup(): String = prefs.getString("sync_group", "") ?: ""
    fun loadSyncToken(): String = prefs.getString("sync_token", "") ?: ""
    fun isSyncConfigured(): Boolean =
        loadSyncUrl().isNotBlank() && loadSyncGroup().isNotBlank() && loadSyncToken().isNotBlank()

    fun saveSyncConfig(url: String, group: String, token: String) {
        prefs.edit()
            .putString("sync_url", url.trim())
            .putString("sync_group", group.trim())
            .putString("sync_token", token.trim())
            .apply()
    }

    fun clearSyncConfig() {
        prefs.edit().remove("sync_url").remove("sync_group").remove("sync_token")
            .remove("last_synced_version").remove("last_synced_at").apply()
    }

    fun loadLastSyncedAt(): Long = prefs.getLong("last_synced_at", 0L)
    fun loadLastSyncedVersion(): Long = prefs.getLong("last_synced_version", -1L)
    fun saveLastSynced(version: Long, at: Long) {
        prefs.edit().putLong("last_synced_version", version).putLong("last_synced_at", at).apply()
    }

    // ── In-progress round (crash-safe resume) ────────────────────────────
    /** The persisted in-progress round, or null if none / unreadable. */
    fun loadActiveGame(): ActiveGame? {
        val json = prefs.getString("active_game", null) ?: return null
        return try { gson.fromJson(json, ActiveGame::class.java) } catch (e: Exception) { null }
    }

    fun saveActiveGame(game: ActiveGame) {
        prefs.edit().putString("active_game", gson.toJson(game)).apply()
    }

    fun clearActiveGame() {
        prefs.edit().remove("active_game").apply()
    }

    // ── Backup & Restore ─────────────────────────────────────────────────
    /** Serialize all app data to a single JSON string for export to a file. */
    fun exportJson(appVersion: String = ""): String {
        val backup = BackupData(
            schema = BackupData.BACKUP_SCHEMA,
            exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()),
            appVersion = appVersion,
            courses = loadCourses(),
            players = loadPlayers(),
            history = loadHistory(),
            trash = loadTrash(),
            lang = loadLang().name,
            handicapEnabled = loadHandicapEnabled(),
            strobeMode = loadStrobe(),
            playerAddedAt = loadPlayerAddedAt(),
            themePref = loadThemePref().name,
            primaryPlayer = loadPrimaryPlayer(),
            remindersEnabled = loadRemindersEnabled(),
            seasonGoals = loadGoals()
        )
        return gson.toJson(backup)
    }

    /**
     * Parse a backup file's contents. Returns null on bad input (not a backup,
     * malformed JSON, or missing/unknown schema) and writes nothing in that case.
     * On success, overwrites the prefs store with the backup's contents.
     */
    fun importJson(json: String): BackupData? {
        // Validate the RAW tree, not the parsed object. Every BackupData field has a default,
        // so Kotlin emits a no-arg constructor that Gson happily uses — meaning `{"a":1}`
        // deserializes to a fully-defaulted BackupData with schema = BACKUP_SCHEMA, and a
        // check on `backup.schema` can never reject anything. Picking any stray .json out of
        // Downloads would otherwise wipe the store.
        if (!looksLikeBackup(json)) return null
        val backup = try {
            gson.fromJson(json, BackupData::class.java)
        } catch (e: Exception) {
            return null
        } ?: return null

        val lang = try { Lang.valueOf(backup.lang ?: Lang.EN.name) } catch (e: Exception) { Lang.EN }
        val courses = (backup.courses ?: emptyList()).ifEmpty { listOf(DEFAULT_COURSE) }
        val courseMap = courses.associateBy { it.id }

        // Recompute ratings from the imported per-hole scores so the data lands on
        // the current DGR scale regardless of what scale the backup was saved under.
        val history = (backup.history ?: emptyList()).map { it.withRecomputedRatings(courseMap) }
        val trash = (backup.trash ?: emptyList()).map { item ->
            item.gameRecord?.let { item.copy(gameRecord = it.withRecomputedRatings(courseMap)) } ?: item
        }

        saveCourses(courses)
        savePlayers(backup.players ?: emptyList())
        savePlayerAddedAt(backup.playerAddedAt ?: emptyMap())
        saveHistory(history)
        saveTrash(trash)
        saveLang(lang)
        saveHandicapEnabled(backup.handicapEnabled)
        saveStrobe(backup.strobeMode)
        val theme = try { ThemePref.valueOf(backup.themePref ?: ThemePref.SYSTEM.name) } catch (e: Exception) { ThemePref.SYSTEM }
        saveThemePref(theme)
        savePrimaryPlayer(backup.primaryPlayer)
        saveRemindersEnabled(backup.remindersEnabled)
        saveGoals(backup.seasonGoals ?: emptyMap())
        // Data is now on the current scale; don't let init re-migrate it.
        prefs.edit().putInt(KEY_RATING_SCALE, RATING_SCALE_VERSION).apply()
        return backup
    }

    /**
     * Apply a MERGED blob from sync to the local store. Unlike [importJson] (a whole-store
     * overwrite for file restore), this writes ONLY the shared data — courses, players (+
     * their added-at intent), history and trash — and deliberately leaves device-local
     * settings (lang/handicap/strobe) and the in-progress active_game untouched. Accepts any
     * schema up to this build's own — older phones still sync — but refuses a blob written by
     * a NEWER app than this one, whose unknown fields we would silently drop. Returns false on
     * bad input.
     */
    fun applyMergedBlob(json: String): Boolean {
        if (!looksLikeBackup(json)) return false
        val backup = try { gson.fromJson(json, BackupData::class.java) } catch (e: Exception) { return false } ?: return false
        val courses = (backup.courses ?: emptyList()).ifEmpty { listOf(DEFAULT_COURSE) }
        val courseMap = courses.associateBy { it.id }
        val history = (backup.history ?: emptyList()).map { it.withRecomputedRatings(courseMap) }
        val trash = (backup.trash ?: emptyList()).map { item ->
            item.gameRecord?.let { item.copy(gameRecord = it.withRecomputedRatings(courseMap)) } ?: item
        }
        saveCourses(courses)
        savePlayers(backup.players ?: emptyList())
        savePlayerAddedAt(backup.playerAddedAt ?: emptyMap())
        saveHistory(history)
        saveTrash(trash)
        return true
    }

    /**
     * Does this JSON actually carry a backup, judged from the raw tree before Gson gets a
     * chance to fill in defaults? Requires a numeric `schema` we understand plus at least one
     * of the collections a real backup always writes. Used by both the file-import and the
     * sync-apply paths, which are the only two places that overwrite the whole store.
     */
    private fun looksLikeBackup(json: String): Boolean = try {
        val root = JsonParser.parseString(json).asJsonObject
        val schemaEl = root.get("schema")
        val schema = if (schemaEl != null && schemaEl.isJsonPrimitive && schemaEl.asJsonPrimitive.isNumber)
            schemaEl.asInt else -1
        schema in 1..BackupData.BACKUP_SCHEMA &&
            (root.has("history") || root.has("courses") || root.has("players"))
    } catch (e: Exception) {
        false
    }

    /**
     * Rolling auto-backup to app-specific external storage. Survives app updates
     * (not uninstall) and serves as a safety net against accidental data loss.
     * Best-effort: never throws into the game flow.
     */
    fun autoBackup(appVersion: String = "") {
        try {
            val dir = appContext.getExternalFilesDir(null) ?: return
            java.io.File(dir, AUTO_BACKUP_FILE).writeText(exportJson(appVersion))
        } catch (e: Exception) {
            // best-effort; ignore
        }
    }

    companion object {
        const val AUTO_BACKUP_FILE = "auto-backup.json"
        private const val KEY_RATING_SCALE = "rating_scale_version"
        // Bump whenever the DGR scale changes; migration recomputes from scores.
        private const val RATING_SCALE_VERSION = 2
    }
}
