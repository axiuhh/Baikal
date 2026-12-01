package eu.kanade.tachiyomi.ui.browse.anime.migration.bulk

import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.ui.browse.anime.migration.AnimeMigrationFlags
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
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
import mihon.domain.source.interactor.UpdateAnimeFromRemote
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetAnimeFavorites
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Migrates every anime in the library from [fromSourceId] to a source picked on the screen. */
class BulkMigrateAnimeScreenModel(
    private val fromSourceId: Long,
    private val sourceManager: AnimeSourceManager = Injekt.get(),
    private val getFavorites: GetAnimeFavorites = Injekt.get(),
    private val getAnime: GetAnime = Injekt.get(),
    private val networkToLocalAnime: NetworkToLocalAnime = Injekt.get(),
    private val updateAnimeFromRemote: UpdateAnimeFromRemote = Injekt.get(),
    sourcePreferences: SourcePreferences = Injekt.get(),
) : StateScreenModel<BulkMigration.State>(BulkMigration.State()) {

    /** The single-entry migration, so a bulk one carries over exactly what it would. */
    private val migrator = MigrateAnimeDialogScreenModel()

    val flags = AnimeMigrationFlags.getBulkFlags(migrator.migrateFlags.get())

    private var animes: Map<Long, Anime> = emptyMap()
    private var job: Job? = null

    @Volatile
    private var stopRequested = false

    private val enabledLanguages = sourcePreferences.enabledLanguages().get()
    private val disabledSources = sourcePreferences.disabledAnimeSources().get()
    private val pinnedSources = sourcePreferences.pinnedAnimeSources().get()

    /** Where the entries can go: every enabled source but their own, pinned first. */
    val targets: List<AnimeSource> by lazy {
        sourceManager.getAll()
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
            animes = favorites.associateBy { it.id }
            mutableState.update { state ->
                state.copy(
                    isLoading = false,
                    fromSourceName = sourceManager.getOrStub(fromSourceId).name,
                    entries = favorites.map { BulkMigration.Entry(it.id, it.title) }.toImmutableList(),
                )
            }
        }
    }

    fun pickTarget(source: AnimeSource) {
        mutableState.update {
            it.copy(phase = BulkMigration.Phase.Options(BulkMigration.Target(source.id, source.name)))
        }
    }

    fun dismissOptions() {
        mutableState.update { it.copy(phase = BulkMigration.Phase.PickSource) }
    }

    fun start(selectedFlags: List<Boolean>, keepOld: Boolean) {
        val target = (state.value.phase as? BulkMigration.Phase.Options)?.target ?: return
        val source = sourceManager.get(target.id) ?: return
        val flagBits = AnimeMigrationFlags.getSelectedFlagsBitMap(selectedFlags, flags)
        mutableState.update { it.copy(phase = BulkMigration.Phase.Running(target)) }

        stopRequested = false
        job = screenModelScope.launch {
            try {
                for (entry in state.value.entries) {
                    if (!isActive) break
                    val old = animes[entry.id] ?: continue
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

    private suspend fun migrateOne(old: Anime, source: AnimeSource, flags: Int, replace: Boolean) {
        // A show split into seasons is migrated season by season, which takes a person.
        if (old.fetchType != FetchType.Episodes) {
            setEntry(old.id) { it.copy(status = BulkMigration.Status.SKIPPED) }
            return
        }
        setEntry(old.id) { it.copy(status = BulkMigration.Status.SEARCHING) }
        val match = try {
            withIOContext {
                // Every name it goes by - My Hero Academia, Boku no Hero Academia... - until one's found,
                // each matched on any of them.
                val titles = AlternateTitles.of(old.title, isAnime = true).take(AlternateTitles.MAX_TITLES)
                titles.firstNotNullOfOrNull { title ->
                    val results = source.getSearchAnime(1, title, source.getFilterList()).animes
                        .filter { it.fetch_type == FetchType.Episodes }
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
                    var new = networkToLocalAnime.await(match.toDomainAnime(source.id))
                    if (new.id == old.id) return@withIOContext false
                    // Search results are often only a title and a cover: fill in the rest, as
                    // opening the entry would. Best effort - the migration doesn't depend on it.
                    updateAnimeFromRemote.awaitEpisodesUpdate(source = source, anime = new, fetchDetails = true)
                    new = getAnime.await(new.id) ?: new
                    migrator.migrateAnime(old, new, replace, flags)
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
