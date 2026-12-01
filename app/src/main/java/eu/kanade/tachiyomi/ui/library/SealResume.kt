package eu.kanade.tachiyomi.ui.library

import android.content.Context
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.toast
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.manga.interactor.GetNextChapters
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/*
 * The library seal's tap: straight back to where you left off - as History's resume button does -
 * or a word that there's nowhere yet.
 */

/** Opens the chapter read last - or the next, if that one's finished. */
suspend fun resumeLastRead(context: Context) {
    val chapter = withIOContext { Injekt.get<GetNextChapters>().await(onlyUnread = false).firstOrNull() }
    if (chapter == null) {
        context.toast(MR.strings.no_next_chapter)
        return
    }
    context.startActivity(ReaderActivity.newIntent(context, chapter.mangaId, chapter.id))
}

/** Plays the episode watched last - or the next, if that one's finished. */
suspend fun resumeLastWatched(context: Context) {
    val episode = withIOContext { Injekt.get<GetNextEpisodes>().await(onlyUnseen = false).firstOrNull() }
    if (episode == null) {
        context.toast(AYMR.strings.no_next_episode)
        return
    }
    val externalPlayer = Injekt.get<PlayerPreferences>().alwaysUseExternalPlayer().get()
    MainActivity.startPlayerActivity(context, episode.animeId, episode.id, externalPlayer)
}

/** Opens [mangaId]'s next chapter to read - the one it's on, or the one after. */
suspend fun resumeManga(context: Context, mangaId: Long) {
    val chapter = withIOContext { Injekt.get<GetNextChapters>().await(mangaId, onlyUnread = true).firstOrNull() }
    if (chapter == null) {
        context.toast(MR.strings.no_next_chapter)
        return
    }
    context.startActivity(ReaderActivity.newIntent(context, chapter.mangaId, chapter.id))
}

/** Plays [animeId]'s next episode to watch - the one it's on, or the one after. */
suspend fun resumeAnime(context: Context, animeId: Long) {
    val episode = withIOContext { Injekt.get<GetNextEpisodes>().await(animeId, onlyUnseen = true).firstOrNull() }
    if (episode == null) {
        context.toast(AYMR.strings.no_next_episode)
        return
    }
    val externalPlayer = Injekt.get<PlayerPreferences>().alwaysUseExternalPlayer().get()
    MainActivity.startPlayerActivity(context, episode.animeId, episode.id, externalPlayer)
}
