package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import kotlinx.collections.immutable.toImmutableMap
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.Locale

object PlayerSettingsSubtitleScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_subtitle

    @Composable
    override fun getPreferences(): List<Preference> {
        val subtitlePreferences = remember { Injekt.get<SubtitlePreferences>() }

        val langPref = subtitlePreferences.preferredSubLanguages()
        val whitelist = subtitlePreferences.subtitleWhitelist()
        val blacklist = subtitlePreferences.subtitleBlacklist()

        return listOf(
            // One main language, picked from a list - each series' own can still be changed in the
            // player. Used when casting too.
            Preference.PreferenceItem.ListPreference(
                preference = langPref,
                entries = subtitleLanguageEntries(
                    current = langPref.get(),
                    deviceDefault = stringResource(AYMR.strings.pref_subtitle_lang_device),
                ).toImmutableMap(),
                title = stringResource(AYMR.strings.pref_player_subtitle_lang),
                subtitle = stringResource(AYMR.strings.pref_subtitle_lang_summary),
            ),
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = whitelist,
                dialogSubtitle = stringResource(AYMR.strings.pref_player_subtitle_whitelist_info),
                title = stringResource(AYMR.strings.pref_player_subtitle_whitelist),
            ),
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = blacklist,
                dialogSubtitle = stringResource(AYMR.strings.pref_player_subtitle_blacklist_info),
                title = stringResource(AYMR.strings.pref_player_subtitle_blacklist),
            ),
        )
    }
}

/** The languages offered for subtitles, by code - the common ones, then the rest of the world's. */
internal val SubtitleLanguages = listOf(
    "en", "es", "pt", "fr", "de", "it", "ar", "ru", "ja", "ko", "zh", "id", "tr", "pl", "vi", "th", "hi",
    "nl", "sv", "no", "da", "fi", "cs", "hu", "ro", "el", "he", "uk", "ms", "fil", "bn", "fa",
)

/**
 * The language choices: the device's own first (none chosen), then each language by its English
 * name in alphabetical order - and whatever was set before there was a list (a code not on it, or
 * several), so it shows as it is rather than as nothing.
 */
internal fun subtitleLanguageEntries(current: String, deviceDefault: String): Map<String, String> {
    fun name(code: String) = Locale.forLanguageTag(code.trim()).getDisplayLanguage(Locale.US).ifBlank { code }
    val languages = SubtitleLanguages.associateWith(::name).entries.sortedBy { it.value }.associate { it.toPair() }
    val earlier = current.takeIf { it.isNotBlank() && it !in languages }
        ?.let { mapOf(it to it.split(",").filter(String::isNotBlank).joinToString(", ") { code -> name(code) }) }
        .orEmpty()
    return mapOf("" to deviceDefault) + earlier + languages
}
