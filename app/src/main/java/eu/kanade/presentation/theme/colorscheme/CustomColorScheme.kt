package eu.kanade.presentation.theme.colorscheme

import android.annotation.SuppressLint
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFidelity
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant
import com.google.android.material.color.utilities.TonalPalette
import eu.kanade.domain.ui.model.CustomTheme
import eu.kanade.domain.ui.model.CustomThemeStyle

/**
 * A theme someone made, as full light and dark colour schemes: Material's own colour system grows
 * every role - surfaces, containers, outlines - from their colours, readable in both.
 */
internal class CustomColorScheme(theme: CustomTheme, contrast: Double = 0.0) : BaseColorScheme() {
    override val lightScheme = buildScheme(theme, dark = false, contrast)
    override val darkScheme = buildScheme(theme, dark = true, contrast)

    companion object {
        // Building a scheme is real work: each theme's is built once and kept (a few at most -
        // the one in use, and the picker's previews).
        private val built = object : LinkedHashMap<CustomTheme, CustomColorScheme>(8, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CustomTheme, CustomColorScheme>?) =
                size > 16
        }

        /** [theme]'s schemes, built the first time they're asked for. */
        @Synchronized
        fun of(theme: CustomTheme): CustomColorScheme = built.getOrPut(theme) { CustomColorScheme(theme) }

        @SuppressLint("RestrictedApi")
        fun buildScheme(theme: CustomTheme, dark: Boolean, contrast: Double): ColorScheme {
            val source = Hct.fromInt(theme.primary)
            val base: DynamicScheme = when (theme.style) {
                CustomThemeStyle.BALANCED -> SchemeTonalSpot(source, dark, contrast)
                CustomThemeStyle.VIBRANT -> SchemeVibrant(source, dark, contrast)
                CustomThemeStyle.EXPRESSIVE -> SchemeExpressive(source, dark, contrast)
                CustomThemeStyle.FAITHFUL -> SchemeFidelity(source, dark, contrast)
            }
            // The colours they chose for the other roles, in place of those that follow from the main one.
            val scheme = if (theme.secondary == null && theme.tertiary == null && theme.neutral == null) {
                base
            } else {
                DynamicScheme(
                    source,
                    base.variant,
                    dark,
                    contrast,
                    base.primaryPalette,
                    theme.secondary?.let(TonalPalette::fromInt) ?: base.secondaryPalette,
                    theme.tertiary?.let(TonalPalette::fromInt) ?: base.tertiaryPalette,
                    theme.neutral?.let { neutralPalette(it, chroma = 6.0) } ?: base.neutralPalette,
                    theme.neutral?.let { neutralPalette(it, chroma = 10.0) } ?: base.neutralVariantPalette,
                )
            }
            return scheme.toColorScheme()
        }

        /** Backgrounds tinted with [color]'s hue, kept quiet enough to read on. */
        @SuppressLint("RestrictedApi")
        private fun neutralPalette(color: Int, chroma: Double): TonalPalette {
            val hct = Hct.fromInt(color)
            return TonalPalette.fromHueAndChroma(hct.hue, minOf(hct.chroma, chroma))
        }
    }
}

/** Every Material role of this scheme, for Compose. */
@SuppressLint("RestrictedApi")
internal fun DynamicScheme.toColorScheme(): ColorScheme {
    val colors = MaterialDynamicColors()
    fun argb(color: com.google.android.material.color.utilities.DynamicColor) = Color(color.getArgb(this))
    return ColorScheme(
        primary = argb(colors.primary()),
        onPrimary = argb(colors.onPrimary()),
        primaryContainer = argb(colors.primaryContainer()),
        onPrimaryContainer = argb(colors.onPrimaryContainer()),
        inversePrimary = argb(colors.inversePrimary()),
        secondary = argb(colors.secondary()),
        onSecondary = argb(colors.onSecondary()),
        secondaryContainer = argb(colors.secondaryContainer()),
        onSecondaryContainer = argb(colors.onSecondaryContainer()),
        tertiary = argb(colors.tertiary()),
        onTertiary = argb(colors.onTertiary()),
        tertiaryContainer = argb(colors.tertiaryContainer()),
        onTertiaryContainer = argb(colors.onTertiaryContainer()),
        background = argb(colors.background()),
        onBackground = argb(colors.onBackground()),
        surface = argb(colors.surface()),
        onSurface = argb(colors.onSurface()),
        surfaceVariant = argb(colors.surfaceVariant()),
        onSurfaceVariant = argb(colors.onSurfaceVariant()),
        surfaceTint = argb(colors.surfaceTint()),
        inverseSurface = argb(colors.inverseSurface()),
        inverseOnSurface = argb(colors.inverseOnSurface()),
        error = argb(colors.error()),
        onError = argb(colors.onError()),
        errorContainer = argb(colors.errorContainer()),
        onErrorContainer = argb(colors.onErrorContainer()),
        outline = argb(colors.outline()),
        outlineVariant = argb(colors.outlineVariant()),
        scrim = Color.Black,
        surfaceBright = argb(colors.surfaceBright()),
        surfaceDim = argb(colors.surfaceDim()),
        surfaceContainer = argb(colors.surfaceContainer()),
        surfaceContainerHigh = argb(colors.surfaceContainerHigh()),
        surfaceContainerHighest = argb(colors.surfaceContainerHighest()),
        surfaceContainerLow = argb(colors.surfaceContainerLow()),
        surfaceContainerLowest = argb(colors.surfaceContainerLowest()),
    )
}
