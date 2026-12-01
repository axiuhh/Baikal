package eu.kanade.tachiyomi.ui.browse.manga.migration.bulk

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.browse.BulkMigrationScreen
import eu.kanade.presentation.browse.manga.components.BaseMangaSourceItem
import eu.kanade.presentation.util.Screen
import tachiyomi.domain.source.manga.model.Source

/** Migrate every manga of [sourceId] in the library to another source at once. */
data class BulkMigrateMangaScreen(
    private val sourceId: Long,
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { BulkMigrateMangaScreenModel(sourceId) }
        val state by screenModel.state.collectAsState()

        BulkMigrationScreen(
            state = state,
            navigateUp = navigator::pop,
            sourcePicker = {
                items(screenModel.targets, key = { it.id }) { source ->
                    BaseMangaSourceItem(
                        source = Source(
                            id = source.id,
                            lang = source.lang,
                            name = source.name,
                            supportsLatest = source.supportsLatest,
                            isStub = false,
                        ),
                        onClickItem = { screenModel.pickTarget(source) },
                    )
                }
            },
            flagTitles = screenModel.flags.map { it.titleId },
            initialFlags = screenModel.flags.map { it.isDefaultSelected },
            onDismissOptions = screenModel::dismissOptions,
            onStart = screenModel::start,
            onStop = screenModel::stop,
        )
    }
}
