package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.ui.player.cast.CastAmbience
import eu.kanade.tachiyomi.ui.player.cast.GlassIconButton
import eu.kanade.tachiyomi.ui.player.cast.GlassPill
import eu.kanade.tachiyomi.ui.player.cast.glass
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/** What tabletop mode's controls show. */
data class TabletopState(
    val animeTitle: String,
    val mediaTitle: String,
    val cover: Any? = null,
    val positionMs: Long = 0,
    val paused: Boolean = true,
    val loading: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val skipSeconds: Int = 10,
    val speed: Float = 1f,
    val locked: Boolean = false,
    /** Online, there are qualities to choose from. */
    val online: Boolean = true,
    val pipAvailable: Boolean = false,
    /** Skip intro, or the user's own button - its words. */
    val primaryText: String? = null,
    /** Frosted glass lit in the series' colors; off, plain black. */
    val frosted: Boolean = true,
    /** A controller's about: its button, for what its buttons do. */
    val controller: Boolean = false,
)

/** What tabletop mode's controls do. Full screen is shown only when there's [onFullScreen]. */
class TabletopActions(
    val onBack: () -> Unit = {},
    val onTitleClick: () -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipAhead: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onUnlock: () -> Unit = {},
    val onSubtitles: () -> Unit = {},
    val onSubtitleSettings: () -> Unit = {},
    val onAudio: () -> Unit = {},
    val onAudioDelay: () -> Unit = {},
    val onQuality: () -> Unit = {},
    val onSpeed: () -> Unit = {},
    val onAspect: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onMoreLong: () -> Unit = {},
    val onPip: () -> Unit = {},
    val onPrimary: () -> Unit = {},
    val onFullScreen: (() -> Unit)? = null,
    /** The lights: frosted glass in the series' colors, or dark. */
    val onLightSwitch: (() -> Unit)? = null,
    val onControllerBindings: () -> Unit = {},
)

/**
 * The bottom half of the player in tabletop mode - half folded like a laptop, or turned on with the
 * player's button: the video's on the top half, and everything to work it is down here, where a
 * thumb rests. Built from the casting remote's glass: what's playing across the top, the seek bar,
 * and along the bottom the tracks, the transport - play and pause the big one in the middle - and
 * speed, shape and more. It stays up the whole time: nothing here is over the video.
 *
 * [seekbar] is the player's own. With a controller getting around the buttons, the d-pad moves among
 * them - the focused one ringed in white - starting at play/pause ([playFocus]), and passes over the
 * seek bar: left and right there would drag it rather than move on. A controller seeks with the
 * skip buttons, or its own, not getting around.
 */
@Composable
fun TabletopControls(
    state: TabletopState,
    actions: TabletopActions,
    seekbar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    playFocus: FocusRequester? = null,
) {
    Box(
        modifier = modifier
            // Nothing of the controls - the lights least of all - over the video above them.
            .clipToBounds()
            .background(if (state.frosted) Color(0xFF070B10) else Color.Black)
            .testTag("tabletop_controls"),
    ) {
        if (state.frosted) {
            // Lit as the casting remote is: the series' colors, glowing behind frosted glass.
            CastAmbience(
                cover = state.cover,
                playing = !state.paused,
                loading = state.loading,
                positionMs = state.positionMs,
            )
        }
        if (state.locked) {
            // Locked, as over the video: just the way to unlock.
            GlassIconButton(
                icon = Icons.Filled.Lock,
                description = stringResource(AYMR.strings.tabletop_unlock),
                onClick = actions.onUnlock,
                size = 56.dp,
                modifier = Modifier.align(Alignment.Center).testTag("tabletop_unlock"),
            )
            return@Box
        }
        BoxWithConstraints(Modifier.matchParentSize()) {
            // Narrow - held upright, or on the outer screen - the bottom row's split in two, so all fit.
            val narrow = maxWidth < 600.dp
            val short = maxHeight < 280.dp
            Column(
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // Wide, the strips either side of the transport have only what's left of the row - the
                // controller's button goes up top, where there's room, rather than squeezed in there.
                NowPlayingRow(state, actions, compactCover = short, controllerKey = !narrow)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        // Touch only: the d-pad passes over it.
                        .focusProperties { onEnter = { cancelFocusChange() } }
                        .focusGroup()
                        .testTag("tabletop_seekbar"),
                ) { seekbar() }
                if (narrow) {
                    Transport(state, actions, big = !short, playFocus = playFocus)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        TrackKeys(state, actions)
                        Spacer(Modifier.weight(1f))
                        ViewKeys(state, actions, controllerKey = true)
                    }
                } else {
                    TransportRow(
                        left = { TrackKeys(state, actions) },
                        center = { Transport(state, actions, big = !short, playFocus = playFocus) },
                        right = { ViewKeys(state, actions, controllerKey = false) },
                    )
                }
            }
        }
    }
}

/**
 * The tracks [left], the transport [center] and the view keys [right], each at its own size, never
 * squeezed: in one row, the transport in the middle, where they all fit so; where they don't, the
 * transport above, and the strips below it at either end.
 */
