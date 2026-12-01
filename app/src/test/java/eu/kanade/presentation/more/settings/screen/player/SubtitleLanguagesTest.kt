package eu.kanade.presentation.more.settings.screen.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The subtitle language is picked from a list: one main language. */
class SubtitleLanguagesTest {

    @Test
    fun `the device's language first, then each by name`() {
        val entries = subtitleLanguageEntries(current = "", deviceDefault = "Your device's language")
        assertEquals("" to "Your device's language", entries.entries.first().toPair())
        assertEquals("English", entries["en"])
        assertEquals("Japanese", entries["ja"])
        val names = entries.values.drop(1)
        assertEquals(names.sorted(), names)
    }

    @Test
    fun `what was typed before the list is still shown as it was`() {
        val entries = subtitleLanguageEntries(current = "en,ja", deviceDefault = "Device")
        assertEquals("English, Japanese", entries["en,ja"])
        // A language on the list isn't listed twice.
        assertTrue(subtitleLanguageEntries(current = "en", deviceDefault = "Device").keys.count { it == "en" } == 1)
    }
}
