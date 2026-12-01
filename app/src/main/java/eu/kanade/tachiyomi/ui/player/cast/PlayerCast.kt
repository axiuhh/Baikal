package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.google.android.gms.cast.HlsSegmentFormat
import com.google.android.gms.cast.HlsVideoSegmentFormat
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.images.WebImage
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.database.models.anime.Episode
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import logcat.LogPriority
import okhttp3.Headers
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.i18n.aniyomi.AYMR
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** A subtitle or audio track on the TV. */
@Immutable
data class CastTrack(val id: Long, val name: String)

/** Where casting stands. */
@Immutable
sealed interface CastState {
    data object Off : CastState

    /** Playing on [device]: [title], [playing] or paused, [positionMs] of [durationMs]. */
    data class Casting(
        val device: String,
        val title: String?,
        val playing: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val loading: Boolean,
        /** Why the TV isn't playing it, where it couldn't. */
        val error: String? = null,
        /** The subtitles and audio the TV has for it, and which are on. */
        val subtitles: List<CastTrack> = emptyList(),
        val audio: List<CastTrack> = emptyList(),
        val activeTracks: Set<Long> = emptySet(),
        val subtitleStyle: CastSubtitleStyle = CastSubtitleStyle(),
    ) : CastState
}

/**
 * Casting the player's episode to a Chromecast, as YouTube does: pick the TV from the cast button,
 * and the episode carries on there from where it was, the phone the remote. Episodes picked while
 * casting go to the TV. Stop, and it carries on on the phone from where the TV got to.
 */
object PlayerCast {

    private val _state = MutableStateFlow<CastState>(CastState.Off)
    val state: StateFlow<CastState> = _state.asStateFlow()

    /** What to play when a session starts, and again on each new episode while casting. */
    data class Media(
        val video: Video,
        val anime: Anime?,
        val episode: Episode?,
        val source: AnimeSource?,
        val positionMs: Long,
        /** The subtitles on on the phone - their name, as the source gave it - or null for none. */
        val subtitles: String?,
    )

    /** Whether this device can cast: Google Play services, with Cast. */
    fun isAvailable(context: Context): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS &&
            context(context) != null

    @Suppress("DEPRECATION")
    fun context(context: Context): CastContext? = runCatching { CastContext.getSharedInstance(context) }.getOrNull()

    private var session: CastSession? = null
    private var currentMedia: (() -> Media?)? = null
    private var onStarted: (() -> Unit)? = null
    private var onEnded: ((positionMs: Long) -> Unit)? = null

    private val client: RemoteMediaClient? get() = session?.remoteMediaClient

    private val progress = RemoteMediaClient.ProgressListener { position, duration -> publish(position, duration) }

