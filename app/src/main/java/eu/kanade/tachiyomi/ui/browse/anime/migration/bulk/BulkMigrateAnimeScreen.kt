package eu.kanade.tachiyomi.ui.browse.anime.migration.bulk

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.browse.BulkMigrationScreen
import eu.kanade.presentation.browse.anime.components.BaseAnimeSourceItem
import eu.kanade.presentation.util.Screen
import tachiyomi.domain.source.anime.model.AnimeSource

/** Migrate every anime of [sourceId] in the library to another source at once. */
data class BulkMigrateAnimeScreen(
    private val sourceId: Long,
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { BulkMigrateAnimeScreenModel(sourceId) }
        val state by screenModel.state.collectAsState()

        BulkMigrationScreen(
            state = state,
            navigateUp = navigator::pop,
            sourcePicker = {
                items(screenModel.targets, key = { it.id }) { source ->
                    BaseAnimeSourceItem(
                        source = AnimeSource(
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
