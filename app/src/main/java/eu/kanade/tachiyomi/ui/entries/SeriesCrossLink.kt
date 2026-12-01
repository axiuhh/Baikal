package eu.kanade.tachiyomi.ui.entries

import java.text.Normalizer

/*
 * "Read manga" / "Watch anime": from a series in one library to the same series in the other. A
 * series already in that library opens straight away; otherwise the other side's global search
 * opens, already searching for it.
 */
object SeriesCrossLink {

    /** Brackets and what's in them: "[Fansub]", "(TV)", "(2019)", "【...】". */
    private val bracketed = Regex("""\s*[\[(【（][^\])】）]*[\])】）]""")

    /** "Season 2", "2nd Season", "Part 3", "Cour 2", "S2", "Final Season", "II" at the end. */
    private val seasonSuffix = Regex(
        """(\s+|^)((the\s+)?final\s+season|(season|part|cour)\s*\d+|\d+(st|nd|rd|th)\s+(season|part)|s\d+|[ivx]{2,4})\s*$""",
        RegexOption.IGNORE_CASE,
    )

    private val nonWord = Regex("""[^\p{L}\p{N}]+""")
    private val accents = Regex("""\p{Mn}+""")

    /**
     * What to search the other side for: the title without bracketed extras or season and part
     * numbers - "Spy x Family Season 2 (TV)" becomes "Spy x Family".
     */
    fun searchQuery(title: String): String {
        var query = bracketed.replace(title, " ").trim()
        // A suffix can hide behind another: "Attack on Titan Final Season Part 2".
        repeat(3) { query = seasonSuffix.replace(query, "").trim() }
        query = query.trimEnd(':', '-', '–', ',', ' ')
        return query.ifBlank { title.trim() }
    }

    /**
     * The title reduced to what tells a series apart: lowercase letters and digits, accents and
     * punctuation gone - "Kaguya-sama: Love Is War!" and "kaguya sama love is war" are the same.
     */
    fun normalize(title: String): String {
        // "Spy×Family" is "Spy x Family".
        val decomposed = Normalizer.normalize(title.replace("×", " x "), Normalizer.Form.NFKD)
        return nonWord.replace(accents.replace(decomposed, ""), " ").trim().lowercase()
    }

    /** The ways a title might be written: in full, and without its subtitle ("Title: Subtitle"). */
    private fun variants(title: String): Set<String> {
        val core = searchQuery(title)
        val main = core.split(Regex("""\s*[:：]\s+|\s+[-–]\s+"""), limit = 2).first()
        return setOfNotNull(normalize(core), normalize(main).takeIf { it.length >= 4 })
            .filter { it.isNotEmpty() }
            .toSet()
    }

    /**
     * The candidate that's the same series as [title], if one is: titles that read the same once
     * seasons, brackets, punctuation and subtitles are set aside. The closest wins.
     */
    fun <T> bestMatch(title: String, candidates: List<T>, titleOf: (T) -> String): T? {
        val wanted = variants(title)
        if (wanted.isEmpty()) return null
        val wantedFull = normalize(searchQuery(title))
        return candidates
            .mapNotNull { candidate ->
                val theirs = variants(titleOf(candidate))
                when {
                    // Exactly the same series name.
                    normalize(searchQuery(titleOf(candidate))) == wantedFull -> candidate to 2
                    // The same once a subtitle is set aside: "Kaguya-sama" and "Kaguya-sama: Love Is War".
                    theirs.any { it in wanted } -> candidate to 1
                    else -> null
                }
            }
            .maxByOrNull { it.second }
            ?.first
    }
}