    private val callback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() = publish()
        override fun onMetadataUpdated() = publish()
        override fun onMediaError(error: MediaError) {
            logcat(LogPriority.WARN) { "Cast: the TV says ${error.toJson()}" }
            failed(error.detailedErrorCode, error.reason)
        }
    }

    /** Why the TV isn't playing, where it's stopped with an error; null while all's well. */
    private var error: String? = null

    /** The TV's stopped with an error: what's known of why, for the casting screen. */
    private fun failed(code: Int?, reason: String?) {
        val context = appContext ?: return
        error = castProblem(context, code, reason)
        publish()
    }

    /** The last episode sent, to send again. */
    private var lastMedia: Media? = null

    /** Tries the episode on the TV again. */
    fun retry() {
        lastMedia?.let(::cast)
    }

    private val sessions = object : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String) = started(session)
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = started(session)
        override fun onSessionEnding(session: CastSession) {
            lastPosition = session.remoteMediaClient?.approximateStreamPosition ?: lastPosition
        }
        override fun onSessionEnded(session: CastSession, error: Int) = ended()
        override fun onSessionStarting(session: CastSession) {}
        override fun onSessionStartFailed(session: CastSession, error: Int) = ended()
        override fun onSessionResuming(session: CastSession, sessionId: String) {}
        override fun onSessionResumeFailed(session: CastSession, error: Int) = ended()
        override fun onSessionSuspended(session: CastSession, reason: Int) {}
    }

    private var lastPosition = 0L
    private var appContext: Context? = null

    /** What's on the TV - the series and episode last cast - while casting; null otherwise. */
    data class NowCasting(val animeId: Long, val episodeId: Long)

    private val _nowCasting = MutableStateFlow<NowCasting?>(null)
    val nowCasting: StateFlow<NowCasting?> = _nowCasting.asStateFlow()

    /** Whether the TV's playing [episodeId] now - cast earlier, the player since closed and opened again. */
    fun isOnTv(episodeId: Long?): Boolean = episodeId != null && isCasting && _nowCasting.value?.episodeId == episodeId

    /** Following the Cast sessions - for good, once started: casting carries on with the player closed. */
    private var listening = false

    /**
     * Follows casting for the player: [media] is what's playing now; [onStarted] pauses it on the
     * phone as the TV takes over, [onEnded] carries on from where the TV got to.
     */
    fun attach(context: Context, media: () -> Media?, onStarted: () -> Unit, onEnded: (Long) -> Unit) {
        val cast = context(context) ?: return
        appContext = context.applicationContext
        subtitlePreferences?.castSubtitleStyle()?.get()?.let { subtitleStyle = CastSubtitleStyle.decode(it) }
        currentMedia = media
        this.onStarted = onStarted
        this.onEnded = onEnded
        if (!listening) {
            cast.sessionManager.addSessionManagerListener(sessions, CastSession::class.java)
            listening = true
        }
        cast.sessionManager.currentCastSession?.takeIf { it.isConnected }?.let { started(it) }
    }

    /**
     * The player's gone: nothing to pause or carry on with any more. Casting goes on - the TV keeps
     * playing while the rest of the app's looked around, and the remote's a tap away.
     */
    @Suppress("UNUSED_PARAMETER")
    fun detach(context: Context) {
        currentMedia = null
        onStarted = null
        onEnded = null
    }

    private fun started(session: CastSession) {
        val same = this.session === session
        this.session = session
        if (!same) {
            session.remoteMediaClient?.apply {
                registerCallback(callback)
                addProgressListener(progress, 500)
            }
            _state.value =
                CastState.Casting(session.castDevice?.friendlyName.orEmpty(), null, false, 0, 0, loading = true)
        } else {
            publish()
        }
        onStarted?.invoke()
        // Back to the remote for what the TV's already playing: left as it is, not started over.
        currentMedia?.invoke()?.takeUnless { isOnTv(it.episode?.id) }?.let { cast(it) }
    }

    private fun ended() {
        client?.apply {
            unregisterCallback(callback)
            removeProgressListener(progress)
        }
        val position = lastPosition
        session = null
        _nowCasting.value = null
        CastRelay.stop()
        if (_state.value is CastState.Casting) {
            _state.value = CastState.Off
            onEnded?.invoke(position)
        }
    }

    private fun publish(position: Long? = null, duration: Long? = null) {
        val client = client ?: return
        val status = client.mediaStatus
        val now = position ?: client.approximateStreamPosition
        lastPosition = now
        _state.value = CastState.Casting(
            device = session?.castDevice?.friendlyName.orEmpty(),
            title = client.mediaInfo?.metadata?.getString(MediaMetadata.KEY_TITLE),
            playing = status?.playerState == MediaStatus.PLAYER_STATE_PLAYING,
            positionMs = now,
            durationMs = duration ?: client.streamDuration,
            subtitles = client.mediaInfo?.mediaTracks.orEmpty()
                .filter { it.type == MediaTrack.TYPE_TEXT }
                .map { CastTrack(it.id, it.name ?: it.language ?: "${it.id}") },
            audio = client.mediaInfo?.mediaTracks.orEmpty()
                .filter { it.type == MediaTrack.TYPE_AUDIO }
                .map { CastTrack(it.id, it.name ?: it.language ?: "${it.id}") },
            activeTracks = status?.activeTrackIds?.toSet().orEmpty(),
            subtitleStyle = subtitleStyle,
            loading = error == null &&
                (
                    status == null ||
                        status.playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                        status.playerState == MediaStatus.PLAYER_STATE_LOADING
                    ),
            error = error,
        )
        // Stopped by an error the TV didn't explain otherwise.
        if (error == null &&
            status?.playerState == MediaStatus.PLAYER_STATE_IDLE &&
            status.idleReason == MediaStatus.IDLE_REASON_ERROR
        ) {
            failed(null, null)
        }
    }

    /** Whether the TV's playing now - so a new episode on the phone goes there instead. */
    val isCasting: Boolean get() = session?.isConnected == true

    private val scope = MainScope()

    /** Sends [media] to the TV, through the relay - with [keepTracks] on, if given, rather than the usual pick. */
    fun cast(media: Media, keepTracks: LongArray? = null) {
        val context = appContext ?: return
        val client = client ?: return
        lastMedia = media
        val animeId = media.anime?.id
        val episodeId = media.episode?.id
        _nowCasting.value = if (animeId != null && episodeId != null) NowCasting(animeId, episodeId) else null
        error = null
        CastRelay.resetStats()
        publish()
        scope.launch {
            val request = runCatching { loadRequest(context, media, keepTracks) }
                .onFailure {
                    logcat(LogPriority.ERROR, it) { "Cast: couldn't prepare the episode" }
                    CastRelay.lastFailure = it.message
                }
                .getOrNull()
            if (request == null) {
                failed(null, null)
                return@launch
            }
            client.load(request).setResultCallback { result ->
                if (result.status.isSuccess) {
                    // Again, now it's playing: some receivers take the style only once there's media.
                    client.setTextTrackStyle(subtitleStyle.toTextTrackStyle())
                } else {
                    logcat(LogPriority.WARN) { "Cast: the TV didn't take it: ${result.status}" }
                    failed(
                        result.mediaError?.detailedErrorCode,
                        result.mediaError?.reason ?: result.status.statusMessage,
                    )
                }
            }
        }
    }

    private suspend fun loadRequest(
        context: Context,
        media: Media,
        keepTracks: LongArray? = null,
    ): MediaLoadRequestData? = withIOContext {
        if (!CastRelay.start(context)) return@withIOContext null
        val httpSource = media.source as? AnimeHttpSource
        val headers = media.video.headers ?: httpSource?.headers ?: Headers.headersOf()
        val httpClient = httpSource?.client ?: Injekt.get<NetworkHelper>().client
        val url = CastRelay.video(media.video.videoUrl, headers, httpClient) ?: return@withIOContext null

        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_TV_SHOW).apply {
            media.anime?.title?.let { putString(MediaMetadata.KEY_SERIES_TITLE, it) }
            putString(MediaMetadata.KEY_TITLE, media.episode?.name ?: media.anime?.title.orEmpty())
            media.anime?.thumbnailUrl?.let { addImage(WebImage(Uri.parse(it))) }
        }
        val tracks = media.video.subtitleTracks.mapIndexedNotNull { index, track ->
            val subtitles = CastRelay.subtitles(track.url, headers, httpClient) ?: return@mapIndexedNotNull null
            MediaTrack.Builder(index + 1L, MediaTrack.TYPE_TEXT)
                .setContentId(subtitles)
                .setContentType("text/vtt")
                .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                .setName(track.lang)
                .setLanguage(track.lang)
                .build()
        }
        val contentType = castContentType(media.video.videoUrl, probeType(media.video.videoUrl, headers, httpClient))
        val info = MediaInfo.Builder(url)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(contentType)
            .setMetadata(metadata)
            .setMediaTracks(tracks)
            .setTextTrackStyle(subtitleStyle.toTextTrackStyle())
            .apply {
                // An HLS stream: told what its segments are, or the TV guesses MPEG-TS.
                if (contentType == "application/x-mpegURL") {
                    when (probeSegments(media.video.videoUrl, headers, httpClient)) {
                        SegmentKind.FMP4 -> {
                            setHlsSegmentFormat(HlsSegmentFormat.FMP4)
                            setHlsVideoSegmentFormat(HlsVideoSegmentFormat.FMP4)
                        }
                        else -> {
                            setHlsSegmentFormat(HlsSegmentFormat.TS)
                            setHlsVideoSegmentFormat(HlsVideoSegmentFormat.MPEG2_TS)
                        }
                    }
                }
            }
            .build()
        MediaLoadRequestData.Builder()
            .setMediaInfo(info)
            .setAutoplay(true)
            .setCurrentTime(media.positionMs)
            // The subtitles in the preferred language (Settings > Player > Subtitles), or else the
            // same as on the phone - not just the first the source lists.
            .apply {
                // Loaded again as it was: the same tracks as were on.
                if (keepTracks != null) {
                    setActiveTrackIds(keepTracks)
                    return@apply
                }
                castSubtitles(
                    media.subtitles,
                    media.video.subtitleTracks.map { it.lang },
                    preferred = subtitlePreferences?.preferredSubLanguages()?.get()
                        ?.split(",")?.firstOrNull { it.isNotBlank() }?.trim(),
                )?.let { setActiveTrackIds(longArrayOf(it + 1L)) }
            }
            .build()
    }

    /** What an HLS stream's segments are: down from its master playlist to its first segment. */
    private fun probeSegments(url: String, headers: Headers, client: okhttp3.OkHttpClient): SegmentKind = runCatching {
        fun fetch(at: String, range: String? = null): okhttp3.Response = client.newCall(
            okhttp3.Request.Builder().url(at).headers(headers).apply { range?.let { header("Range", it) } }.build(),
        ).execute()
        var playlistUrl = url
        var playlist = fetch(url).use {
            playlistUrl = it.request.url.toString()
            it.body.string()
        }
        hlsFirstVariant(playlist, playlistUrl)?.let { variant ->
            playlist = fetch(variant).use {
                playlistUrl = it.request.url.toString()
                it.body.string()
            }
        }
        if (hlsHasMap(playlist)) return@runCatching SegmentKind.FMP4
        val segment = hlsFirstSegment(playlist, playlistUrl) ?: return@runCatching SegmentKind.UNKNOWN
        val head = fetch(segment, "bytes=0-4095").use { response ->
            response.body.source().let { source ->
                source.request(4096)
                source.readByteArray(minOf(4096L, source.buffer.size))
            }
        }
        segmentKind(head)
    }.getOrDefault(SegmentKind.UNKNOWN)

    /** What the server says the video is - an HLS playlist with no .m3u8 on it, say. */
    private fun probeType(url: String, headers: Headers, client: okhttp3.OkHttpClient): String? {
        if (!url.startsWith("http")) return null
        return runCatching {
            val request = okhttp3.Request.Builder().url(url).headers(headers).header("Range", "bytes=0-1023").build()
            client.newCall(request).execute().use { response ->
                val type = response.header("Content-Type")
                val start = response.body.source().peek().readUtf8(
                    minOf(
                        7L,
                        response.body.contentLength().takeIf { it > 0 } ?: 7L,
                    ),
                )
                if (start.startsWith("#EXTM3U")) "application/x-mpegURL" else type
            }
        }.getOrNull()
    }

    /** Why casting failed, in words: from what the relay saw, and what the TV said. */
    internal fun castProblem(context: Context, code: Int?, reason: String?): String {
        val detail = listOfNotNull(code?.let { "error $it" }, reason?.takeIf { it.isNotBlank() }).joinToString(", ")
        val failure = CastRelay.lastFailure
        return when {
            CastRelay.served.get() == 0 -> context.stringResource(AYMR.strings.cast_error_unreachable)
            failure != null -> context.stringResource(AYMR.strings.cast_error_source, failure)
            detail.isNotEmpty() -> context.stringResource(AYMR.strings.cast_error_tv, detail)
            else -> context.stringResource(AYMR.strings.cast_error_unknown)
        }
    }

    // The phone as the remote.

    /** Turns on [track] for its kind - subtitles or audio - or, null, subtitles off. */
    fun selectTrack(kind: Int, track: Long?) {
        val client = client ?: return
        val tracks = client.mediaInfo?.mediaTracks.orEmpty()
        val ofKind = tracks.filter { it.type == kind }.map { it.id }.toSet()
        val keep = client.mediaStatus?.activeTrackIds?.filterNot { it in ofKind }.orEmpty()
        client.setActiveMediaTracks((keep + listOfNotNull(track)).toLongArray())
    }

    private val subtitlePreferences: SubtitlePreferences? by lazy {
        runCatching { Injekt.get<SubtitlePreferences>() }.getOrNull()
    }

    /** How subtitles look on the TV: as last set, kept for every episode cast after. */
    private var subtitleStyle: CastSubtitleStyle = CastSubtitleStyle()

    /** Subtitles on the TV in [style] from now on - on this episode, and the ones after. */
    fun setSubtitleStyle(style: CastSubtitleStyle) {
        subtitlePreferences?.castSubtitleStyle()?.set(style.encode())
        subtitleStyle = style
        client?.setTextTrackStyle(style.toTextTrackStyle())
        publish()
    }

    /** The TV's volume, up or down a step. */
    fun changeVolume(up: Boolean) {
        val session = session ?: return
        runCatching { session.volume = (session.volume + if (up) 0.05 else -0.05).coerceIn(0.0, 1.0) }
    }

    fun playPause() {
        val client = client ?: return
        if (client.isPlaying) client.pause() else client.play()
    }

    fun seekTo(positionMs: Long) {
        client?.seek(MediaSeekOptions.Builder().setPosition(positionMs.coerceAtLeast(0)).build())
    }

    fun seekBy(deltaMs: Long) {
        val client = client ?: return
        seekTo(client.approximateStreamPosition + deltaMs)
    }

    /** Stops casting: the episode carries on on the phone. */
    fun stop(context: Context) {
        context(context)?.sessionManager?.endCurrentSession(true)
    }
}

