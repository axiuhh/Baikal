package tachiyomi.presentation.core.components.material

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Frosted Ice's backdrop as a layer of its own, for behind a screen's content: drawn once into a
 * cached layer and reused frame after frame while the content over it scrolls and animates - the
 * frost only draws again should the screen's size change.
 */
@Composable
fun FrostLayer(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .frostBackdrop(),
    )
}

/**
 * Frosted Ice's backdrop: a faint rime around the edges of the screen, a little heavier in the
 * corners. It's part of the background - drawn behind everything on the screen, so covers, icons
 * and text all sit on top of it - and on Android 13 and newer it has a fine crystalline grain (an
 * AGSL shader), with plain gradients before that. Behind content, use [FrostLayer], which keeps it.
 */
fun Modifier.frostBackdrop(): Modifier = composed {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Kept low: noticeable at the edges, never in the way - more so where a screen asks for it.
    val strength = LocalFrostEmphasis.current.strength
    val frost = Color.White.copy(alpha = ((if (dark) 0.17f else 0.55f) * strength).coerceAtMost(0.85f))
    val ice = (if (dark) Color(0xFF8FD3F0) else Color(0xFF8CCFEB))
        .copy(alpha = ((if (dark) 0.2f else 0.35f) * strength).coerceAtMost(0.85f))

    drawWithCache {
        val reach = min(size.width, size.height) * 0.09f
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) FrostShader.instance else null
        onDrawBehind {
            FrostDraws.count++
            // Software drawing (a screenshot of the view, say) can't run shaders.
            if (shader != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                FrostShader.prepare(shader, size.width, size.height, reach, frost, ice)
                drawRect(ShaderBrush(shader))
            } else {
                drawFrostVignette(reach, frost, ice)
            }
        }
    }
}

/** How many times frost has been drawn: for tests to see it isn't drawn again while content moves. */
@VisibleForTesting
object FrostDraws {
    var count = 0
}

/** Without the shader: the rime in plain gradients, from each border and each corner. */
private fun DrawScope.drawFrostVignette(reach: Float, frost: Color, ice: Color) {
    val edge = listOf(frost.copy(alpha = frost.alpha * 0.5f), ice.copy(alpha = ice.alpha * 0.3f), Color.Transparent)
    drawRect(Brush.verticalGradient(edge, startY = 0f, endY = reach))
    drawRect(Brush.verticalGradient(edge, startY = size.height, endY = size.height - reach))
    drawRect(Brush.horizontalGradient(edge, startX = 0f, endX = reach))
    drawRect(Brush.horizontalGradient(edge, startX = size.width, endX = size.width - reach))
    val corner = listOf(frost.copy(alpha = frost.alpha * 0.8f), ice.copy(alpha = ice.alpha * 0.4f), Color.Transparent)
    listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)).forEach {
        drawRect(Brush.radialGradient(corner, center = it, radius = reach * 2.4f))
    }
}

/**
 * Rime: the frost's inner edge wandering with noise, so it creeps in further here and less there,
 * and a fine crystalline grain through it - white over cyan. Soft throughout: it's a backdrop.
 * Away from the edges and corners there's no frost, and no noise is worked out.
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
    for (int i = 0; i < 4; i++) {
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
    // Beyond the furthest the frost reaches: nothing, and nothing to work out.
    if (edge > reach * 1.3 && corner > reach * 3.0) {
        return half4(0.0);
    }
    float n = fbm(c / 60.0);
    float edgeFrost = 1.0 - smoothstep(0.0, reach * (0.5 + 0.8 * n), edge);
    float cornerFrost = 1.0 - smoothstep(0.0, reach * (1.6 + 1.4 * n), corner);
    float amount = max(edgeFrost * 0.8, cornerFrost);
    // Eased in: soft where it starts, so there's no line where the frost ends.
    amount = mix(amount, amount * amount, 0.4);

    float grain = fbm(c / 2.5);
    float facets = smoothstep(0.35, 0.75, grain);
    amount *= 0.7 + 0.3 * facets;

    half4 color = mix(ice, frost, half(facets));
    half alpha = half(amount) * color.a;
    return half4(color.rgb * alpha, alpha);
}
"""

/** The rime shader: compiled once for the app, its uniforms set as each frost is drawn. */
private object FrostShader {
    @get:RequiresApi(Build.VERSION_CODES.TIRAMISU)
    val instance: RuntimeShader? by lazy {
        try {
            RuntimeShader(FROST_SHADER)
        } catch (e: RuntimeException) {
            // IllegalArgumentException where it won't compile; anything else the driver objects to, too.
            Log.w("FrostBackdrop", "Frost shader unavailable", e)
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun prepare(shader: RuntimeShader, width: Float, height: Float, reach: Float, frost: Color, ice: Color) {
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("reach", reach)
        // Plain half4s, not layout(color): every AGSL compiler takes these.
        shader.setFloatUniform("frost", frost.red, frost.green, frost.blue, frost.alpha)
        shader.setFloatUniform("ice", ice.red, ice.green, ice.blue, ice.alpha)
    }
}

/**
 * A band of frost, [width] by [height] pixels, thickest along its bottom and creeping up from it
 * unevenly - for along a top bar's bottom edge. Made once, pixel by pixel, for drawing as an image.
 */
fun frostBandImage(width: Int, height: Int, dark: Boolean, strength: Float): ImageBitmap {
    val w = width.coerceAtLeast(1)
    val h = height.coerceAtLeast(1)
    val white = Color.White.copy(alpha = ((if (dark) 0.22f else 0.5f) * strength).coerceAtMost(0.9f))
    val cyan = Color(0xFFBFEFFF).copy(alpha = ((if (dark) 0.18f else 0.35f) * strength).coerceAtMost(0.9f))
    val random = Random(0xF205)
    // How far up the frost creeps, wandering along the band.
    val reachAt = FloatArray(w)
    var drift = 0.6f
    for (x in 0 until w) {
        drift = (drift + (random.nextFloat() - 0.5f) * 0.08f).coerceIn(0.35f, 1f)
        reachAt[x] = drift
    }
    val pixels = IntArray(w * h)
    for (y in 0 until h) {
        // 0 at the band's top, 1 at its bottom edge.
        val down = (y + 1).toFloat() / h
        for (x in 0 until w) {
            val up = 1f - down
            val amount = (1f - (up / reachAt[x]).coerceIn(0f, 1f)).pow(1.6f)
            if (amount <= 0f) continue
            val facet = random.nextFloat()
            val color = if (facet > 0.5f) white else cyan
            val alpha = color.alpha * amount * (0.65f + 0.35f * facet)
            pixels[y * w + x] = color.copy(alpha = alpha).toArgb()
        }
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}
