package eu.kanade.tachiyomi.ui.browse.migration

import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import logcat.LogPriority
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/*
 * The other names a series goes by - its English and romanised Japanese titles, its Japanese one,
 * its synonyms - from AniList, for bulk migration to search a source by each: one source lists
 * "My Hero Academia", another "Boku no Hero Academia".
 */
object AlternateTitles {

    private const val ENDPOINT = "https://graphql.anilist.co"

    private val QUERY = """
        query (${'$'}search: String, ${'$'}type: MediaType) {
          Page(perPage: 5) {
            media(search: ${'$'}search, type: ${'$'}type) {
              title { romaji english native }
              synonyms
            }
          }
        }
    """.trimIndent()

    /** At most this many names are tried on a source: each is a search there. */
    const val MAX_TITLES = 5

    private val cache = HashMap<Pair<String, Boolean>, List<String>>()

    /** AniList allows about a request a second: kept to that, one at a time. */
    private val pace = Mutex()
    private var lastAsked = 0L
    private const val PACE_MS = 1_100L

    /**
     * [title] and the other names it goes by - [title] first - or just [title] where AniList doesn't
     * know it, or can't be reached.
     */
    suspend fun of(title: String, isAnime: Boolean): List<String> {
        val key = title to isAnime
        synchronized(cache) { cache[key] }?.let { return it }
        val found = runCatching { ask(title, isAnime) }
            .onFailure { logcat(LogPriority.WARN, it) { "Alternate titles: couldn't ask AniList about $title" } }
            .getOrNull()
            ?.let { alternateTitlesFrom(it, title) }
            ?: listOf(title)
        synchronized(cache) { cache[key] = found }
        return found
    }

    private suspend fun ask(title: String, isAnime: Boolean): String = pace.withLock {
        val wait = lastAsked + PACE_MS - System.currentTimeMillis()
        if (wait > 0) delay(wait)
        lastAsked = System.currentTimeMillis()
        withIOContext {
            val body = buildJsonObject {
                put("query", QUERY)
                put(
                    "variables",
                    buildJsonObject {
                        put("search", title)
                        put("type", if (isAnime) "ANIME" else "MANGA")
                    },
                )
            }.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(ENDPOINT).post(body).header("Accept", "application/json").build()
            Injekt.get<NetworkHelper>().client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                response.body.string()
            }
        }
    }
}

/**
 * From an AniList answer, the names of the series [original] is - one of its titles matching
 * [original] - [original] first, then English, romaji, synonyms and native, each once. Just
 * [original] when none of the answers is that series: better no other names than another series'.
 */
fun alternateTitlesFrom(json: String, original: String): List<String> {
    val media = runCatching {
        Json.parseToJsonElement(json).jsonObject["data"]!!.jsonObject["Page"]!!.jsonObject["media"]!!.jsonArray
    }.getOrNull() ?: return listOf(original)
    val series = media.map { it.jsonObject }.map { entry ->
        val titles = entry["title"] as? JsonObject
        fun title(name: String) = titles?.get(name)?.jsonPrimitive?.contentOrNull
        val synonyms = (entry["synonyms"] as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull }
        listOfNotNull(title("english"), title("romaji")) + synonyms + listOfNotNull(title("native"))
    }
    // The one that is the series asked about: by any of its names.
    val match = series.firstOrNull { names -> BulkMigration.bestMatch(original, names) { it } != null }
        ?: return listOf(original)
    val seen = mutableSetOf(BulkMigration.normalize(original))
    return listOf(original) + match.filter { name -> name.isNotBlank() && seen.add(BulkMigration.normalize(name)) }
}
