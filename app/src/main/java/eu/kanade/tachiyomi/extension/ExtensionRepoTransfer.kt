package eu.kanade.tachiyomi.extension

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.domain.extension.anime.interactor.AddAnimeExtensionStore
import mihon.domain.extension.anime.interactor.GetAnimeExtensionStores
import mihon.domain.extensionrepo.manga.interactor.CreateMangaExtensionRepo
import mihon.domain.extensionrepo.manga.interactor.GetMangaExtensionRepo
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * The extension repositories alone, in a small file of their own: export them, and import them
 * on a fresh install, without a full backup. Full backups include them as well.
 */
class ExtensionRepoTransfer(
    private val getAnimeStores: GetAnimeExtensionStores = Injekt.get(),
    private val addAnimeStore: AddAnimeExtensionStore = Injekt.get(),
    private val getMangaRepos: GetMangaExtensionRepo = Injekt.get(),
    private val createMangaRepo: CreateMangaExtensionRepo = Injekt.get(),
    private val animeExtensionManager: AnimeExtensionManager = Injekt.get(),
    private val mangaExtensionManager: MangaExtensionManager = Injekt.get(),
) {

    @Serializable
    data class RepoFile(
        val format: String = FORMAT,
        val version: Int = 1,
        /** Anime extension repositories' index URLs. */
        val anime: List<String> = emptyList(),
        /** Manga extension repositories' index URLs. */
        val manga: List<String> = emptyList(),
    )

    data class ImportResult(val added: Int, val alreadyAdded: Int, val failed: List<String>)

    /** @return how many repositories were written. */
    suspend fun export(context: Context, uri: Uri): Int = withIOContext {
        val file = RepoFile(
            anime = getAnimeStores.get().map { it.indexUrl },
            manga = getMangaRepos.getAll().map { "${it.baseUrl}/index.min.json" },
        )
        context.contentResolver.openOutputStream(uri, "wt")!!.use {
            it.write(json.encodeToString(RepoFile.serializer(), file).toByteArray())
        }
        file.anime.size + file.manga.size
    }

    suspend fun import(context: Context, uri: Uri): ImportResult = withIOContext {
        val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        val file = json.decodeFromString(RepoFile.serializer(), text)
        require(file.format == FORMAT) { "Not an extension repository file" }

        var added = 0
        var alreadyAdded = 0
        val failed = mutableListOf<String>()

        val animeHave = getAnimeStores.get().map { it.indexUrl }.toSet()
        for (url in file.anime.distinct()) {
            if (url in animeHave) {
                alreadyAdded++
                continue
            }
            addAnimeStore(url)
                .onSuccess { added++ }
                .onFailure {
                    logcat(LogPriority.WARN, it) { "Importing anime repository $url" }
                    failed += url
                }
        }

        for (url in file.manga.distinct()) {
            when (createMangaRepo.await(url)) {
                CreateMangaExtensionRepo.Result.Success -> added++
                CreateMangaExtensionRepo.Result.RepoAlreadyExists -> alreadyAdded++
                // Same signing key under another address: the one already added stands.
                is CreateMangaExtensionRepo.Result.DuplicateFingerprint -> alreadyAdded++
                else -> failed += url
            }
        }

        if (added > 0) {
            animeExtensionManager.findAvailableExtensions()
            mangaExtensionManager.findAvailableExtensions()
        }
        ImportResult(added, alreadyAdded, failed)
    }

    companion object {
        const val FORMAT = "baikal-extension-repos"
        const val FILE_NAME = "baikal_extension_repos.json"

        private val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
