package eu.kanade.domain.ui

import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.CoverCorners
import eu.kanade.domain.ui.model.GridSpacing
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.SeriesTransition
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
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
