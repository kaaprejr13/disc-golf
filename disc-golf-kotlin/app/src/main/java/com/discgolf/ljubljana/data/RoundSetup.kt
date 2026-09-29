package com.discgolf.ljubljana.data

// Setting up a round (canvas: Play-Setup-1): which holes a format plays, what a challenger rule
// changes, and the "same as last time" rematch. Pure, so the rules are unit-tested; the
// ViewModel applies them to the draft round.

/** Which holes of the course a round plays. Only [FULL] rounds count toward stats. */
enum class RoundFormat(val halfRound: String?) {
    FULL(null),
    FRONT("first"),
    BACK("second"),
    /** Every hole, back nine first. */
    REVERSE("reverse");

    companion object {
        fun fromHalfRound(half: String?): RoundFormat = entries.find { it.halfRound == half } ?: FULL
    }
}

/** The holes a round will play, how it is stored (half round or not) and its joker holes. */
data class RoundPlan(val holes: List<HoleData>, val halfRound: String?, val jokerHoles: List<Int>)

/** The holes [format] plays on [course], in playing order. Halves split at the middle. */
fun RoundFormat.holesOf(course: CourseData): List<HoleData> {
    val mid = course.holes.size / 2
    return when (this) {
        RoundFormat.FULL -> course.holes
        RoundFormat.FRONT -> course.holes.take(mid)
        RoundFormat.BACK -> course.holes.drop(mid)
        RoundFormat.REVERSE -> course.holes.drop(mid) + course.holes.take(mid)
    }
}

/**
 * The round [format] and [challenger] make of [course]. The Reverse Nine rule plays every hole
 * back nine first, whatever the format; Joker Holes picks three positions ([pickJokers] gets the
 * number of holes and returns 1-based positions).
 */
fun planRound(
    course: CourseData,
    format: RoundFormat,
    challenger: ChallengerMode?,
    pickJokers: (Int) -> List<Int> = { n -> (1..n).shuffled().take(minOf(3, n)).sorted() },
): RoundPlan {
    val effective = if (challenger == ChallengerMode.REVERSE_NINE) RoundFormat.REVERSE else format
    val holes = effective.holesOf(course)
    val jokers = if (challenger == ChallengerMode.JOKER_HOLES) pickJokers(holes.size) else emptyList()
    return RoundPlan(holes, effective.halfRound, jokers)
}

/** The formats worth offering: halves only when a course has at least two holes a side. */
fun formatsFor(course: CourseData): List<RoundFormat> =
    if (course.holes.size >= 4) RoundFormat.entries else listOf(RoundFormat.FULL)

/**
 * The last round's line-up for "Same as last time": its players (pairs split back into people,
 * saved players only, in the order they played) and its course. Null before any round.
 */
data class Rematch(val courseId: String, val players: List<String>)

fun lastRematch(history: List<GameRecord>, savedPlayers: List<String>): Rematch? {
    val last = history.maxByOrNull { it.id } ?: return null
    val people = last.players.flatMap { it.name.split(" & ") }.map { it.trim() }
        .filter { it in savedPlayers }.distinct()
    if (people.isEmpty()) return null
    return Rematch(last.courseId, people)
}

/** The course a new round starts on: the last one played if it still exists, else the first. */
fun defaultCourse(history: List<GameRecord>, courses: List<CourseData>): CourseData? {
    val lastId = history.maxByOrNull { it.id }?.courseId
    return courses.find { it.id == lastId } ?: courses.firstOrNull()
}

/** The fewest players a round can start with (pairs rules need a partner). */
fun minPlayers(challenger: ChallengerMode?): Int = if (challenger?.isPairs == true) 2 else 1
