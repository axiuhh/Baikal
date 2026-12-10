package eu.kanade.tachiyomi.ui.player.cast

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.cos
import kotlin.math.sin

/*
 * While casting: the phone as the TV's remote. Frosted glass over lights that take their colors from
 * the series' cover and follow what the TV's doing - bright and drifting while it plays, dim and
 * slow when paused, breathing while it loads. What's on and the seek bar on one side; on the other
 * the remote itself: the volume rocker, a ring of play, pause and skip, the episode rocker, and the
 * keys for subtitles, quality and the rest. Side by side when the phone's on its side, one
 * over the other upright - all of it in reach either way.
 */

/**
 * The remote, over the paused video: [state] is what the TV's doing; [onStop] stops casting;
 * [extras] has what else the player offers - other qualities, the episodes either side, a way out to
 * the episode list.
 */
@Composable
fun CastingScreen(state: CastState.Casting, onStop: () -> Unit, extras: CastExtras = CastExtras()) {
    var picking by remember { mutableStateOf<CastPick?>(null) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B10))
            // Nothing through to the video under it - taken here without making the screen one big
            // button (each of the remote's own is its own, for TalkBack).
            .pointerInput(Unit) { detectTapGestures {} }
            .testTag("casting_screen"),
    ) {
        CastAmbience(cover = extras.cover, playing = state.playing, loading = state.loading, state.positionMs)
        val sideways = maxWidth > maxHeight
        val short = maxHeight < 640.dp
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            RemoteTopBar(state, onStop, extras)
            if (sideways) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                    ) {
                        NowPlaying(state, extras, compact = true)
                        SeekBar(state)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                    ) {
                        RemoteBody(state, extras, onPick = { picking = it }, compact = true)
                    }
                }
            } else {
                // Upright: what's on at the top, the remote down at the bottom - in reach of a thumb,
                // as a remote's held. Scrolls only where the screen's too short for both.
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val room = maxHeight
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = room)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            NowPlaying(state, extras, compact = false)
                            SeekBar(state)
                        }
                        Spacer(Modifier.height(16.dp))
                        RemoteBody(state, extras, onPick = { picking = it }, compact = short)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    when (picking) {
        CastPick.SUBTITLES -> CastPicker(
            title = stringResource(AYMR.strings.cast_subtitles),
            options = listOf(stringResource(MR.strings.off) to state.subtitles.none { it.id in state.activeTracks }) +
                state.subtitles.map { it.name to (it.id in state.activeTracks) },
            onPick = { index ->
                PlayerCast.selectTrack(
                    com.google.android.gms.cast.MediaTrack.TYPE_TEXT,
                    state.subtitles.getOrNull(index - 1)?.id,
                )
            },
            onDismiss = { picking = null },
        )
        CastPick.AUDIO -> CastPicker(
            title = stringResource(AYMR.strings.cast_audio),
            options = state.audio.map { it.name to (it.id in state.activeTracks) },
            onPick = { index ->
                PlayerCast.selectTrack(com.google.android.gms.cast.MediaTrack.TYPE_AUDIO, state.audio[index].id)
            },
            onDismiss = { picking = null },
        )
        CastPick.QUALITY -> CastPicker(
            title = stringResource(AYMR.strings.cast_quality),
            options = extras.qualities.map { it.label to it.selected },
            onPick = { index -> extras.onQuality(extras.qualities[index]) },
            onDismiss = { picking = null },
        )
        CastPick.STYLE -> CastSubtitleStyleDialog(
            style = state.subtitleStyle,
            onChange = extras.onSubtitleStyle,
            onDismiss = { picking = null },
        )
        null -> {}
    }
}

/** Back to the episodes; which TV; turning with the phone or not; and stopping. */
@Composable
private fun RemoteTopBar(state: CastState.Casting, onStop: () -> Unit, extras: CastExtras) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        extras.onBack?.let { onBack ->
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = stringResource(AYMR.strings.cast_back_to_episodes),
                onClick = onBack,
                size = 44.dp,
                modifier = Modifier.testTag("cast_back"),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
        ) {
            Icon(Icons.Filled.Cast, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(AYMR.strings.cast_playing_on, state.device),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        extras.onPortraitLock?.let { onLock ->
            GlassIconButton(
                icon = if (extras.portraitLocked) Icons.Filled.ScreenLockPortrait else Icons.Filled.ScreenRotation,
                description = stringResource(
                    if (extras.portraitLocked) AYMR.strings.cast_unlock_rotation else AYMR.strings.cast_lock_portrait,
                ),
                onClick = { onLock(!extras.portraitLocked) },
                size = 44.dp,
                modifier = Modifier.testTag("cast_portrait_lock"),
            )
        }
        GlassPill(
            text = stringResource(AYMR.strings.cast_stop),
            onClick = onStop,
            tint = Color(0xFFFF8A80),
        )
    }
}

