# Changelog

All notable changes to Baikal are documented here.

## [1.3.0] - 2026-11-29

The first release with the screen-edge frost and the grid-wide cover tilt below. 1.2.0 builds have
neither: if your library looks unchanged, check **Settings → About** says 1.3.0.

### Verified
- **Visual effects tested as they're drawn.** New rendering tests draw Frosted Ice and the cover tilt
  for real, off-device, and touch them as a finger would. They check that a fresh install has every
  effect on, that the frost covers the edges and leaves the middle clear (with and without the
  Android 13 shader), and that touches pass through it. On the library's own grid inside the
  category pager, they check that a pressed cover tilts and springs back, that a slide after a hold
  carries the tilt to the next cover, and that tapping, long-press selection and category swipes
  still work.

### Changed
- Builds of `main` now carry the app version in their name (`baikal-arm64-v8a-v1.3.0-main-…apk`,
  "Baikal v1.3.0 (latest)"), and tagged releases are published, not left as drafts.

### Improved
- **Frosted Ice freezes the screen over.** Ice crystals gather in the corners, frost creeps in from every border in branching fronds, and a white-to-cyan rime — grained like real frost on Android 13 and newer — thickens towards the corners. Icicles hang from the top bar and the navigation bar, and sheets are rimed along their top with crystals in their corners. The frost is only drawn: every touch passes through it.
- **3D cover tilt follows your finger across the library.** The grid tracks the finger and tilts whichever cover it's over — up to 18°, lifting a little, with a bright glint of ice — handing the tilt from cover to cover. Press, hold a moment and slide to sweep across covers without scrolling; a quick drag still scrolls, a horizontal swipe still changes category, and a long press still selects.

## [1.2.0] - 2026-11-28

### Added
- **Baikal visual effects**, under **Settings → Appearance**, with a master switch and one for each:
  - **Frosted Ice**: top bars, the navigation bar, search bars and sheets as frozen glass — what scrolls behind them blurred (Android 12 and newer; tinted before), a crisp icy 1dp edge, and frost gathering along the outer edge. Sheets blur the whole app behind them where the device allows it.
  - **3D cover tilt**: press a library cover and drag, and it tilts towards your finger with a glint of icy light, springing back flat when you let go. Scrolling and long-press selection work as before.
  - **Opening a series**: *Droplet* spreads the series' screen in a circle from the exact point you tapped, with ripples at its edge, and draws back into it when you go back; or *Thaw* (from a frosted blur to sharp), *Rise* (up from below), or *Standard*.

## [1.1.0] - 2026-11-28

### Added
- **Reading modes for categories.** Give a manga category a reading mode (the new button on its row in **More → Categories**), and series in it without one of their own open in it — no question on first opening. Tag your Western comics "Comics", set it to left to right, and keep right to left as the default.
- **Ice**, Baikal's own theme and now its default: snow-white and Baikal blue by day, lake-night navy and glacier cyan in the dark.
- **Library look** under **Settings → Appearance**: cover corners and the space between covers.
- **Export / import extension repos** under **Settings → Browse**: your repos alone, in a small file, to set a fresh install up in seconds.
- **Skip openings marked in the video.** Chapters named like "Opening", "OP", "Ending" or "ED" in the file now get the Skip button, and an episode with a known opening teaches its series the intro length for the quick skip.

### Fixed
- The choices in "How does this series read?" were cut short ("Paged (left…"); they're now full-width rows that fit, on the cover screen too.

## [1.0.0] - 2026-11-28

The first release of Baikal.

### Added
- **Two-page spreads for foldables.** "When unfolded" shows two pages on a foldable's inner screen and one on its cover screen, switching in place as the phone folds and unfolds. "Shift spread pages" in the bottom bar pairs a chapter the other way round.
- **Interactive page curl**, the default page transition, for single pages and spreads, plus a choice of other transitions and an optional page-turn sound.
- **Bubble zoom**: double-tap or long-press a speech bubble to open it enlarged and sharpened; swipe from bubble to bubble. **Zoom to panel** frames the panel under your finger.
- **High quality renderer**: the GPU-drawn reader all of the above runs in, on by default, with the classic reader a switch away in **Settings → Reader**.
- **First-open reading mode**: a series opened for the first time asks how it reads.
- **Bulk migration**: **Migrate all** moves every entry of a source to another at once, for anime and manga.
- **Bottom edge menu**, a tap zone layout where only the bottom edge opens the menu.

### Improved
- Opening a chapter no longer flashes a loading circle when it loads quickly.
