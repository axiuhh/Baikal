package eu.kanade.tachiyomi.ui.completed

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.relativeDateTimeText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.library.components.BAIKAL_SEAL_DELIGHTED
import eu.kanade.presentation.library.components.NERPA_STARRY
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.continuing.ShelfBackHandler
import eu.kanade.tachiyomi.ui.continuing.ShelfEntry
import eu.kanade.tachiyomi.ui.continuing.ShelfExcludedAction
import eu.kanade.tachiyomi.ui.continuing.ShelfExcludedDialog
import eu.kanade.tachiyomi.ui.continuing.ShelfPickingActions
import eu.kanade.tachiyomi.ui.continuing.ShelfRemoveDialog
import eu.kanade.tachiyomi.ui.continuing.shelfRow
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * Everything finished - every chapter read, every episode watched - each with its gold star and
 * when it was finished, and Nerpa pleased about it all. Hold one to pick it, and others, to take
 * off; some can be kept off for good.
 */
object CompletedScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel { CompletedScreenModel() }
        val state by screenModel.state.collectAsState()
        val snackbar = remember { SnackbarHostState() }
        var selected by remember { mutableStateOf(emptySet<String>()) }
        var confirmRemove by remember { mutableStateOf(false) }
        var showExcluded by remember { mutableStateOf(false) }
        val picked = state.items.filter { it.hiddenKey in selected }
        val removedText = stringResource(AYMR.strings.shelf_removed, picked.size)
        val undoText = stringResource(MR.strings.action_undo)
        ShelfBackHandler(picking = selected.isNotEmpty()) { selected = emptySet() }

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(AYMR.strings.label_completed),
                    navigateUp = navigator::pop,
                    actions = { ShelfExcludedAction { showExcluded = true } },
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
                    message = stringResource(AYMR.strings.completed_empty),
                    modifier = Modifier.padding(padding),
                    face = COMPLETED_EMPTY_FACE,
                )
                else -> CompletedList(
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
                )
            }
        }

        if (confirmRemove && picked.isNotEmpty()) {
            ShelfRemoveDialog(
                shelf = stringResource(AYMR.strings.label_completed),
                comesBack = stringResource(AYMR.strings.completed_remove_comes_back),
                picked = picked.map { ShelfEntry(it.hiddenKey, it.title) },
                onConfirm = { exclude ->
                    confirmRemove = false
                    val items = picked
                    screenModel.remove(items, exclude)
                    selected = emptySet()
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(removedText, undoText, duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) screenModel.restore(items, exclude)
                    }
                },
                onDismiss = { confirmRemove = false },
            )
        }
        if (showExcluded) {
            ShelfExcludedDialog(
                shelf = stringResource(AYMR.strings.label_completed),
                entries = state.excluded,
                onInclude = screenModel::include,
                onDismiss = { showExcluded = false },
            )
        }
    }
}

/** Nerpa, waiting on the first star. */
const val COMPLETED_EMPTY_FACE = "(•⩊•)っ)3 ☆"

/** The gold of an earned star. */
internal val StarGold = Color(0xFFFFC83D)

@Composable
internal fun CompletedList(
    state: CompletedScreenModel.State,
    padding: PaddingValues,
    onFilter: (CompletedFilter) -> Unit,
    onOpen: (CompletedItem) -> Unit,
    selected: Set<String> = emptySet(),
    onToggle: (CompletedItem) -> Unit = {},
) {
    LazyColumn(contentPadding = padding, modifier = Modifier.testTag("completed_list")) {
        item(key = "summary") { CompletedSummary(state) }
        item(key = "filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                listOf(
                    CompletedFilter.ALL to AYMR.strings.continue_all,
                    CompletedFilter.ANIME to AYMR.strings.label_anime,
                    CompletedFilter.MANGA to AYMR.strings.manga,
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
            CompletedRow(
                item,
                selected = item.hiddenKey in selected,
                picking = selected.isNotEmpty(),
                onOpen = { onOpen(item) },
                onToggle = { onToggle(item) },
            )
        }
    }
}

/** How many are finished, what that comes to - and Nerpa, pleased, beside it. */
@Composable
private fun CompletedSummary(state: CompletedScreenModel.State) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("completed_summary"),
    ) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(AYMR.strings.completed_count, state.items.size),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(AYMR.strings.completed_totals, state.episodes, state.chapters),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HappyNerpa()
    }
}

/**
 * Nerpa, delighted, bobbing - and starry-eyed now and then. Both faces are laid out, one hidden, so
 * the space Nerpa takes is the same whichever is showing: nothing beside it moves as it changes.
 */
@Composable
private fun HappyNerpa() {
    val transition = rememberInfiniteTransition(label = "nerpa")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob",
    )
    // Three beats: delighted, delighted, starry-eyed.
    val beat by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(4_800, easing = LinearEasing)),
        label = "beat",
    )
    val starry = beat >= 2f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer { translationY = bob * density }
            .testTag("completed_nerpa")
            .clearAndSetSemantics {},
    ) {
        Text(
            BAIKAL_SEAL_DELIGHTED,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.alpha(if (starry) 0f else 1f),
        )
        Text(
            NERPA_STARRY,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.alpha(if (starry) 1f else 0f),
        )
    }
}

/** One finished series: its cover, all of it done, when - and its star. */
@Composable
private fun CompletedRow(
    item: CompletedItem,
    selected: Boolean,
    picking: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .shelfRow(selected = selected, picking = picking, onOpen = onOpen, onToggle = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("completed_item"),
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
            Text(
                text = stringResource(
                    if (item.isAnime) AYMR.strings.completed_all_episodes else AYMR.strings.completed_all_chapters,
                    item.total,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.finishedAt > 0) {
                Text(
                    text = stringResource(AYMR.strings.completed_unlocked, relativeDateTimeText(item.finishedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.ongoing) {
                Text(
                    text = stringResource(AYMR.strings.completed_more_coming),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(32.dp))
    }
}
