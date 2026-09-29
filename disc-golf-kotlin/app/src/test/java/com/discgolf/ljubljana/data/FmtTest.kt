package com.discgolf.ljubljana.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Fmt and the count strings in S follow the APP language, never the device locale or zone
 * defaults. Every test runs with an unrelated default locale (German: decimal comma in EN
 * would be the classic bug) and a fixed time zone, and restores both afterwards.
 */
class FmtTest {

    private val zone: TimeZone = TimeZone.getTimeZone("Europe/Ljubljana")
    private lateinit var savedLocale: Locale
    private lateinit var savedZone: TimeZone

    @Before fun setUp() {
        savedLocale = Locale.getDefault()
        savedZone = TimeZone.getDefault()
        Locale.setDefault(Locale.GERMANY)
        TimeZone.setDefault(zone)
        S.lang = Lang.EN
    }

    @After fun tearDown() {
        Locale.setDefault(savedLocale)
        TimeZone.setDefault(savedZone)
        S.lang = Lang.EN
    }

    /** Epoch ms of a wall-clock moment in [tz] (month is 1-based). */
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0, tz: TimeZone = zone): Long =
        GregorianCalendar(tz).apply { clear(); set(year, month - 1, day, hour, minute) }.timeInMillis

    private fun <T> inLang(lang: Lang, block: () -> T): T {
        S.lang = lang
        return block()
    }

    // ── Numbers ─────────────────────────────────────────────────────────────

    @Test fun decimalSeparatorFollowsAppLanguageNotDeviceLocale() {
        assertEquals("1.14", inLang(Lang.EN) { Fmt.dgr(1.14f) })
        assertEquals("1,14", inLang(Lang.SI) { Fmt.dgr(1.14f) })
        assertEquals("0.95", inLang(Lang.EN) { Fmt.dgr(0.95f) })
        assertEquals("5.1", inLang(Lang.EN) { Fmt.decimal(5.08f, 1) })
        assertEquals("5,1", inLang(Lang.SI) { Fmt.decimal(5.08f, 1) })
        assertEquals("4.00", inLang(Lang.EN) { Fmt.decimal(4f, 2) })
        assertEquals("-1,3", inLang(Lang.SI) { Fmt.decimal(-1.26f, 1) })

        // A device whose locale has its own digits must still get ASCII digits.
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        assertEquals("1.14", inLang(Lang.EN) { Fmt.dgr(1.14f) })
        assertEquals("1,14", inLang(Lang.SI) { Fmt.dgr(1.14f) })
    }

    @Test fun signedAlwaysShowsDirectionWithAsciiMinus() {
        assertEquals("+0.06", inLang(Lang.EN) { Fmt.signed(0.06f, 2) })
        assertEquals("+0,06", inLang(Lang.SI) { Fmt.signed(0.06f, 2) })
        assertEquals("-0.40", inLang(Lang.EN) { Fmt.signed(-0.4f, 2) })
        assertEquals("-0,4", inLang(Lang.SI) { Fmt.signed(-0.4f, 1) })
        assertEquals("+2.3", inLang(Lang.EN) { Fmt.signed(2.26f, 1) })
        // Zero, and anything that rounds to it, has no sign and never reads "-0.0".
        assertEquals("0.0", inLang(Lang.EN) { Fmt.signed(0f, 1) })
        assertEquals("0.0", inLang(Lang.EN) { Fmt.signed(-0.04f, 1) })
        assertEquals("0,00", inLang(Lang.SI) { Fmt.signed(0.004f, 2) })
        assertEquals("0.0", inLang(Lang.EN) { Fmt.decimal(-0.04f, 1) })
        // The ASCII hyphen-minus, as everywhere else in the app (not U+2212).
        assertEquals('-', inLang(Lang.SI) { Fmt.signed(-3f, 1) }.first())
    }

    @Test fun relParAndPercent() {
        assertEquals("E", Fmt.relPar(0))
        assertEquals("+3", Fmt.relPar(3))
        assertEquals("-2", Fmt.relPar(-2))
        assertEquals("45%", inLang(Lang.EN) { Fmt.percent(0.449f) })
        assertEquals("45\u00A0%", inLang(Lang.SI) { Fmt.percent(0.449f) })
        assertEquals("0%", inLang(Lang.EN) { Fmt.percent(0f) })
    }

    // ── Plurals ─────────────────────────────────────────────────────────────

    @Test fun slovenePluralPicksFormByLastTwoDigits() {
        S.lang = Lang.SI
        val forms = mapOf(
            0 to "other", 1 to "one", 2 to "two", 3 to "few", 4 to "few", 5 to "other",
            11 to "other", 21 to "other", 101 to "one", 102 to "two", 103 to "few", 105 to "other",
            111 to "other", 112 to "other", 1001 to "one"
        )
        forms.forEach { (n, form) ->
            assertEquals("n=$n", form, S.plural(n, "en1", "enN", "one", "two", "few", "other"))
        }
        val rounds = mapOf(
            0 to "0 krogov", 1 to "1 krog", 2 to "2 kroga", 3 to "3 krogi", 4 to "4 krogi", 5 to "5 krogov",
            11 to "11 krogov", 21 to "21 krogov", 101 to "101 krog", 102 to "102 kroga", 103 to "103 krogi",
            105 to "105 krogov"
        )
        rounds.forEach { (n, text) -> assertEquals(text, S.rounds(n)) }
        assertEquals("roundsValue keeps its name and now agrees", "1 krog", S.roundsValue(1))
    }

    @Test fun englishPluralIsSingularOnlyForOne() {
        S.lang = Lang.EN
        assertEquals("en1", S.plural(1, "en1", "enN", "a", "b", "c", "d"))
        listOf(0, 2, 3, 5, 11, 21, 101).forEach {
            assertEquals("n=$it", "enN", S.plural(it, "en1", "enN", "a", "b", "c", "d"))
        }
        assertEquals("1 round", S.rounds(1))
        assertEquals("0 rounds", S.rounds(0))
        assertEquals("101 rounds", S.roundsValue(101))
    }

    @Test fun countStringsAgreeInBothLanguages() {
        S.lang = Lang.EN
        assertEquals("1 course", S.courses(1))
        assertEquals("1 player", S.players(1))
        assertEquals("1 item in trash", S.itemsInTrash(1))
        assertEquals("3 items", S.items(3))
        assertEquals("18 holes", S.holes(18))
        assertEquals("1 game", S.games(1))
        assertEquals("1 throw", S.throws(1))
        assertEquals("1 win", S.wins(1))
        assertEquals("1 point", S.points(1))
        assertEquals("2 votes", S.votes(2))
        assertEquals("0 of 1 round", S.goalProgress(0, 1))
        assertEquals("3 of 10 rounds", S.goalProgress(3, 10))
        assertEquals("from 1 round", S.overParRounds(1))
        assertEquals("1 throw flung in total", S.wrapThrows(1))
        assertEquals("across 1 round", S.wrapRoundsSub(1))

        S.lang = Lang.SI
        assertEquals("1 igrišče", S.courses(1))
        assertEquals("2 igrišči", S.courses(2))
        assertEquals("5 igrišč", S.courses(5))
        assertEquals("2 igralca", S.players(2))
        assertEquals("3 igralci", S.players(3))
        assertEquals("1 element v košu", S.itemsInTrash(1))
        assertEquals("4 elementi", S.items(4))
        assertEquals("18 lukenj", S.holes(18))
        assertEquals("2 luknji", S.holes(2))
        assertEquals("luknje", S.holesNoun(3))
        assertEquals("1 igra", S.games(1))
        assertEquals("5 iger", S.games(5))
        assertEquals("2 meta", S.throws(2))
        assertEquals("54 metov", S.throws(54))
        assertEquals("3 zmage", S.wins(3))
        assertEquals("2 točki", S.points(2))
        assertEquals("1 glas", S.votes(1))
        assertEquals("3 od 10 krogov", S.goalProgress(3, 10))
        assertEquals("0 od 1 kroga", S.goalProgress(0, 1))
        assertEquals("iz 1 kroga", S.overParRounds(1))
        assertEquals("iz 7 krogov", S.overParRounds(7))
        assertEquals("skupno 2 vržena meta", S.wrapThrows(2))
        assertEquals("skupno 312 vrženih metov", S.wrapThrows(312))
        assertEquals("v 1 krogu", S.wrapRoundsSub(1))
        assertEquals("v 3 krogih", S.wrapRoundsSub(3))
    }

    // ── Relative time ───────────────────────────────────────────────────────

    @Test fun relativeTimeInEnglish() {
        S.lang = Lang.EN
        val now = at(2026, 9, 28, 18, 0)
        val min = 60_000L; val hour = 60 * min; val day = 24 * hour
        assertEquals("just now", Fmt.relativeTime(now, now - 30_000L))
        assertEquals("just now", Fmt.relativeTime(now, now + 5 * min)) // another phone's clock ahead
        assertEquals("1 min ago", Fmt.relativeTime(now, now - min))
        assertEquals("5 min ago", Fmt.relativeTime(now, now - 5 * min))
        assertEquals("2 h ago", Fmt.relativeTime(now, now - 2 * hour - 10 * min))
        assertEquals("1 day ago", Fmt.relativeTime(now, now - day))
        assertEquals("3 days ago", Fmt.relativeTime(now, now - 3 * day))
        assertEquals("1 month ago", Fmt.relativeTime(now, now - 31 * day))
        assertEquals("2 months ago", Fmt.relativeTime(now, now - 61 * day))
        assertEquals("1 year ago", Fmt.relativeTime(now, now - 400 * day))
        assertEquals("2 years ago", Fmt.relativeTime(now, now - 800 * day))
    }

    @Test fun relativeTimeInSloveneUsesTheInstrumental() {
        S.lang = Lang.SI
        val now = at(2026, 9, 28, 18, 0)
        val min = 60_000L; val hour = 60 * min; val day = 24 * hour
        assertEquals("pravkar", Fmt.relativeTime(now, now))
        assertEquals("pred 5 min", Fmt.relativeTime(now, now - 5 * min))
        assertEquals("pred 2 h", Fmt.relativeTime(now, now - 2 * hour))
        assertEquals("pred 1 dnem", Fmt.relativeTime(now, now - day))
        assertEquals("pred 2 dnevoma", Fmt.relativeTime(now, now - 2 * day))
        assertEquals("pred 3 dnevi", Fmt.relativeTime(now, now - 3 * day))
        assertEquals("pred 4 dnevi", Fmt.relativeTime(now, now - 4 * day))
        assertEquals("pred 5 dnevi", Fmt.relativeTime(now, now - 5 * day))
        assertEquals("pred 21 dnevi", Fmt.relativeTime(now, now - 21 * day))
        assertEquals("pred 1 mesecem", Fmt.relativeTime(now, now - 31 * day))
        assertEquals("pred 2 mesecema", Fmt.relativeTime(now, now - 61 * day))
        assertEquals("pred 5 meseci", Fmt.relativeTime(now, now - 151 * day))
        assertEquals("pred 1 letom", Fmt.relativeTime(now, now - 400 * day))
        assertEquals("pred 2 letoma", Fmt.relativeTime(now, now - 800 * day))

        // The old per-screen helpers keep their names and now agree too.
        assertEquals("pred 1 dnem", S.syncDaysAgo(1))
        assertEquals("pred 2 dnevoma", S.dAgo(2))
        assertEquals("pred 3 meseci", S.moAgo(3))
        assertEquals("pred 7 min", S.syncMinutesAgo(7))
    }

    // ── Dates ───────────────────────────────────────────────────────────────

    @Test fun datesUseTheLanguagesOwnMonthNames() {
        val apr18 = at(2026, 4, 18, 15, 30)
        assertEquals("18 Apr 2026", inLang(Lang.EN) { Fmt.date(apr18) })
        assertEquals("18. apr. 2026", inLang(Lang.SI) { Fmt.date(apr18) })
        assertEquals("18 Apr", inLang(Lang.EN) { Fmt.shortDate(apr18) })
        assertEquals("18. apr.", inLang(Lang.SI) { Fmt.shortDate(apr18) })
        // May is written out in full in Slovene, so it takes no abbreviation dot.
        val may3 = at(2026, 5, 3)
        assertEquals("3 May 2026", inLang(Lang.EN) { Fmt.date(may3) })
        assertEquals("3. maj 2026", inLang(Lang.SI) { Fmt.date(may3) })
    }

    @Test fun datesFollowTheDeviceTimeZone() {
        // 23:30 UTC on 17 Apr is already 18 Apr in Ljubljana (UTC+2 in summer).
        val lateUtc = at(2026, 4, 17, 23, 30, TimeZone.getTimeZone("UTC"))
        assertEquals("18 Apr 2026", inLang(Lang.EN) { Fmt.date(lateUtc) })
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        assertEquals("17 Apr 2026", inLang(Lang.EN) { Fmt.date(lateUtc) })
    }

    @Test fun roundDateComesFromTheIdAndFallsBackToTheStoredString() {
        val id = at(2026, 4, 18, 10, 0)
        val g = GameRecord(id = id, date = "18 Apr. 2026") // stored by a phone in another locale
        assertEquals("18 Apr 2026", inLang(Lang.EN) { Fmt.roundDate(g) })
        assertEquals("18. apr. 2026", inLang(Lang.SI) { Fmt.roundDate(g) })
        // Legacy/test ids that are not real timestamps keep the stored text untouched.
        val legacy = GameRecord(id = 5L, date = "1 Jan 2024")
        assertEquals("1 Jan 2024", inLang(Lang.SI) { Fmt.roundDate(legacy) })
    }

    /**
     * A trashed round is named from its record in the app language; the stored label (written
     * in the phone's locale when it was deleted, and synced) is never rewritten.
     */
    @Test fun trashedRoundsAreNamedInTheAppLanguage() {
        val game = GameRecord(
            id = at(2026, 4, 18, 10, 0), date = "18.04.2026", courseName = "Ljubljana",
            players = listOf(PlayerGameResult("Bodo", total = 67), PlayerGameResult("Aleks", total = 61)),
        )
        val item = TrashedItem(id = "t1", type = "game", label = "18.04.2026 — Ljubljana — Aleks", gameRecord = game)
        assertEquals("18 Apr 2026 — Ljubljana — Aleks", inLang(Lang.EN) { Fmt.trashLabel(item) })
        assertEquals("18. apr. 2026 — Ljubljana — Aleks", inLang(Lang.SI) { Fmt.trashLabel(item) })
        assertEquals("18.04.2026 — Ljubljana — Aleks", item.label)
        // Players, courses and a game without its record keep their stored names.
        assertEquals("Bodo", Fmt.trashLabel(TrashedItem(type = "player", label = "Bodo", playerName = "Bodo")))
        assertEquals("old label", Fmt.trashLabel(TrashedItem(type = "game", label = "old label")))
    }

    @Test fun beersAndPlacesInBothLanguages() {
        assertEquals("Bert owes Aleks 1 beer", inLang(Lang.EN) { S.owesBeers("Bert", "Aleks", 1) })
        assertEquals("Bert owes Aleks 8 beers", inLang(Lang.EN) { S.owesBeers("Bert", "Aleks", 8) })
        val si = mapOf(1 to "1 pivo", 2 to "2 piva", 3 to "3 piva", 4 to "4 piva", 5 to "5 piv", 101 to "101 pivo", 102 to "102 piva", 111 to "111 piv")
        si.forEach { (n, words) -> assertEquals(words, inLang(Lang.SI) { S.beers(n) }) }
        assertEquals("Bert dolguje Aleks 8 piv", inLang(Lang.SI) { S.owesBeers("Bert", "Aleks", 8) })

        val en = mapOf(1 to "1st", 2 to "2nd", 3 to "3rd", 4 to "4th", 11 to "11th", 12 to "12th", 13 to "13th", 21 to "21st", 22 to "22nd", 101 to "101st")
        en.forEach { (n, ordinal) -> assertEquals("$ordinal place", inLang(Lang.EN) { S.place(n) }) }
        assertEquals("1. mesto", inLang(Lang.SI) { S.place(1) })
    }
}
