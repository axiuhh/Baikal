package eu.kanade.tachiyomi.ui.continuing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.core.common.preference.Preference
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.selectedBackground

/*
 * What Continue and Completed share - the shelves of the series on the go and the series finished:
 * holding one to pick it and others, taking the picked off, and keeping some off a page for good -
 * each page its own: a series not done yet can be kept off Completed and still be on Continue.
 */

/** A series by its kind and id, "a:<id>" or "m:<id>", and its title: for the excluded list. */
data class ShelfEntry(val key: String, val title: String)

/** The key a series is kept under: its kind and id. */
fun shelfKey(isAnime: Boolean, id: Long): String = "${if (isAnime) "a" else "m"}:$id"

/** A set of "key:when" - series taken off a shelf, and when - as each key and when. */
internal fun parseHidden(entries: Set<String>): Map<String, Long> = entries.mapNotNull { entry ->
    val at = entry.lastIndexOf(':')
    if (at <= 0) return@mapNotNull null
    entry.substring(0, at) to (entry.substring(at + 1).toLongOrNull() ?: return@mapNotNull null)
}.toMap()

/** Takes [keys] off the shelf this set is for, as of [now]. */
internal fun Preference<Set<String>>.hide(keys: Collection<String>, now: Long = System.currentTimeMillis()) {
    val kept = get().filterNot { entry -> keys.any { entry.startsWith("$it:") } }
    set((kept + keys.map { "$it:$now" }).toSet())
}

/** Puts [keys] back on the shelf this set is for. */
internal fun Preference<Set<String>>.unhide(keys: Collection<String>) {
    set(get().filterNot { entry -> keys.any { entry.startsWith("$it:") } }.toSet())
}

/** A row on a shelf: tap to open, or - picking - to pick; hold to start picking. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.shelfRow(selected: Boolean, picking: Boolean, onOpen: () -> Unit, onToggle: () -> Unit): Modifier =
    this
        .selectedBackground(selected)
        .combinedClickable(
            onClick = { if (picking) onToggle() else onOpen() },
            onLongClick = onToggle,
        )

/** The picking bar's actions: all of them, and take the picked off. */
@Composable
fun ShelfPickingActions(onSelectAll: () -> Unit, onRemove: () -> Unit) {
    IconButton(onClick = onSelectAll) {
        Icon(Icons.Outlined.SelectAll, contentDescription = stringResource(MR.strings.action_select_all))
    }
    IconButton(onClick = onRemove, modifier = Modifier.testTag("shelf_remove")) {
        Icon(Icons.Outlined.Delete, contentDescription = stringResource(MR.strings.action_remove))
    }
}

/** The excluded list, from the bar's menu. */
@Composable
fun ShelfExcludedAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.VisibilityOff, contentDescription = stringResource(AYMR.strings.shelf_excluded))
    }
}

/** Back while picking stops picking. */
@Composable
fun ShelfBackHandler(picking: Boolean, onCancel: () -> Unit) {
    BackHandler(enabled = picking, onBack = onCancel)
}

/**
 * Taking the picked series off [shelf], with a choice for each: keep it off [shelf] for good - just
 * this page. [onConfirm] gets the keys of those to keep off.
 */
@Composable
fun ShelfRemoveDialog(
    shelf: String,
    comesBack: String,
    picked: List<ShelfEntry>,
    onConfirm: (excluded: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var excluded by remember { mutableStateOf(emptySet<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(AYMR.strings.shelf_remove_title, picked.size, shelf)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(comesBack, style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(AYMR.strings.shelf_exclude_heading, shelf),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp),
                )
                picked.forEach { entry ->
                    val checked = entry.key in excluded
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { excluded = if (checked) excluded - entry.key else excluded + entry.key }
                            .testTag("shelf_exclude_${entry.key}"),
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(
                            entry.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(excluded) }) { Text(stringResource(MR.strings.action_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}

/** The series kept off [shelf], each to put back. */
@Composable
fun ShelfExcludedDialog(
    shelf: String,
    entries: List<ShelfEntry>,
    onInclude: (ShelfEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(AYMR.strings.shelf_excluded)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(AYMR.strings.shelf_excluded_summary, shelf),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                if (entries.isEmpty()) {
                    Text(
                        stringResource(AYMR.strings.shelf_excluded_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                entries.forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            entry.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onInclude(entry) }) {
                            Text(stringResource(AYMR.strings.shelf_show_again))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_ok)) }
        },
    )
}
