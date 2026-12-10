package com.discgolf.ljubljana.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The one place user-visible numbers and dates are turned into text. Everything follows the
 * APP language ([S.lang]), never the device locale: an English phone switched to Slovene reads
 * "1,14" and "18. apr. 2026", a Slovene phone left in English reads "1.14" and "18 Apr 2026".
 *
 * Numbers are printed in [Locale.ROOT] and only the decimal separator is swapped, so the
 * rounding and the ASCII '-' stay exactly what the app has always shown. Dates use java.text
 * with the language's own month abbreviations, in the device time zone.
 */
object Fmt {
    private val SLOVENE: Locale = Locale.forLanguageTag("sl-SI")

    /** Game ids are creation times in epoch ms; anything before 2000 is a legacy/test id. */
    private const val PLAUSIBLE_EPOCH_MS = 946_684_800_000L

    private val si: Boolean get() = S.lang == Lang.SI

    // ── Numbers ──────────────────────────────────────────────────────────

    /** A DGR rating, always two decimals: "1.14" / "1,14". */
    fun dgr(x: Float): String = decimal(x, 2)

    /** [x] to [decimals] places: "5.1" / "5,1". A value that rounds to zero never reads "-0.0". */
    fun decimal(x: Float, decimals: Int = 1): String {
        val mag = magnitude(x, decimals)
        return if (x < 0f && !isZero(mag)) "-$mag" else mag
    }

    /**
     * A delta that always shows its direction: "+0.06" / "+0,06", "-1.4" / "-1,4". A value that
     * rounds to zero has no sign ("0.0"), since it is neither better nor worse.
     */
    fun signed(x: Float, decimals: Int = 1): String {
        val mag = magnitude(x, decimals)
        return when {
            isZero(mag) -> mag
            x < 0f -> "-$mag"
            else -> "+$mag"
        }
    }

    /** Score against par: "E", "+3", "-2". */
    fun relPar(diff: Int): String = when {
        diff == 0 -> "E"
        diff > 0 -> "+$diff"
        else -> "$diff"
    }

    /** A 0..1 share as a whole percentage: "45%" / "45 %" (Slovene spaces the sign, unbreakably). */
    fun percent(fraction: Float): String {
        val p = (fraction * 100f).roundToInt()
        return if (si) "$p\u00A0%" else "$p%"
    }

    private fun magnitude(x: Float, decimals: Int): String {
        val s = String.format(Locale.ROOT, "%.${decimals}f", abs(x))
        return if (si) s.replace('.', ',') else s
    }

    private fun isZero(mag: String): Boolean = mag.all { it == '0' || it == '.' || it == ',' }

    // ── Dates ────────────────────────────────────────────────────────────

    /** A day with its year: "18 Apr 2026" / "18. apr. 2026". */
    fun date(epochMillis: Long): String =
        format(if (si) "d. MMM yyyy" else "d MMM yyyy", epochMillis)

    /** A day without the year, for lists already grouped by season: "18 Apr" / "18. apr.". */
    fun shortDate(epochMillis: Long): String =
        format(if (si) "d. MMM" else "d MMM", epochMillis)

    /** The day of the week, capitalised: "Saturday" / "Sobota". */
    fun weekday(epochMillis: Long): String =
        format("EEEE", epochMillis).replaceFirstChar { it.titlecase(if (si) SLOVENE else Locale.ENGLISH) }

    /** The month's name, capitalised: "September" / "September". */
    fun monthName(epochMillis: Long): String =
        format("LLLL", epochMillis).replaceFirstChar { it.titlecase(if (si) SLOVENE else Locale.ENGLISH) }

    /**
     * The day a round was played, from its id (the creation time), so it reads in the current
     * app language. The stored [GameRecord.date] string was written in whatever locale the phone
     * had and is kept only for legacy records whose id is not a real timestamp.
     */
    fun roundDate(game: GameRecord): String =
        if (game.id >= PLAUSIBLE_EPOCH_MS) date(game.id) else game.date

    /**
     * How a trashed item is named on screen. A game is named from its record ("18 Apr 2026 —
     * Ljubljana — Aleks"), so the date follows the app language; the stored [TrashedItem.label]
     * was written once in the phone's locale and is synced data, so it stays untouched and is
     * shown only for players, courses, or a game without its record.
     */
    fun trashLabel(item: TrashedItem): String {
        val game = item.gameRecord
        if (item.type != "game" || game == null) return item.label
        val winner = game.players.minByOrNull { it.total }?.name ?: ""
        return "${roundDate(game)} — ${game.courseName} — $winner"
    }

    /**
     * "just now", "5 min ago", "2 h ago", "3 days ago", then months and years; in Slovene
     * "pravkar", "pred 5 min", "pred 2 h", "pred 3 dnevi". A [thenMs] in the future (another
     * phone's clock running ahead) reads as just now.
     */
    fun relativeTime(nowMs: Long, thenMs: Long): String {
        val mins = (nowMs - thenMs).coerceAtLeast(0L) / 60_000L
        val hours = mins / 60
        val days = hours / 24
        return when {
            mins < 1 -> S.justNowLower
            mins < 60 -> S.minutesAgo(mins)
            hours < 24 -> S.hoursAgo(hours)
            days < 30 -> S.daysAgo(days)
            days < 365 -> S.monthsAgo(days / 30)
            else -> S.yearsAgo(days / 365)
        }
    }

    // SimpleDateFormat is not thread-safe and not free to build: one per pattern per thread.
    private val formatters = ThreadLocal.withInitial { HashMap<String, SimpleDateFormat>() }

    private fun format(pattern: String, epochMillis: Long): String {
        // Locale.ENGLISH, not UK: current CLDR spells September "Sept" in British English, and
        // the group's dates have always read "Sep".
        val locale = if (si) SLOVENE else Locale.ENGLISH
        val f = formatters.get()!!.getOrPut("${locale.toLanguageTag()}|$pattern") {
            SimpleDateFormat(pattern, locale)
        }
        f.timeZone = TimeZone.getDefault() // follow the device if the user travels mid-session
        return f.format(Date(epochMillis))
    }
}
