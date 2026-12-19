package com.jeremiah.phoneusage

import com.jeremiah.phoneusage.data.Appearance
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceTest {
    @Test
    fun missingOrUnknownPreferenceFollowsSystem() {
        assertEquals(Appearance.SYSTEM, Appearance.fromPreference(null))
        assertEquals(Appearance.SYSTEM, Appearance.fromPreference("unknown"))
    }

    @Test
    fun restoredModesRespectOnlyTheSelectedSource() {
        for (systemDark in listOf(false, true)) {
            assertEquals(systemDark, Appearance.fromPreference("SYSTEM").isDark(systemDark))
            assertEquals(false, Appearance.fromPreference("LIGHT").isDark(systemDark))
            assertEquals(true, Appearance.fromPreference("DARK").isDark(systemDark))
        }
    }
}