@Composable
private fun TransportRow(
    left: @Composable () -> Unit,
    center: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(left, center, right),
        modifier = Modifier.fillMaxWidth().testTag("tabletop_transport_row"),
    ) { (l, c, r), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val lp = l.first().measure(loose)
        val cp = c.first().measure(loose)
        val rp = r.first().measure(loose)
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val side = maxOf(lp.width, rp.width)
        if (side * 2 + cp.width + gap * 2 <= width) {
            val height = maxOf(lp.height, cp.height, rp.height)
            layout(width, height) {
                lp.place(0, (height - lp.height) / 2)
                cp.place((width - cp.width) / 2, (height - cp.height) / 2)
                rp.place(width - rp.width, (height - rp.height) / 2)
            }
        } else {
            val rowGap = 12.dp.roundToPx()
            val strips = maxOf(lp.height, rp.height)
            val height = cp.height + rowGap + strips
            layout(width, height) {
                cp.place((width - cp.width) / 2, 0)
                val top = cp.height + rowGap
                lp.place(0, top + (strips - lp.height) / 2)
                rp.place(width - rp.width, top + (strips - rp.height) / 2)
            }
        }
    }
}

/** Back to the library; the cover, series and episode (to the episode list); skip intro; and the window. */
@Composable
private fun NowPlayingRow(
    state: TabletopState,
    actions: TabletopActions,
    compactCover: Boolean,
    controllerKey: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            description = stringResource(AYMR.strings.tabletop_browse_library),
            onClick = actions.onBack,
            size = 44.dp,
            modifier = Modifier.testTag("tabletop_library"),
        )
        Spacer(Modifier.width(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .ringedClickable(RoundedCornerShape(12.dp), actions.onTitleClick)
                // Room inside, so a controller's ring round it clears the words.
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("tabletop_title"),
        ) {
            state.cover?.let { cover ->
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = if (compactCover) 32.dp else 40.dp, height = if (compactCover) 46.dp else 57.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    state.animeTitle,
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.mediaTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        state.primaryText?.let { text ->
            GlassPill(
                text = text,
                onClick = actions.onPrimary,
                modifier = Modifier.padding(start = 8.dp).testTag("tabletop_primary"),
            )
        }
        actions.onLightSwitch?.let { onLightSwitch ->
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = if (state.frosted) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                description = stringResource(
                    if (state.frosted) AYMR.strings.tabletop_lights_off else AYMR.strings.tabletop_lights_on,
                ),
                onClick = onLightSwitch,
                size = 44.dp,
                modifier = Modifier.testTag("tabletop_lights"),
            )
        }
        if (controllerKey && state.controller) {
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Filled.SportsEsports,
                description = stringResource(AYMR.strings.tabletop_controller),
                onClick = actions.onControllerBindings,
                size = 44.dp,
                modifier = Modifier.testTag("tabletop_controller"),
            )
        }
        if (state.pipAvailable) {
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Filled.PictureInPictureAlt,
                description = stringResource(AYMR.strings.tabletop_pip),
                onClick = actions.onPip,
                size = 44.dp,
                modifier = Modifier.testTag("tabletop_pip"),
            )
        }
        actions.onFullScreen?.let { onFullScreen ->
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Filled.Fullscreen,
                description = stringResource(AYMR.strings.tabletop_full_screen),
                onClick = onFullScreen,
                size = 44.dp,
                modifier = Modifier.testTag("tabletop_full_screen"),
            )
        }
    }
}

/** Previous episode, back, play/pause, ahead, next episode - play/pause the big one in the middle. */
@Composable
private fun Transport(state: TabletopState, actions: TabletopActions, big: Boolean, playFocus: FocusRequester?) {
    val key = if (big) 52.dp else 44.dp
    val play = if (big) 72.dp else 60.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 12.dp),
    ) {
        GlassIconButton(
            icon = Icons.Filled.SkipPrevious,
            description = stringResource(AYMR.strings.action_previous_episode),
            onClick = actions.onPrevious,
            size = key,
            plain = true,
            enabled = state.hasPrevious,
            modifier = Modifier.testTag("tabletop_previous"),
        )
        GlassIconButton(
            icon = skipBackIcon(state.skipSeconds),
            description = stringResource(AYMR.strings.tabletop_skip_back),
            onClick = actions.onSkipBack,
            size = key,
            plain = true,
            modifier = Modifier.testTag("tabletop_skip_back"),
        )
        Box(Modifier.size(play), contentAlignment = Alignment.Center) {
            if (state.loading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(play).glass(CircleShape, strength = 2.2f),
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(play * 0.45f),
                    )
                }
            } else {
                GlassIconButton(
                    icon = if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    description = stringResource(
                        if (state.paused) AYMR.strings.action_play else MR.strings.action_pause,
                    ),
                    onClick = actions.onPlayPause,
                    size = play,
                    strength = 2.2f,
                    modifier = Modifier
                        .then(if (playFocus != null) Modifier.focusRequester(playFocus) else Modifier)
                        .testTag("tabletop_play_pause"),
                )
            }
        }
        GlassIconButton(
            icon = skipAheadIcon(state.skipSeconds),
            description = stringResource(AYMR.strings.tabletop_skip_ahead),
            onClick = actions.onSkipAhead,
            size = key,
            plain = true,
            modifier = Modifier.testTag("tabletop_skip_ahead"),
        )
        GlassIconButton(
            icon = Icons.Filled.SkipNext,
            description = stringResource(AYMR.strings.action_next_episode),
            onClick = actions.onNext,
            size = key,
            plain = true,
            enabled = state.hasNext,
            modifier = Modifier.testTag("tabletop_next"),
        )
    }
}