/** The cover, the series and the episode - and why the TV isn't playing it, if it isn't. */
@Composable
private fun NowPlaying(state: CastState.Casting, extras: CastExtras, compact: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        extras.cover?.let { cover ->
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = if (compact) 56.dp else 72.dp, height = if (compact) 80.dp else 102.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            extras.seriesTitle?.let {
                Text(
                    it,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            state.title?.let {
                Text(
                    it,
                    color = Color.White,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    // Not playing on the TV: why, as far as it can be told, and another go.
    state.error?.let { error ->
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .glass(RoundedCornerShape(16.dp), tint = Color(0xFFFFB300))
                .padding(12.dp),
        ) {
            Text(
                text = error,
                color = Color(0xFFFFE0A0),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("cast_error"),
            )
            GlassPill(text = stringResource(AYMR.strings.cast_retry), onClick = PlayerCast::retry)
        }
    }
}

/** How far in, to drag to anywhere. */
@Composable
private fun SeekBar(state: CastState.Casting) {
    var seeking by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(1)
    Column {
        Slider(
            value = seeking ?: (state.positionMs.toFloat() / duration).coerceIn(0f, 1f),
            onValueChange = { seeking = it },
            onValueChangeFinished = {
                seeking?.let { PlayerCast.seekTo((it * duration).toLong()) }
                seeking = null
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
            // By touch only. With a controller on the buttons, it took the d-pad - up and down moved
            // it rather than past it - and nothing above it could be reached: the back button. A
            // controller seeks with left and right, playing the TV.
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                castTime(seeking?.let { (it * duration).toLong() } ?: state.positionMs),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                castTime(state.durationMs),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/**
 * The remote itself, a pane of frosted glass: the volume rocker, the ring - play and pause in the
 * middle, back and on ten seconds either side, subtitles above and their style below - and the episode
 * rocker; then the keys for quality, the subtitles' style and the audio track.
 */
@Composable
private fun RemoteBody(
    state: CastState.Casting,
    extras: CastExtras,
    onPick: (CastPick) -> Unit,
    compact: Boolean,
) {
    val ring = if (compact) 168.dp else 208.dp
    val play = remember { FocusRequester() }
    // A controller's taken onto the buttons: it starts on play and pause. Back to the TV, and no
    // button's left looking chosen.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(extras.navigating) {
        if (extras.navigating) runCatching { play.requestFocus() } else focusManager.clearFocus()
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
        modifier = Modifier
            .widthIn(max = 420.dp)
            .glass(RoundedCornerShape(36.dp))
            .padding(horizontal = 14.dp, vertical = if (compact) 14.dp else 20.dp)
            .testTag("cast_remote"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Rocker(
                label = stringResource(AYMR.strings.cast_rocker_volume),
                upIcon = Icons.Filled.Add,
                upDescription = stringResource(AYMR.strings.cast_volume_up),
                onUp = { PlayerCast.changeVolume(up = true) },
                downIcon = Icons.Filled.Remove,
                downDescription = stringResource(AYMR.strings.cast_volume_down),
                onDown = { PlayerCast.changeVolume(up = false) },
                height = ring,
            )
            Ring(state, size = ring, playFocus = play, onPick = onPick)
            Rocker(
                label = stringResource(AYMR.strings.cast_rocker_episode),
                upIcon = Icons.Filled.KeyboardArrowUp,
                upDescription = stringResource(AYMR.strings.cast_next),
                onUp = extras.onNext,
                upEnabled = extras.hasNext,
                downIcon = Icons.Filled.KeyboardArrowDown,
                downDescription = stringResource(AYMR.strings.cast_previous),
                onDown = extras.onPrevious,
                downEnabled = extras.hasPrevious,
                height = ring,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)) {
            if (extras.qualities.isNotEmpty()) {
                RemoteKey(Icons.Filled.HighQuality, stringResource(AYMR.strings.cast_key_quality)) {
                    onPick(CastPick.QUALITY)
                }
            }
            if (state.audio.size > 1) {
                RemoteKey(Icons.Filled.Audiotrack, stringResource(AYMR.strings.cast_audio)) {
                    onPick(CastPick.AUDIO)
                }
            }
        }
        // With a controller: what its buttons are doing now, and how to switch.
        if (extras.controllerConnected) {
            Text(
                text = stringResource(
                    if (extras.navigating) AYMR.strings.cast_controller_buttons else AYMR.strings.cast_controller_tv,
                ),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("cast_controller_hint"),
            )
        }
    }
}

/**
 * The ring: play and pause in the middle; back and on ten seconds left and right; subtitles at the
 * top and their style at the bottom - where a TV remote has its arrows round OK.
 */
@Composable
private fun Ring(state: CastState.Casting, size: Dp, playFocus: FocusRequester, onPick: (CastPick) -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .glass(CircleShape, strength = 1.4f),
    ) {
        GlassIconButton(
            icon = Icons.Filled.ClosedCaption,
            description = stringResource(AYMR.strings.cast_subtitles),
            onClick = { onPick(CastPick.SUBTITLES) },
            size = size * 0.26f,
            plain = true,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = size * 0.04f),
        )
        GlassIconButton(
            icon = Icons.Filled.Replay10,
            description = stringResource(AYMR.strings.cast_back_10),
            onClick = { PlayerCast.seekBy(-10_000) },
            size = size * 0.26f,
            plain = true,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = size * 0.04f),
        )
        GlassIconButton(
            icon = Icons.Filled.Forward10,
            description = stringResource(AYMR.strings.cast_forward_10),
            onClick = { PlayerCast.seekBy(10_000) },
            size = size * 0.26f,
            plain = true,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = size * 0.04f),
        )
        GlassIconButton(
            icon = Icons.Filled.FormatSize,
            description = stringResource(AYMR.strings.cast_subtitle_style),
            onClick = { onPick(CastPick.STYLE) },
            size = size * 0.26f,
            plain = true,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = size * 0.04f),
        )
        Box(Modifier.align(Alignment.Center).size(size * 0.42f), contentAlignment = Alignment.Center) {
            if (state.loading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(size * 0.3f))
            } else {
                GlassIconButton(
                    icon = if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    description = stringResource(
                        if (state.playing) MR.strings.action_pause else MR.strings.action_resume,
                    ),
                    onClick = PlayerCast::playPause,
                    size = size * 0.42f,
                    strength = 2.2f,
                    modifier = Modifier.focusRequester(playFocus).testTag("cast_play"),
                )
            }
        }
    }
}

/** A rocker - the TV's volume, or the episodes - up at the top, down at the bottom. */
@Composable
private fun Rocker(
    label: String,
    upIcon: ImageVector,
    upDescription: String,
    onUp: () -> Unit,
    downIcon: ImageVector,
    downDescription: String,
    onDown: () -> Unit,
    height: Dp,
    upEnabled: Boolean = true,
    downEnabled: Boolean = true,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .height(height)
            .width(56.dp)
            .glass(RoundedCornerShape(28.dp))
            .padding(vertical = 4.dp),
    ) {
        GlassIconButton(upIcon, upDescription, onUp, size = 48.dp, plain = true, enabled = upEnabled)
        Text(
            label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        GlassIconButton(downIcon, downDescription, onDown, size = 48.dp, plain = true, enabled = downEnabled)
    }
}

/** One of the remote's labeled keys. */
@Composable
private fun RemoteKey(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        GlassIconButton(icon, label, onClick, size = 52.dp)
        Text(
            label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            // Said once, by the key.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** A round glass button, ringed in white while a controller's on it. */
@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    plain: Boolean = false,
    strength: Float = 1f,
    enabled: Boolean = true,
    describe: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    GlassButton(
        onClick = onClick,
        size = size,
        description = description.takeIf { describe },
        plain = plain,
        strength = strength,
        enabled = enabled,
        onLongClick = onLongClick,
        modifier = modifier,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassButton(
    onClick: () -> Unit,
    size: Dp,
    description: String?,
    modifier: Modifier = Modifier,
    plain: Boolean = false,
    strength: Float = 1f,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (plain) Modifier else Modifier.glass(CircleShape, strength = strength))
            .border(
                width = if (focused) 3.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = CircleShape,
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                enabled = enabled,
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    ) {
        content()
    }
}

/** A glass pill with words on it: stop casting, try again. */
@Composable
internal fun GlassPill(
    text: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .glass(RoundedCornerShape(20.dp), tint = tint)
            .border(
                if (focused) 3.dp else 0.dp,
                if (focused) Color.White else Color.Transparent,
                RoundedCornerShape(20.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
    ) {
        Text(text, color = tint, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/**
 * Frosted glass: a pale sheen down it - brighter at the top, where the light catches it - and a rim
 * of light round its edge. [tint] colors it; [strength] makes it more or less there.
 */
internal fun Modifier.glass(shape: Shape, tint: Color = Color.White, strength: Float = 1f): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                tint.copy(alpha = (0.16f * strength).coerceAtMost(1f)),
                tint.copy(alpha = (0.06f * strength).coerceAtMost(1f)),
            ),
        ),
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.38f * strength).coerceAtMost(1f)),
                Color.White.copy(alpha = (0.08f * strength).coerceAtMost(1f)),
            ),
        ),
        shape,
    )

