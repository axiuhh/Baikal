<div align="center">

<img src=".github/assets/logo.png" alt="(•⩊•)っ)3" width="112">

# Baikal

### Anime and manga for Android, built for foldables, handhelds and customization

[![Download](https://img.shields.io/badge/Download-latest-3E8ED0)](https://github.com/axiuhh/Baikal/releases/latest)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-3E8ED0)](LICENSE)
[![Support me on Ko-fi](https://img.shields.io/badge/Ko--fi-Support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/axiuhh)

*Requires Android 8.0 or higher.*

</div>

Baikal is a fork of [Aniyomi](https://github.com/aniyomiorg/aniyomi) that brings in the foldable-first manga reader from [Foldchiyomi](https://github.com/GarrettKK/Foldchiyomi), and adds full controller support, Chromecast streaming, smart mass migration and deep UI customization.

## Features

- **Foldable-first reader (also great on standard phones).** A GPU-drawn reader with automatic two-page spreads when unfolded, a 3D page curl that follows your finger, speech-bubble zoom, and the option to show your current series' cover on the outer screen, with adjustable brightness.
- **Full controller support.** Get around the whole app and control playback and reading with a gamepad or a gaming handheld's buttons, all rebindable.
- **Mouse and keyboard.** On a PC (through an emulator such as [Selkie](https://github.com/axiuhh/Selkie)), DeX or a tablet's keyboard: the mouse wheel turns pages, Ctrl + wheel zooms in on the art, and keyboard shortcuts cover the reader and the app.
- **Chromecast.** Cast anime to your TV and use your device as the remote, with subtitles and their style, audio tracks, quality and episodes. You can lock your device or keep browsing the app while the TV plays.
- **Smart "Migrate All".** When a source stops working, move every entry from it to another source at once. Baikal cross-references AniList to match English, romanized and Japanese titles. Entries with seasons are listed for you to move by hand.
- **Deep customization.** Baikal has an Ice theme with frosted-glass effects out of the box, but it also lets you make your own custom themes, it features library covers that tilt in 3D under your finger, and a few sleek animations to choose from when selecting a series from your library.
- **Continue and Completed.**
  - **Continue:** You can see all of the media you're watching/reading at a glance, with your progress through the series, and jump right back in. Helpful when you're watching/reading multiple things at once.
  - **Completed:** Have trouble finishing series? Baikal features a page showing all of the series you've completed and gives you a big gold star any time you do.
- **Nerpa**, Baikal's seal mascot, lives in the library header. You can tap them to be brought back to whatever you were doing last.
- **Aniyomi and Mihon compatible.** Restores backups from Aniyomi, Mihon and other Tachiyomi-family apps, and keeps categories, local files, extension repos and trackers (MyAnimeList, AniList, Kitsu, MangaUpdates, Shikimori, Simkl and Bangumi). Backups can also be copied to the cloud automatically.

## Screenshots

<table>
  <tr>
    <td><img src=".github/assets/screenshots/library.webp" alt="The manga library, with Nerpa in a Santa hat"></td>
    <td><img src=".github/assets/screenshots/casting.webp" alt="The casting remote"></td>
  </tr>
  <tr>
    <td align="center">Library</td>
    <td align="center">Casting remote</td>
  </tr>
  <tr>
    <td><img src=".github/assets/screenshots/continue.webp" alt="The Continue page"></td>
    <td><img src=".github/assets/screenshots/completed.webp" alt="The Completed page"></td>
  </tr>
  <tr>
    <td align="center">Continue</td>
    <td align="center">Completed</td>
  </tr>
</table>

## Download

1. Go to the [Releases](https://github.com/axiuhh/Baikal/releases/latest) page.
2. Download the latest `.apk` for your device: `arm64-v8a` for almost every modern phone or handheld, or the plain `baikal-<version>.apk` (universal) if you're not sure.
3. Install it on your Android device. Baikal installs alongside other apps of its kind rather than replacing them.

Baikal doesn't come with any extensions or content. Add extension repos under **Settings → Browse → Extension repos**.

## Disclaimer & Development Note

This is a personal project, I built for myself, that I decided to share publicly. Combining features from other apps I love, Foldchiyomi and Aniyomi, and adding some features of my own with AI coding assistance (Claude) to make the perfect all in one app for me. I hope a lot of other people like it too. I have done my best to test every feature extensively, but I'm just one person with limited hardware available to me, so your mileage may vary.

* Please report any bugs or issues in **this repository's Issues tab**, not to the Aniyomi, Foldchiyomi, or Mihon teams.
* Baikal has no affiliation with any content providers and hosts zero content.

## Credits

Baikal wouldn't be possible without the open-source projects it builds on:

- **[Aniyomi](https://github.com/aniyomiorg/aniyomi)** (Apache-2.0): the app Baikal is built on, for anime and manga together.
- **[Foldchiyomi](https://github.com/GarrettKK/Foldchiyomi)** by [GarrettKK](https://github.com/GarrettKK) (Apache-2.0): the WebGPU manga reader and its foldable two-page layout, which Baikal's reader is ported from.
- **[webgpuviewer](https://github.com/mpreg-ca/webgpuviewer)** by mpreg (MIT): the GPU page viewer under the reader. Its license is in [`webgpuviewer/LICENSE`](webgpuviewer/LICENSE).
- **[Mihon](https://github.com/mihonapp/mihon)** and **[Tachiyomi](https://github.com/tachiyomiorg/tachiyomi)** (Apache-2.0): the manga reader architecture all of these share.
- **[mpv](https://mpv.io)**, which plays your anime, and every other library listed under **More → About → Open source licenses**.
- The logo is drawn from the outlines of the [Noto Sans](https://fonts.google.com/noto) fonts (SIL Open Font License).
- The waving seal on the About page is a GIF found on [Klipy](https://klipy.com/gifs/seal-wave-2); its original source is unknown. If it's yours, please open an issue.

## License

Baikal is licensed under the [Apache License 2.0](LICENSE). Code taken from other projects keeps its own license and copyright notices.

## Support

If you enjoy Baikal and want to support ongoing maintenance, testing and future updates, you can leave a tip on Ko-fi:

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/axiuhh)
