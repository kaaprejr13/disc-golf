package com.discgolf.ljubljana.data

import androidx.annotation.Keep
import java.util.UUID

// ── Persisted classes ──────────────────────────────────────────────────────
// Everything below that is stored (SharedPreferences, backups, the sync blob) follows two
// rules so Gson round-trips it safely:
//  1. EVERY constructor parameter has a default, so Kotlin emits a no-arg constructor and
//     Gson keeps the defaults for keys an older build never wrote (without one, Gson builds
//     the object through Unsafe and leaves those fields null inside non-null types).
//  2. Those defaults are CONSTANTS — never UUID.randomUUID()/currentTimeMillis(). A default
//     is applied on every parse of a record missing the key, so a random one would change
//     between parses and break the merge's idempotence. Fresh ids/timestamps are passed
//     explicitly at the call sites that create new entities.
// @Keep stops R8 renaming the fields, which would silently change the JSON keys.

@Keep
data class HoleData(
    val number: Int = 0,
    val par: Int = 3,
    val distance: Int = 0,
    val difficulty: Int = 3 // 1-5
)

@Keep
data class CourseData(
    val id: String = "",
    val name: String = "",
    val holes: List<HoleData> = emptyList(),
    // Content version for multi-device merge: bumped whenever a user edits/saves the
    // course. Absent on legacy records (Gson => 0), which sort as "oldest". See [Merge].
    val updatedAt: Long = 0L
) {
    val totalPar get() = holes.sumOf { it.par }
    val totalHoles get() = holes.size

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}

val DEFAULT_COURSE = CourseData(
    id = "ljubljana-default",
    name = "Disc Golf Ljubljana",
    holes = listOf(
        HoleData(1,  3, 64,  2), HoleData(2,  3, 68,  3), HoleData(3,  3, 73,  2),
        HoleData(4,  3, 89,  4), HoleData(5,  3, 99,  3), HoleData(6,  3, 49,  1),
        HoleData(7,  3, 75,  2), HoleData(8,  3, 81,  3), HoleData(9,  4, 148, 4),
        HoleData(10, 3, 105, 4), HoleData(11, 3, 68,  2), HoleData(12, 3, 102, 3),
        HoleData(13, 3, 110, 4), HoleData(14, 4, 195, 5), HoleData(15, 3, 84,  2),
        HoleData(16, 3, 90,  4), HoleData(17, 4, 149, 3), HoleData(18, 4, 146, 5),
    )
)

@Keep
data class PlayerRating(
    val overall: Float = 0f,
    val efficiency: Float = 0f,
    val clutch: Float = 0f,
    val consistency: Float = 0f
)

@Keep
data class PlayerGameResult(
    val name: String = "",
    val scores: List<Int> = emptyList(),
    val total: Int = 0,
    val relPar: Int = 0,
    val rating: PlayerRating = PlayerRating()
)

@Keep
data class GameRecord(
    val id: Long = 0L,
    val date: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val players: List<PlayerGameResult> = emptyList(),
    val challengerMode: String? = null, // null = normal game
    val halfRound: String? = null, // null=full, "first"=1-9, "second"=10-18, "reverse"=10-18 then 1-9
    // Snapshot of the holes exactly as played (pars/difficulties), so ratings and
    // stats stay correct even if the course is later edited or deleted. Null for
    // legacy records saved before this field existed (callers fall back to the course).
    val courseHoles: List<HoleData>? = null,
    // Optional social layer: pre-round podium predictions + post-round MVP votes.
    // Nullable so it's absent on legacy/challenger rounds (Gson tolerates absence).
    val social: GameSocialData? = null,
    // ── Multi-device sync fields (Gson-tolerant: absent on legacy => defaults) ──
    // Content version of the SCORECARD (scores/total/relPar/rating). Set to [id] at
    // creation and bumped by editRoundScore. Drives last-writer-wins on the scorecard
    // during merge. NOT bumped by MVP votes — a social vote must never revert a score edit.
    val scorecardUpdatedAt: Long = 0L,
    // Per-record edit counter: incremented each time this round's scorecard is edited.
    // Primary merge tiebreak (more edits = more recent intent), robust to phone clock skew.
    val editSeq: Long = 0L,
    // The install that first minted this round (per-device UUID). Combined with [id] it
    // forms the global merge key, eliminating cross-device currentTimeMillis() collisions.
    // Null on legacy rounds; the merge treats those under a fixed "legacy" sentinel so a
    // round previously shared via file backup/restore doesn't duplicate across devices.
    val originDeviceId: String? = null
)

