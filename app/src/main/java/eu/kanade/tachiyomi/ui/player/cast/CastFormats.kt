package eu.kanade.tachiyomi.ui.player.cast

import java.net.URI

/*
 * What the cast relay changes on the way to the TV: HLS playlists, so every segment, key and
 * variant comes through the relay too, and subtitles, which a Chromecast only reads as WebVTT.
 */

/** Whether [url] - or what it's served as, [contentType] - is an HLS playlist. */
fun isHlsPlaylist(url: String, contentType: String?): Boolean =
    contentType?.contains("mpegurl", ignoreCase = true) == true ||
        url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

/** Whether [head] - a response's first bytes - is an HLS playlist, whatever it was served as. */
fun looksLikeHlsPlaylist(head: ByteArray): Boolean =
    String(head, Charsets.UTF_8).removePrefix("\uFEFF").trimStart().startsWith("#EXTM3U")

private val UriAttribute = Regex("""URI="([^"]+)"""")

/**
 * [playlist], fetched from [base], with every URL in it - variants, segments, keys, maps - resolved
 * against [base] and passed through [relay], so the TV fetches each through the phone.
 */
fun rewriteHlsPlaylist(playlist: String, base: String, relay: (String) -> String): String {
    val baseUri = URI(base)
    fun resolve(url: String) = relay(baseUri.resolve(url.trim()).toString())
    return playlist.lineSequence().joinToString("\n") { line ->
        when {
            line.isBlank() -> line
            line.startsWith("#") -> UriAttribute.replace(line) { """URI="${resolve(it.groupValues[1])}"""" }
            else -> resolve(line)
        }
    }
}

/** What a Chromecast should be told the video at [url] is. */
fun castContentType(url: String, served: String?): String {
    val path = url.substringBefore('?').lowercase()
    return when {
        isHlsPlaylist(url, served) -> "application/x-mpegURL"
        path.endsWith(".mpd") || served?.contains("dash", ignoreCase = true) == true -> "application/dash+xml"
        path.endsWith(".webm") -> "video/webm"
        path.endsWith(".mkv") -> "video/x-matroska"
        served != null && served.startsWith("video/") -> served
        else -> "video/mp4"
    }
}

/** [subtitles] as WebVTT, whatever they were - SubRip, SubStation Alpha, or WebVTT already. */
fun toWebVtt(subtitles: String): String {
    val text = subtitles.removePrefix("").replace("\r\n", "\n").replace('\r', '\n')
    return when {
        text.trimStart().startsWith("WEBVTT") -> text
        text.contains("[Events]", ignoreCase = true) -> assToVtt(text)
        else -> srtToVtt(text)
    }
}

/** SubRip to WebVTT: a header, and full stops for the commas in its times. */
internal fun srtToVtt(srt: String): String {
    val time = Regex("""(\d{1,2}:\d{2}:\d{2}),(\d{3})""")
    return "WEBVTT\n\n" +
        srt.lines().joinToString("\n") { line ->
            if ("-->" in line) time.replace(line) { "${it.groupValues[1]}.${it.groupValues[2]}" } else line
        }
}

/**
 * SubStation Alpha to WebVTT: its dialogue lines as cues, in order - without its styling, which
 * WebVTT can't carry (override tags dropped, \N as line breaks).
 */
internal fun assToVtt(ass: String): String {
    var format: List<String>? = null
    val cues = mutableListOf<Triple<Long, Long, String>>()
    var inEvents = false
    for (raw in ass.lines()) {
        val line = raw.trim()
        if (line.startsWith("[")) {
            inEvents = line.equals("[Events]", ignoreCase = true)
            continue
        }
        if (!inEvents) continue
        if (line.startsWith("Format:", ignoreCase = true)) {
            format = line.substringAfter(':').split(',').map { it.trim().lowercase() }
            continue
        }
        if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
        val fields = format ?: continue
        // Text is last, and may hold commas of its own.
        val values = line.substringAfter(':').split(',', limit = fields.size).map { it.trim() }
        if (values.size < fields.size) continue
        val start = assTime(values[fields.indexOf("start")]) ?: continue
        val end = assTime(values[fields.indexOf("end")]) ?: continue
        val text = values[fields.indexOf("text")]
            .replace(Regex("""\{[^}]*\}"""), "")
            .replace("\\N", "\n")
            .replace("\\n", "\n")
            .replace("\\h", " ")
            .trim()
        if (text.isNotEmpty()) cues += Triple(start, end, text)
    }
    return buildString {
        append("WEBVTT\n\n")
        cues.sortedBy { it.first }.forEach { (start, end, text) ->
            append(vttTime(start)).append(" --> ").append(vttTime(end)).append('\n').append(text).append("\n\n")
        }
    }
}

/** An ASS time - h:mm:ss.cc - in milliseconds. */
private fun assTime(value: String): Long? {
    val match = Regex("""(\d+):(\d{2}):(\d{2})\.(\d{2})""").matchEntire(value) ?: return null
    val (h, m, s, cs) = match.destructured
    return ((h.toLong() * 60 + m.toLong()) * 60 + s.toLong()) * 1000 + cs.toLong() * 10
}

private fun vttTime(ms: Long): String =
    "%02d:%02d:%02d.%03d".format(ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000)

/** What an HLS stream's segments are: a Chromecast has to be told, MPEG-TS being its guess. */
enum class SegmentKind { TS, FMP4, UNKNOWN }

/** The first variant a master playlist lists, resolved against [base]; null for a media playlist. */
fun hlsFirstVariant(playlist: String, base: String): String? {
    val lines = playlist.lines().map { it.trim() }
    val at = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
    if (at < 0) return null
    val uri = lines.drop(at + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: return null
    return URI(base).resolve(uri).toString()
}

/** A media playlist's first segment, resolved against [base]. */
fun hlsFirstSegment(playlist: String, base: String): String? =
    playlist.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
        ?.let { URI(base).resolve(it).toString() }

/** Whether a media playlist's segments are fragmented MP4 - an initialisation map says so. */
fun hlsHasMap(playlist: String): Boolean = playlist.contains("#EXT-X-MAP")

/**
 * Where MPEG-TS starts in [bytes]: its sync byte every 188 bytes. Some sites disguise segments as
 * images, with a picture's header in front - the phone's player looks past it, a Chromecast can't.
 */
fun tsStart(bytes: ByteArray): Int? {
    val sync = 0x47.toByte()
    for (i in 0 until minOf(bytes.size, 4096)) {
        if (bytes[i] != sync) continue
        val next = i + 188
        val after = i + 376
        if (next < bytes.size && bytes[next] == sync && (after >= bytes.size || bytes[after] == sync)) return i
        if (next >= bytes.size && i == 0) return 0
    }
    return null
}

/** What a segment starting with [bytes] is. */
fun segmentKind(bytes: ByteArray): SegmentKind {
    if (bytes.size >= 8) {
        val box = String(bytes, 4, 4, Charsets.US_ASCII)
        if (box in setOf("ftyp", "styp", "moof", "sidx", "moov")) return SegmentKind.FMP4
    }
    return if (tsStart(bytes) != null) SegmentKind.TS else SegmentKind.UNKNOWN
}
