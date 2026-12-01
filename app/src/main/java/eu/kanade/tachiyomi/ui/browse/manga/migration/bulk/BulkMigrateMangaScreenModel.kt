package eu.kanade.tachiyomi.ui.browse.manga.migration.bulk

import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.entries.manga.model.toDomainManga
import eu.kanade.domain.entries.manga.model.toSManga
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.ui.browse.manga.migration.MangaMigrationFlags
import eu.kanade.tachiyomi.ui.browse.manga.migration.search.MigrateMangaDialogScreenModel
import eu.kanade.tachiyomi.ui.browse.migration.AlternateTitles
import eu.kanade.tachiyomi.ui.browse.migration.BulkMigration
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.GetMangaFavorites
import tachiyomi.domain.entries.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.source.manga.service.MangaSourceManager
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Migrates every manga in the library from [fromSourceId] to a source picked on the screen. */
class BulkMigrateMangaScreenModel(
    private val fromSourceId: Long,
    private val sourceManager: MangaSourceManager = Injekt.get(),
    private val getFavorites: GetMangaFavorites = Injekt.get(),
    private val getManga: GetManga = Injekt.get(),
    private val networkToLocalManga: NetworkToLocalManga = Injekt.get(),
    private val updateManga: UpdateManga = Injekt.get(),
    sourcePreferences: SourcePreferences = Injekt.get(),
) : StateScreenModel<BulkMigration.State>(BulkMigration.State()) {

    /** The single-entry migration, so a bulk one carries over exactly what it would. */
    private val migrator = MigrateMangaDialogScreenModel()

    val flags = MangaMigrationFlags.getBulkFlags(migrator.migrateFlags.get())

    private var mangas: Map<Long, Manga> = emptyMap()
    private var job: Job? = null

    @Volatile
    private var stopRequested = false

    private val enabledLanguages = sourcePreferences.enabledLanguages().get()
    private val disabledSources = sourcePreferences.disabledMangaSources().get()
    private val pinnedSources = sourcePreferences.pinnedMangaSources().get()

    /** Where the entries can go: every enabled catalogue source but their own, pinned first. */
    val targets: List<CatalogueSource> by lazy {
        sourceManager.getCatalogueSources()
            .filter { it.id != fromSourceId && it.lang in enabledLanguages && "${it.id}" !in disabledSources }
            .sortedWith(
                compareBy(
                    { "${it.id}" !in pinnedSources },
                    { "${it.name.lowercase()} (${it.lang})" },
                ),
            )
    }

    init {
        screenModelScope.launch {
            val favorites = withIOContext { getFavorites.subscribe(fromSourceId).first() }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            mangas = favorites.associateBy { it.id }
            mutableState.update { state ->
                state.copy(
                    isLoading = false,
                    fromSourceName = sourceManager.getOrStub(fromSourceId).name,
                    entries = favorites.map { BulkMigration.Entry(it.id, it.title) }.toImmutableList(),
                )
            }
        }
    }

    fun pickTarget(source: CatalogueSource) {
        mutableState.update {
            it.copy(phase = BulkMigration.Phase.Options(BulkMigration.Target(source.id, source.name)))
        }
    }

    fun dismissOptions() {
        mutableState.update { it.copy(phase = BulkMigration.Phase.PickSource) }
    }

    fun start(selectedFlags: List<Boolean>, keepOld: Boolean) {
        val target = (state.value.phase as? BulkMigration.Phase.Options)?.target ?: return
        val source = sourceManager.get(target.id) as? CatalogueSource ?: return
        val flagBits = MangaMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags)
        mutableState.update { it.copy(phase = BulkMigration.Phase.Running(target)) }

        stopRequested = false
        job = screenModelScope.launch {
            try {
                for (entry in state.value.entries) {
                    if (!isActive) break
                    val old = mangas[entry.id] ?: continue
                    migrateOne(old, source, flagBits, replace = !keepOld)
                }
            } finally {
                mutableState.update { it.copy(phase = BulkMigration.Phase.Done(target, stopped = stopRequested)) }
            }
        }
    }

    /** Stops after the entry being migrated now; it isn't left half done. */
    fun stop() {
        stopRequested = true
        job?.cancel()
    }

    private suspend fun migrateOne(old: Manga, source: CatalogueSource, flags: Int, replace: Boolean) {
        setEntry(old.id) { it.copy(status = BulkMigration.Status.SEARCHING) }
        val match = try {
            withIOContext {
                // Every name it goes by - My Hero Academia, Boku no Hero Academia... - until one's found,
                // each matched on any of them.
                val titles = AlternateTitles.of(old.title, isAnime = false).take(AlternateTitles.MAX_TITLES)
                titles.firstNotNullOfOrNull { title ->
                    val results = source.getSearchManga(1, title, source.getFilterList()).mangas
                    titles.firstNotNullOfOrNull { name -> BulkMigration.bestMatch(name, results) { it.title } }
                }
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Bulk migration: searching ${source.name} for ${old.title}" }
            setEntry(old.id) {
                it.copy(status = BulkMigration.Status.FAILED, error = e.message ?: e.javaClass.simpleName)
            }
            return
        }
        if (match == null) {
            setEntry(old.id) { it.copy(status = BulkMigration.Status.NOT_FOUND) }
            return
        }

        setEntry(old.id) { it.copy(status = BulkMigration.Status.MIGRATING, matchTitle = match.title) }
        // Once started, an entry is finished even if the run is stopped or the screen left.
        val migrated = withContext(NonCancellable) {
            withIOContext {
                try {
                    var new = networkToLocalManga.await(match.toDomainManga(source.id))
                    if (new.id == old.id) return@withIOContext false
                    // Search results are often only a title and a cover: fill in the rest, as
                    // opening the entry would. Best effort - the migration doesn't depend on it.
                    try {
                        updateManga.awaitUpdateFromSource(
                            new,
                            source.getMangaDetails(new.toSManga()),
                            manualFetch = false,
                        )
                        new = getManga.await(new.id) ?: new
                    } catch (e: Throwable) {
                        logcat(LogPriority.WARN, e) { "Bulk migration: details of ${new.title}" }
                    }
                    migrator.migrateManga(old, new, replace, flags)
                } catch (e: Throwable) {
                    logcat(LogPriority.ERROR, e) { "Bulk migration: ${old.title}" }
                    false
                }
            }
        }
        setEntry(old.id) {
            if (migrated) {
                it.copy(status = BulkMigration.Status.MIGRATED)
            } else {
                it.copy(status = BulkMigration.Status.FAILED)
            }
        }
    }

    private fun setEntry(id: Long, change: (BulkMigration.Entry) -> BulkMigration.Entry) {
        mutableState.update { state ->
            state.copy(entries = state.entries.map { if (it.id == id) change(it) else it }.toImmutableList())
        }
    }
}
