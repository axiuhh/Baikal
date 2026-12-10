package eu.kanade.tachiyomi.ui.player

import androidx.window.layout.DisplayFeature
import androidx.window.layout.FoldingFeature

/**
 * A foldable propped half open like a laptop, the fold running across the player: the video goes on
 * the top half, above [hingeTop], and the controls on the bottom half, below [hingeBottom]. Both are
 * in the player window's pixels, from its top.
 */
data class TabletopSplit(val hingeTop: Int, val hingeBottom: Int)

/**
 * The split for [features] - the player window's - when it's half folded with the fold across it,
 * or null when it isn't: flat, folded shut, or folded down the middle like a book.
 */
fun tabletopSplit(features: List<DisplayFeature>): TabletopSplit? {
    val fold = features.filterIsInstance<FoldingFeature>().firstOrNull {
        it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL
    } ?: return null
    val bounds = fold.bounds
    // A fold off the top of the window (as when the player only covers part of the screen) isn't one
    // to split at.
    if (bounds.top <= 0 || bounds.bottom < bounds.top) return null
    return TabletopSplit(hingeTop = bounds.top, hingeBottom = bounds.bottom)
}
