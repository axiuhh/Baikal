package eu.kanade.presentation.entries.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.launch

/**
 * For a series' Start / Resume button: a controller's down from it goes into the chapters or
 * episodes - the list scrolls to the first, and it takes focus - and from there the d-pad runs
 * down the list as far as it goes. Nothing lies below the button for focus to find by itself.
 *
 * [firstEntryIndex] is where the first chapter or episode is in the list, or null without any;
 * [scrollTo] brings an index into view; [firstEntry] is on the first chapter or episode.
 */
@Composable
fun Modifier.downIntoEntries(
    firstEntryIndex: () -> Int?,
    scrollTo: suspend (Int) -> Unit,
    firstEntry: FocusRequester,
): Modifier {
    val scope = rememberCoroutineScope()
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || event.key != Key.DirectionDown) return@onPreviewKeyEvent false
        val index = firstEntryIndex() ?: return@onPreviewKeyEvent false
        scope.launch {
            scrollTo(index)
            // Laid out where it's been scrolled to, it can take focus.
            withFrameNanos { }
            firstEntry.requestFocus()
        }
        true
    }
}
