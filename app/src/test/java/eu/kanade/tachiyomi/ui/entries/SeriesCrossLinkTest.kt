package eu.kanade.tachiyomi.ui.entries

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SeriesCrossLinkTest {

    @Test
    fun `search queries drop seasons, parts and bracketed extras`() {
        SeriesCrossLink.searchQuery("Spy x Family Season 2 (TV)") shouldBe "Spy x Family"
        SeriesCrossLink.searchQuery("Jujutsu Kaisen 2nd Season") shouldBe "Jujutsu Kaisen"
        SeriesCrossLink.searchQuery("[SubsPlease] Frieren") shouldBe "Frieren"
        SeriesCrossLink.searchQuery("Attack on Titan: The Final Season Part 2") shouldBe "Attack on Titan"
        SeriesCrossLink.searchQuery("Mob Psycho 100 III") shouldBe "Mob Psycho 100"
        SeriesCrossLink.searchQuery("Chainsaw Man") shouldBe "Chainsaw Man"
    }

    @Test
    fun `a title that is only a season marker is kept as it is`() {
        SeriesCrossLink.searchQuery("Season 2") shouldBe "Season 2"
    }

    @Test
    fun `normalizing sets aside case, accents and punctuation`() {
        SeriesCrossLink.normalize("Kaguya-sama: Love Is War!") shouldBe "kaguya sama love is war"
        SeriesCrossLink.normalize("Pokémon") shouldBe "pokemon"
    }

    private data class Series(val id: Long, val title: String)

    @Test
    fun `the same series is found across seasons and subtitles`() {
        val library = listOf(
            Series(1, "Kaguya-sama: Love Is War"),
            Series(2, "Spy×Family"),
            Series(3, "One Piece"),
            Series(4, "Frieren: Beyond Journey's End"),
        )
        SeriesCrossLink.bestMatch("Kaguya-sama wa Kokurasetai", library) { it.title } shouldBe null
        SeriesCrossLink.bestMatch("Kaguya-sama: Love Is War Season 3", library) { it.title }?.id shouldBe 1
        SeriesCrossLink.bestMatch("One Piece (TV)", library) { it.title }?.id shouldBe 3
        SeriesCrossLink.bestMatch("Spy x Family Season 2", library) { it.title }?.id shouldBe 2
        SeriesCrossLink.bestMatch("Frieren", library) { it.title }?.id shouldBe 4
    }

    @Test
    fun `an exact name beats a looser one`() {
        val library = listOf(Series(1, "Naruto: Shippuden"), Series(2, "Naruto"))
        SeriesCrossLink.bestMatch("Naruto", library) { it.title }?.id shouldBe 2
    }

    @Test
    fun `different series stay apart`() {
        val library = listOf(Series(1, "Bleach"), Series(2, "Black Clover"))
        SeriesCrossLink.bestMatch("Blue Lock", library) { it.title } shouldBe null
    }
}
