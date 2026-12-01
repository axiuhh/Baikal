package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/*
 * Frosted Ice: bars, sheets and search bars as frozen glass - what's behind them blurred (Android 12
 * and newer) under an icy tint, a crisp 1dp icy edge, and a faint frost along the outer edge.
 * Older Android gets the tint alone, a little thicker.
 */

/** Whether Frosted Ice is on - Settings > Appearance > Baikal visual effects. */
val LocalFrostedIce = staticCompositionLocalOf { false }

/**
 * Inside a frosted container: bars drawn here leave their own background out, so the frost shows.
 * See [frostedContainerColor].
 */
val LocalFrostedBar = compositionLocalOf { false }

/**
 * Extra bottom padding a [Scaffold] adds for content, for a frosted bar drawn over it from outside -
 * the home screen's navigation bar, which tab content now runs under.
 */
val LocalScaffoldExtraBottomPadding = compositionLocalOf { 0.dp }

/**
 * Whether the window a sheet is in blurs what's behind it (Android 12 and newer, where the device
 * allows it): the sheet can then be more see-through. Set by the dialog hosting the sheet.
 */
val LocalFrostedSheetBlur = compositionLocalOf { false }

/**
 * How much Frosted Ice a screen wants: [strength] times the usual frost. The library asks for more
 * (Settings > Appearance > Library frost), where covers would wash the usual frost out, with frost
 * along the bottom of its top bar; everywhere else keeps the usual.
 */
@Immutable
data class FrostEmphasis(val strength: Float = 1f)

val LocalFrostEmphasis = compositionLocalOf { FrostEmphasis() }

/** Which side of a frosted bar meets the content: the side its icy edge is drawn on. */
enum class FrostEdge {
    Top,
    Bottom,

    /** A side bar's edge on the side the layout starts from - left, or right in right-to-left. */
    Start,

    /** A side bar's edge on the side the layout ends at - a navigation rail's, facing the content. */
    End,
}

/** [default], or nothing at all inside a frosted container, so the frost shows through. */
@Composable
fun frostedContainerColor(default: Color): Color = if (LocalFrostedBar.current) Color.Transparent else default

private val IceDay = Color(0xFFBFE7F7)
private val IceNight = Color(0xFF8FD3F0)

/** The glass's tint: the surface, cooled towards ice. */
@Composable
fun frostTint(alpha: Float): Color {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    return lerp(scheme.surface, if (dark) IceNight else IceDay, if (dark) 0.08f else 0.16f).copy(alpha = alpha)
}

/** The 1dp edge: icy white running into cyan and back, as light catches a sheet of ice. */
@Composable
private fun frostEdgeBrush(vertical: Boolean = false): Brush {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val white = Color.White.copy(alpha = if (dark) 0.35f else 0.85f)
    val cyan = (if (dark) IceNight else Color(0xFF7CC8E8)).copy(alpha = if (dark) 0.55f else 0.7f)
    val colors = listOf(cyan, white, cyan, white, cyan)
    return if (vertical) Brush.verticalGradient(colors) else Brush.horizontalGradient(colors)
}

/**
 * A bar as frozen glass over [state]'s content: blurred where blur is available, tinted either way,
 * with its icy edge on [edge] and a faint frost along the opposite, outer side. Everything is drawn
 * within the bar and behind what's in it.
 */