// ── Social & rivalry (Wave 2) ──────────────────────────────────────────────
/** One predictor's call for a round: who wins, who finishes last. */
@Keep
data class PodiumPick(val winner: String = "", val loser: String = "")

/** Per-round social data: predictions (predictor → pick) and MVP votes (one entry per vote). */
@Keep
data class GameSocialData(
    val predictions: Map<String, PodiumPick> = emptyMap(),
    val mvpVotes: List<String> = emptyList()
)

/** A head-to-head "title belt" held by whoever won the most recent decisive meeting. */
data class Belt(val holder: String, val opponent: String, val defenses: Int)

/** A net beer debt between two players (loser owes winner one per defeat). */
data class BeerDebt(val debtor: String, val creditor: String, val beers: Int)

/** A predictor's season accuracy from podium predictions. */
data class OracleStanding(val name: String, val calls: Int, val correct: Int) {
    val pct: Float get() = if (calls == 0) 0f else correct.toFloat() / calls
}

/** A player's running MVP vote total across the season. */
data class MvpCount(val name: String, val votes: Int)

/** One swipeable card in the season "Wrapped" recap. */
data class WrapSlide(
    val emoji: String,
    val title: String,
    val headline: String,
    val sub: String
)

/**
 * A snapshot of an in-progress round, persisted after every score change so the
 * round survives process death / app-kill / battery loss on the shared device.
 * Cleared when the round finishes or a new game starts. Reconstructed into the
 * live [com.discgolf.ljubljana.viewmodel.GameState] on resume.
 */
@Keep
data class ActiveGame(
    val activeCourse: CourseData = CourseData(),
    val players: List<String> = emptyList(),
    val throwOrder: List<String> = emptyList(),
    val scores: Map<String, List<Int>> = emptyMap(),
    val holeScores: Map<String, Int> = emptyMap(),
    val currentHole: Int = 1,
    val challengerModeId: String? = null,
    val jokerHoles: List<Int> = emptyList(),
    val playingHoles: List<HoleData> = emptyList(),
    val halfRound: String? = null,
    val predictions: Map<String, PodiumPick> = emptyMap(),
    val savedAt: Long = 0L,
    // The tee order each saved hole was played in, so undoing a hole puts the order back.
    // Device-local like the rest of the round in progress; empty in rounds saved before it.
    val throwOrderHistory: List<List<String>> = emptyList()
) {
    /** Holes completed so far (the working current hole isn't committed yet). */
    val holesCompleted: Int get() = scores.values.firstOrNull()?.size ?: 0
}

enum class ChallengerMode(val id: String, val emoji: String) {
    NORMAL("normal", "🎯"),
    PUTTERS_ONLY("putters_only", "🥏"),
    OFF_HAND("off_hand", "🤚"),
    BEST_DISC("best_disc", "🤝"),
    WORST_DISC("worst_disc", "😈"),
    ALTERNATING("alternating", "🔄"),
    ONE_DISC("one_disc", "☝️"),
    DOUBLES_OR_NOTHING("doubles_or_nothing", "🎲"),
    JOKER_HOLES("joker_holes", "🃏"),
    REVERSE_NINE("reverse_nine", "🔀"),
    UPSIDE_DOWN("upside_down", "🙃"),
    HYPE_MAN("hype_man", "📣"),
    BLIND_LEAD("blind_lead", "🫣"),
    BASEBALL_START("baseball_start", "⚾"),
    FLAMINGO("flamingo", "🦩"),
    THREE_SIXTY("three_sixty", "💫");

    /** Modes that are played in teams of two — players share one score per hole. */
    val isPairs: Boolean get() = this == BEST_DISC || this == WORST_DISC || this == ALTERNATING

