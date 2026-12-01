package eu.kanade.presentation.entries.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester

/*
 * A chapter or episode row and its download button, for a controller. The button sits inside the
 * row, and focus never looks inside what it's leaving: right from the row has to be pointed at it,
 * and left from it back at the row.
 */

/** A row's way to its download button and back. */
class EntryRowFocus {
    val row = FocusRequester()
    val download = FocusRequester()
}

/** The [EntryRowFocus] of the row being laid out, for its download button. */
val LocalEntryRowFocus = staticCompositionLocalOf<EntryRowFocus?> { null }

@Composable
fun rememberEntryRowFocus(): EntryRowFocus = remember { EntryRowFocus() }

/** On a row, before its click: right goes to its download button. */
fun Modifier.rightToDownload(focus: EntryRowFocus): Modifier = this
    .focusRequester(focus.row)
    .focusProperties { right = focus.download }

/** On a download button, before its click: left goes back to its row. */
fun Modifier.downloadInRow(focus: EntryRowFocus?): Modifier = if (focus == null) {
    this
} else {
    this
        .focusRequester(focus.download)
        .focusProperties { left = focus.row }
}
