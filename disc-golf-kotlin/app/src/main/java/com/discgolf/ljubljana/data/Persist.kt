package com.discgolf.ljubljana.data

import com.google.gson.Gson
import java.lang.reflect.Type

// ── Null-safety for parsed JSON ────────────────────────────────────────────
// Constructor defaults cover keys that are MISSING. A key that is present but `null` (a
// hand-edited server file, a truncated write) still makes Gson store a Java null inside a
// Kotlin non-null field, and the first dereference — usually inside Merge — crashes. These
// helpers rebuild each object with every reference field passed explicitly (a data-class
// copy would re-check the untouched ones and throw), so nothing downstream sees a null.
// Idempotent, and a no-op on well-formed data.

/** A real runtime null check, safe for values the compiler believes are non-null. */
private fun <T> orElse(value: T?, fallback: T): T = value ?: fallback

private fun <T> cleanList(list: List<T>?): List<T> =
    orElse(list, emptyList()).filter { (it as Any?) != null }

private fun <K, V> cleanMap(map: Map<K, V>?): Map<K, V> =
    orElse(map, emptyMap()).filter { (k, v) -> (k as Any?) != null && (v as Any?) != null }

fun CourseData.normalized(): CourseData = CourseData(
    id = orElse(id, ""),
    name = orElse(name, ""),
    holes = cleanList(holes),
    updatedAt = updatedAt
)

fun PlayerGameResult.normalized(): PlayerGameResult = PlayerGameResult(
    name = orElse(name, ""),
    scores = cleanList(scores),
    total = total,
    relPar = relPar,
    rating = orElse(rating, PlayerRating())
)

fun PodiumPick.normalized(): PodiumPick = PodiumPick(orElse(winner, ""), orElse(loser, ""))

fun GameSocialData.normalized(): GameSocialData = GameSocialData(
    predictions = cleanMap(predictions).mapValues { it.value.normalized() },
    mvpVotes = cleanList(mvpVotes)
)

fun GameRecord.normalized(): GameRecord = GameRecord(
    id = id,
    date = orElse(date, ""),
    courseId = orElse(courseId, ""),
    courseName = orElse(courseName, ""),
    players = cleanList(players).map { it.normalized() },
    challengerMode = challengerMode,
    halfRound = halfRound,
    courseHoles = courseHoles?.let { cleanList(it) },
    social = social?.normalized(),
    scorecardUpdatedAt = scorecardUpdatedAt,
    editSeq = editSeq,
    originDeviceId = originDeviceId
)

fun TrashedItem.normalized(): TrashedItem = TrashedItem(
    id = orElse(id, ""),
    type = orElse(type, ""),
    label = orElse(label, ""),
    deletedAt = deletedAt,
    playerName = playerName,
    gameRecord = gameRecord?.normalized(),
    courseData = courseData?.normalized(),
    entityUpdatedAt = entityUpdatedAt,
    purged = purged
)

fun ActiveGame.normalized(): ActiveGame = ActiveGame(
    activeCourse = orElse(activeCourse, CourseData()).normalized(),
    players = cleanList(players),
    throwOrder = cleanList(throwOrder),
    scores = cleanMap(scores).mapValues { cleanList(it.value) },
    holeScores = cleanMap(holeScores),
    currentHole = currentHole,
    challengerModeId = challengerModeId,
    jokerHoles = cleanList(jokerHoles),
    playingHoles = cleanList(playingHoles),
    halfRound = halfRound,
    predictions = cleanMap(predictions).mapValues { it.value.normalized() },
    savedAt = savedAt,
    throwOrderHistory = cleanList(throwOrderHistory).map { cleanList(it) }
)

fun BackupData.normalized(): BackupData = BackupData(
    schema = schema,
    exportedAt = orElse(exportedAt, ""),
    appVersion = orElse(appVersion, ""),
    courses = cleanList(courses).map { it.normalized() },
    players = cleanList(players),
    history = cleanList(history).map { it.normalized() },
    trash = cleanList(trash).map { it.normalized() },
    lang = orElse(lang, Lang.EN.name),
    handicapEnabled = handicapEnabled,
    strobeMode = strobeMode,
    playerAddedAt = cleanMap(playerAddedAt),
    themePref = orElse(themePref, ThemePref.SYSTEM.name),
    primaryPlayer = primaryPlayer,
    remindersEnabled = remindersEnabled,
    seasonGoals = cleanMap(seasonGoals)
)

/**
 * Only the data the group shares. Every device-local field goes back to its default before
 * a push, so one phone's theme, primary player or season goals never land in the group
 * file (and in everyone's server snapshots). [appVersion] is kept: the server uses it to
 * turn away pushes from builds that are too old to handle the current data.
 */
fun BackupData.sharedOnly(): BackupData = BackupData(
    schema = schema,
    appVersion = appVersion,
    courses = courses,
    players = players,
    history = history,
    trash = trash,
    playerAddedAt = playerAddedAt
)

/** True when two blobs carry the same shared data (device-local fields and stamps ignored). */
fun BackupData.sameSharedData(other: BackupData): Boolean =
    courses == other.courses && players == other.players && history == other.history &&
        trash == other.trash && playerAddedAt == other.playerAddedAt

// ── Parsing ────────────────────────────────────────────────────────────────

/** The outcome of reading one stored JSON value. */
sealed class Parsed<out T> {
    data class Ok<T>(val value: T) : Parsed<T>()
    /** The key holds no value (or the JSON literal `null`). */
    data object Missing : Parsed<Nothing>()
    /** The stored text could not be parsed — the caller must not overwrite it blindly. */
    data class Corrupt(val raw: String, val error: String) : Parsed<Nothing>()
}

/** Parse [raw] as [type], then [fix] it up. Never throws. */
fun <T> parseStored(gson: Gson, raw: String?, type: Type, fix: (T) -> T): Parsed<T> {
    if (raw == null) return Parsed.Missing
    return try {
        val value: T? = gson.fromJson(raw, type)
        if (value == null) Parsed.Missing else Parsed.Ok(fix(value))
    } catch (e: Exception) {
        Parsed.Corrupt(raw, e.javaClass.simpleName + ": " + (e.message ?: ""))
    }
}
