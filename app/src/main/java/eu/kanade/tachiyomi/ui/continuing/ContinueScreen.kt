package eu.kanade.tachiyomi.ui.continuing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.relativeDateTimeText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.entries.components.downloadInRow
import eu.kanade.presentation.entries.components.rememberEntryRowFocus
import eu.kanade.presentation.entries.components.rightToDownload
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.library.resumeAnime
import eu.kanade.tachiyomi.ui.library.resumeManga
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.Badge
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * Everything on the go - read or watched a little, with more to go - newest first, to pick up. Hold
 * one to pick it, and others, to take off; some can be kept off for good.
 */
object ContinueScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel { ContinueScreenModel() }
        val state by screenModel.state.collectAsState()
        val snackbar = remember { SnackbarHostState() }
        var confirmClear by remember { mutableStateOf(false) }
        var confirmRemove by remember { mutableStateOf(false) }
        var showExcluded by remember { mutableStateOf(false) }
        // The series picked - held, then tapped - by key.
        var selected by remember { mutableStateOf(emptySet<String>()) }
        val picked = state.items.filter { it.hiddenKey in selected }
        val clearedText = stringResource(AYMR.strings.continue_cleared)
        val undoText = stringResource(MR.strings.action_undo)

        // Off the page - and some kept off for good - with a moment to change one's mind.
        fun remove(items: List<ContinueItem>, message: String, exclude: Set<String> = emptySet()) {
            screenModel.remove(items, exclude)
            selected = emptySet()
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(message, actionLabel = undoText, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) screenModel.restore(items, exclude)
            }
        }
        val removedText = stringResource(AYMR.strings.shelf_removed, picked.size)
        ShelfBackHandler(picking = selected.isNotEmpty()) { selected = emptySet() }

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(AYMR.strings.label_continue),
                    navigateUp = navigator::pop,
                    actions = {
                        ContinueSortAction(newFirst = state.newFirst, onNewFirst = screenModel::setNewFirst)
                        if (state.items.isNotEmpty()) {
                            IconButton(onClick = { confirmClear = true }) {
                                Icon(
                                    Icons.Outlined.ClearAll,
                                    contentDescription = stringResource(AYMR.strings.continue_clear_all),
                                )
                            }
                        }
                        ShelfExcludedAction { showExcluded = true }
                    },
                    actionModeCounter = selected.size,
                    onCancelActionMode = { selected = emptySet() },
                    actionModeActions = {
                        ShelfPickingActions(
                            onSelectAll = { selected = state.shown.map { it.hiddenKey }.toSet() },
                            onRemove = { confirmRemove = true },
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            when {
                state.loading -> LoadingScreen(Modifier.padding(padding))
                state.items.isEmpty() -> EmptyScreen(
                    message = stringResource(AYMR.strings.continue_empty),
                    modifier = Modifier.padding(padding),
                    face = CONTINUE_EMPTY_FACE,
                )
                else -> ContinueList(
                    state = state,
                    padding = padding,
                    onFilter = screenModel::setFilter,
                    onOpen = { item ->
                        navigator.push(if (item.isAnime) AnimeScreen(item.id) else MangaScreen(item.id))
                    },
                    selected = selected,
                    onToggle = { item ->
                        selected =
                            if (item.hiddenKey in selected) selected - item.hiddenKey else selected + item.hiddenKey
                    },
                    onResume = { item ->
                        scope.launch {
                            if (item.isAnime) resumeAnime(context, item.id) else resumeManga(context, item.id)
                        }
                    },
                )
            }
        }

        if (confirmRemove && picked.isNotEmpty()) {
            ShelfRemoveDialog(
                shelf = stringResource(AYMR.strings.label_continue),
                comesBack = stringResource(AYMR.strings.continue_remove_comes_back),
                picked = picked.map { ShelfEntry(it.hiddenKey, it.title) },
                onConfirm = { exclude ->
                    confirmRemove = false
                    remove(picked, removedText, exclude)
                },
                onDismiss = { confirmRemove = false },
            )
        }
        if (showExcluded) {
            ShelfExcludedDialog(
                shelf = stringResource(AYMR.strings.label_continue),
                entries = state.excluded,
                onInclude = screenModel::include,
                onDismiss = { showExcluded = false },
            )
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text(stringResource(AYMR.strings.continue_clear_all)) },
                text = { Text(stringResource(AYMR.strings.continue_clear_all_summary)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmClear = false
                            remove(state.shown, clearedText)
                        },
                    ) { Text(stringResource(AYMR.strings.continue_clear)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text(stringResource(MR.strings.action_cancel)) }
                },
            )
        }
    }
}

