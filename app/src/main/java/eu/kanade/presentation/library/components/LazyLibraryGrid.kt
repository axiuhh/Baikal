package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.LocalBaikalEffects
import tachiyomi.presentation.core.components.FastScrollLazyVerticalGrid
import tachiyomi.presentation.core.components.material.FrostEmphasis
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
internal fun LazyLibraryGrid(
    modifier: Modifier = Modifier,
    columns: Int,
    contentPadding: PaddingValues,
    content: LazyGridScope.() -> Unit,
) {
    val uiPreferences = remember { Injekt.get<UiPreferences>() }
    val corners by uiPreferences.libraryCoverCorners().collectAsState()
    val spacing by uiPreferences.libraryGridSpacing().collectAsState()
    val coverTilt = LocalBaikalEffects.current.coverTilt
    val look = remember(corners, spacing, coverTilt) { LibraryLook(corners.radius, spacing.spacing, coverTilt) }

    // 3D cover tilt: the grid follows the finger and tilts whichever cover it's over.
    val tiltState = if (coverTilt) remember { CoverTiltState() } else null

    CompositionLocalProvider(LocalLibraryLook provides look, LocalCoverTilt provides tiltState) {
        FastScrollLazyVerticalGrid(
            columns = if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns),
            modifier = if (tiltState != null) modifier.coverTiltTracking(tiltState) else modifier,
            contentPadding = contentPadding + PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(look.gridSpacing),
            horizontalArrangement = Arrangement.spacedBy(look.gridSpacing),
            content = content,
        )
    }
}

fun LazyGridScope.globalSearchItem(
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    if (!searchQuery.isNullOrEmpty()) {
        item(
            span = { GridItemSpan(maxLineSpan) },
            contentType = { "library_global_search_item" },
        ) {
            GlobalSearchItem(
                searchQuery = searchQuery,
                onClick = onGlobalSearchClicked,
            )
        }
    }
}

/** The library's Frosted Ice, as set in Settings > Appearance > Library frost. */
@Composable
fun libraryFrostEmphasis(): FrostEmphasis = FrostEmphasis(strength = LocalBaikalEffects.current.libraryFrost.strength)
