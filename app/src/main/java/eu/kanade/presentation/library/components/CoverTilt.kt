package eu.kanade.presentation.library.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import eu.kanade.domain.ui.model.LocalBaikalEffects
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/*
 * 3D cover tilt, tracked by the library grid as a whole: the cover under the finger tilts towards
 * it, and as the finger slides across the grid the tilt passes from cover to cover. One animator per
 * grid drives the cover being touched and the one springing back; every other cover just reads that
 * it's flat - nothing per cover runs as the grid scrolls.
 */

/** The furthest a cover tilts, in degrees, with the finger at its edge. */
private const val MAX_TILT = 18f

/** How much the cover under the finger lifts towards it. */
private const val LIFT = 1.04f

/**
 * Held this long before sliding, a press tilts covers instead of scrolling: the slide is the
 * tilt's, card to card. Moving sooner is a scroll or a swipe, and left to them.
 */
private const val HOLD_TO_SLIDE_MS = 220L

private val tiltSpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

/** How far a cover tips as the seal's wave passes it, in degrees. */
private const val WAVE_TILT = 16f

/** How long the wave takes to cross the grid. */
private const val WAVE_MS = 1200

/** How spread out the wave is: each cover tips for 1 / (1 + this) of it. */
private const val WAVE_SPREAD = 1.5f

/** A wave across the library's covers - corner to corner, each tipping in turn - sent by the seal. */
object CoverWave {
    private val sent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    internal val waves = sent.asSharedFlow()

    fun send() {
        sent.tryEmit(Unit)
    }
}

private val GlintWhite = Color.White
private val GlintCyan = Color(0xFFBFEFFF)

/** One cover's tilt as it animates: which cover, and how far over it is. */
@Stable
internal class Tilt {
    var key: Any? by mutableStateOf(null)
    val rotationX = Animatable(0f)
    val rotationY = Animatable(0f)
    val lift = Animatable(1f)

    /** Where the finger is on the cover, from -1 to 1 each way - for the glint. */
    var finger by mutableStateOf(Offset.Zero)

    val strength: Float get() = max(abs(rotationX.value), abs(rotationY.value)) / MAX_TILT

    suspend fun snapFlat() {
        rotationX.snapTo(0f)
        rotationY.snapTo(0f)
        lift.snapTo(1f)
    }
}

/** Where the finger is on the grid, which cover it's over, and the tilt that follows - shared by the grid and its covers. */
@Stable
class CoverTiltState {
    /**
     * Each cover's layout, by the key it registered with: its bounds are worked out only while a
     * finger is down, not on every frame the grid scrolls. Not state: read on touch.
     */
    internal val covers = HashMap<Any, LayoutCoordinates>()

    /** Where a cover is now, in the root's coordinates, or null where it isn't laid out. */
    internal fun boundsOf(key: Any): Rect? = covers[key]?.takeIf { it.isAttached }?.boundsInRoot()

    /** The cover the finger is over, if any. */
    var activeKey: Any? by mutableStateOf(null)
        private set

    /** Where the finger is, in the root's coordinates. */
    var pointer: Offset by mutableStateOf(Offset.Unspecified)
        private set

    /** The cover tilting under the finger, and the one it left, springing back flat. */
    internal val current = Tilt()
    internal val settling = Tilt()

    /** How far across the grid the seal's wave is, 0 to 1; 0 when there's none. */
    internal val wave = Animatable(0f)

    /** Where each cover is along the wave's path, 0 at the top-left corner to 1 at the bottom-right. */
    private var wavePhases: Map<Any, Float> = emptyMap()

    /** How far over the wave has [key]'s cover, 0 to 1. */
    internal fun waveOf(key: Any): Float {
        val progress = wave.value
        if (progress <= 0f || progress >= 1f) return 0f
        val phase = wavePhases[key] ?: return 0f
        val local = (progress * (1f + WAVE_SPREAD) - phase * WAVE_SPREAD).coerceIn(0f, 1f)
        return sin(local * PI).toFloat()
    }

    /** Sends a wave across the covers showing: each tips over and back as it passes, top-left first. */
    internal suspend fun runWave() {
        val placed = covers.keys.mapNotNull { key -> boundsOf(key)?.let { key to it.left + it.top } }
        if (placed.isEmpty()) return
        val first = placed.minOf { it.second }
        val span = (placed.maxOf { it.second } - first).coerceAtLeast(1f)
        wavePhases = placed.associate { (key, along) -> key to (along - first) / span }
        wave.snapTo(0f)
        wave.animateTo(1f, tween(WAVE_MS, easing = LinearEasing))
        wave.snapTo(0f)
    }

    /** The tilt [key]'s cover shows: its own if it's one of the two moving, flat otherwise. */
    internal fun tiltOf(key: Any): Tilt? = when (key) {
        current.key -> current
        settling.key -> settling
        else -> null
    }

    internal fun moveTo(position: Offset) {
        pointer = position
        activeKey = covers.keys.firstOrNull { boundsOf(it)?.contains(position) == true }
    }

    internal fun release() {
        activeKey = null
    }