/** Continue's order: most recently read or watched first, or those with something new first. */
@Composable
private fun ContinueSortAction(newFirst: Boolean, onNewFirst: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag("continue_sort")) {
            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = stringResource(AYMR.strings.continue_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(
                false to AYMR.strings.continue_sort_recent,
                true to AYMR.strings.continue_sort_new,
            ).forEach { (option, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        onNewFirst(option)
                        open = false
                    },
                    trailingIcon = {
                        if (newFirst == option) Icon(Icons.Outlined.Check, contentDescription = null)
                    },
                    modifier = Modifier.testTag(if (option) "continue_sort_new" else "continue_sort_recent"),
                )
            }
        }
    }
}

/** Nerpa, looking about: nothing on the go yet. */
const val CONTINUE_EMPTY_FACE = "(•⩊•)っ)3 ?"

@Composable
internal fun ContinueList(
    state: ContinueScreenModel.State,
    padding: PaddingValues,
    onFilter: (ContinueFilter) -> Unit,
    onOpen: (ContinueItem) -> Unit,
    onResume: (ContinueItem) -> Unit,
    selected: Set<String> = emptySet(),
    onToggle: (ContinueItem) -> Unit = {},
) {
    LazyColumn(contentPadding = padding, modifier = Modifier.testTag("continue_list")) {
        item(key = "filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                listOf(
                    ContinueFilter.ALL to AYMR.strings.continue_all,
                    ContinueFilter.ANIME to AYMR.strings.label_anime,
                    ContinueFilter.MANGA to AYMR.strings.label_manga,
                ).forEach { (filter, label) ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilter(filter) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
        items(state.shown, key = { "${it.isAnime}-${it.id}" }) { item ->
            ContinueRow(
                item,
                selected = item.hiddenKey in selected,
                picking = selected.isNotEmpty(),
                onOpen = { onOpen(item) },
                onResume = { onResume(item) },
                onToggle = { onToggle(item) },
            )
        }
    }
}

@Composable
private fun ContinueRow(
    item: ContinueItem,
    selected: Boolean,
    picking: Boolean,
    onOpen: () -> Unit,
    onResume: () -> Unit,
    onToggle: () -> Unit,
) {
    // A controller: right from the row to its Watch or Read button, left back again.
    val focus = rememberEntryRowFocus()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rightToDownload(focus)
            .shelfRow(selected = selected, picking = picking, onOpen = onOpen, onToggle = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("continue_item"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCover.Book(data = item.cover, modifier = Modifier.height(96.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.hasNew) {
                // Something's come out since it was last read or watched.
                Badge(
                    text = stringResource(
                        if (item.isAnime) AYMR.strings.continue_new_episode else AYMR.strings.continue_new_chapter,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.testTag("continue_new"),
                )
            }
            Text(
                text = stringResource(
                    if (item.isAnime) AYMR.strings.continue_progress_anime else AYMR.strings.continue_progress_manga,
                    item.done,
                    item.total,
                    item.left,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { item.progress },
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                drawStopIndicator = {},
            )
            if (item.lastActivity > 0) {
                Text(
                    text = relativeDateTimeText(item.lastActivity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onResume,
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.downloadInRow(focus),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(stringResource(if (item.isAnime) AYMR.strings.action_watch_anime else AYMR.strings.action_read_manga))
        }
    }
}
