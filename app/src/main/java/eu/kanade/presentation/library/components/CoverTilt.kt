package eu.kanade.presentation.library.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/*
 * 3D cover tilt, tracked by the library grid as a whole: the cover under the finger tilts towards
 * it, and as the finger slides across the grid the tilt passes from cover to cover.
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

private val GlintWhite = Color.White
private val GlintCyan = Color(0xFFBFEFFF)

/** Where the finger is on the grid, and which cover it's over - shared by the grid and its covers. */
@Stable
class CoverTiltState {
    /** Each cover's bounds in the root, by the key it registered with. Not state: read on touch. */
    internal val bounds = HashMap<Any, Rect>()

    /** The cover the finger is over, if any. */
    var activeKey: Any? by mutableStateOf(null)
        private set

    /** Where the finger is, in the root's coordinates. */
    var pointer: Offset by mutableStateOf(Offset.Unspecified)
        private set

    internal fun moveTo(position: Offset) {
        pointer = position
        activeKey = bounds.entries.firstOrNull { it.value.contains(position) }?.key
    }

    internal fun release() {
        activeKey = null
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
 * and springs back flat when the finger leaves it or lets go.
 */
fun Modifier.coverTilt(state: CoverTiltState?, cornerRadius: Dp): Modifier = if (state == null) {
    this
} else {
    composed {
        val key = remember { Any() }
        DisposableEffect(state, key) { onDispose { state.bounds.remove(key) } }

        val rotationX = remember { Animatable(0f) }
        val rotationY = remember { Animatable(0f) }
        val lift = remember { Animatable(1f) }
        // Where the finger is on this cover, from -1 to 1 each way - for the glint.
        var finger by remember { mutableStateOf(Offset.Zero) }
        val scope = rememberCoroutineScope()

        LaunchedEffect(state, key) {
            snapshotFlow { if (state.activeKey === key) state.pointer else null }
                .collect { pointer ->
                    val bounds = state.bounds[key]
                    if (pointer == null || bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
                        scope.launch { rotationX.animateTo(0f, tiltSpring) }
                        scope.launch { rotationY.animateTo(0f, tiltSpring) }
                        scope.launch { lift.animateTo(1f, tiltSpring) }
                    } else {
                        val x = ((pointer.x - bounds.left) / bounds.width).coerceIn(0f, 1f) * 2f - 1f
                        val y = ((pointer.y - bounds.top) / bounds.height).coerceIn(0f, 1f) * 2f - 1f
                        finger = Offset(x, y)
                        // Pressing the right edge pushes it away: it turns about its vertical axis.
                        scope.launch { rotationY.animateTo(x * MAX_TILT, tiltSpring) }
                        scope.launch { rotationX.animateTo(-y * MAX_TILT, tiltSpring) }
                        scope.launch { lift.animateTo(LIFT, tiltSpring) }
                    }
                }
        }

        this
            // Its place in the grid, untilted: what the finger is tested against.
            .onGloballyPositioned { state.bounds[key] = it.boundsInRoot() }
            .graphicsLayer {
                this.rotationX = rotationX.value
                this.rotationY = rotationY.value
                scaleX = lift.value
                scaleY = lift.value
                cameraDistance = 12f * density
            }
            .drawWithContent {
                drawContent()
                val strength = max(abs(rotationX.value), abs(rotationY.value)) / MAX_TILT
                if (strength <= 0.01f) return@drawWithContent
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