    /** Follows the finger from cover to cover for as long as the grid's there. */
    internal suspend fun animate() = coroutineScope {
        launch { CoverWave.waves.collect { launch { runWave() } } }
        snapshotFlow { activeKey to pointer }.collect { (key, pointer) ->
            if (key !== current.key) {
                // The finger has moved on: the cover it left springs back as the settling one.
                if (current.key != null) {
                    settling.key = current.key
                    settling.finger = current.finger
                    settling.rotationX.snapTo(current.rotationX.value)
                    settling.rotationY.snapTo(current.rotationY.value)
                    settling.lift.snapTo(current.lift.value)
                    launch { settling.rotationX.animateTo(0f, tiltSpring) }
                    launch { settling.rotationY.animateTo(0f, tiltSpring) }
                    launch { settling.lift.animateTo(1f, tiltSpring) }
                }
                current.key = key
                current.snapFlat()
            }
            val bounds = key?.let { boundsOf(it) }
            if (key == null || bounds == null || bounds.width <= 0f || bounds.height <= 0f) return@collect
            val x = ((pointer.x - bounds.left) / bounds.width).coerceIn(0f, 1f) * 2f - 1f
            val y = ((pointer.y - bounds.top) / bounds.height).coerceIn(0f, 1f) * 2f - 1f
            current.finger = Offset(x, y)
            // Pressing the right edge pushes it away: it turns about its vertical axis.
            launch { current.rotationY.animateTo(x * MAX_TILT, tiltSpring) }
            launch { current.rotationX.animateTo(-y * MAX_TILT, tiltSpring) }
            launch { current.lift.animateTo(LIFT, tiltSpring) }
        }
    }
}

/** The library grid's [CoverTiltState], where cover tilt is on. */
val LocalCoverTilt = staticCompositionLocalOf<CoverTiltState?> { null }

/**
 * Follows the finger across the grid this is set on, for [state]'s covers. It sees every touch first
 * (the initial pass) and takes none of them - except a slide after a hold, which it keeps for itself
 * so the grid doesn't scroll and nothing opens: the finger then drags the tilt from cover to cover.
 * A press held still is never taken, so long-press selection works as before.
 */
fun Modifier.coverTiltTracking(state: CoverTiltState): Modifier = composed {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val touchSlop = LocalViewConfiguration.current.touchSlop
    // The grid's one animator, for all its covers.
    LaunchedEffect(state) { state.animate() }

    this
        .onGloballyPositioned { coordinates = it }
        .pointerInput(state) {
            fun inRoot(position: Offset): Offset =
                coordinates?.takeIf { it.isAttached }?.localToRoot(position) ?: position

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                state.moveTo(inRoot(down.position))
                var sliding = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if (!sliding) {
                        val moved = (change.position - down.position).getDistance()
                        if (moved > touchSlop) {
                            // Moved before the hold was up: a scroll or a swipe. Not ours.
                            if (change.uptimeMillis - down.uptimeMillis < HOLD_TO_SLIDE_MS) break
                            sliding = true
                        }
                    }
                    if (sliding) change.consume()
                    state.moveTo(inRoot(change.position))
                }
                state.release()
            }
        }
}

/**
 * A cover in a [CoverTiltState]'s grid: it tilts towards the finger while the finger is over it -
 * up to [MAX_TILT] degrees, lifting a little, with a bright glint of icy light under the finger -
 * and springs back flat when the finger leaves it or lets go. It only reads the grid's tilt.
 */
fun Modifier.coverTilt(state: CoverTiltState?, cornerRadius: Dp): Modifier = if (state == null) {
    this
} else {
    composed {
        val key = remember { Any() }
        DisposableEffect(state, key) { onDispose { state.covers.remove(key) } }

        this
            // Its place in the grid, untilted: what the finger is tested against.
            .onPlaced { state.covers[key] = it }
            .graphicsLayer {
                val tilt = state.tiltOf(key)
                // The seal's wave tips it about its diagonal, as the wave runs corner to corner.
                val wave = state.waveOf(key)
                if (tilt == null && wave == 0f) return@graphicsLayer
                rotationX = (tilt?.rotationX?.value ?: 0f) - wave * WAVE_TILT * 0.7f
                rotationY = (tilt?.rotationY?.value ?: 0f) + wave * WAVE_TILT
                val lift = (tilt?.lift?.value ?: 1f) + wave * (LIFT - 1f)
                scaleX = lift
                scaleY = lift
                cameraDistance = 12f * density
            }
            .drawWithContent {
                drawContent()
                val tilt = state.tiltOf(key)
                val wave = state.waveOf(key)
                val strength = max(tilt?.strength ?: 0f, wave)
                if (strength <= 0.01f) return@drawWithContent
                // The wave's light comes from the corner it started from.
                val finger = if (tilt != null && tilt.strength >= wave) tilt.finger else Offset(-0.4f, -0.4f)
                val center = Offset((finger.x + 1f) / 2f * size.width, (finger.y + 1f) / 2f * size.height)
                val corner = CornerRadius(cornerRadius.toPx())
                // Light catching ice: a bright band across the cover, through the finger...
                val reach = size.minDimension
                drawRoundRect(
                    brush = Brush.linearGradient(
                        0f to Color.Transparent,
                        0.4f to GlintCyan.copy(alpha = 0.16f * strength),
                        0.5f to GlintWhite.copy(alpha = 0.55f * strength),
                        0.6f to GlintCyan.copy(alpha = 0.16f * strength),
                        1f to Color.Transparent,
                        start = center - Offset(reach, reach),
                        end = center + Offset(reach, reach),
                    ),
                    cornerRadius = corner,
                )
                // ...and a hot spot right under it.
                drawRoundRect(
                    brush = Brush.radialGradient(
                        0f to GlintWhite.copy(alpha = 0.35f * strength),
                        1f to Color.Transparent,
                        center = center,
                        radius = size.minDimension * 0.45f,
                    ),
                    cornerRadius = corner,
                )
            }
    }
}

/**
 * A cover on its own - a series' page - that tilts under the finger as library covers do: tilted
 * by a press, following the finger after a hold, and a quick drag left to scroll the page.
 */
fun Modifier.seriesCoverTilt(cornerRadius: Dp): Modifier = composed {
    if (!LocalBaikalEffects.current.coverTilt) return@composed this
    val state = remember { CoverTiltState() }
    this
        .coverTiltTracking(state)
        .coverTilt(state, cornerRadius)
}