fun Modifier.frostedIce(state: HazeState?, edge: FrostEdge): Modifier = composed {
    val vertical = edge == FrostEdge.Start || edge == FrostEdge.End
    // A rail is clearer glass than a bar: little scrolls behind it, so what's there - the frost at
    // the screen's edge - should show through.
    val tint = frostTint(alpha = if (vertical) 0.42f else 0.6f)
    val fallback = frostTint(alpha = 0.92f)
    val edgeBrush = frostEdgeBrush()
    val frostEdgeBrushVertical = frostEdgeBrush(vertical = true)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val strength = LocalFrostEmphasis.current.strength
    val frost = Color.White.copy(alpha = if (dark) 0.05f else 0.18f)
    val glass = if (state != null) {
        Modifier.hazeEffect(
            state = state,
            style = HazeStyle(
                backgroundColor = MaterialTheme.colorScheme.surface,
                tint = HazeTint(tint),
                blurRadius = 24.dp,
                noiseFactor = 0.05f,
                fallbackTint = HazeTint(fallback),
            ),
        )
    } else {
        Modifier.background(fallback)
    }
    glass.drawWithCache {
        val line = 1.dp.toPx()
        // Which physical side the icy edge is on: Start and End follow the layout's direction.
        val edgeOnFarSide = when (edge) {
            FrostEdge.Top -> false
            FrostEdge.Bottom -> true
            FrostEdge.Start -> layoutDirection == LayoutDirection.Rtl
            FrostEdge.End -> layoutDirection == LayoutDirection.Ltr
        }
        // Frost gathers along the outer edge - the screen's edge - and thins towards the content.
        val extent = if (vertical) size.width else size.height
        val outer = if (edgeOnFarSide) 0f else extent
        val inner = if (edgeOnFarSide) extent else 0f
        val frostBrush = if (vertical) {
            Brush.horizontalGradient(0f to frost, 0.6f to Color.Transparent, startX = outer, endX = inner)
        } else {
            Brush.verticalGradient(0f to frost, 0.6f to Color.Transparent, startY = outer, endY = inner)
        }
        val at = if (edgeOnFarSide) extent - line / 2 else line / 2
        val lineBrush = if (vertical) frostEdgeBrushVertical else edgeBrush
        // Where a screen asks for more frost - the library - a band of it along the bottom of its
        // top bar, inside the bar: made once for the bar's width, then just drawn.
        val band = if (edge == FrostEdge.Bottom && strength > 1f) {
            // A little deeper, and a quarter more frost than it first had: plainly there along the bar.
            val height = (12.dp + 4.dp * (strength - 1f)).toPx().toInt()
            frostBandImage(size.width.toInt(), height, dark, strength / 1.9f * 1.25f)
        } else {
            null
        }
        onDrawBehind {
            drawRect(frostBrush)
            band?.let { drawImage(it, topLeft = Offset(0f, size.height - it.height)) }
            if (vertical) {
                drawLine(lineBrush, Offset(at, 0f), Offset(at, size.height), strokeWidth = line)
            } else {
                drawLine(lineBrush, Offset(0f, at), Offset(size.width, at), strokeWidth = line)
            }
        }
    }
}

/**
 * Frosted glass in [shape] over [state]'s content - for a button floating over it: what's behind it
 * blurred under a see-through tint of the surface touched with [tint], and a crisp icy rim.
 */
fun Modifier.frostedGlass(state: HazeState?, shape: Shape, tint: Color): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val glassTint = lerp(scheme.surface, tint, 0.3f)
    val glass = if (state != null) {
        Modifier.hazeEffect(
            state = state,
            style = HazeStyle(
                backgroundColor = scheme.surface,
                tint = HazeTint(glassTint.copy(alpha = 0.45f)),
                blurRadius = 24.dp,
                noiseFactor = 0.05f,
                fallbackTint = HazeTint(glassTint.copy(alpha = 0.85f)),
            ),
        )
    } else {
        Modifier.background(glassTint.copy(alpha = 0.85f))
    }
    this
        .clip(shape)
        .then(glass)
        .border(1.dp, frostEdgeBrush(), shape)
}

/**
 * The [HazeState] of the frosted [Scaffold] this is in - what's behind its bars - for anything else
 * floating over its content to frost too. Null where there's none.
 */
val LocalFrostHazeState = compositionLocalOf<HazeState?> { null }

/** A sheet or modal's icy 1dp outline, following its [shape]. */
fun Modifier.frostedSheetEdge(shape: Shape = RectangleShape, width: Dp = 1.dp): Modifier = composed {
    border(width, frostEdgeBrush(), shape)
}

/** A faint frost along a sheet's top edge: for inside the sheet, above its glass and behind its content. */
fun Modifier.frostedSheetFrost(): Modifier = composed {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val frost = Color.White.copy(alpha = if (dark) 0.05f else 0.16f)
    drawBehind {
        drawRect(Brush.verticalGradient(0f to frost, 0.2f to Color.Transparent))
    }
}
