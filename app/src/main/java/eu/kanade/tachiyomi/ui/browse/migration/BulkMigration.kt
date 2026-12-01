package eu.kanade.tachiyomi.ui.browse.migration

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/**
 * Migrating a whole source at once: every entry in the library from one source is searched for by
 * title on another and, where a confident match is found, migrated as a single migration would.
 * The rest stay where they are, to be migrated by hand.
 */
object BulkMigration {

    /** How alike two normalised titles must be, 0 to 1, for a match that isn't exact. */
    private const val MIN_SIMILARITY = 0.9

    /**
     * The result of [candidates] that is the same title as [title]: equal once case, accents and
     * punctuation are set aside, or failing that, nearly so. Null when nothing is close enough -
     * a wrong match is worse than none, since none can still be migrated by hand.
     */
    fun <T> bestMatch(title: String, candidates: List<T>, titleOf: (T) -> String): T? {
        val wanted = normalize(title)
        if (wanted.isEmpty()) return null
        val normalized = candidates.map { it to normalize(titleOf(it)) }
        normalized.firstOrNull { (_, candidate) -> candidate == wanted }?.let { return it.first }
        // A near match must agree on its numbers: "Overlord 2" is one letter from "Overlord 3",
        // and a different season isn't the same entry.
        val wantedNumbers = numbers(wanted)
        return normalized
            .filter { (_, candidate) -> numbers(candidate) == wantedNumbers }
            .map { (item, candidate) -> item to similarity(wanted, candidate) }
            .filter { (_, score) -> score >= MIN_SIMILARITY }
            .maxByOrNull { (_, score) -> score }
            ?.first
    }

    /** Lower case, without accents, punctuation or extra spaces; "&" reads as "and", "×" as "x". */
    internal fun normalize(title: String): String {
        val decomposed = Normalizer.normalize(title.lowercase(), Normalizer.Form.NFKD)
        return decomposed
            .replace(Regex("\\p{M}+"), "")
            .replace("&", " and ")
            .replace("×", " x ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
    }

    /** The words of a normalised title that count: numbers, and Roman numerals from ii up. */
    private fun numbers(normalized: String): List<String> =
        normalized.split(' ').filter { it.all(Char::isDigit) || (it.length > 1 && it.all { c -> c in "ivxl" }) }

    /** 1 for equal strings, falling towards 0 with the edits it takes to turn one into the other. */
    internal fun similarity(a: String, b: String): Double {
        val longest = max(a.length, b.length)
        if (longest == 0) return 1.0
        return 1.0 - levenshtein(a, b).toDouble() / longest
    }

    private fun levenshtein(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    enum class Status {
        WAITING,
        SEARCHING,
        MIGRATING,
        MIGRATED,

        /** Nothing on the new source had the same title. */
        NOT_FOUND,

        /** Can't be migrated in bulk - an anime with seasons - so left for a migration by hand. */
        SKIPPED,
        FAILED,
    }

    @Immutable
    data class Entry(
        val id: Long,
        val title: String,
        val status: Status = Status.WAITING,
        /** The title it was matched to on the new source. */
        val matchTitle: String? = null,
        val error: String? = null,
    ) {
        val isFinished: Boolean
            get() = status != Status.WAITING && status != Status.SEARCHING && status != Status.MIGRATING
    }

    /** The source being migrated to. */
    @Immutable
    data class Target(val id: Long, val name: String)

    sealed interface Phase {
        data object PickSource : Phase
        data class Options(val target: Target) : Phase
        data class Running(val target: Target) : Phase
        data class Done(val target: Target, val stopped: Boolean) : Phase
    }

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val fromSourceName: String = "",
        val entries: ImmutableList<Entry> = persistentListOf(),
        val phase: Phase = Phase.PickSource,
    ) {
        val finished: Int get() = entries.count { it.isFinished }
        val migrated: Int get() = entries.count { it.status == Status.MIGRATED }
    }
}
