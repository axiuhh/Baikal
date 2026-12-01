package eu.kanade.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import eu.kanade.domain.ui.model.CustomTheme
import eu.kanade.domain.ui.model.CustomThemeStyle
import eu.kanade.presentation.theme.colorscheme.CustomColorScheme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CustomThemeTest {

    private val red = 0xFFC62828.toInt()
    private val teal = 0xFF1B998B.toInt()
    private val gold = 0xFFF9A825.toInt()

    @Test
    fun `custom themes survive being saved`() {
        val themes = listOf(
            CustomTheme(1, "Ember", red),
            CustomTheme(
                2,
                "Reef \"quoted\"",
                teal,
                secondary = gold,
                tertiary = red,
                neutral = teal,
                CustomThemeStyle.VIBRANT,
            ),
        )
        CustomTheme.deserialize(CustomTheme.serialize(themes)) shouldBe themes
    }

    @Test
    fun `nothing readable reads as no themes`() {
        CustomTheme.deserialize("").shouldBeEmpty()
        CustomTheme.deserialize("not json").shouldBeEmpty()
        CustomTheme.deserialize("[]").shouldBeEmpty()
    }

    private fun hue(color: Color): Float {
        val hsv = FloatArray(3)
        val argb = color.toArgb()
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val d = maxC - minC
        hsv[0] = when {
            d == 0f -> 0f
            maxC == r -> 60f * (((g - b) / d) % 6f)
            maxC == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        return (hsv[0] + 360f) % 360f
    }

    private fun hueDistance(a: Float, b: Float): Float = abs(a - b).let { min(it, 360f - it) }

    private fun contrast(a: Color, b: Color): Float {
        val l1 = max(a.luminance(), b.luminance()) + 0.05f
        val l2 = min(a.luminance(), b.luminance()) + 0.05f
        return l1 / l2
    }

    @Test
    fun `a theme takes its colour from the one picked, light and dark`() {
        val scheme = CustomColorScheme(CustomTheme(1, "Ember", red))
        val seed = hue(Color(red))
        hueDistance(hue(scheme.lightScheme.primary), seed) shouldBeLessThan 25f
        hueDistance(hue(scheme.darkScheme.primary), seed) shouldBeLessThan 25f
    }

    @Test
    fun `text stays readable on every theme`() {
        CustomThemeStyle.entries.forEach { style ->
            listOf(red, teal, gold, 0xFF000000.toInt(), 0xFFFFFFFF.toInt()).forEach { color ->
                val scheme = CustomColorScheme(CustomTheme(1, "T", color, style = style))
                listOf(scheme.lightScheme, scheme.darkScheme).forEach {
                    contrast(it.onPrimary, it.primary) shouldBeAtLeast 4.5f
                    contrast(it.onBackground, it.background) shouldBeAtLeast 4.5f
                    contrast(it.onSurface, it.surface) shouldBeAtLeast 4.5f
                }
            }
        }
    }

    @Test
    fun `picked second and accent colours are used`() {
        val scheme = CustomColorScheme(CustomTheme(1, "Reef", teal, secondary = gold, tertiary = red))
        hueDistance(hue(scheme.lightScheme.secondary), hue(Color(gold))) shouldBeLessThan 25f
        hueDistance(hue(scheme.lightScheme.tertiary), hue(Color(red))) shouldBeLessThan 25f
    }

    @Test
    fun `faithful keeps closest to the colour picked`() {
        val faithful = CustomColorScheme(CustomTheme(1, "T", gold, style = CustomThemeStyle.FAITHFUL))
        val balanced = CustomColorScheme(CustomTheme(1, "T", gold, style = CustomThemeStyle.BALANCED))
        fun distance(color: Color) = Color(gold).let {
            abs(color.red - it.red) + abs(color.green - it.green) + abs(color.blue - it.blue)
        }
        // The container of the main colour is where Material puts the picked colour itself.
        (distance(faithful.lightScheme.primaryContainer) < distance(balanced.lightScheme.primaryContainer)) shouldBe
            true
    }

    private infix fun Float.shouldBeLessThan(other: Float) = (this < other) shouldBe true
    private infix fun Float.shouldBeAtLeast(other: Float) = (this >= other) shouldBe true
}
