package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Base64
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import tachiyomi.core.common.util.system.logcat
import java.io.InputStream
import java.net.Inet4Address
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/*
 * The cast relay: a small web server on the phone that the TV fetches the video through. A
 * Chromecast can only fetch a URL as it is - no Referer, cookies or other headers, which most
 * sources need - and its player wants CORS headers on what it's given. So the phone fetches each
 * request with the source's headers and client, and passes it on with them. Playlists are
 * rewritten to come through it too, subtitles turned into WebVTT, and downloads served from disk.
 * Only on the local network, and only for paths carrying this session's random token.
 */
object CastRelay {

    private var server: RelayServer? = null

    /** The address to serve on in place of the phone's own: for tests, which have no network. */
    @androidx.annotation.VisibleForTesting
    internal var hostForTests: String? = null

    /** Starts the relay, if it isn't running; false where there's no local network to serve on. */
    @Synchronized
    fun start(context: Context): Boolean {
        if (server != null) return true
        val host = hostForTests ?: lanAddress(context) ?: return false
        return runCatching {
            server = RelayServer(context.applicationContext, host).apply { start(NanoHTTPD.SOCKET_READ_TIMEOUT, true) }
            true
        }.onFailure { logcat(LogPriority.ERROR, it) { "Cast relay: couldn't start" } }.getOrDefault(false)
    }

    @Synchronized
    fun stop() {
        server?.stop()
        server = null
    }

    /** How many requests the TV's made since the last cast - none means it can't reach the phone. */
    val served = AtomicInteger()

    /** The last time the video site turned a request down, or failed, for telling the user. */
    @Volatile
    var lastFailure: String? = null

    /** Starting a new cast: counted afresh. */
    fun resetStats() {
        served.set(0)
        lastFailure = null
    }

    /** The URL the TV fetches [url] from: through the relay, with [headers], by [client]. */
    fun video(
        url: String,
        headers: Headers,
        client: OkHttpClient,
    ): String? = server?.let { it.url(Kind.MEDIA, it.origin(headers, client), url) }

    /** The URL the TV fetches the subtitles at [url] from, as WebVTT. */
    fun subtitles(
        url: String,
        headers: Headers,
        client: OkHttpClient,
    ): String? = server?.let { it.url(Kind.SUBTITLES, it.origin(headers, client), url) }

