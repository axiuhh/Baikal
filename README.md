<div align="center">

<pre>
(•⩊•)っ)3
</pre>

# Baikal

### Anime and manga, together — with a reader made for foldables

*Requires Android 8.0 or higher.*

</div>

Baikal is a free, open-source app for Android to watch anime and read manga, comics and webtoons from one library. It is named after the seal of Lake Baikal, whose likeness is above.

## Features

### Watching
- A full player built on mpv, with subtitles, audio tracks, custom buttons and picture-in-picture.
- Skip the opening and ending in one tap — from markers in the video, crowd-sourced timestamps (AniSkip), or the intro length each series remembers.
- Episodes, seasons, downloads and progress kept with the rest of your library.

### Reading
- **Two pages side by side on a foldable.** Unfold the phone and the reader shows a two-page spread; fold it and the cover screen goes back to one page — in place, without reloading. Pick *Always*, *When wide* or *Never* instead under **Dual page view**.
- **A page curl that follows your finger.** Grab the edge or a corner and the page rolls over, showing the back of the sheet and casting shadows; spreads turn like a book. Other transitions, or none, are in the reader's settings, with an optional paper-flip sound.
- **Bubble zoom.** Double-tap (or long-press) a speech bubble and it lifts off the page, enlarged and sharpened on the phone's GPU. Swipe for the next bubble in reading order; **Zoom to panel** frames the panel under your finger instead.
- **Asks how a new series reads** — right to left, left to right, vertical or webtoon — and remembers it for that series. Or give a category a reading mode, and its series follow it without asking.
- All drawn on the GPU by the high quality renderer (**Settings → Reader**), with the classic reader a switch away.

### Your library
- Extensions and extension repositories, categories, filters and sorting.
- Trackers: MyAnimeList, AniList, Kitsu, MangaUpdates, Shikimori, Simkl, Bangumi and more.
- **Migrate a whole source at once** when an extension goes away: **Browse → Migrate**, pick the source, **Migrate all**. Every entry is matched by title on the new source and moved with its progress; anything without a confident match stays for you to move by hand.
- Export your extension repos to a small file and import them on a new phone in seconds.
- **Ice**, Baikal's own theme, among many, and a library whose covers can be sharp or round, packed or airy.
- Backups to a file or the cloud folder of your choice, and restoring backups from other Tachiyomi-family apps.

## Download

Get the APK from [Releases](https://github.com/axiuhh/Baikal/releases):

- `baikal-arm64-v8a-<version>.apk` is for almost every modern phone.
- `baikal-<version>.apk` works on any device if you're not sure.

Baikal installs alongside other apps of its kind rather than replacing them.

## Help

### Extensions
Baikal doesn't include or make extensions, and can't fix them. Add an extension repository under **Settings → Browse → Extension repos** by pasting its index URL, then install extensions from **Browse → Extensions**. When one stops working, check for an update to it first, and report problems to whoever maintains it.

### When a source goes away
Use **Browse → Migrate** to move entries to another source: tap one entry to search for it yourself, or **Migrate all** to move every entry of that source at once.

### Storage and local files
On first launch Baikal asks for a folder to keep downloads, backups and local files in; change it under **Settings → Data and storage**. To read or watch files already on your phone, put them in that folder's `local` subfolders, one folder per series, and open **Local source** under **Browse**.

### Library updates
Library updates run in the background on the schedule set in **Settings → Library**. If an update reports errors, open the entry in WebView (from its menu) to pass a website's checks, and keep extensions up to date. Updating a very large library too often can make sources slow or block you.

### Tracking
Log in to trackers under **Settings → Tracking**, then link an entry from its tracking button. Progress syncs as you read and watch.

### Something else
[Open an issue](https://github.com/axiuhh/Baikal/issues) with your Baikal version (from **More → About**), your device and Android version, and what happens.

## Privacy

Baikal has no accounts or servers of its own and sends no analytics. It talks to the sources and trackers you choose.

## License

Baikal is licensed under the [Apache License 2.0](LICENSE). It is built on open-source projects in the Tachiyomi family and on a WebGPU page viewer under the MIT license ([`webgpuviewer/LICENSE`](webgpuviewer/LICENSE)); their copyright notices are kept with their code. The logo is drawn from the outlines of the Noto Sans fonts (SIL Open Font License).
