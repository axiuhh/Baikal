package eu.kanade.tachiyomi.ui.reader.setting

import android.os.Build
import androidx.compose.ui.graphics.BlendMode
import dev.icerock.moko.resources.StringResource
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR

class ReaderPreferences(
    private val preferenceStore: PreferenceStore,
) {

    // region General

    fun pageTransitions() = preferenceStore.getBoolean("pref_enable_transitions_key", true)

    fun flashOnPageChange() = preferenceStore.getBoolean("pref_reader_flash", false)

    fun flashDurationMillis() = preferenceStore.getInt("pref_reader_flash_duration", MILLI_CONVERSION)

    fun flashPageInterval() = preferenceStore.getInt("pref_reader_flash_interval", 1)

    fun flashColor() = preferenceStore.getEnum("pref_reader_flash_mode", FlashColor.BLACK)

    fun doubleTapAnimSpeed() = preferenceStore.getInt("pref_double_tap_anim_speed", 500)

    fun showPageNumber() = preferenceStore.getBoolean("pref_show_page_number_key", true)

    fun showReadingMode() = preferenceStore.getBoolean("pref_show_reading_mode", true)

    fun fullscreen() = preferenceStore.getBoolean("fullscreen", true)

    fun cutoutShort() = preferenceStore.getBoolean("cutout_short", true)

    fun keepScreenOn() = preferenceStore.getBoolean("pref_keep_screen_on_key", true)

    fun defaultReadingMode() = preferenceStore.getInt(
        "pref_default_reading_mode_key",
        ReadingMode.RIGHT_TO_LEFT.flagValue,
    )

    fun defaultOrientationType() = preferenceStore.getInt(
        "pref_default_orientation_type_key",
        ReaderOrientation.FREE.flagValue,
    )

    fun webtoonDoubleTapZoomEnabled() = preferenceStore.getBoolean(
        "pref_enable_double_tap_zoom_webtoon",
        true,
    )

    fun imageScaleType() = preferenceStore.getInt("pref_image_scale_type_key", 1)

    fun zoomStart() = preferenceStore.getInt("pref_zoom_start_key", 1)

    fun readerTheme() = preferenceStore.getInt("pref_reader_theme_key", 1)

    fun alwaysShowChapterTransition() = preferenceStore.getBoolean(
        "always_show_chapter_transition",
        true,
    )

    fun preserveReadingPosition() = preferenceStore.getBoolean(
        "pref_preserve_reading_position",
        false,
    )

    fun cropBorders() = preferenceStore.getBoolean("crop_borders", false)

    fun navigateToPan() = preferenceStore.getBoolean("navigate_pan", true)

    fun landscapeZoom() = preferenceStore.getBoolean("landscape_zoom", true)

    /** Pages whose shape is close to the screen's fill it (slightly trimmed) instead of leaving thin bars. */
    fun fillPageGaps() = preferenceStore.getBoolean("fill_page_gaps", true)

    fun cropBordersWebtoon() = preferenceStore.getBoolean("crop_borders_webtoon", false)

    fun webtoonSidePadding() = preferenceStore.getInt("webtoon_side_padding", WEBTOON_PADDING_MIN)

    fun readerHideThreshold() = preferenceStore.getEnum("reader_hide_threshold", ReaderHideThreshold.LOW)

    fun folderPerManga() = preferenceStore.getBoolean("create_folder_per_manga", false)

    fun skipRead() = preferenceStore.getBoolean("skip_read", false)

    fun skipFiltered() = preferenceStore.getBoolean("skip_filtered", true)

    fun skipDupe() = preferenceStore.getBoolean("skip_dupe", false)

    fun webtoonDisableZoomOut() = preferenceStore.getBoolean("webtoon_disable_zoom_out", false)

    // endregion

    // region Split two page spread

    fun dualPageSplitPaged() = preferenceStore.getBoolean("pref_dual_page_split", false)

    fun dualPageInvertPaged() = preferenceStore.getBoolean("pref_dual_page_invert", false)

    fun dualPageSplitWebtoon() = preferenceStore.getBoolean("pref_dual_page_split_webtoon", false)

    fun dualPageInvertWebtoon() = preferenceStore.getBoolean("pref_dual_page_invert_webtoon", false)

    fun dualPageRotateToFit() = preferenceStore.getBoolean("pref_dual_page_rotate", false)

    fun dualPageRotateToFitInvert() = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert",
        false,
    )

    fun dualPageRotateToFitWebtoon() = preferenceStore.getBoolean(
        "pref_dual_page_rotate_webtoon",
        false,
    )

    fun dualPageRotateToFitInvertWebtoon() = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert_webtoon",
        false,
    )

    /** Ask for a reading mode the first time a series without one of its own is opened. */
    fun askReadingMode() = preferenceStore.getBoolean("ask_reading_mode", true)

    /** Two pages side by side - the high quality renderer only. */
    fun dualPageView() = preferenceStore.getEnum("pref_dual_page_view", DualPageView.UNFOLDED)

    // endregion

    // region Color filter

    fun customBrightness() = preferenceStore.getBoolean("pref_custom_brightness_key", false)

    fun customBrightnessValue() = preferenceStore.getInt("custom_brightness_value", 0)

    fun colorFilter() = preferenceStore.getBoolean("pref_color_filter_key", false)

    fun colorFilterValue() = preferenceStore.getInt("color_filter_value", 0)

    fun colorFilterMode() = preferenceStore.getInt("color_filter_mode", 0)

    fun grayscale() = preferenceStore.getBoolean("pref_grayscale", false)

    fun invertedColors() = preferenceStore.getBoolean("pref_inverted_colors", false)

    // endregion

    // region Controls

    fun readWithLongTap() = preferenceStore.getBoolean("reader_long_tap", true)

    fun readWithVolumeKeys() = preferenceStore.getBoolean("reader_volume_keys", false)

    fun readWithVolumeKeysInverted() = preferenceStore.getBoolean(
        "reader_volume_keys_inverted",
        false,
    )

    fun navigationModePager() = preferenceStore.getInt("reader_navigation_mode_pager", 0)

    fun navigationModeWebtoon() = preferenceStore.getInt("reader_navigation_mode_webtoon", 0)

    fun pagerNavInverted() = preferenceStore.getEnum(
        "reader_tapping_inverted",
        TappingInvertMode.NONE,
    )

    fun webtoonNavInverted() = preferenceStore.getEnum(
        "reader_tapping_inverted_webtoon",
        TappingInvertMode.NONE,
    )

    fun showNavigationOverlayNewUser() = preferenceStore.getBoolean(
        "reader_navigation_overlay_new_user",
        true,
    )

    fun showNavigationOverlayOnStart() = preferenceStore.getBoolean(
        "reader_navigation_overlay_on_start",
        false,
    )

    // endregion

    // region High quality renderer (WebGPU)

    /** FLIP is the finger-tracked page curl. */
    fun transitionAnimation() =
        preferenceStore.getEnum("webgpu_transition_animation", TransitionAnimation.FLIP)

    fun transitionAnimationDual() =
        preferenceStore.getEnum("webgpu_dual_transition_animation", TransitionAnimation.FLIP)

    /** Double-tap a speech bubble to open it enlarged over the page. */
    fun bubbleZoom() = preferenceStore.getBoolean("webgpu_bubble_zoom", true)

    /** The bubble gesture on artwork zooms to the panel under it rather than in by a step. */
    fun panelZoom() = preferenceStore.getBoolean("webgpu_panel_zoom", false)

    /** Which gesture opens a bubble. */
    fun bubbleZoomGesture() =
        preferenceStore.getEnum("webgpu_bubble_zoom_gesture", BubbleZoomGesture.DOUBLE_TAP)

    /**
     * Double tap to zoom in the high quality renderer's paged modes; its continuous modes use
     * [webtoonDoubleTapZoomEnabled]. Bubble zoom still opens bubbles with it off.
     */
    fun pagerDoubleTapZoomEnabled() = preferenceStore.getBoolean("pref_enable_double_tap_zoom_pager", true)

    /** On a foldable read unfolded, the series' cover on the cover screen - where the device allows. */
    fun coverOnCoverScreen() = preferenceStore.getBoolean("pref_cover_on_cover_screen", false)

    /** How bright that cover shows, in percent: 100 as it is, down to [COVER_SCREEN_DIMMEST]. */
    fun coverScreenBrightness() = preferenceStore.getInt("pref_cover_screen_brightness", 100)

    /** A soft paper flip on every page turn. */
    fun pageTurnSound() = preferenceStore.getBoolean("webgpu_page_turn_sound", false)

    fun cutoutMode() = preferenceStore.getEnum("webgpu_cutout_mode", CutoutMode.AVOID)

    fun cutoutModeDual() = preferenceStore.getEnum("webgpu_dual_cutout_mode", CutoutMode.IGNORE)

    fun continuousMinWidth() = preferenceStore.getInt("webgpu_continuous_minwidth", 100)

    fun continuousGap() = preferenceStore.getInt("webgpu_continuous_gap", 10)

    // endregion

    enum class FlashColor {
        BLACK,
        WHITE,
        WHITE_BLACK,
    }

    enum class TappingInvertMode(
        val titleRes: StringResource,
        val shouldInvertHorizontal: Boolean = false,
        val shouldInvertVertical: Boolean = false,
    ) {
        NONE(MR.strings.tapping_inverted_none),
        HORIZONTAL(MR.strings.tapping_inverted_horizontal, shouldInvertHorizontal = true),
        VERTICAL(MR.strings.tapping_inverted_vertical, shouldInvertVertical = true),
        BOTH(
            MR.strings.tapping_inverted_both,
            shouldInvertHorizontal = true,
            shouldInvertVertical = true,
        ),
    }

    enum class ReaderHideThreshold(val threshold: Int) {
        HIGHEST(5),
        HIGH(13),
        LOW(31),
        LOWEST(47),
    }

    enum class TransitionAnimation(val titleRes: StringResource) {
        BASIC(AYMR.strings.transition_animation_basic),
        FLIP(AYMR.strings.transition_animation_flip),
        FLIP_LEFT(AYMR.strings.transition_animation_flip_left),
        FLIP_RIGHT(AYMR.strings.transition_animation_flip_right),
        STACK_LEFT(AYMR.strings.transition_animation_stack_left),
        STACK_RIGHT(AYMR.strings.transition_animation_stack_right),
        STACK_UP(AYMR.strings.transition_animation_stack_up),
        STACK_DOWN(AYMR.strings.transition_animation_stack_down),
        SPHERE(AYMR.strings.transition_animation_sphere),
        CUBE_INSIDE(AYMR.strings.transition_animation_cube_inside),
        CUBE_OUTSIDE(AYMR.strings.transition_animation_cube_outside),
        FADE(AYMR.strings.transition_animation_fade),
        FADE_WHITE(AYMR.strings.transition_animation_fade_white),
        NONE(AYMR.strings.transition_animation_none),
    }

    enum class BubbleZoomGesture(val titleRes: StringResource) {
        DOUBLE_TAP(AYMR.strings.bubble_zoom_gesture_double_tap),

        /** A long press that finds no bubble opens the page's menu, as it always has. */
        LONG_PRESS(AYMR.strings.bubble_zoom_gesture_long_press),
    }

    enum class CutoutMode(val titleRes: StringResource) {
        IGNORE(AYMR.strings.cutout_mode_ignore),
        AVOID(AYMR.strings.cutout_mode_avoid),
        SHIFT(AYMR.strings.cutout_mode_shift),
    }

    enum class DualPageView(val titleRes: StringResource) {
        NEVER(AYMR.strings.dual_page_view_never),
        ALWAYS(AYMR.strings.dual_page_view_always),

        /** On a screen at least tablet-wide: a foldable unfolded, not on its cover screen. */
        UNFOLDED(AYMR.strings.dual_page_view_unfolded),
        WIDE(AYMR.strings.dual_page_view_wide),
    }

    companion object {
        const val COVER_SCREEN_DIMMEST = 5

        const val WEBTOON_PADDING_MIN = 0
        const val WEBTOON_PADDING_MAX = 25

        const val MILLI_CONVERSION = 100

        val TapZones = listOf(
            MR.strings.label_default,
            MR.strings.l_nav,
            MR.strings.kindlish_nav,
            MR.strings.edge_nav,
            MR.strings.right_and_left_nav,
            MR.strings.disabled_nav,
            AYMR.strings.bottom_menu_nav,
        )

        val ImageScaleType = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_stretch,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
            MR.strings.scale_type_smart_fit,
        )

        /** The scale types the high quality renderer supports - a subset of [ImageScaleType]. */
        val ImageScaleTypeWebGpuViewer = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
        )

        val ZoomStart = listOf(
            MR.strings.zoom_start_automatic,
            MR.strings.zoom_start_left,
            MR.strings.zoom_start_right,
            MR.strings.zoom_start_center,
        )

        val ColorFilterMode = buildList {
            addAll(
                listOf(
                    MR.strings.label_default to BlendMode.SrcOver,
                    MR.strings.filter_mode_multiply to BlendMode.Modulate,
                    MR.strings.filter_mode_screen to BlendMode.Screen,
                ),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                addAll(
                    listOf(
                        MR.strings.filter_mode_overlay to BlendMode.Overlay,
                        MR.strings.filter_mode_lighten to BlendMode.Lighten,
                        MR.strings.filter_mode_darken to BlendMode.Darken,
                    ),
                )
            }
        }
    }
}
