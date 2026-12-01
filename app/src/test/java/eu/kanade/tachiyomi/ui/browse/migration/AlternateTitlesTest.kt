package eu.kanade.tachiyomi.ui.browse.migration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Bulk migration searches by every name a series goes by - and matches on any of them. */
class AlternateTitlesTest {

    // As AniList answers a search for "My Hero Academia": the series, and others with its words.
    private val answer = """
        {"data":{"Page":{"media":[
          {"title":{"romaji":"Boku no Hero Academia","english":"My Hero Academia","native":"僕のヒーローアカデミア"},
           "synonyms":["BNHA","MHA"]},
          {"title":{"romaji":"Vigilante: Boku no Hero Academia Illegals","english":"My Hero Academia: Vigilantes","native":null},
           "synonyms":[]}
        ]}}}
    """.trimIndent()

    @Test
    fun `My Hero Academia is Boku no Hero Academia too`() {
        val titles = alternateTitlesFrom(answer, "My Hero Academia")
        println(titles)
        assertEquals(
            listOf("My Hero Academia", "Boku no Hero Academia", "BNHA", "MHA", "僕のヒーローアカデミア"),
            titles,
        )
    }

    @Test
    fun `another series' names aren't taken - better none`() {
        assertEquals(listOf("Frieren"), alternateTitlesFrom(answer, "Frieren"))
        assertEquals(listOf("Frieren"), alternateTitlesFrom("not json", "Frieren"))
    }

    @Test
    fun `a source listing only the Japanese name is matched`() {
        val titles = alternateTitlesFrom(answer, "My Hero Academia")
        // What a source that only knows the romaji lists.
        val results = listOf("Boku no Hero Academia 2nd Season", "Boku no Hero Academia")
        val match = titles.firstNotNullOfOrNull { name -> BulkMigration.bestMatch(name, results) { it } }
        assertNotNull(match)
        assertEquals("Boku no Hero Academia", match)
    }
}
