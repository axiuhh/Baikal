package eu.kanade.presentation.util

import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.stack.StackEvent
import cafe.adriel.voyager.navigator.Navigator
import eu.kanade.domain.ui.model.SeriesTransition
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import kotlin.math.hypot
import kotlin.math.max

/*
 * How a series' screen opens from its cover, and closes back into it - Baikal visual effects.
 * The droplet spreads in a circle from the very point that was tapped.
 */

private const val DROPLET_MILLIS = 560
private const val FROST_MILLIS = 460
private const val RISE_MILLIS = 420

/**
 * Going back to the library is quicker than opening a series, whatever the style: there's nothing
 * new to take in, and the library should be there to use at once.
 */
private const val BACK_MILLIS = 300

/** Going back: off slowly and then away, rather than lingering as a speck at the end. */
private val BackEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

/** Quick to leave the finger, slow to settle: a drop of water spreading out. */
private val DropletEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val Ice = Color(0xFFBFEFFF)

/** A tap is the origin of the screen it opens if the screen opens within this long of it. */
private const val TAP_ORIGIN_MAX_AGE_MS = 1500L

/** Where the last touch went down, in the navigator's own coordinates, and when. */
private object TapOrigin {
    @Volatile
    var position: Offset? = null

    @Volatile
    var time: Long = 0L

    /** The last tap's position, if it was recent enough to have opened what's opening now. */
    fun recent(): Offset? = position.takeIf { SystemClock.uptimeMillis() - time < TAP_ORIGIN_MAX_AGE_MS }
}

/** Notes where each touch goes down - without consuming it - so a droplet can start there. */
internal fun Modifier.recordTapOrigin(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        TapOrigin.position = down.position
        TapOrigin.time = SystemClock.uptimeMillis()
    }
}

private val Screen.isSeries: Boolean
    get() = this is MangaScreen || this is AnimeScreen

/**
 * The screen-level transition for opening or leaving a series in [style], or null to use the
 * navigator's usual one. The drawing itself is done by [SeriesTransitionContent].
 */
internal fun AnimatedContentTransitionScope<Screen>.seriesTransition(
    navigator: Navigator,
    style: SeriesTransition,
): ContentTransform? {
    if (style == SeriesTransition.STANDARD) return null
    val pop = navigator.lastEvent == StackEvent.Pop
    val series = if (pop) initialState else targetState
    if (!series.isSeries) return null

    return when (style) {
        // The circle is drawn by the series screen itself; these only keep both screens up for as
        // long as it spreads (or, going back, shrinks), with the series screen on top.
        // Held at full alpha: anything less would draw the whole of both screens offscreen, every frame.
        SeriesTransition.DROPLET -> ContentTransform(
            targetContentEnter = fadeIn(tween(if (pop) BACK_MILLIS else DROPLET_MILLIS), initialAlpha = 1f),
            initialContentExit = fadeOut(tween(if (pop) BACK_MILLIS else DROPLET_MILLIS), targetAlpha = 1f),
            targetContentZIndex = if (pop) -1f else 1f,
            sizeTransform = SizeTransform(clip = false),
        )
        SeriesTransition.FROST -> if (!pop) {
            (fadeIn(tween(FROST_MILLIS)) + scaleIn(tween(FROST_MILLIS, easing = DropletEasing), initialScale = 1.06f))
                .togetherWith(fadeOut(tween(FROST_MILLIS / 2)))
        } else {
            fadeIn(tween(BACK_MILLIS / 2))
                .togetherWith(
                    fadeOut(tween(BACK_MILLIS, easing = BackEasing)) +
                        scaleOut(tween(BACK_MILLIS, easing = BackEasing), targetScale = 1.06f),
                )
                .apply { targetContentZIndex = -1f }
        }
        SeriesTransition.RISE -> if (!pop) {
            (slideInVertically(tween(RISE_MILLIS, easing = DropletEasing)) { it / 3 } + fadeIn(tween(RISE_MILLIS)))
                .togetherWith(fadeOut(tween(RISE_MILLIS)) + scaleOut(tween(RISE_MILLIS), targetScale = 0.96f))
        } else {
            (fadeIn(tween(BACK_MILLIS)) + scaleIn(tween(BACK_MILLIS), initialScale = 0.96f))
                .togetherWith(
                    slideOutVertically(tween(BACK_MILLIS, easing = BackEasing)) { it / 3 } +
                        fadeOut(tween(BACK_MILLIS, easing = BackEasing)),
                )
                .apply { targetContentZIndex = -1f }
        }
        SeriesTransition.STANDARD -> null
    }
}