    companion object {
        val CHALLENGER_POOL = listOf(
            PUTTERS_ONLY, OFF_HAND, BEST_DISC, WORST_DISC,
            ALTERNATING, ONE_DISC, DOUBLES_OR_NOTHING, JOKER_HOLES,
            REVERSE_NINE, UPSIDE_DOWN, HYPE_MAN, BLIND_LEAD,
            BASEBALL_START, FLAMINGO, THREE_SIXTY
        )

        fun rollChallenger(): ChallengerMode = CHALLENGER_POOL.random()

        fun fromId(id: String?): ChallengerMode? =
            if (id == null) null else entries.find { it.id == id }
    }
}

data class PlayerStats(
    val name: String,
    val games: Int,
    val avgScore: Float,
    val avgRelPar: Float,
    val bestScore: Int,
    val bestRelPar: Int,
    val avgRating: Float,
    val bestRating: Float,
    val latestForm: Float? = null // latest game DGR minus avg DGR (null if < 2 games)
)

enum class Screen {
    HOME, SETTINGS, MANAGE_COURSES, EDIT_COURSE, MANAGE_PLAYERS, TRASH,
    NEW_ROUND, ORDER, PLAY, SUMMARY, GAME_DETAIL,
    PLAYER_DETAIL, LEADERBOARD, HEAD_TO_HEAD, SEASON_WRAPPED,
    /** Stats › Banter (belts, beers, ace pot, challenge) and the Hall of Champions. */
    BANTER, HALL_OF_CHAMPIONS,
    /** The Crew tab's list of players. */
    CREW
}

/**
 * App colour theme. SYSTEM follows the OS light/dark setting (Daylight / Neon pitch); LIGHT and
 * DARK force one; HIGH_CONTRAST is "Sun", pure black for bright sunlight. DYNAMIC (wallpaper
 * colours) is retired and reads as SYSTEM; the name stays so stored settings still parse.
 */
enum class ThemePref { SYSTEM, LIGHT, DARK, HIGH_CONTRAST, DYNAMIC, TRAIL }

/** A player's record against one opponent (gross totals in shared rounds). */
data class RivalrySummary(
    val opponent: String,
    val meetings: Int,
    val wins: Int,
    val losses: Int,
    val ties: Int
) {
    val winRate: Float get() = if (meetings == 0) 0f else wins.toFloat() / meetings
}

/** One shared round between players a and b. */
data class H2HMeeting(
    val date: String,
    val aTotal: Int,
    val bTotal: Int,
    val aRelPar: Int,
    val bRelPar: Int
)

/** Full head-to-head record from a's perspective vs b. */
data class HeadToHead(
    val a: String,
    val b: String,
    val wins: Int,
    val losses: Int,
    val ties: Int,
    val meetings: List<H2HMeeting>, // newest first
    val streakText: String
)

enum class SeasonRange { THIS_YEAR, LAST_90, ALL }
enum class LeaderboardMetric { AVG_DGR, POINTS, WINS }

/** One player's aggregate line on the season leaderboard. */
data class LeaderboardEntry(
    val name: String,
    val rounds: Int,
    val wins: Int,
    val avgDgr: Float,
    val bestRelPar: Int,
    val points: Int
)

/** A player's self-set target for the current calendar season. */
@Keep
data class SeasonGoal(val target: Int = 0) // rounds to play this season

/** Progress toward a [SeasonGoal]. */
data class GoalProgress(val current: Int, val target: Int) {
    val fraction: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
    val done: Boolean get() = current >= target
}

/** Everything shown in the Home "season pulse" dashboard. Nulls when data is missing. */
data class DashboardData(
    val seasonLeader: LeaderboardEntry?,   // this-year points leader
    val primary: String?,                  // this device's chosen player (roster-verified)
    val primaryForm: Float?,               // latest-round DGR minus their prior average
    val primaryTrend: List<Float>,         // DGR per round, oldest → newest (sparkline)
    val winStreak: Int,                    // consecutive most-recent wins
    val playStreakWeeks: Int,              // consecutive 7-day weeks with ≥1 round
    val nextMilestone: EarnedAchievement?, // closest locked achievement on their top course
    val totalRounds: Int
)