/**
 * The lights behind the glass: the cover, blurred right out, and three glows in its colors drifting
 * about. They follow the TV: bright and on the move while it plays, dim and slow when it's paused,
 * breathing while it loads; each seek sends a pulse through them; a new episode's cover brings in
 * new colors.
 */
@Composable
internal fun CastAmbience(cover: Any?, playing: Boolean, loading: Boolean, positionMs: Long) {
    val context = LocalContext.current
    val colors by produceState(initialValue = DefaultAmbience, cover) {
        if (cover == null) return@produceState
        val request = ImageRequest.Builder(context)
            .data(cover)
            .size(Size(32, 48))
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@produceState
        value = runCatching {
            val bitmap = result.image.toBitmap()
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            ambientColors(pixels, bitmap.width, bitmap.height).map(::Color)
        }.getOrDefault(DefaultAmbience)
    }
    val first by animateColorAsState(colors[0], tween(1_500), label = "first")
    val second by animateColorAsState(colors[1], tween(1_500), label = "second")
    val third by animateColorAsState(colors[2], tween(1_500), label = "third")

    // Brighter while it plays; a seek - the position jumping - flashes them up for a moment.
    var lastPosition by remember { mutableStateOf(positionMs) }
    var pulse by remember { mutableStateOf(0) }
    LaunchedEffect(positionMs) {
        if (kotlin.math.abs(positionMs - lastPosition) > 3_000) pulse++
        lastPosition = positionMs
    }
    val intensity by animateFloatAsState(if (playing) 1f else 0.55f, tween(800), label = "intensity")
    val flash = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse == 0) return@LaunchedEffect
        flash.snapTo(0.5f)
        flash.animateTo(0f, tween(900))
    }
    val transition = rememberInfiniteTransition(label = "ambience")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(if (playing) 18_000 else 40_000, easing = LinearEasing)),
        label = "drift",
    )
    val breath by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_400), RepeatMode.Reverse),
        label = "breath",
    )
    val glow = (intensity * if (loading) breath else 1f) + flash.value

    // Kept within its own bounds: the glows reach well past them, and nothing beyond - the video, over
    // tabletop mode's controls - is to be lit.
    Box(Modifier.fillMaxSize().clipToBounds()) {
        // The cover itself, blurred to color and light - where blurring's to be had (Android 12+).
        if (cover != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.35f * glow.coerceAtMost(1f),
                modifier = Modifier
                    .fillMaxSize()
                    .blur(60.dp),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = maxOf(w, h) * 0.6f
            fun blob(color: Color, x: Float, y: Float) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(color.copy(alpha = (0.55f * glow).coerceAtMost(0.9f)), Color.Transparent),
                        center = Offset(x, y),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(x, y),
                )
            }
            blob(first, w * (0.2f + 0.15f * cos(drift)), h * (0.18f + 0.1f * sin(drift)))
            blob(second, w * (0.85f + 0.1f * sin(drift * 2)), h * (0.5f + 0.15f * cos(drift)))
            blob(third, w * (0.3f + 0.2f * sin(drift)), h * (0.9f + 0.08f * cos(drift * 2)))
            // The frost over it all.
            drawRect(Color.White.copy(alpha = 0.03f))
        }
    }
}

