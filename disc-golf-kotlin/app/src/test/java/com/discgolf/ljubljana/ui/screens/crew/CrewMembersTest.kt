package com.discgolf.ljubljana.ui.screens.crew

import com.discgolf.ljubljana.data.PlayerStats
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Crew list's order: you first, then best first; unrated players last; ties by name. */
class CrewMembersTest {

    private fun stats(name: String, games: Int, dgr: Float, form: Float? = null) =
        PlayerStats(name, games, 0f, 0f, 0, 0, dgr, dgr, form)

    // The group's season (DGR from the golden data), plus Mitja who hasn't played a counted round.
    private val season = listOf(
        stats("Aleks", 8, 1.14f, 0.02f), stats("Bodo", 5, 1.09f, -0.15f), stats("Ted", 4, 1.02f, -0.01f),
        stats("Bert", 8, 0.94f, -0.05f), stats("Jason", 7, 0.93f, -0.05f), stats("Vasko", 4, 0.88f, 0.03f),
        stats("Jesse", 2, 0.81f, -0.04f),
    )
    private val saved = listOf("Jesse", "Mitja", "Bodo", "Aleks", "Bert", "Jason", "Ted", "Vasko")

    @Test fun youFirstThenByRatingAndUnratedLast() {
        val names = crewMembers(saved, season, me = "Bert", sort = CrewSort.DGR).map { it.name }
        assertEquals(listOf("Bert", "Aleks", "Bodo", "Ted", "Jason", "Vasko", "Jesse", "Mitja"), names)
    }

    @Test fun sortByFormAndByRounds() {
        val byForm = crewMembers(saved, season, me = null, sort = CrewSort.FORM).map { it.name }
        assertEquals(listOf("Vasko", "Aleks", "Ted", "Jesse", "Bert", "Jason", "Bodo", "Mitja"), byForm)
        val byRounds = crewMembers(saved, season, me = null, sort = CrewSort.ROUNDS).map { it.name }
        assertEquals(listOf("Aleks", "Bert", "Jason", "Bodo", "Ted", "Vasko", "Jesse", "Mitja"), byRounds)
    }

    @Test fun membersCarryTheirNumbersAndOnlyYouAreMarked() {
        val crew = crewMembers(saved, season, me = "Aleks", sort = CrewSort.DGR) { name -> if (name == "Aleks") 3 else null }
        val aleks = crew.first()
        assertEquals(CrewMember("Aleks", rounds = 8, dgr = 1.14f, form = 0.02f, handicap = 3, isMe = true), aleks)
        assertEquals(1, crew.count { it.isMe })
        val mitja = crew.last()
        assertEquals(CrewMember("Mitja", rounds = 0, dgr = null, form = null, handicap = null, isMe = false), mitja)
    }

    @Test fun playersOnlyInHistoryStillShowAndAnUnknownMeChangesNothing() {
        val crew = crewMembers(saved = emptyList(), stats = season.take(2), me = "Nobody", sort = CrewSort.DGR)
        assertEquals(listOf("Aleks", "Bodo"), crew.map { it.name })
        assertEquals(emptyList<CrewMember>(), crewMembers(emptyList(), emptyList(), me = null, sort = CrewSort.DGR))
    }
}