/** A player's computed handicap on a course (best ~40% of recent rounds' relPar). */
data class HandicapInfo(
    val strokes: Int,
    val provisional: Boolean, // true when based on very few rounds
    val fromRounds: Int
)

/** One player's gross/net line for the current game. */
data class NetStanding(
    val name: String,
    val grossRelPar: Int,
    val handicap: Int,
    val netRelPar: Int
)

/** One hole's strokes-gained vs the field (positive = player beats group average). */
data class HoleSG(
    val number: Int,
    val par: Int,
    val playerAvg: Float,
    val fieldAvg: Float
) {
    val gained: Float get() = fieldAvg - playerAvg
}

/** A single course record (hall of fame), pre-formatted for display. */
data class CourseRecord(
    val emoji: String,
    val label: String,
    val value: String,
    val holder: String,
    val date: String
)

// ── Detailed player statistics ────────────────────────────────────────────
/** How a player's hole scores break down relative to par, across counted games. */
data class ScoreDistribution(
    val eagles: Int = 0,   // 2+ under par (incl. albatross/ace)
    val birdies: Int = 0,  // 1 under
    val pars: Int = 0,     // even
    val bogeys: Int = 0,   // 1 over
    val doubles: Int = 0   // 2+ over
) {
    val total get() = eagles + birdies + pars + bogeys + doubles
}

/** A player's aggregate performance on one hole of a course. */
data class PlayerHolePerf(
    val number: Int,
    val par: Int,
    val played: Int,
    val avgScore: Float,
    val bestScore: Int
) {
    val avgVsPar get() = avgScore - par
}

/** One round in a player's history (the game plus this player's line in it). */
data class PlayerRoundEntry(
    val game: GameRecord,
    val result: PlayerGameResult
)

/** Everything shown on the per-player detail screen. */
data class PlayerDetail(
    val stats: PlayerStats,
    val rounds: List<PlayerRoundEntry>,   // newest-first
    val ratingTrend: List<Float>,         // DGR per round, oldest → newest
    val distribution: ScoreDistribution,
    val worstRelPar: Int,
    val holePerf: List<PlayerHolePerf>,   // for the player's most-played course
    val holeCourseName: String?,
    val holeCourseId: String? = null      // course used for hole perf & achievements
)

// ── Per-hole course statistics ────────────────────────────────────────────
/** Aggregate stats for one hole across all counted rounds on a course. */
data class CourseHoleStat(
    val hole: HoleData,
    val played: Int,           // player-rounds that include this hole
    val avgScore: Float,
    val avgVsPar: Float,       // vs the par actually played (snapshot-aware)
    val birdieRate: Float,     // fraction strictly under par
    val parRate: Float,
    val bogeyPlusRate: Float,  // fraction over par
    val bestScore: Int,
    val aces: Int
)

/** Per-hole breakdown for a whole course, plus headline numbers. */
data class CourseStats(
    val course: CourseData,
    val games: Int,            // full normal rounds counted
    val playerRounds: Int,
    val holes: List<CourseHoleStat>
) {
    val hardest get() = holes.maxByOrNull { it.avgVsPar }
    val easiest get() = holes.minByOrNull { it.avgVsPar }
}

// ── Coaching & deeper analytics (Wave 2) ───────────────────────────────────
/** Consistency / volatility profile across a player's counted rounds. */
data class ConsistencyProfile(
    val rounds: Int,
    val avgRelPar: Float,
    val stdDev: Float,
    val bestRelPar: Int,
    val worstRelPar: Int,
    val front9Avg: Float?,   // avg relPar on holes 1–9 (full 18-hole rounds only)
    val back9Avg: Float?     // avg relPar on holes 10–18
)

/** A player's best-ever score on every hole, stitched into a "ceiling" round. */
data class DreamRound(
    val dreamTotal: Int,
    val par: Int,
    val perHoleBest: List<Int>,
    val courseName: String
)

