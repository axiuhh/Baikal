package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.random.Random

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

/** Which side of a frosted bar meets the content: the side its icy edge is drawn on. */
enum class FrostEdge { Top, Bottom }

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
private fun frostEdgeBrush(): Brush {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val white = Color.White.copy(alpha = if (dark) 0.35f else 0.85f)
    val cyan = (if (dark) IceNight else Color(0xFF7CC8E8)).copy(alpha = if (dark) 0.55f else 0.7f)
    return Brush.horizontalGradient(listOf(cyan, white, cyan, white, cyan))
}

/**
 * A bar as frozen glass over [state]'s content: blurred where blur is available, tinted either way,
 * with its icy edge on [edge] and frost gathering along the opposite, outer side.
 */
fun Modifier.frostedIce(state: HazeState?, edge: FrostEdge): Modifier = composed {
    val tint = frostTint(alpha = 0.6f)
    val fallback = frostTint(alpha = 0.92f)
    val edgeBrush = frostEdgeBrush()
    val frost = Color.White.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.06f else 0.22f)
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
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val rimWhite = Color.White.copy(alpha = if (dark) 0.5f else 0.9f)
    val rimCyan = Color(0xFFBFEFFF).copy(alpha = if (dark) 0.3f else 0.55f)
    val crystalLine = Color.White.copy(alpha = if (dark) 0.4f else 0.7f)
    glass.drawWithCache {
        val line = 1.dp.toPx()
        val random = Random(if (edge == FrostEdge.Bottom) 0x7EA1 else 0x7EA2)
        // Ice rimming the side that meets the content: a ragged frosted band just inside the bar,
        // icicles hanging out past it over the content (drawn, never touched).
        val band = 4.dp.toPx()
        val hang = 12.dp.toPx()
        val rim = Path().apply {
            addIceRim(
                Size(size.width, band + hang),
                if (edge ==
                    FrostEdge.Bottom
                ) {
                    FrostSide.Top
                } else {
                    FrostSide.Bottom
                },
                band,
                hang,
                random,
            )
            translate(Offset(0f, if (edge == FrostEdge.Bottom) size.height - band else -hang))
        }
        val rimTop = if (edge == FrostEdge.Bottom) size.height - band else -hang
        val rimBrush = Brush.verticalGradient(
            colors = if (edge == FrostEdge.Bottom) listOf(rimWhite, rimCyan) else listOf(rimCyan, rimWhite),
            startY = rimTop,
            endY = rimTop + band + hang,
        )
        // A few crystals caught in the rim.
        val crystals = Path()
        repeat((size.width / 90.dp.toPx()).toInt().coerceAtLeast(2)) {
            val x = random.nextFloat() * size.width
            val y = if (edge == FrostEdge.Bottom) size.height - band * 0.5f else band * 0.5f
            crystals.addDendrite(Offset(x, y), (3.dp + 5.dp * random.nextFloat()).toPx(), random)
        }
        // Frost gathers along the outer edge - the screen's edge - and thins towards the content.
        val outer = if (edge == FrostEdge.Bottom) 0f else size.height
        val inner = if (edge == FrostEdge.Bottom) size.height else 0f
        val frostBrush = Brush.verticalGradient(0f to frost, 0.55f to Color.Transparent, startY = outer, endY = inner)
        val y = if (edge == FrostEdge.Bottom) size.height - line / 2 else line / 2
        onDrawBehind {
            drawRect(frostBrush)
            drawPath(rim, rimBrush)
            drawPath(rim, crystalLine, style = Stroke(width = 0.75.dp.toPx()))
            drawPath(crystals, crystalLine, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
            drawLine(edgeBrush, Offset(0f, y), Offset(size.width, y), strokeWidth = line)
        }
    }
}

/** A sheet or modal's icy 1dp outline, following its [shape]. Drawn over it. */
fun Modifier.frostedSheetEdge(shape: Shape = RectangleShape, width: Dp = 1.dp): Modifier = composed {
    border(width, frostEdgeBrush(), shape)
}

/**
 * Rime along a sheet's top edge and crystals in its corners: for inside the sheet, above its glass
 * and below its content.
 */
fun Modifier.frostedSheetFrost(): Modifier = composed {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val frost = Color.White.copy(alpha = if (dark) 0.06f else 0.2f)
    val rimWhite = Color.White.copy(alpha = if (dark) 0.42f else 0.85f)
    val rimCyan = Color(0xFFBFEFFF).copy(alpha = if (dark) 0.22f else 0.5f)
    val crystalLine = Color.White.copy(alpha = if (dark) 0.38f else 0.7f)
    drawWithCache {
        val random = Random(0x5EE7)
        val band = 5.dp.toPx()
        val rim = Path().apply {
            addIceRim(Size(size.width, band + 9.dp.toPx()), FrostSide.Top, band, 9.dp.toPx(), random)
        }
        val rimBrush = Brush.verticalGradient(listOf(rimWhite, rimCyan), endY = band + 9.dp.toPx())
        val crystals = Path()
        val inset = 18.dp.toPx()
        listOf(
            Offset(inset, inset),
            Offset(size.width - inset, inset),
            Offset(inset, size.height - inset),
            Offset(size.width - inset, size.height - inset),
        ).forEach { crystals.addDendrite(it, 10.dp.toPx() + random.nextFloat() * 6.dp.toPx(), random) }
        onDrawBehind {
            drawRect(Brush.verticalGradient(0f to frost, 0.25f to Color.Transparent))
            drawPath(rim, rimBrush)
            drawPath(crystals, crystalLine, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