/** Subtitles, audio and quality, on a strip of glass. Held, subtitles and audio open their settings. */
@Composable
private fun TrackKeys(state: TabletopState, actions: TabletopActions) {
    KeyStrip {
        StripKey(
            Icons.Filled.ClosedCaption,
            stringResource(AYMR.strings.cast_subtitles),
            actions.onSubtitles,
            onLongClick = actions.onSubtitleSettings,
            tag = "tabletop_subtitles",
        )
        StripKey(
            Icons.Filled.Audiotrack,
            stringResource(AYMR.strings.cast_audio),
            actions.onAudio,
            onLongClick = actions.onAudioDelay,
            tag = "tabletop_audio",
        )
        if (state.online) {
            StripKey(
                Icons.Filled.HighQuality,
                stringResource(AYMR.strings.cast_key_quality),
                actions.onQuality,
                tag = "tabletop_quality",
            )
        }
    }
}

/** Speed, the video's shape, and more, on a strip of glass. */
@Composable
private fun ViewKeys(state: TabletopState, actions: TabletopActions, controllerKey: Boolean) {
    KeyStrip {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(44.dp)
                .ringedClickable(RoundedCornerShape(22.dp), actions.onSpeed)
                .padding(horizontal = 10.dp)
                .testTag("tabletop_speed"),
        ) {
            Text(
                stringResource(AYMR.strings.player_speed, state.speed),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
        StripKey(
            Icons.Filled.AspectRatio,
            stringResource(AYMR.strings.tabletop_aspect),
            actions.onAspect,
            tag = "tabletop_aspect",
        )
        StripKey(
            Icons.Filled.MoreVert,
            stringResource(AYMR.strings.tabletop_more),
            actions.onMore,
            onLongClick = actions.onMoreLong,
            tag = "tabletop_more",
        )
        if (controllerKey && state.controller) {
            StripKey(
                Icons.Filled.SportsEsports,
                stringResource(AYMR.strings.tabletop_controller),
                actions.onControllerBindings,
                tag = "tabletop_controller",
            )
        }
    }
}

/**
 * Pressed like any of the glass buttons, and ringed in white as they are while a controller's on it.
 */
@Composable
private fun Modifier.ringedClickable(shape: Shape, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    return this
        .clip(shape)
        .border(if (focused) 3.dp else 0.dp, if (focused) Color.White else Color.Transparent, shape)
        .clickable(
            interactionSource = interaction,
            indication = ripple(color = Color.White),
            role = Role.Button,
            onClick = onClick,
        )
}

@Composable
private fun KeyStrip(content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .glass(RoundedCornerShape(26.dp))
            .padding(4.dp),
    ) {
        content()
    }
}

@Composable
private fun StripKey(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tag: String,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 44.dp,
) {
    GlassIconButton(
        icon = icon,
        description = description,
        onClick = onClick,
        onLongClick = onLongClick,
        size = size,
        plain = true,
        modifier = Modifier.testTag(tag),
    )
}

/**
 * Tabletop mode's look while the player's open: frosted or dark as Settings has it ([byDefault]) until
 * the light switch is flipped - which changes only this viewing, not Settings. The next time the
 * player's opened, it's as Settings has it again.
 */
class SplitLights internal constructor(
    private val byDefault: () -> Boolean,
    private val switched: MutableState<Boolean?>,
) {
    val frosted: Boolean get() = switched.value ?: byDefault()

    fun flip() {
        switched.value = !frosted
    }
}

@Composable
fun rememberSplitLights(byDefault: Boolean): SplitLights {
    val switched = rememberSaveable { mutableStateOf<Boolean?>(null) }
    val default by rememberUpdatedState(byDefault)
    return remember(switched) { SplitLights({ default }, switched) }
}

/** The skip-back icon with the skip length on it, where there's one for it. */
internal fun skipBackIcon(seconds: Int): ImageVector = when (seconds) {
    5 -> Icons.Filled.Replay5
    10 -> Icons.Filled.Replay10
    30 -> Icons.Filled.Replay30
    else -> Icons.Filled.FastRewind
}

/** The skip-ahead icon with the skip length on it, where there's one for it. */
internal fun skipAheadIcon(seconds: Int): ImageVector = when (seconds) {
    5 -> Icons.Filled.Forward5
    10 -> Icons.Filled.Forward10
    30 -> Icons.Filled.Forward30
    else -> Icons.Filled.FastForward
}