/**
 * A screen in the navigator, drawn for [style] when it's a series: spreading from the tap as a
 * droplet, thawing from a frosted blur - and back again when left.
 */
@Composable
internal fun AnimatedVisibilityScope.SeriesTransitionContent(
    screen: Screen,
    navigator: Navigator,
    style: SeriesTransition,
) {
    if (style == SeriesTransition.STANDARD || style == SeriesTransition.RISE || !screen.isSeries) {
        screen.Content()
        return
    }

    // 1 while the screen is up; 0 before it opens, and as it closes back down - going back only,
    // not when another screen is opened over it.
    val progress by transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.PostExit && navigator.lastEvent == StackEvent.Pop) {
                tween(BACK_MILLIS, easing = BackEasing)
            } else {
                tween(if (style == SeriesTransition.DROPLET) DROPLET_MILLIS else FROST_MILLIS, easing = DropletEasing)
            }
        },
        label = "seriesTransition",
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 1f
            EnterExitState.PreEnter -> 0f
            EnterExitState.PostExit -> if (navigator.lastEvent == StackEvent.Pop) 0f else 1f
        }
    }

    when (style) {
        SeriesTransition.DROPLET -> {
            // Where it opened from, kept for closing back into the same point.
            val origin = remember { TapOrigin.recent() }
            Box(Modifier.dropletReveal({ progress }, origin)) { screen.Content() }
        }
        SeriesTransition.FROST -> {
            val modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(24.dp * (1f - progress))
            } else {
                Modifier
            }
            Box(modifier) { screen.Content() }
        }
        else -> screen.Content()
    }
}

/**
 * The content as a circle spreading from [origin] (the middle where there's none) as [progress]
 * goes to 1, with the ripples of a droplet running out at its edge.
 */
private fun Modifier.dropletReveal(progress: () -> Float, origin: Offset?): Modifier = drawWithContent {
    val p = progress()
    if (p >= 1f) {
        drawContent()
        return@drawWithContent
    }
    if (p <= 0f) return@drawWithContent

    val center = origin ?: Offset(size.width / 2f, size.height / 2f)
    val farthest = max(
        max(hypot(center.x, center.y), hypot(size.width - center.x, center.y)),
        max(hypot(center.x, size.height - center.y), hypot(size.width - center.x, size.height - center.y)),
    )
    val radius = farthest * p
    val circle = Path().apply { addOval(Rect(center, radius)) }
    clipPath(circle) { this@drawWithContent.drawContent() }

    // The droplet's ripples: a bright ring at the edge, a fainter one just inside, both fading out.
    val fade = 1f - p
    drawCircle(
        color = Ice.copy(alpha = 0.55f * fade),
        radius = radius,
        center = center,
        style = Stroke(width = (1.dp + 3.dp * fade).toPx()),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.3f * fade),
        radius = radius * 0.88f,
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
    )
    // The drop landing: a bead of water at the tap, gone by the time the circle has spread.
    if (p < 0.3f) {
        drawCircle(
            color = Ice.copy(alpha = 0.5f * (1f - p / 0.3f)),
            radius = 6.dp.toPx() + radius * 0.15f,
            center = center,
        )
    }
}
