package eu.kanade.domain.ui

import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.CoverCorners
import eu.kanade.domain.ui.model.CustomTheme
import eu.kanade.domain.ui.model.FrostLevel
import eu.kanade.domain.ui.model.GridSpacing
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.SeriesTransition
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class UiPreferences(
    private val preferenceStore: PreferenceStore,
) {

    fun themeMode() = preferenceStore.getEnum("pref_theme_mode_key", ThemeMode.SYSTEM)

    /** Baikal starts in its own Ice theme; the others, wallpaper colours included, are a tap away. */
    fun appTheme() = preferenceStore.getEnum("pref_app_theme", AppTheme.ICE)

    // Baikal visual effects: a master switch over the three.

    fun baikalEffects() = preferenceStore.getBoolean("pref_baikal_effects", true)

    /** Bars, sheets and search bars as frozen glass. */
    fun frostedIce() = preferenceStore.getBoolean("pref_baikal_frosted_ice", true)

    /** Library covers tilt in 3D under a finger. */
    fun coverTilt() = preferenceStore.getBoolean("pref_baikal_cover_tilt", true)

    /** How a series opens from its cover. */
    fun seriesTransition() = preferenceStore.getEnum("pref_baikal_series_transition", SeriesTransition.DROPLET)

    /** How round the corners of library covers are. */
    fun libraryCoverCorners() = preferenceStore.getEnum("pref_library_cover_corners", CoverCorners.ROUNDED)

    /** The space between library covers. */
    fun libraryGridSpacing() = preferenceStore.getEnum("pref_library_grid_spacing", GridSpacing.NORMAL)

    /** Themes people made, in the order they made them. */
    fun customThemes() = preferenceStore.getObject(
        "pref_baikal_custom_themes",
        emptyList<CustomTheme>(),
        CustomTheme::serialize,
        CustomTheme::deserialize,
    )

    /** Which custom theme is in use, when the theme is [AppTheme.CUSTOM]. */
    fun customThemeId() = preferenceStore.getLong("pref_baikal_custom_theme_id", -1L)

    /** The custom theme in use, if the theme is one and it still exists. */
    fun selectedCustomTheme(): CustomTheme? {
        val id = customThemeId().get()
        return customThemes().get().firstOrNull { it.id == id }
    }

    /**
     * Series taken off the Continue page, as "a:<id>:<when>" or "m:<id>:<when>": off it until
     * they're read or watched again after that.
     */
    fun continueHidden() = preferenceStore.getStringSet("pref_continue_hidden", emptySet())

    /** Series taken off Completed: each "kind:id:when taken off" - back once finished again after. */
    fun completedHidden() = preferenceStore.getStringSet("pref_completed_hidden", emptySet())

    /** Series never to show on Continue: each "kind:id". */
    fun continueExcluded() = preferenceStore.getStringSet("pref_continue_excluded", emptySet())

    /** Continue's order: those with a new chapter or episode first, or just the most recent first. */
    fun continueNewFirst() = preferenceStore.getBoolean("pref_continue_new_first", false)

    /** Series never to show on Completed: each "kind:id". */
    fun completedExcluded() = preferenceStore.getStringSet("pref_completed_excluded", emptySet())

    /** 1.16.0's one set for both pages, before each page had its own: moved to both, then emptied. */
    fun shelfExcluded() = preferenceStore.getStringSet("pref_shelf_excluded", emptySet())

    /** Moves anything excluded from both pages at once (1.16.0) to each page's own set. */
    fun splitShelfExcluded() {
        val both = shelfExcluded().get().takeIf { it.isNotEmpty() } ?: return
        continueExcluded().set(continueExcluded().get() + both)
        completedExcluded().set(completedExcluded().get() + both)
        shelfExcluded().delete()
    }

    /** How much frost the library has - Settings > Appearance > Library frost. */
    fun libraryFrost() = preferenceStore.getEnum("pref_baikal_library_frost", FrostLevel.NORMAL)

    fun themeDarkAmoled() = preferenceStore.getBoolean("pref_theme_dark_amoled_key", false)

    fun relativeTime() = preferenceStore.getBoolean("relative_time_v2", true)

    fun dateFormat() = preferenceStore.getString("app_date_format", "")

    fun tabletUiMode() = preferenceStore.getEnum("tablet_ui_mode", TabletUiMode.AUTOMATIC)

    fun startScreen() = preferenceStore.getEnum("start_screen", StartScreen.ANIME)

    fun navStyle() = preferenceStore.getEnum("bottom_rail_nav_style", NavStyle.MOVE_HISTORY_TO_MORE)

    companion object {
        fun dateFormat(format: String): DateTimeFormatter = when (format) {
            "" -> DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
            else -> DateTimeFormatter.ofPattern(format, Locale.getDefault())
        }
    }
}
