package eu.kanade.tachiyomi.ui.player.cast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the cast relay changes: playlists, and subtitles a Chromecast can read. */
class CastFormatsTest {

    @Test
    fun `playlists resolve and relay every URL in them`() {
        val playlist = """
            #EXTM3U
            #EXT-X-MAP:URI="init.mp4"
            #EXT-X-KEY:METHOD=AES-128,URI="https://keys.example/k1"
            #EXTINF:4.0,
            seg/0.ts
            /abs/1.ts
        """.trimIndent()
        val out = rewriteHlsPlaylist(playlist, "https://cdn.example/show/ep/index.m3u8") { "R[$it]" }
        assertTrue(out.contains("""URI="R[https://cdn.example/show/ep/init.mp4]""""))
        assertTrue(out.contains("""URI="R[https://keys.example/k1]""""))
        assertTrue(out.contains("R[https://cdn.example/show/ep/seg/0.ts]"))
        assertTrue(out.contains("R[https://cdn.example/abs/1.ts]"))
        assertTrue(out.contains("#EXTINF:4.0,"))
    }

    @Test
    fun `SubRip and SubStation become WebVTT`() {
        val vtt = toWebVtt("1\r\n00:00:01,000 --> 00:00:02,500\r\nHi\r\n")
        assertTrue(vtt.startsWith("WEBVTT"))
        assertTrue("00:00:01.000 --> 00:00:02.500" in vtt)

        val ass = """
            [Script Info]
            Title: x
            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:05.10,0:00:07.00,Default,,0,0,0,,{\i1}Hello,\Nworld{\i0}
            Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,First
        """.trimIndent()
        val fromAss = toWebVtt(ass)
        assertEquals(
            "WEBVTT\n\n00:00:01.000 --> 00:00:02.000\nFirst\n\n00:00:05.100 --> 00:00:07.000\nHello,\nworld\n\n",
            fromAss,
        )
        assertEquals("WEBVTT\n\nalready", toWebVtt("WEBVTT\n\nalready"))
    }

    @Test
    fun `the Chromecast is told what it's playing`() {
        assertEquals("application/x-mpegURL", castContentType("https://x/a/master.m3u8?t=1", null))
        assertEquals("application/x-mpegURL", castContentType("https://x/stream", "application/vnd.apple.mpegurl"))
        assertEquals("application/dash+xml", castContentType("https://x/a.mpd", null))
        assertEquals("video/webm", castContentType("https://x/a.webm", null))
        assertEquals("video/mp4", castContentType("https://x/play?id=3", null))
        assertEquals("0:05", castTime(5_400))
        assertEquals("1:02:03", castTime(3_723_000))
    }

    @Test
    fun `what a stream's segments are, down from its master playlist`() {
        val master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=800000\n720/index.m3u8\n"
        assertEquals(
            "https://cdn.example/a/720/index.m3u8",
            hlsFirstVariant(master, "https://cdn.example/a/master.m3u8"),
        )
        val media = "#EXTM3U\n#EXTINF:4,\nseg-1.ts\n#EXTINF:4,\nseg-2.ts\n"
        assertEquals(null, hlsFirstVariant(media, "https://x/a.m3u8"))
        assertEquals("https://x/seg-1.ts", hlsFirstSegment(media, "https://x/a.m3u8"))
        assertTrue(hlsHasMap("#EXT-X-MAP:URI=\"init.mp4\""))

        val ts = ByteArray(188 * 3) { if (it % 188 == 0) 0x47 else 0 }
        assertEquals(SegmentKind.TS, segmentKind(ts))
        assertEquals(0, tsStart(ts))
        assertEquals("Past a disguise", 70, tsStart(ByteArray(70) { 1 } + ts))
        val fmp4 = byteArrayOf(0, 0, 0, 24) + "styp".toByteArray() + ByteArray(16)
        assertEquals(SegmentKind.FMP4, segmentKind(fmp4))
        assertEquals(SegmentKind.UNKNOWN, segmentKind("<html>nope</html>".toByteArray()))
    }

    @Test
    fun `the TV gets the phone's subtitles - not just the source's first`() {
        // As the source that switched to Arabic on the TV lists them.
        val tracks = listOf("Arabic", "English", "Español", "Português (Brasil)")
        assertEquals(1, castSubtitles("English", tracks))
        assertEquals("Same language, other wording", 1, castSubtitles("eng", tracks))
        assertEquals(3, castSubtitles("Português (Brasil)", tracks))
        assertEquals("Off on the phone, off on the TV", null, castSubtitles(null, tracks))
        assertEquals("None like it: none, rather than another language", null, castSubtitles("Deutsch", tracks))
    }

    @Test
    fun `a language set for the TV wins - the phone's choice where the episode has none in it`() {
        val tracks = listOf("Arabic", "English [CC]", "Español (Latinoamérica)", "Deutsch")
        assertEquals(1, castSubtitles(null, tracks, preferred = "en"))
        assertEquals(1, castSubtitles("Arabic", tracks, preferred = "en"))
        assertEquals(2, castSubtitles(null, tracks, preferred = "es"))
        assertEquals("By its own name", 3, castSubtitles(null, tracks, preferred = "de"))
        assertEquals("None in it: the phone's", 0, castSubtitles("Arabic", tracks, preferred = "ja"))
        assertEquals("Off", null, castSubtitles("English [CC]", tracks, preferred = "off"))
        assertEquals("Same as the phone", 0, castSubtitles("Arabic", tracks, preferred = ""))
        assertEquals("Codes as words", 0, castSubtitles(null, listOf("en-US", "eng"), preferred = "en"))
        assertEquals("Not a word's start", null, castSubtitles(null, listOf("Tenor"), preferred = "en"))
    }
}