/** Icy blues, for a series without a cover to take colors from. */
private val DefaultAmbience = listOf(Color(0xFF2E6FB0), Color(0xFF5FC3E4), Color(0xFF283C86))

/**
 * Three colors to light the remote with, from a cover's [pixels] ([width] by [height], ARGB): its
 * top, middle and bottom, each averaged, then made vivid and bright enough to glow - a dull or dark
 * cover still gives light, in its own hues.
 */
internal fun ambientColors(pixels: IntArray, width: Int, height: Int): List<Int> {
    if (width <= 0 || height <= 0 || pixels.size < width * height) return DefaultAmbience.map { it.toArgb() }
    return (0 until 3).map { band ->
        val top = height * band / 3
        val bottom = (height * (band + 1) / 3).coerceAtLeast(top + 1)
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0L
        for (y in top until bottom.coerceAtMost(height)) {
            for (x in 0 until width) {
                val p = pixels[y * width + x]
                r += (p shr 16) and 0xFF
                g += (p shr 8) and 0xFF
                b += p and 0xFF
                n++
            }
        }
        if (n == 0L) return@map DefaultAmbience[band].toArgb()
        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL((r / n).toInt(), (g / n).toInt(), (b / n).toInt(), hsl)
        hsl[1] = (hsl[1] * 1.4f).coerceIn(0.35f, 0.9f)
        hsl[2] = hsl[2].coerceIn(0.42f, 0.62f)
        ColorUtils.HSLToColor(hsl)
    }
}