/** The setting for subtitles on the TV: the same as on the phone. */
const val CAST_SUBTITLES_AS_PHONE = ""

/** The setting for subtitles on the TV: none. */
const val CAST_SUBTITLES_OFF = "off"

/**
 * Which of a source's subtitle tracks - by their [names] - to turn on on the TV. With a language
 * [preferred] for the TV (a language code, like "en"), the first in it; with none in it, or none
 * preferred, the one on on the phone, [onPhone]: the same name, or failing that the same language at
 * the start of it. Null for none on, or none like it: better no subtitles than another language's.
 */
fun castSubtitles(onPhone: String?, names: List<String>, preferred: String? = null): Int? {
    when (preferred?.trim().orEmpty()) {
        CAST_SUBTITLES_OFF -> return null
        CAST_SUBTITLES_AS_PHONE -> {}
        else -> names.indexOfFirst { isLanguage(it, preferred!!.trim()) }.takeIf { it >= 0 }?.let { return it }
    }
    val wanted = onPhone?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    names.indexOfFirst { it.trim().equals(wanted, ignoreCase = true) }.takeIf { it >= 0 }?.let { return it }
    val language = wanted.lowercase().take(3)
    return names.indexOfFirst { it.trim().lowercase().startsWith(language) }.takeIf { it >= 0 }
}

/**
 * Whether a subtitle track's [name] - "English", "English [CC]", "eng", "en-US", "Español
 * (Latinoamérica)" - is in the language with the code [code].
 */
internal fun isLanguage(name: String, code: String): Boolean {
    val locale = java.util.Locale.forLanguageTag(code)
    val words = buildSet {
        add(locale.language)
        runCatching { locale.isO3Language }.getOrNull()?.let(::add)
        add(locale.getDisplayLanguage(java.util.Locale.ENGLISH))
        add(locale.getDisplayLanguage(locale))
    }.filter { it.isNotBlank() }.map { it.lowercase() }
    val lower = name.trim().lowercase()
    return words.any { word ->
        if (word.length <= 3) {
            // A code: a word of its own - "en", "en-US", "eng" - not the start of "Englisch" or "Tenor".
            Regex("""(^|[^\p{L}])${Regex.escape(word)}([^\p{L}]|$)""").containsMatchIn(lower)
        } else {
            lower.contains(word)
        }
    }
}
