package com.discgolf.ljubljana.ui.components.ds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The avatar's two letters: the crew must be able to tell Bodo from Bert at a glance. */
class AvatarInitialsTest {

    @Test fun twoLettersSoSimilarNamesDiffer() {
        assertEquals("Bo", avatarInitials("Bodo"))
        assertEquals("Be", avatarInitials("Bert"))
        assertNotEquals(avatarInitials("Bodo"), avatarInitials("Bert"))
    }

    @Test fun firstLetterCapitalisedSecondKept() {
        assertEquals("Al", avatarInitials("aleks"))
        assertEquals("JE", avatarInitials("JESSE"))
    }

    @Test fun surroundingSpaceIgnored() {
        assertEquals("Al", avatarInitials("  Aleks  "))
    }

    @Test fun sloveneLettersSurvive() {
        assertEquals("Ča", avatarInitials("čarli"))
        assertEquals("Žo", avatarInitials("Žoga"))
    }

    @Test fun shortAndBlankNames() {
        assertEquals("A", avatarInitials("a"))
        assertEquals("J", avatarInitials("J M"))
        assertEquals("?", avatarInitials(""))
        assertEquals("?", avatarInitials("   "))
    }
}
