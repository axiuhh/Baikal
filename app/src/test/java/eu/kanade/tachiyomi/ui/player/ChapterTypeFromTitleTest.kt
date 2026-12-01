package eu.kanade.tachiyomi.ui.player

import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.ui.player.utils.ChapterUtils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterTypeFromTitleTest {

    private fun type(title: String?) = ChapterUtils.chapterTypeFromTitle(title)

    @Test
    fun `openings`() {
        listOf("Opening", "OP", "OP2", "Opening Song", "Intro", "[OP] Gurenge", "op 1").forEach {
            assertEquals(ChapterType.Opening, type(it), it)
        }
    }

    @Test
    fun `endings`() {
        listOf("Ending", "ED", "ED1", "End Credits", "Credits", "Outro").forEach {
            assertEquals(ChapterType.Ending, type(it), it)
        }
    }

    @Test
    fun `recaps`() {
        assertEquals(ChapterType.Recap, type("Recap"))
        assertEquals(ChapterType.Recap, type("Previously on"))
    }

    @Test
    fun `everything else is just a chapter`() {
        listOf(
            null, "", "Part A", "Part B", "Prologue", "Introduction", "Episode", "Preview", "Chapter 1", "Opera",
        ).forEach {
            assertEquals(ChapterType.Other, type(it), it.toString())
        }
    }
}
