package tachiyomi.presentation.core.components.material

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.random.Random

/** The same frost on every screen and every launch. */
private const val FROST_SEED = 0x0BA1CA1

/**
 * The screen freezing over at its edges - Frosted Ice. Ice crystals in the corners, fern-like
 * frost creeping in from the borders, and an icy white-to-cyan vignette, thickest in the corners
 * and grained like rime on Android 13 and newer (an AGSL shader).
 *
 * It's drawn over everything and handles no input at all: every touch goes straight through to
 * what's beneath. Drawn once into its own layer, and again only when the screen's size changes.
 */
@Composable
fun FrostOverlay(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // The frost creeps in when it appears, rather than snapping on.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }

    val frostWhite = Color.White.copy(alpha = if (dark) 0.5f else 0.85f)
    val iceCyan = (if (dark) Color(0xFF8FD3F0) else Color(0xFF9ED9F2)).copy(alpha = if (dark) 0.45f else 0.6f)
    val lineWhite = Color.White.copy(alpha = if (dark) 0.42f else 0.75f)
    val glowCyan = Color(0xFFBFEFFF).copy(alpha = if (dark) 0.16f else 0.28f)

    Spacer(
        modifier = modifier
            .graphicsLayer { alpha = appear.value }
            .drawWithCache {
                val reach = min(size.width, size.height) * 0.12f
                val random = Random(FROST_SEED)

                // Crystals gathered in each corner: a big one and a few smaller around it.
                val crystals = Path()
                val corners = listOf(
                    Offset.Zero,
                    Offset(size.width, 0f),
                    Offset(0f, size.height),
                    Offset(size.width, size.height),
                )
                corners.forEach { corner ->
                    val inward = Offset(
                        if (corner.x == 0f) 1f else -1f,
                        if (corner.y == 0f) 1f else -1f,
                    )
                    crystals.addDendrite(corner + inward * (reach * 0.35f), reach * 0.42f, random)
                    repeat(3) {
                        val at = corner +
                            Offset(
                                inward.x * reach * (0.2f + random.nextFloat() * 1.1f),
                                inward.y * reach * (0.2f + random.nextFloat() * 1.1f),
                            )
                        crystals.addDendrite(at, reach * (0.1f + random.nextFloat() * 0.16f), random)
                    }
                }

                // Frost creeping in from every border.
                val ferns = Path()
                val spacing = 34.dp.toPx()
                FrostSide.entries.forEach { side ->
                    ferns.addEdgeFrost(size, side, reach * 0.55f, spacing, random)
                }

                val grain = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    frostShaderBrush(size.width, size.height, reach, frostWhite, iceCyan)
                } else {
                    null
                }
                val glowStroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                val lineStroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                val crystalStroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)

                onDrawBehind {
                    // Software drawing (a screenshot of the view, say) can't run shaders.
                    if (grain != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                        drawRect(grain)
                    } else {
                        drawFrostVignette(reach, frostWhite, iceCyan)
                    }
                    drawPath(ferns, glowCyan, style = glowStroke)
                    drawPath(ferns, lineWhite, style = lineStroke)
                    drawPath(crystals, glowCyan, style = glowStroke)
                    drawPath(crystals, lineWhite, style = crystalStroke)
                }
            },
    )
}

/** Without the shader: the vignette in plain gradients, from each border and each corner. */
private fun DrawScope.drawFrostVignette(reach: Float, frost: Color, ice: Color) {
    val edge = listOf(frost.copy(alpha = frost.alpha * 0.55f), ice.copy(alpha = ice.alpha * 0.25f), Color.Transparent)
    drawRect(Brush.verticalGradient(edge, startY = 0f, endY = reach))
    drawRect(Brush.verticalGradient(edge, startY = size.height, endY = size.height - reach))
    drawRect(Brush.horizontalGradient(edge, startX = 0f, endX = reach))
    drawRect(Brush.horizontalGradient(edge, startX = size.width, endX = size.width - reach))
    val corner = listOf(frost, ice.copy(alpha = ice.alpha * 0.5f), Color.Transparent)
    listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)).forEach {
        drawRect(Brush.radialGradient(corner, center = it, radius = reach * 2.2f))
    }
}

/**
 * Rime: the vignette's edge wandering with noise, so it creeps in further here and less there,
 * and a crystalline grain through it - white facets over cyan.
 */
private const val FROST_SHADER = """
uniform float2 size;
uniform float reach;
uniform half4 frost;
uniform half4 ice;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float fbm(float2 p) {
    float v = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 5; i++) {
        v += amplitude * noise(p);
        p *= 2.03;
        amplitude *= 0.5;
    }
    return v;
}

half4 main(float2 c) {
    float edge = min(min(c.x, size.x - c.x), min(c.y, size.y - c.y));
    float corner = min(
        min(length(c), length(c - float2(size.x, 0.0))),
        min(length(c - float2(0.0, size.y)), length(c - size))
    );
    float n = fbm(c / 42.0);
    float edgeFrost = 1.0 - smoothstep(0.0, reach * (0.45 + 0.9 * n), edge);
    float cornerFrost = 1.0 - smoothstep(0.0, reach * (1.6 + 1.6 * n), corner);
    float amount = max(edgeFrost, cornerFrost);

    float grain = fbm(c / 5.0);
    float facets = smoothstep(0.42, 0.72, grain);
    amount *= 0.4 + 0.6 * facets;

    half4 color = mix(ice, frost, half(facets));
    half alpha = half(amount) * color.a;
    return half4(color.rgb * alpha, alpha);
}
"""

/** The rime shader, or null - then the plain gradients - should the device fail to compile it. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun frostShaderBrush(width: Float, height: Float, reach: Float, frost: Color, ice: Color): ShaderBrush? {
    return try {
        val shader = RuntimeShader(FROST_SHADER).apply {
            setFloatUniform("size", width, height)
            setFloatUniform("reach", reach)
            // Plain half4s, not layout(color): every AGSL compiler takes these.
            setFloatUniform("frost", frost.red, frost.green, frost.blue, frost.alpha)
            setFloatUniform("ice", ice.red, ice.green, ice.blue, ice.alpha)
        }
        ShaderBrush(shader)
    } catch (e: RuntimeException) {
        // IllegalArgumentException where it won't compile; anything else the driver objects to, too.
        Log.w("FrostOverlay", "Frost shader unavailable", e)
        null
    }
}
