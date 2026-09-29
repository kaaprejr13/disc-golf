package com.discgolf.ljubljana.data

import android.content.Context
import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/**
 * Single-file backup wrapper written to / read from a user-chosen file outside
 * the app sandbox. `schema` lets a future version detect and migrate old backups.
 */
@Keep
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

/**
 * The app's one store. A process-wide singleton ([get]) so the ViewModel, the reminder worker
 * and the Application all see the same load-error state and never race separate instances.
 */
class GameRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("disc_golf_v2", Context.MODE_PRIVATE)
    // This install's identity and group credentials. Kept apart from the game data so Android
    // backup/transfer can exclude them (see res/xml/data_extraction_rules.xml).
    private val local = context.getSharedPreferences("device_local", Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        moveDeviceLocalKeys()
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
        val type = object : TypeToken<List<CourseData>>() {}.type
        val parsed = parseStored<List<CourseData>>(gson, prefs.getString("courses", null), type) { l ->
            l.filterNotNullItems().map { it.normalized() }
        }
        return when (parsed) {
            is Parsed.Ok -> parsed.value
            is Parsed.Corrupt -> { quarantine("courses", parsed); listOf(DEFAULT_COURSE) }
            Parsed.Missing -> {
                // First run: seed with default
                val defaults = listOf(DEFAULT_COURSE)
                saveCourses(defaults)
                defaults
            }
        }
    }

    fun saveCourses(courses: List<CourseData>) {
        prefs.edit().putString("courses", gson.toJson(courses)).apply()
    }

    // ── Players ──────────────────────────────────────────────────────────
    fun loadPlayers(): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return loadOrQuarantine<List<String>>("players", type, emptyList()) { it.filterNotNullItems() }
    }

    fun savePlayers(players: List<String>) {
        prefs.edit().putString("players", gson.toJson(players)).apply()
    }

    /** Per-name last-added/restored timestamps (roster alive-intent for sync). */
    fun loadPlayerAddedAt(): Map<String, Long> {
        val type = object : TypeToken<Map<String, Long>>() {}.type
        return loadOrQuarantine<Map<String, Long>>("player_added_at", type, emptyMap()) { it.filterNotNullEntries() }
    }

    fun savePlayerAddedAt(map: Map<String, Long>) {
        prefs.edit().putString("player_added_at", gson.toJson(map)).apply()
    }

    // ── Game History ─────────────────────────────────────────────────────
    fun loadHistory(): List<GameRecord> {
        val type = object : TypeToken<List<GameRecord>>() {}.type
        return loadOrQuarantine<List<GameRecord>>("history", type, emptyList()) { l ->
            l.filterNotNullItems().map { it.normalized() }
        }
    }

    fun saveHistory(history: List<GameRecord>) {
        prefs.edit().putString("history", gson.toJson(history)).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    // ── Trash ────────────────────────────────────────────────────────────
    fun loadTrash(): List<TrashedItem> {
        val type = object : TypeToken<List<TrashedItem>>() {}.type
        return loadOrQuarantine<List<TrashedItem>>("trash", type, emptyList()) { l ->
            l.filterNotNullItems().map { it.normalized() }
        }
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
        val pref = try { ThemePref.valueOf(code) } catch (e: Exception) { ThemePref.SYSTEM }
        // Dynamic (wallpaper colours) was retired with the redesign; it now means System.
        return if (pref == ThemePref.DYNAMIC) ThemePref.SYSTEM else pref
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
        val type = object : TypeToken<Map<String, SeasonGoal>>() {}.type
        return loadOrQuarantine<Map<String, SeasonGoal>>("season_goals", type, emptyMap()) { it.filterNotNullEntries() }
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

    /** Whether this phone's user has seen (and accepted) the flashing-lights warning. */
    fun loadStrobeWarned(): Boolean = prefs.getBoolean("strobe_warned", false)
    fun saveStrobeWarned() { prefs.edit().putBoolean("strobe_warned", true).apply() }

    // ── Device identity (multi-device sync) ───────────────────────────────
    /**
     * Stable per-install id, generated once and persisted. Stamped onto rounds this
     * device mints so the merge can tell two devices' rounds apart even when their
     * millisecond [GameRecord.id]s collide. Never synced as shared data.
     */
    fun deviceId(): String {
        local.getString("device_id", null)?.let { return it }
        val id = UUID.randomUUID().toString()
        local.edit().putString("device_id", id).apply()
        return id
    }

    // ── Group sync configuration ──────────────────────────────────────────
    fun loadSyncUrl(): String = local.getString("sync_url", "") ?: ""
    fun loadSyncGroup(): String = local.getString("sync_group", "") ?: ""
    fun loadSyncToken(): String = local.getString("sync_token", "") ?: ""
    fun isSyncConfigured(): Boolean =
        loadSyncUrl().isNotBlank() && loadSyncGroup().isNotBlank() && loadSyncToken().isNotBlank()

    fun saveSyncConfig(url: String, group: String, token: String) {
        local.edit()
            .putString("sync_url", url.trim())
            .putString("sync_group", group.trim())
            .putString("sync_token", token.trim())
            .apply()
    }

    fun clearSyncConfig() {
        local.edit().remove("sync_url").remove("sync_group").remove("sync_token")
            .remove("last_synced_version").remove("last_synced_at").apply()
    }

    fun loadLastSyncedAt(): Long = local.getLong("last_synced_at", 0L)
    fun loadLastSyncedVersion(): Long = local.getLong("last_synced_version", -1L)
    fun saveLastSynced(version: Long, at: Long) {
        local.edit().putLong("last_synced_version", version).putLong("last_synced_at", at).apply()
    }

    // ── Home: first run and the "since you last looked" feed (this phone only) ──
    fun loadOnboarded(): Boolean = local.getBoolean("onboarded", false)
    fun saveOnboarded() { local.edit().putBoolean("onboarded", true).apply() }
    fun loadSeenKeys(): Set<String> = local.getStringSet("feed_seen_keys", null).orEmpty().toSet()
    fun saveSeenKeys(keys: Set<String>) { local.edit().putStringSet("feed_seen_keys", keys.toSet()).apply() }

    /** This phone's MVP vote per round ("gameId=name"), so a vote can be changed, not stacked. */
    fun loadMyMvpVotes(): Map<Long, String> =
        local.getStringSet("my_mvp_votes", null).orEmpty().mapNotNull { e ->
            val id = e.substringBefore('=').toLongOrNull() ?: return@mapNotNull null
            id to e.substringAfter('=')
        }.toMap()
    fun saveMyMvpVotes(votes: Map<Long, String>) {
        local.edit().putStringSet("my_mvp_votes", votes.entries.toList().takeLast(100).map { "${it.key}=${it.value}" }.toSet()).apply()
    }

    // ── In-progress round (crash-safe resume) ────────────────────────────
    /** The persisted in-progress round, or null if none / unreadable. */
    fun loadActiveGame(): ActiveGame? {
        val parsed = parseStored<ActiveGame>(gson, prefs.getString("active_game", null), ActiveGame::class.java) {
            it.normalized()
        }
        return when (parsed) {
            is Parsed.Ok -> parsed.value.takeIf { it.playingHoles.isNotEmpty() && it.throwOrder.isNotEmpty() }
            // An unreadable in-progress round is kept aside but blocks nothing else: it isn't
            // shared data, and the next round simply replaces it.
            is Parsed.Corrupt -> { quarantine("active_game", parsed, blocking = false); null }
            Parsed.Missing -> null
        }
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
        }?.normalized() ?: return null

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
        // Strobe is deliberately NOT restored: it flashes the whole screen, so it must always be
        // switched on explicitly (after the warning) on this phone, never by a restored file.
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
        val backup = try { gson.fromJson(json, BackupData::class.java) } catch (e: Exception) { return false }
            ?.normalized() ?: return false
        val courses = backup.courses.ifEmpty { listOf(DEFAULT_COURSE) }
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
        // While some stored data couldn't be read, the export would carry the empty fallback
        // and overwrite the one good file we have. Hold off until that's resolved.
        if (hasLoadErrors()) return
        try {
            val dir = appContext.getExternalFilesDir(null) ?: return
            java.io.File(dir, AUTO_BACKUP_FILE).writeText(exportJson(appVersion))
        } catch (e: Exception) {
            // best-effort; ignore
        }
    }

    /**
     * One-time move (v1.3) of the device id and sync settings out of the backed-up prefs file.
     * Copies what device_local doesn't have yet, then removes it from the old file.
     */
    private fun moveDeviceLocalKeys() {
        val strings = listOf("device_id", "sync_url", "sync_group", "sync_token")
        val longs = listOf("last_synced_version", "last_synced_at")
        if ((strings + longs).none { prefs.contains(it) }) return
        val into = local.edit()
        strings.forEach { k -> if (prefs.contains(k) && !local.contains(k)) into.putString(k, prefs.getString(k, "")) }
        longs.forEach { k -> if (prefs.contains(k) && !local.contains(k)) into.putLong(k, prefs.getLong(k, 0L)) }
        into.commit() // write the copy synchronously before deleting the originals
        val out = prefs.edit()
        (strings + longs).forEach { out.remove(it) }
        out.apply()
    }

    // ── Unreadable data (quarantine) ─────────────────────────────────────
    /**
     * Read one stored value. On a parse failure the raw text is copied aside ([quarantine])
     * and [fallback] is returned so the app keeps working. Saves stay ALLOWED — new rounds
     * must persist — because the original is already safe in the quarantine file.
     */
    private fun <T> loadOrQuarantine(key: String, type: java.lang.reflect.Type, fallback: T, fix: (T) -> T): T =
        when (val r = parseStored(gson, prefs.getString(key, null), type, fix)) {
            is Parsed.Ok -> r.value
            is Parsed.Corrupt -> { quarantine(key, r); fallback }
            Parsed.Missing -> fallback
        }

    /**
     * Keep a copy of unreadable stored JSON in app storage (idempotent by content hash, never
     * overwritten) and, for shared data, record the problem so sync and auto-backup pause —
     * otherwise the next sync or backup would publish the empty fallback over good copies.
     */
    private fun quarantine(key: String, corrupt: Parsed.Corrupt, blocking: Boolean = true) {
        try {
            val dir = quarantineDir()
            dir.mkdirs()
            val hash = MessageDigest.getInstance("SHA-1").digest(corrupt.raw.toByteArray())
                .joinToString("") { "%02x".format(it) }.take(12)
            val file = java.io.File(dir, "$key-$hash.json")
            if (!file.exists()) file.writeText(corrupt.raw)
        } catch (e: Exception) {
            // Storage failed too; the prefs value itself stays untouched until the next save.
        }
        if (blocking) {
            val keys = prefs.getStringSet(KEY_LOAD_ERRORS, emptySet()).orEmpty() + key
            prefs.edit().putStringSet(KEY_LOAD_ERRORS, keys).apply()
        }
    }

    private fun quarantineDir() =
        java.io.File(appContext.getExternalFilesDir(null) ?: appContext.filesDir, QUARANTINE_DIR)

    /** Stored keys that couldn't be read (and were quarantined). Empty when all is well. */
    fun loadErrors(): Set<String> = prefs.getStringSet(KEY_LOAD_ERRORS, emptySet()).orEmpty()
    fun hasLoadErrors(): Boolean = loadErrors().isNotEmpty()

    /** The user has seen the problem and wants sync/backup back on. The quarantined copies stay. */
    fun acknowledgeLoadErrors() { prefs.edit().remove(KEY_LOAD_ERRORS).apply() }

    /** Quarantined copies, newest name last, for sharing with whoever can repair them. */
    fun quarantinedFiles(): List<java.io.File> =
        quarantineDir().listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()

    private fun <T> List<T>.filterNotNullItems(): List<T> = filter { (it as Any?) != null }
    private fun <K, V> Map<K, V>.filterNotNullEntries(): Map<K, V> =
        filter { (k, v) -> (k as Any?) != null && (v as Any?) != null }

    companion object {
        @Volatile private var INSTANCE: GameRepository? = null

        fun get(context: Context): GameRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: GameRepository(context.applicationContext).also { INSTANCE = it }
            }

        const val QUARANTINE_DIR = "quarantine"
        private const val KEY_LOAD_ERRORS = "load_error_keys"
        const val AUTO_BACKUP_FILE = "auto-backup.json"
        private const val KEY_RATING_SCALE = "rating_scale_version"
        // Bump whenever the DGR scale changes; migration recomputes from scores.
        private const val RATING_SCALE_VERSION = 2
    }
}