    /**
     * The phone's address on the local network for the TV to reach: Wi-Fi's or Ethernet's - not a
     * VPN's, which the active network can be, and which the TV couldn't reach.
     */
    private fun lanAddress(context: Context): String? {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return null

        @Suppress("DEPRECATION")
        val networks = connectivity.allNetworks.toList()
        val local = networks.filter { network ->
            connectivity.getNetworkCapabilities(network)?.let {
                it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            } == true
        } +
            listOfNotNull(connectivity.activeNetwork)
        return local.firstNotNullOfOrNull { network ->
            connectivity.getLinkProperties(network)?.linkAddresses
                ?.map { it.address }
                ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }
                ?.hostAddress
        }
    }

    internal enum class Kind(val path: String) { MEDIA("v"), SUBTITLES("s") }

    internal class Origin(val headers: Headers, val client: OkHttpClient) {
        /** The last playlist fetched for it: what a stray relative request is resolved against. */
        @Volatile
        var lastPlaylist: String? = null
    }

    private class RelayServer(private val context: Context, private val host: String) : NanoHTTPD(0) {
        private val token = ByteArray(18).also { SecureRandom().nextBytes(it) }.let(::encode)
        private val origins = ConcurrentHashMap<String, Origin>()

        fun origin(headers: Headers, client: OkHttpClient): String {
            val id = origins.entries.firstOrNull { it.value.headers == headers && it.value.client === client }?.key
            return id ?: "${origins.size + 1}".also { origins[it] = Origin(headers, client) }
        }

        fun url(kind: Kind, origin: String, url: String): String =
            "http://$host:$listeningPort/$token/${kind.path}/$origin/${encode(url.toByteArray())}" +
                if (kind == Kind.SUBTITLES) ".vtt" else ""

        override fun serve(session: IHTTPSession): Response {
            // Every request counts: none at all means the TV can't reach the phone.
            if (session.method != Method.OPTIONS) served.incrementAndGet()
            if (session.method ==
                Method.OPTIONS
            ) {
                return cors(newFixedLengthResponse(Response.Status.OK, "text/plain", ""))
            }
            val parts = session.uri.trim('/').split('/')
            if (parts.size < 4 || parts[0] != token) {
                return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "")
            }
            val kind = Kind.entries.firstOrNull { it.path == parts[1] }
            val origin = origins[parts[2]]
            if (kind == null || origin == null) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
            }
            val rest = parts.drop(3).joinToString("/")
            val url = relayed(rest.removeSuffix(".vtt"))
                // Not one of ours: a path the TV made up from a playlist that slipped through
                // unrewritten - a segment relative to it. Resolved against that playlist.
                ?: origin.lastPlaylist?.let { playlist ->
                    val query = session.queryParameterString?.let { "?$it" }.orEmpty()
                    runCatching { java.net.URI(playlist).resolve(rest + query).toString() }.getOrNull()
                }
                ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
            return cors(
                try {
                    when {
                        url.startsWith("content://") || url.startsWith("file://") || url.startsWith("/") ->
                            local(url, session.headers["range"])
                        kind == Kind.SUBTITLES -> subtitles(url, origin)
                        else -> remote(url, origin, session.headers["range"])
                    }
                } catch (e: Exception) {
                    lastFailure = e.message ?: e.javaClass.simpleName
                    logcat(LogPriority.WARN, e) { "Cast relay: couldn't pass on $url" }
                    newFixedLengthResponse(statusOf(502), "text/plain", "")
                },
            )
        }

        /** The URL [encoded] in one of the relay's own paths, or null where it isn't one. */
        private fun relayed(encoded: String): String? {
            if ('/' in encoded) return null
            val url = runCatching { String(decode(encoded), Charsets.UTF_8) }.getOrNull() ?: return null
            val known = listOf("http://", "https://", "content://", "file://", "/")
            return url.takeIf { decoded -> known.any { decoded.startsWith(it) } }
        }

        private fun request(url: String, origin: Origin, range: String?): okhttp3.Response {
            val request = Request.Builder().url(url).headers(origin.headers).apply {
                if (range != null) header("Range", range)
            }.build()
            return origin.client.newCall(request).execute()
        }

        private fun subtitles(url: String, origin: Origin): Response {
            val text = request(url, origin, null).use { it.body.string() }
            return newFixedLengthResponse(Response.Status.OK, "text/vtt; charset=utf-8", toWebVtt(text))
        }

        private fun remote(url: String, origin: Origin, range: String?): Response {
            val response = request(url, origin, range)
            val type = response.header("Content-Type")
            // A playlist - by its name or type, or, as sites serve them as anything at all, by what's
            // in it: every URL in it through the relay too, with the same headers.
            val isPlaylist = isHlsPlaylist(url, type) ||
                (
                    response.isSuccessful &&
                        range == null &&
                        looksLikeHlsPlaylist(
                            response.body.source().peek().let { peek ->
                                peek.request(64)
                                peek.readByteArray(minOf(64L, peek.buffer.size))
                            },
                        )
                    )
            if (isPlaylist) {
                val playlist = response.use { it.body.string() }
                val base = response.request.url.toString()
                origin.lastPlaylist = base
                val id = origins.entries.first { it.value === origin }.key
                val rewritten = rewriteHlsPlaylist(playlist, base) { url(Kind.MEDIA, id, it) }
                return newFixedLengthResponse(Response.Status.OK, "application/x-mpegURL", rewritten)
            }
            if (!response.isSuccessful) lastFailure = "HTTP ${response.code}"
            val body = response.body
            var length = body.contentLength()
            var servedType = type ?: "application/octet-stream"
            // A whole segment: what it really is - and past any picture it's disguised behind.
            if (range == null && response.isSuccessful) {
                val head = body.source().peek().let { peek ->
                    peek.request(4096)
                    peek.readByteArray(minOf(4096L, peek.buffer.size))
                }
                when (segmentKind(head)) {
                    SegmentKind.TS -> {
                        val skip = tsStart(head) ?: 0
                        if (skip > 0) {
                            body.source().skip(skip.toLong())
                            if (length >= 0) length -= skip
                        }
                        servedType = "video/mp2t"
                    }
                    SegmentKind.FMP4 -> if (!servedType.startsWith("video/") &&
                        !servedType.startsWith("audio/")
                    ) {
                        servedType = "video/mp4"
                    }
                    SegmentKind.UNKNOWN -> {}
                }
            }
            val status = statusOf(response.code)
            val passed = if (length >= 0) {
                newFixedLengthResponse(status, servedType, body.byteStream(), length)
            } else {
                newChunkedResponse(status, servedType, body.byteStream())
            }
            listOf("Content-Range", "Accept-Ranges").forEach { name ->
                response.header(name)?.let { passed.addHeader(name, it) }
            }
            return passed
        }

        /** A downloaded episode, from the device - by range, so the TV can seek. */
        private fun local(url: String, range: String?): Response {
            val uri = if (url.startsWith("/")) Uri.fromFile(java.io.File(url)) else Uri.parse(url)
            val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            val type = context.contentResolver.getType(uri) ?: castContentType(url, null)
            val bytes = Regex("""bytes=(\d*)-(\d*)""").find(range.orEmpty())
            if (bytes == null || size < 0) {
                val input = context.contentResolver.openInputStream(uri) ?: return notFound()
                return newFixedLengthResponse(Response.Status.OK, type, input, size).apply {
                    addHeader("Accept-Ranges", "bytes")
                }
            }
            val start = bytes.groupValues[1].toLongOrNull() ?: 0L
            val end = (bytes.groupValues[2].toLongOrNull() ?: (size - 1)).coerceAtMost(size - 1)
            val input: InputStream = context.contentResolver.openInputStream(uri) ?: return notFound()
            input.skipFully(start)
            return newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, type, input, end - start + 1).apply {
                addHeader("Accept-Ranges", "bytes")
                addHeader("Content-Range", "bytes $start-$end/$size")
            }
        }

        private fun notFound() = newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")

        private fun cors(response: Response): Response = response.apply {
            addHeader("Access-Control-Allow-Origin", "*")
            addHeader("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
            addHeader("Access-Control-Allow-Headers", "Range, Content-Type")
            addHeader("Access-Control-Expose-Headers", "Content-Range, Content-Length, Accept-Ranges")
        }

        private fun statusOf(code: Int): Response.IStatus = Response.Status.lookup(code) ?: object : Response.IStatus {
            override fun getDescription() = "$code"
            override fun getRequestStatus() = code
        }
    }

    private fun InputStream.skipFully(count: Long) {
        var left = count
        while (left > 0) {
            val skipped = skip(left)
            if (skipped <= 0) {
                if (read() < 0) return
                left--
            } else {
                left -= skipped
            }
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(
        bytes,
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )

    private fun decode(text: String): ByteArray = Base64.decode(
        text,
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )
}
