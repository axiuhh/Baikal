package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.ui.browse.migration.BulkMigration
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * Migrating every entry of one source to another: pick the new source, what to carry over, then
 * follow the entries as they're matched and moved. Shared by the anime and manga sides, which
 * supply their own list of sources to pick from.
 */
@Composable
fun BulkMigrationScreen(
    state: BulkMigration.State,
    navigateUp: () -> Unit,
    sourcePicker: LazyListScope.() -> Unit,
    flagTitles: List<StringResource>,
    initialFlags: List<Boolean>,
    onDismissOptions: () -> Unit,
    onStart: (selectedFlags: List<Boolean>, keepOld: Boolean) -> Unit,
    onStop: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(AYMR.strings.action_bulk_migrate),
                subtitle = state.fromSourceName,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        when {
            state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
            state.entries.isEmpty() -> EmptyScreen(
                stringRes = MR.strings.empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            else -> when (val phase = state.phase) {
                BulkMigration.Phase.PickSource, is BulkMigration.Phase.Options -> {
                    SourcePickerContent(contentPadding, state, sourcePicker)
                    if (phase is BulkMigration.Phase.Options) {
                        OptionsDialog(
                            target = phase.target,
                            count = state.entries.size,
                            flagTitles = flagTitles,
                            initialFlags = initialFlags,
                            onDismissRequest = onDismissOptions,
                            onStart = onStart,
                        )
                    }
                }
                is BulkMigration.Phase.Running -> ProgressContent(
                    contentPadding = contentPadding,
                    state = state,
                    target = phase.target,
                    running = true,
                    stopped = false,
                    onStop = onStop,
                    onDone = navigateUp,
                )
                is BulkMigration.Phase.Done -> ProgressContent(
                    contentPadding = contentPadding,
                    state = state,
                    target = phase.target,
                    running = false,
                    stopped = phase.stopped,
                    onStop = onStop,
                    onDone = navigateUp,
                )
            }
        }
    }
}

@Composable
private fun SourcePickerContent(
    contentPadding: PaddingValues,
    state: BulkMigration.State,
    sourcePicker: LazyListScope.() -> Unit,
) {
    LazyColumn(contentPadding = contentPadding) {
        item {
            Text(
                text = stringResource(
                    AYMR.strings.bulk_migrate_pick_source_summary,
                    state.entries.size,
                    state.fromSourceName,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = MaterialTheme.padding.medium,
                    vertical = MaterialTheme.padding.small,
                ),
            )
        }
        sourcePicker()
    }
}

@Composable
private fun OptionsDialog(
    target: BulkMigration.Target,
    count: Int,
    flagTitles: List<StringResource>,
    initialFlags: List<Boolean>,
    onDismissRequest: () -> Unit,
    onStart: (selectedFlags: List<Boolean>, keepOld: Boolean) -> Unit,
) {
    val selected = remember { initialFlags.toMutableStateList() }
    var keepOld by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(AYMR.strings.bulk_migrate_options_title, count, target.name)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(MR.strings.migration_dialog_what_to_include),
                    style = MaterialTheme.typography.labelLarge,
                )
                flagTitles.forEachIndexed { index, title ->
                    LabeledCheckbox(
                        label = stringResource(title),
                        checked = selected[index],
                        onCheckedChange = { selected[index] = it },
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.padding.small))
                LabeledCheckbox(
                    label = stringResource(AYMR.strings.bulk_migrate_keep_old),
                    checked = keepOld,
                    onCheckedChange = { keepOld = it },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(selected.toList(), keepOld) }) {
                Text(text = stringResource(if (keepOld) MR.strings.copy else MR.strings.migrate))
            }
        },
    )
}

@Composable
private fun ProgressContent(
    contentPadding: PaddingValues,
    state: BulkMigration.State,
    target: BulkMigration.Target,
    running: Boolean,
    stopped: Boolean,
    onStop: () -> Unit,
    onDone: () -> Unit,
) {
    val total = state.entries.size
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = when {
                    running -> stringResource(AYMR.strings.bulk_migrate_progress, state.finished, total, target.name)
                    else -> stringResource(AYMR.strings.bulk_migrate_done, state.migrated, total, target.name)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else state.finished.toFloat() / total },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!running) {
                if (stopped) {
                    Text(
                        text = stringResource(AYMR.strings.bulk_migrate_stopped),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (state.migrated < total) {
                    Text(
                        text = stringResource(AYMR.strings.bulk_migrate_done_left, state.fromSourceName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(state.entries, key = { it.id }) { entry -> EntryRow(entry) }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.padding.medium),
            horizontalArrangement = Arrangement.End,
        ) {
            if (running) {
                OutlinedButton(onClick = onStop) {
                    Text(text = stringResource(AYMR.strings.bulk_migrate_stop))
                }
            } else {
                Button(onClick = onDone) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: BulkMigration.Entry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        StatusIcon(entry.status)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = statusText(entry),
                style = MaterialTheme.typography.bodySmall,
                color = when (entry.status) {
                    BulkMigration.Status.FAILED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusIcon(status: BulkMigration.Status) {
    val modifier = Modifier.size(24.dp)
    when (status) {
        BulkMigration.Status.SEARCHING, BulkMigration.Status.MIGRATING ->
            CircularProgressIndicator(modifier = modifier.padding(2.dp), strokeWidth = 2.dp)
        BulkMigration.Status.WAITING ->
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = modifier)
        BulkMigration.Status.MIGRATED ->
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = modifier,
                tint = MaterialTheme.colorScheme.primary,
            )
        BulkMigration.Status.NOT_FOUND, BulkMigration.Status.SKIPPED ->
            @Suppress("DEPRECATION")
            Icon(Icons.Outlined.HelpOutline, contentDescription = null, modifier = modifier)
        BulkMigration.Status.FAILED ->
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = modifier,
                tint = MaterialTheme.colorScheme.error,
            )
    }
}

@Composable
private fun statusText(entry: BulkMigration.Entry): String = when (entry.status) {
    BulkMigration.Status.WAITING -> stringResource(AYMR.strings.bulk_migrate_status_waiting)
    BulkMigration.Status.SEARCHING -> stringResource(AYMR.strings.bulk_migrate_status_searching)
    BulkMigration.Status.MIGRATING ->
        stringResource(AYMR.strings.bulk_migrate_status_migrating, entry.matchTitle.orEmpty())
    BulkMigration.Status.MIGRATED ->
        stringResource(AYMR.strings.bulk_migrate_status_migrated, entry.matchTitle.orEmpty())
    BulkMigration.Status.NOT_FOUND -> stringResource(AYMR.strings.bulk_migrate_status_not_found)
    BulkMigration.Status.SKIPPED -> stringResource(AYMR.strings.bulk_migrate_status_skipped)
    BulkMigration.Status.FAILED -> when {
        // Found, but moving it over didn't go through.
        entry.error == null && entry.matchTitle != null ->
            stringResource(AYMR.strings.bulk_migrate_status_failed_migrate, entry.matchTitle)
        else -> stringResource(AYMR.strings.bulk_migrate_status_failed, entry.error.orEmpty())
    }
}
