package eu.kanade.domain.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.aniyomi.AYMR

/** How a series' screen opens from its cover. */
enum class SeriesTransition(val titleRes: StringResource) {
    /** A water droplet: the screen spreads in a circle from where you tapped, with a ripple at its edge. */
    DROPLET(AYMR.strings.series_transition_droplet),

    /** The screen thaws in: from a frosted blur to sharp, settling from slightly larger. */
    FROST(AYMR.strings.series_transition_frost),

    /** The screen rises from below, like a bubble coming up through the lake. */
    RISE(AYMR.strings.series_transition_rise),

    /** The app's usual sliding transition. */
    STANDARD(AYMR.strings.series_transition_standard),
}

/**
 * Baikal's visual effects, as currently enabled: each one on only where both its own switch and
 * the master switch are. Settings > Appearance > Baikal visual effects.
 */
@Immutable
data class BaikalEffects(
    val frostedIce: Boolean = false,
    val coverTilt: Boolean = false,
    val seriesTransition: SeriesTransition = SeriesTransition.STANDARD,
)

val LocalBaikalEffects = staticCompositionLocalOf { BaikalEffects() }
