package eu.kanade.presentation.entries.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.animesource.model.FetchType
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ItemHeader(
    enabled: Boolean,
    itemCount: Int?,
    missingItemsCount: Int,
    onClick: () -> Unit,
    isManga: Boolean,
    modifier: Modifier = Modifier,
    fetchType: FetchType = FetchType.Episodes,
    trailing: (@Composable () -> Unit)? = null,
) {
    // The header and the button beside it side by side - not one inside the other - so a
    // controller can move from one to the other.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = if (trailing == null) 0.dp else ENTRY_ROW_END_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemHeaderText(
            itemCount = itemCount,
            missingItemsCount = missingItemsCount,
            isManga = isManga,
            fetchType = fetchType,
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(start = 16.dp, end = if (trailing == null) 16.dp else 8.dp, top = 4.dp, bottom = 4.dp),
        )
        trailing?.invoke()
    }
}

/** A chapter or episode row's end padding - the download button's distance from the edge. */
private val ENTRY_ROW_END_PADDING = 8.dp

/**
 * To the end of a series' chapters or episodes, from their header: "Jump to bottom", its arrows
 * lined up with the download buttons in the rows below. [onClick] from [rememberJumpToBottom].
 */
@Composable
fun JumpToBottomButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onClick)
            .padding(start = 12.dp)
            .testTag("jump_to_bottom"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(AYMR.strings.action_jump_to_bottom),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        // As wide as a download button, the arrows where its icon is.
        Box(Modifier.size(DOWNLOAD_BUTTON_SIZE), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.KeyboardDoubleArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * What "Jump to bottom" does: [scrollToEnd], and with a controller, focus onto [landOn] - the last
 * chapter or episode. Remembered by the screen, not the button: the button's row scrolls away and
 * can be let go mid-jump, and its focus with it - which the system then hands to the top bar.
 */
@Composable
fun rememberJumpToBottom(scrollToEnd: suspend () -> Unit, landOn: FocusRequester): () -> Unit {
    val scope = rememberCoroutineScope()
    val inputMode = LocalInputModeManager.current
    val currentScroll by rememberUpdatedState(scrollToEnd)
    return remember(landOn) {
        {
            scope.launch {
                currentScroll()
                if (inputMode.inputMode != InputMode.Keyboard) return@launch
                // Once the list has laid the last one out where it's scrolled to - and again for a
                // few frames, in case anything took focus on the way down.
                var frames = 0
                var landed = 0
                while (frames < 12 && landed < 3) {
                    withFrameNanos { }
                    frames++
                    if (runCatching { landOn.requestFocus() }.getOrDefault(false)) landed++
                }
            }
        }
    }
}

/** A chapter or episode's download button: Material's icon button size. */
private val DOWNLOAD_BUTTON_SIZE = 40.dp

@Composable
private fun ItemHeaderText(
    itemCount: Int?,
    missingItemsCount: Int,
    isManga: Boolean,
    fetchType: FetchType,
    modifier: Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = if (itemCount == null) {
                val count = if (isManga) MR.strings.chapters else AYMR.strings.episodes
                stringResource(count)
            } else {
                val pluralCount = if (isManga) {
                    MR.plurals.manga_num_chapters
                } else {
                    when (fetchType) {
                        FetchType.Seasons -> AYMR.plurals.anime_num_seasons
                        FetchType.Episodes -> AYMR.plurals.anime_num_episodes
                    }
                }
                pluralStringResource(pluralCount, count = itemCount, itemCount)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        MissingItemsWarning(missingItemsCount)
    }
}

@Composable
private fun MissingItemsWarning(count: Int) {
    if (count == 0) {
        return
    }

    Text(
        text = pluralStringResource(AYMR.plurals.missing_items, count = count, count),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error.copy(alpha = SECONDARY_ALPHA),
    )
}
