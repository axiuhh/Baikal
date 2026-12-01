package eu.kanade.tachiyomi.ui.browse.migration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BulkMigrationMatchTest {

    private fun match(title: String, vararg candidates: String): String? =
        BulkMigration.bestMatch(title, candidates.toList()) { it }

    @Test
    fun `same title despite case, punctuation, accents and ampersands`() {
        assertEquals("One Piece", match("one piece", "One Piece Party", "One Piece"))
        assertEquals("Kaguya-sama: Love Is War", match("Kaguya sama Love is War", "Kaguya-sama: Love Is War"))
        assertEquals("Pokémon Adventures", match("Pokemon Adventures", "Pokémon Adventures"))
        assertEquals("Spy x Family", match("SPY×FAMILY", "Spy x Family"))
        assertEquals("Romeo and Juliet", match("Romeo & Juliet", "Romeo and Juliet"))
    }

    @Test
    fun `exact match wins over a closer-looking near one`() {
        assertEquals("Berserk", match("Berserk", "Berserker", "Berserk"))
    }

    @Test
    fun `a one-letter typo in a long title still matches`() {
        assertEquals("The Apothecary Diaries", match("The Apothecary Diaires", "The Apothecary Diaries"))
    }

    @Test
    fun `sequels, spin-offs and other series don't match`() {
        assertNull(match("Attack on Titan", "Attack on Titan: Before the Fall", "Attack on Titan Junior High"))
        assertNull(match("Naruto", "Boruto", "Naruto Shippuden"))
        assertNull(match("Overlord", "Overlord II"))
        assertNull(match("Overlord II", "Overlord III"))
        assertNull(match("Mob Psycho 100 2", "Mob Psycho 100 3"))
        assertNull(match("Vinland Saga", "Blue Lock", "Frieren"))
    }

    @Test
    fun `a near match with the same season number still matches`() {
        assertEquals("Mushoku Tensei 2", match("Mushoku Tensei: 2", "Mushoku Tensei 2", "Mushoku Tensei 3"))
    }

    @Test
    fun `no candidates or an empty title match nothing`() {
        assertNull(match("Monster"))
        assertNull(match("", "Monster"))
    }
}
