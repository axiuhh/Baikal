package eu.kanade.tachiyomi.ui.player.cast

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import fi.iki.elonen.NanoHTTPD
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * Casting's relay: the TV fetches through the phone, which adds the source's headers, passes ranges
 * on for seeking, adds CORS for the Chromecast's player, rewrites playlists and converts subtitles.
 */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CastRelayTest {

    /** A video site that only serves with the right Referer, as many do. */
    private class Site : NanoHTTPD(0) {
        val video = ByteArray(1000) { (it % 251).toByte() }

        /** Three MPEG-TS packets: a sync byte every 188. */
        val ts = ByteArray(188 * 3) { if (it % 188 == 0) 0x47 else (it % 7).toByte() }
        override fun serve(session: IHTTPSession): Response {
            if (session.headers["referer"] != "https://anime.example/") {
                return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "no referer")
            }
            return when (session.uri) {
                "/ep1.mp4" -> {
                    val range = Regex("""bytes=(\d+)-(\d+)""").find(session.headers["range"].orEmpty())
                    if (range == null) {
                        newFixedLengthResponse(
                            Response.Status.OK,
                            "video/mp4",
                            video.inputStream(),
                            video.size.toLong(),
                        )
                    } else {
                        val (from, to) = range.destructured
                        val part = video.copyOfRange(from.toInt(), to.toInt() + 1)
                        newFixedLengthResponse(
                            Response.Status.PARTIAL_CONTENT,
                            "video/mp4",
                            part.inputStream(),
                            part.size.toLong(),
                        )
                            .apply { addHeader("Content-Range", "bytes $from-$to/${video.size}") }
                    }
                }
                "/hls/index.m3u8" -> newFixedLengthResponse(
                    Response.Status.OK,
                    "application/vnd.apple.mpegurl",
                    "#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"key.bin\"\n#EXTINF:4.0,\nseg0.ts\n",
                )
                // A segment dressed as a picture: a PNG's header, then the MPEG-TS.
                "/hls/seg0.png" -> {
                    val disguised = PNG_HEADER + ts
                    newFixedLengthResponse(
                        Response.Status.OK,
                        "image/png",
                        disguised.inputStream(),
                        disguised.size.toLong(),
                    )
                }
                // As the site that broke casting serves it: a playlist with no .m3u8 to it, as plain
                // bytes, its segments named relative to it - disguised as pictures.
                "/hls/stream" -> newFixedLengthResponse(
                    Response.Status.OK,
                    "application/octet-stream",
                    "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4.0,\nseg0.png\n#EXT-X-ENDLIST\n",
                )
                "/subs.srt" -> newFixedLengthResponse(
                    Response.Status.OK,
                    "text/plain",
                    "1\n00:00:01,500 --> 00:00:03,000\nHello\n",
                )
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
            }
        }
    }

    private val site = Site()
    private val client = OkHttpClient()
    private val headers = Headers.headersOf("Referer", "https://anime.example/")
    private val base get() = "http://127.0.0.1:${site.listeningPort}"

    @Before
    fun setUp() {
        site.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        CastRelay.hostForTests = "127.0.0.1"
        assertTrue(CastRelay.start(ApplicationProvider.getApplicationContext()))
    }

    @After
    fun tearDown() {
        CastRelay.stop()
        CastRelay.hostForTests = null
        site.stop()
    }

    /** Fetched as a Chromecast would: no headers of its own. */
    private fun tvFetch(url: String, range: String? = null): okhttp3.Response =
        client.newCall(Request.Builder().url(url).apply { range?.let { header("Range", it) } }.build()).execute()

    @Test
    fun `the TV gets the video the site only gives with its headers - and can seek in it`() {
        val url = CastRelay.video("$base/ep1.mp4", headers, client)!!
        assertEquals("Not from the site directly", 403, tvFetch("$base/ep1.mp4").code)
        tvFetch(url).use {
            assertEquals(200, it.code)
            assertEquals(1000, it.body.bytes().size)
            assertEquals("*", it.header("Access-Control-Allow-Origin"))
        }
        tvFetch(url, range = "bytes=100-199").use {
            assertEquals(206, it.code)
            assertEquals("bytes 100-199/1000", it.header("Content-Range"))
            assertEquals(site.video.copyOfRange(100, 200).toList(), it.body.bytes().toList())
        }
    }

    @Test
    fun `a playlist's segments and keys come through the relay too`() {
        val url = CastRelay.video("$base/hls/index.m3u8", headers, client)!!
        val playlist = tvFetch(url).use { it.body.string() }
        println(playlist)
        val relayed = playlist.lines().filter {
            it.isNotBlank() &&
                !it.startsWith("#EXTM3U") &&
                !it.startsWith("#EXTINF")
        }
        assertTrue("Key and segment both relayed", relayed.all { it.contains(url.substringBefore("/v/")) })
        val segment = playlist.lines().last { it.isNotBlank() && !it.startsWith("#") }
        assertEquals("And the site gives them", 404, tvFetch(segment).code)
    }

    @Test
    fun `subtitles arrive as WebVTT`() {
        val url = CastRelay.subtitles("$base/subs.srt", headers, client)!!
        val text = tvFetch(url).use {
            assertTrue(it.header("Content-Type")!!.startsWith("text/vtt"))
            it.body.string()
        }
        assertTrue(text.startsWith("WEBVTT"))
        assertTrue("00:00:01.500 --> 00:00:03.000" in text)
    }

    @Test
    fun `nothing without the session's token`() {
        val url = CastRelay.video("$base/ep1.mp4", headers, client)!!
        val forged = url.replaceAfter("127.0.0.1:", "").let {
            url.substringBefore("://") +
                "://" +
                url.substringAfter("://").substringBefore("/") +
                "/notthetoken/v/1/aHR0cA"
        }
        assertEquals(403, tvFetch(forged).code)
    }

    @Test
    fun `a segment dressed up as a picture reaches the TV as MPEG-TS`() {
        val url = CastRelay.video("$base/hls/seg0.png", headers, client)!!
        tvFetch(url).use {
            assertEquals("video/mp2t", it.header("Content-Type"))
            assertEquals("Just the MPEG-TS, the picture's header gone", site.ts.toList(), it.body.bytes().toList())
        }
    }

    @Test
    fun `a site turning the TV away is noted, for saying why`() {
        CastRelay.resetStats()
        val url = CastRelay.video("$base/ep1.mp4", Headers.headersOf(), client)!!
        assertEquals(403, tvFetch(url).code)
        assertEquals(1, CastRelay.served.get())
        assertEquals("HTTP 403", CastRelay.lastFailure)
    }

    @Test
    fun `a playlist served as anything at all is still rewritten - and its segments reach the TV`() {
        val url = CastRelay.video("$base/hls/stream", headers, client)!!
        val playlist = tvFetch(url).use {
            assertEquals("application/x-mpegURL", it.header("Content-Type"))
            it.body.string()
        }
        println(playlist)
        val segment = playlist.lines().last { it.isNotBlank() && !it.startsWith("#") }
        assertTrue("The segment through the relay", segment.startsWith(url.substringBefore("/v/")))
        tvFetch(segment).use {
            assertEquals(200, it.code)
            assertEquals(site.ts.toList(), it.body.bytes().toList())
        }
    }

    @Test
    fun `a segment the TV asks for by its bare name is found against the playlist`() {
        val url = CastRelay.video("$base/hls/stream", headers, client)!!
        tvFetch(url).close()
        // What the TV did when the playlist came through untouched: the segment's name in place of
        // the playlist's, in the relay's path.
        val stray = url.substringBeforeLast('/') + "/seg0.png"
        tvFetch(stray).use {
            assertEquals(200, it.code)
            assertEquals(site.ts.toList(), it.body.bytes().toList())
        }
    }

    private companion object {
        val PNG_HEADER = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(60) { 1 }
    }
}
