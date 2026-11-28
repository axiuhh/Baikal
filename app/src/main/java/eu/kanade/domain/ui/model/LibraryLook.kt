package eu.kanade.domain.ui.model

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.aniyomi.AYMR

/** How round library covers' corners are. */
enum class CoverCorners(val titleRes: StringResource, val radius: Dp) {
    SHARP(AYMR.strings.cover_corners_sharp, 0.dp),
    ROUNDED(AYMR.strings.cover_corners_rounded, 4.dp),
    ROUND(AYMR.strings.cover_corners_round, 12.dp),
}

/** The space between covers in the library's grids. */
enum class GridSpacing(val titleRes: StringResource, val spacing: Dp) {
    COMPACT(AYMR.strings.grid_spacing_compact, 1.dp),
    NORMAL(AYMR.strings.grid_spacing_normal, 4.dp),
    AIRY(AYMR.strings.grid_spacing_airy, 10.dp),
}
