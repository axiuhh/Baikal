package eu.kanade.presentation.more

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R

/**
 * Nerpa, Baikal's seal, (•⩊•)っ)3 - drawn from glyph outlines, so it looks the same on every device.
 * In [incognito] it wears sunglasses, which drop down onto its eyes; its ⩊ mouth stays as it is.
 */
@Composable
fun LogoHeader(
    incognito: Boolean = false,
    divider: Boolean = true,
    verticalPadding: Dp = 48.dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = verticalPadding)
                .size(width = 176.dp, height = 42.dp),
        ) {
            val onSurface = MaterialTheme.colorScheme.onSurface
            val surface = MaterialTheme.colorScheme.surface
            Icon(
                painter = painterResource(R.drawable.ic_baikal_wordmark),
                contentDescription = "(•⩊•)っ)3",
                tint = onSurface,
                modifier = Modifier.matchParentSize(),
            )
            // On, they drop down from above with a little bounce; off, they lift away.
            val worn by animateFloatAsState(
                targetValue = if (incognito) 1f else 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "sunglasses",
            )
            if (worn > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = worn.coerceIn(0f, 1f)
                            translationY = (1f - worn) * -18.dp.toPx()
                        }
                        .semantics { contentDescription = "Sunglasses" }
                        .testTag("nerpa_sunglasses"),
                ) {
                    drawSunglasses(frame = onSurface, glint = surface)
                }
            }
        }

        if (divider) HorizontalDivider()
    }
}

/**
 * Sunglasses on the wordmark's eyes. Positions are in the wordmark's own units - 100 across, 23.84
 * down - where its eyes are the dots at x 7.8-14.4 and 39.6-46.2, y 8.8-15.8, and its mouth runs
 * between them from x 16.9 to 37.1 below y 10.1: the lenses cover the eyes only, and the bridge
 * runs over the mouth, so the ⩊ still shows. Drawn in the wordmark's own color - solid, like its
 * glyphs - with a glint on each lens.
 */
private fun DrawScope.drawSunglasses(frame: Color, glint: Color) {
    val ux = size.width / 100f
    val uy = size.height / 23.84f
    fun at(x: Float, y: Float) = Offset(x * ux, y * uy)

    fun lens(left: Float, right: Float): Path = Path().apply {
        // A flat top, rounded deeper at the bottom: a classic wayfarer-ish lens.
        addRoundRect(
            RoundRect(
                rect = Rect(at(left, 7.4f), at(right, 16.6f)),
                topLeft = CornerRadius(1.4f * ux, 1.4f * uy),
                topRight = CornerRadius(1.4f * ux, 1.4f * uy),
                bottomLeft = CornerRadius(4.2f * ux, 4.2f * uy),
                bottomRight = CornerRadius(4.2f * ux, 4.2f * uy),
            ),
        )
    }

    // The lenses, over the eyes, clear of the mouth (x 16.9-37.1).
    val leftLens = 6.2f to 16.2f
    val rightLens = 37.8f to 47.8f
    drawPath(lens(leftLens.first, leftLens.second), frame)
    drawPath(lens(rightLens.first, rightLens.second), frame)

    // The bridge, across the top - above the mouth, which starts at y 10.1.
    val bar = 1.1f * uy
    drawLine(frame, at(leftLens.second - 0.5f, 8.2f), at(rightLens.first + 0.5f, 8.2f), strokeWidth = bar)
    // The arms, back to the parentheses either side.
    drawLine(frame, at(leftLens.first + 0.5f, 8.2f), at(3.6f, 8.0f), strokeWidth = bar, cap = StrokeCap.Round)
    drawLine(frame, at(rightLens.second - 0.5f, 8.2f), at(50.4f, 8.0f), strokeWidth = bar, cap = StrokeCap.Round)

    // A glint on each lens.
    for ((left, _) in listOf(leftLens, rightLens)) {
        drawLine(
            glint.copy(alpha = 0.55f),
            at(left + 2.0f, 10.0f),
            at(left + 4.2f, 8.9f),
            strokeWidth = 0.9f * uy,
            cap = StrokeCap.Round,
        )
    }
}
