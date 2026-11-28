package eu.kanade.presentation.library.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/** The furthest a cover tilts, in degrees, with the finger at its edge. */
private const val MAX_TILT = 10f

/** How springy the tilt is: a little bounce as it follows the finger and settles flat. */
private val tiltSpring = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)

/** The sheen's icy light: white at its brightest, cooling to cyan at its edges. */
private val SheenWhite = Color.White
private val SheenCyan = Color(0xFFBFEFFF)

/**
 * A cover that tilts in 3D towards the finger pressing it - [MAX_TILT] degrees at its edges - with an
 * icy sheen following the finger, and springs back flat when let go.
 *
 * It only watches: it never consumes a touch, so taps, long-press selection and scrolling go on as
 * before. It reads each move after everything else has (the final pass), and the moment the grid
 * takes the drag as a scroll, it lets go and springs flat.
 */
fun Modifier.iceTilt(enabled: Boolean, cornerRadius: Dp): Modifier = if (!enabled) {
    this
} else {
    composed {
        val rotationX = remember { Animatable(0f) }
        val rotationY = remember { Animatable(0f) }
        // Where the finger is, from -1 to 1 across the cover - for the sheen.
        var finger by remember { mutableStateOf(Offset.Zero) }
        val scope = rememberCoroutineScope()

        fun tiltTowards(position: Offset, width: Int, height: Int) {
            if (width == 0 || height == 0) return
            val x = (position.x / width).coerceIn(0f, 1f) * 2f - 1f
            val y = (position.y / height).coerceIn(0f, 1f) * 2f - 1f
            // Pressing the right edge pushes it away: the cover turns about its vertical axis.
            scope.launch { rotationY.animateTo(x * MAX_TILT, tiltSpring) }
            scope.launch { rotationX.animateTo(-y * MAX_TILT, tiltSpring) }
            finger = Offset(x, y)
        }

        fun settle() {
            scope.launch { rotationX.animateTo(0f, tiltSpring) }
            scope.launch { rotationY.animateTo(0f, tiltSpring) }
        }

        this
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    tiltTowards(down.position, size.width, size.height)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        // Lifted, or taken by the grid as a scroll: back to flat.
                        if (!change.pressed || change.isConsumed) break
                        tiltTowards(change.position, size.width, size.height)
                    }
                    settle()
                }
            }
            .graphicsLayer {
                this.rotationX = rotationX.value
                this.rotationY = rotationY.value
                // Further away than the default camera: a gentle perspective, not a fisheye.
                cameraDistance = 14f * density
            }
            .drawWithContent {
                drawContent()
                val strength = max(abs(rotationX.value), abs(rotationY.value)) / MAX_TILT
                if (strength <= 0.01f) return@drawWithContent
                // Light catching the ice: a band across the cover, centred under the finger.
                val center = Offset(
                    x = (finger.x + 1f) / 2f * size.width,
                    y = (finger.y + 1f) / 2f * size.height,
                )
                val reach = size.minDimension * 0.9f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        0f to Color.Transparent,
                        0.42f to SheenCyan.copy(alpha = 0.10f * strength),
                        0.5f to SheenWhite.copy(alpha = 0.32f * strength),
                        0.58f to SheenCyan.copy(alpha = 0.10f * strength),
                        1f to Color.Transparent,
                        start = center - Offset(reach, reach),
                        end = center + Offset(reach, reach),
                    ),
                    cornerRadius = CornerRadius(cornerRadius.toPx()),
                )
            }
    }
}
