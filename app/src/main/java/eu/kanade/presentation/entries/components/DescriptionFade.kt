package eu.kanade.presentation.entries.components

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.R
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/*
 * A series' description, collapsed: its last visible line fades away into whatever is behind it -
 * the background, the frost - instead of under a band painted in the background colour.
 */

/**
 * Fades this out over the [fadeHeight] above [visibleHeight] (how much of it shows, in pixels),
 * by [fade] - 1 fully, 0 not at all. Read at draw time, so animating either costs no layout.
 */
fun Modifier.fadeOutAtBottom(visibleHeight: () -> Int, fadeHeight: Dp, fade: () -> Float): Modifier = this
    // Its own layer, so the fade takes the text away rather than painting over it.
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val amount = fade().coerceIn(0f, 1f)
        if (amount <= 0f) return@drawWithContent
        val bottom = visibleHeight().toFloat()
        val top = bottom - fadeHeight.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                1f to Color.Black.copy(alpha = 1f - amount),
                startY = top,
                endY = bottom,
            ),
            topLeft = Offset(0f, top),
            size = Size(size.width, bottom - top),
            blendMode = BlendMode.DstIn,
        )
    }

/** The caret that expands or collapses a description: just the caret, nothing behind it. */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun DescriptionCaret(expanded: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_caret_down)
        Icon(
            painter = rememberAnimatedVectorPainter(image, !expanded),
            contentDescription = stringResource(
                if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand,
            ),
            tint = MaterialTheme.colorScheme.onBackground,
        )
    }
}
