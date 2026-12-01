package eu.kanade.presentation.library.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import eu.kanade.tachiyomi.util.system.GamepadKeys

/** A controller's L1 and R1 turn the library's categories, while it's showing. */
@Composable
fun GamepadCategoryPaging(pagerState: PagerState) {
    LaunchedEffect(pagerState) {
        GamepadKeys.shortcuts.collect { shortcut ->
            GamepadKeys.categoryTarget(shortcut, pagerState.currentPage, pagerState.pageCount)
                ?.let { pagerState.animateScrollToPage(it) }
        }
    }
}