/** A per-hole strategic target for a player (from their own score distribution). */
data class HoleTarget(
    val number: Int,
    val par: Int,
    val target: Int,        // median score
    val birdiePct: Float,   // fraction strictly under par
    val blowupPct: Float,   // fraction >= par+2
    val attack: Boolean     // strong birdie rate + low blow-up rate
)

@Keep
data class TrashedItem(
    val id: String = "",
    val type: String = "", // "player", "game", "course"
    val label: String = "", // display name
    val deletedAt: Long = 0L,
    val playerName: String? = null,
    val gameRecord: GameRecord? = null,
    val courseData: CourseData? = null,
    // Snapshot of the deleted entity's content-version at delete time, so the merge's
    // delete-vs-edit comparison doesn't depend on re-parsing the payload. Legacy => 0.
    val entityUpdatedAt: Long = 0L,
    // "Delete forever" from the Trash screen. The tombstone must SURVIVE that action —
    // merge only learns of a delete from a living tombstone, so dropping it would let the
    // group's still-live copy flow straight back in on the next sync. Purged only hides the
    // row from the Trash UI; normal TTL garbage collection still reaps it eventually.
    val purged: Boolean = false
) {
    companion object {
        /** A fresh tombstone id (constructor defaults are deliberately constant). */
        fun newId(): String = UUID.randomUUID().toString()
    }
}

object RatingCalculator {
    // ── DGR scale calibration (HLTV-like) ─────────────────────────────────
    // Raw component scores are par/score ratios where 1.00 == even par. Nobody
    // on this course shoots even par, so anchoring 1.00 there put every rating
    // in the demotivating 0.6–0.9 band. Instead we anchor 1.00 to a TYPICAL
    // round for the group (the HLTV idea: 1.00 = average), so good play clears
    // 1.00 and weak play falls just under. Calibrated against 38 real rounds:
    // the group-average raw (~0.786) maps to ~1.00; the best player averages
    // ~1.14; the worst single round stays ~0.80; even par leaves headroom (1.28).
    // Affine and applied uniformly to every component, so the weighted
    // breakdown still sums to the overall.
    private const val SCALE_GAIN = 1.30f
    private const val SCALE_OFFSET = -0.02f
    private fun scaled(raw: Float): Float =
        ((raw * SCALE_GAIN + SCALE_OFFSET) * 100).toInt() / 100f

    fun calculate(scores: List<Int>, course: CourseData): PlayerRating {
        if (scores.isEmpty() || scores.size != course.totalHoles) return PlayerRating()

        val holePerfs = scores.mapIndexed { i, score ->
            course.holes[i].par.toFloat() / score.toFloat()
        }

        // Efficiency: difficulty-weighted
        var wSum = 0f; var wTotal = 0f
        scores.forEachIndexed { i, score ->
            val perf = course.holes[i].par.toFloat() / score.toFloat()
            val w = course.holes[i].difficulty.toFloat()
            wSum += perf * w; wTotal += w
        }
        val efficiency = if (wTotal > 0) wSum / wTotal else 1f

        // Clutch: hard holes (difficulty >= 4)
        var cSum = 0f; var cCount = 0
        scores.forEachIndexed { i, score ->
            if (course.holes[i].difficulty >= 4) {
                cSum += course.holes[i].par.toFloat() / score.toFloat(); cCount++
            }
        }
        val clutch = if (cCount > 0) cSum / cCount else efficiency

        // Consistency: reward tight play, but don't punish skill
        // Uses 1/(1 + stddev) — gentler than before
        val mean = holePerfs.average().toFloat()
        val variance = holePerfs.map { (it - mean) * (it - mean) }.average().toFloat()
        val stdDev = kotlin.math.sqrt(variance)
        val consistency = 1f / (1f + stdDev)

        // Composite: 60% efficiency, 30% clutch, 10% consistency
        // Efficiency and clutch drive the rating; consistency is a small tiebreaker
        val overall = 0.60f * efficiency + 0.30f * clutch + 0.10f * consistency

        return PlayerRating(
            overall = scaled(overall),
            efficiency = scaled(efficiency),
            clutch = scaled(clutch),
            consistency = scaled(consistency)
        )
    }
}
