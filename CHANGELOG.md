# Changelog

All notable changes to Baikal are documented here.

## [1.2.4]

### Reader
- **Crop borders is on by default**, and now also works with two pages side by side. Scans that
  pad their pages with black or white borders (common with manga) fill the screen instead of
  sitting small in the middle of it: each page fits its half of the screen by its content, and
  the padding goes past the edges. Turn it off in Settings → Reader → Crop borders.

## [1.2.3]

### Reader
- **Fill thin gaps around pages** (on by default; Settings → Reader): when a page almost fits the
  screen, it's enlarged slightly to fill it instead of leaving thin bars beside it, trimming at
  most 3% from each edge. Big screens and resizable windows no longer need pixel-perfect sizing.

## [1.2.2]

### Fixed
- The "extension updates available" notification no longer makes a sound, and isn't posted again
  each time the app restarts.
- Resizing the app's window (on a PC, in split screen, or unfolding a foldable) no longer restarts
  the main screen: it simply lays itself out again, faster, and keeps your place.

## [1.2.1]

### Mouse
- **Alt + mouse wheel**: scrolls the page you're on up and down, without turning it.
- **Alt + drag**: moves the page around with the mouse, without turning it or tapping anything.

## [1.2.0]

### Mouse and keyboard
For a mouse and keyboard on a PC (through Selkie or an emulator), DeX, or a tablet's keyboard.
- **Mouse wheel**: turns the page, one page per notch, so you can read one handed or spin quickly to
  a page. A touchpad's two-finger scroll does the same.
- **Ctrl + mouse wheel**: zooms in and out on the spot under the pointer (a touchpad's pinch works
  too). Drag to move around a zoomed page, and **Shift + wheel** moves it sideways.
- **Reader keys**: ← → and Space / Shift + Space turn pages, Page Up / Page Down too, Home and End
  jump to the first and last page, N and P (or Ctrl + ← →) change chapter, Ctrl + = and Ctrl + -
  zoom, Ctrl + 0 fits the page again, M or Tab shows the menu, G opens the page slider, D turns
  the two-page spread on or off, and Esc closes the menu or leaves the reader.
- **Everywhere**: Ctrl + 1 to 6 open the tabs of the bottom bar, and Esc goes back.

### Fixed
- Resizing the reader (a window on a PC, split screen, or unfolding a foldable) left the page at the
  size it had before: a small page in a large reader. Pages now fit the new size.

## [1.1.0]

### Tabletop mode
- On a foldable propped half open like a laptop, the video plays on the top half and the controls
  sit on the bottom half. The new tabletop button in the player turns it on any time, on any phone.
- The controls are frosted glass lit in the series' colors, or plain black. Choose the default in
  Settings → Player → Display, and switch it while you watch with the light switch.
- Back on the bottom half opens your library below the video, so you can browse while the show keeps
  playing. A little remote button takes you back to the controls. Where the phone can't share its
  screen that way, the show carries on in picture-in-picture instead.
- Works with a controller: the d-pad moves between the buttons, and B is back.

### Continue
- Series with an episode or chapter that came out since you last watched or read them are marked
  "New episode" or "New chapter".
- A new sort puts them first.

### Fixed
- Picking the episode that's already playing, from the library or elsewhere, no longer reloads it.

## [1.0.1]

### Fixed
- The Manga filter on Continue and Completed, the Manga tab in Downloads and the Manga start
  screen option said "Library entries" instead of "Manga".

### Changed
- Nerpa on the Completed page sits still instead of bobbing, and a little further in from the edge.

## [1.0.0]

Baikal's first public release.

Baikal is a personal project, shared as it is.

### What's in it
- **Anime and manga in one library**: a full mpv player, and a GPU-drawn reader with a page curl
  that follows your finger and bubble zoom for speech bubbles.
- **Made for foldables**: two pages side by side when unfolded, and the series' cover on the cover
  screen while you read.
- **Casting to a TV**, as YouTube does: the phone becomes a remote for playback, episodes, subtitles
  and their style, quality and the TV's volume. You can browse the app while the TV plays.
- **Continue and Completed**: everything you're partway through, and everything you've finished,
  each with its gold star.
- **Full controller support**, with buttons you can rebind.
- **Ice**, Baikal's own theme, custom themes, frosted glass, tilting covers and Nerpa the seal.
- Bulk migration of a whole source, extension repo export and import, and backups copied to the
  cloud.

### Fixed since the last beta (1.16.3)
- **The app crashed when it went to the background on the player settings** (Settings > Player),
  for example while setting the subtitle language.
- **The player could crash when it was opened again**, before the video's shape was known.
- **With a controller on the casting remote's buttons, the back button couldn't be reached.** The
  seek bar caught the d-pad, so up and down moved it instead of moving past it. It's touch-only
  now; a controller seeks with left and right.
- **The controller settings had boxes over the frosted background.** Their rows are see-through
  now, like other settings.
- **"Split wide pages" and "Invert split" in the reader's settings sheet changed the wrong
  settings.** They now change the right ones, and splitting and rotating wide pages can't both be
  on, as in Settings > Reader.

### Changed since the last beta
- **A new app icon background:** the Ice theme's deep blue.
- **Nerpa's holiday hats** all lean slightly the same way and are a little smaller. They stay the same size
  whatever face Nerpa makes, so feeding Nerpa no longer makes the hat grow past the bar.
- **Sad Nerpas** on every empty and error screen (an empty library or category, a search with no
  results), in place of the faces inherited from Aniyomi.
- **Incognito mode puts sunglasses on Nerpa** at the top of More.
- **About:** the waving seal is at the top, and Nerpa is at the bottom.
- **Playback speed is gone from casting.** Many TVs mute the sound at speeds other than 1×, which
  looks like a bug, so the TV always plays at normal speed.
- The subtitle setting is called **Language**, as there's one.
- Continue and Completed have shorter descriptions in More.
- The crash screen no longer points to a Discord server (Baikal doesn't have one).

## Betas

Before 1.0.0, Baikal was tested in a series of beta builds numbered 1.0.0 to 1.16.3. Their changes
are below. Version 1.0.0 still installs over any of them.

### Beta 1.16.3 (2026-11-30)

#### Fixed
- **WebView pages flickered, and some crashed the app.** "Open in WebView" from a series or source
  page put the WebView among the app's own screens, inside the main window. That window draws
  everything a second time for its frosted glass, and a WebView page can't be drawn twice: it
  flickered, and some pages crashed the app. 1.14.1 only turned off the frost on the WebView
  screen's own layout, not on the main window around it. Now every "Open in WebView" opens a
  separate window with nothing drawn over the page but its own bar.
- If a page's renderer crashes, Baikal now reopens the page a moment later instead of from inside
  the WebView's own crash callback.

### Beta 1.16.2 (2026-11-30)

#### Added
- **A warning when Android System WebView is out of date.** The WebView screen now shows a banner
  with the version, and tapping it opens WebView's Play Store page so you can update it. An old
  WebView, such as one left after its updates were uninstalled, makes pages flicker or fail to load.
  Earlier, a WebView crash in Baikal had Android suggest uninstalling the updates. It's safe to
  update WebView again.

### Beta 1.16.1 (2026-11-30)

#### Changed
- **A controller works like it does in the player while casting.** It controls the TV, and none of
  its buttons reach the phone's screen, so you can't back out of the remote or press its buttons by
  mistake.
  - **Controlling the TV (the default):**
    - The d-pad seeks left/right and changes the TV volume up/down.
    - Your player buttons (play/pause, previous/next episode, seeking) work on the TV.
    - B does nothing.
  - **Using the remote's buttons:** press Select. The d-pad and A then move around and press the
    remote's buttons, and B or Select goes back to controlling the TV.
  - A line under the remote shows which mode you're in.
- **The remote button you see while browsing** is now the same frosted-glass button as a series'
  Start and Resume button.
- **Preferred subtitle language is a dropdown** (Settings > Player > Subtitles) with one main
  language. You can still pick others for a series in the player. Casting uses the same setting, so
  the separate "Subtitles when casting" setting is gone.
- **Excluding a series is per page.** Removing from Continue asks about excluding from Continue only,
  and the same for Completed. A series that isn't done yet can be kept off Completed and still show
  on Continue. Series excluded from both in 1.16.0 stay excluded from both.

#### Fixed
- **Episode +/− on the casting remote closed the player** with "Index 3 out of bounds for length 0".
  Changing episode reset the episode's list of video sources while the previous episode's sources
  were still loading. A late one was then written into the empty list, which crashed the player.
  Late results for an episode you've left are now ignored.
- **Changing speed while casting muted the TV.** Baikal now reloads the episode on the TV at the new
  speed from the same spot, keeping your subtitles and audio track, instead of changing speed
  mid-play. The speed also carries over to the next episodes. Some TVs can't play sound at speeds
  other than 1× at all, and the speed list now says so.

### Beta 1.16.0 (2026-11-30)

#### Added
- **A new casting remote.** It's frosted glass over soft lights that take their colors from the
  series' cover and follow what the TV is doing: brighter and moving while it plays, dimmer when
  paused, pulsing while it loads, and flashing when you skip. It's laid out like a TV remote: a
  volume rocker, a ring with play/pause, back 10 and forward 10 seconds, subtitles and speed, an
  episode rocker, and keys for quality, subtitle style and audio. Held upright, the remote sits at
  the bottom within thumb reach. Sideways, what's playing and the remote sit side by side, so it
  fits small screens, and "Stop casting" is always in the top bar.
- **Browse while casting.** The back arrow on the remote takes you to the series' episode list while
  the TV keeps playing. A small remote button in the bottom right of the app brings the casting
  controls back, without restarting the episode.
- **Control the TV with a controller.** While casting, your player buttons from Settings > Controller
  work on the TV (play/pause, previous/next episode, seeking). The d-pad seeks left/right and changes
  the TV volume up/down. Select lets you move around the remote's buttons, and B goes back to the
  episodes.
- **A default subtitle language for casting**, in Settings > Player > Subtitles > "Subtitles when
  casting". The TV starts with subtitles in that language, so you don't have to pick English every
  time. If an episode has none in that language, it uses the ones on your phone.
- **Select and remove on Continue and Completed.** The × on each row is gone. Tap and hold a series
  to select it, tap others to add them, then press delete. You're asked, for each one, whether to
  also exclude it from both Continue and Completed for good. "Excluded series" in the top bar lists
  those, each with "Show again". Completed now has removal too.

- **Your controller rumbles when Nerpa rolls on the ice** in the library: a swell as it tips over
  and a thump as it lands. This uses the controller's own motors, not the phone's.

#### Changed
- **Completed matches the rest of the app**: plain rows like Continue, each with a gold star, and a
  simple header with your total. The library progress bar is gone, and Nerpa no longer shifts the
  header when its face changes.
- **Baikal is in American English**: color, toward, canceled, center and the like.


#### Removed
- **Nerpa's tips**: the tip bubble by the library search, the peek at the end of a chapter, and
  their settings. They may come back once Baikal's features have settled.

#### Fixed
- **The Watch and Read buttons on Continue couldn't be reached with a controller.** Pressing right
  on a row now moves to its button, and left moves back.
- **Subtitles on the TV still had a black box when the background was set to None.** A fully
  see-through background was sent as color 0, which the Cast SDK treats as "not set", so the TV used
  its default black box. It's now sent so the TV shows no box. Any opacity above 0 already worked.
- **The sound stopped when changing the playback speed while casting.** Some TVs lose the sound when
  the speed changes mid-play. Baikal now briefly reloads the video at the same spot and unmutes it,
  which brings the sound back.
- **The cover screen still played the rotation animation when the inner screen rotated.** Both
  screens rotate together as one transition, led by the reader's window. While the cover is showing,
  the reader now rotates with a crossfade instead of a spin. On the cover screen, that crossfade is
  between two identical upright covers, so nothing visibly moves.

### Beta 1.15.0 (2026-11-30)

#### Added
- **Completed**, a new page in More, right below Continue. It works like a shelf of achievements:
  every series you've finished (every chapter read or every episode watched) gets a big gold star,
  shows "100%", and says when you earned it. A summary card at the top shows how many you've
  finished out of your library, with a progress bar and the episodes and chapters that adds up to.
  Nerpa sits beside it, delighted. Series you're caught up on that are still coming out say "Caught
  up · more coming". Filter by All, Anime or Manga, and tap one to open it.
- **Subtitle style when casting.** "Subtitle style" on the casting screen replaces "Subtitle size",
  with a live preview. You can set:
  - size and font, plus bold and italic
  - text color and opacity
  - the edge: outline, drop shadow, raised, sunken or none
  - the background behind the text, from none to solid black.
  The default is now white outlined text with no black box. Your style is saved and sent with every
  episode you cast.
- **The casting controls turn to portrait.** While casting, the controls turn with the phone, so you
  can hold it like a remote. The lock button in the top corner keeps them in portrait. When you stop
  casting, the player goes back to its usual orientation.
- **Cover screen brightness**, a slider under "Cover on the cover screen" in the reader's settings
  and in Settings > Reader.

#### Fixed
- **The cover on the cover screen moved when the phone was turned.** The art was already held
  upright, but it still played the screen-rotation animation. Baikal now asks the cover screen not
  to rotate and, if it rotates anyway, to skip the animation, so the art stays still.
- **Turning on "Cover on the cover screen" while reading did nothing until the series was reopened.**
  The reader's settings sheet is a window of its own, and while it was open the system refused to
  show the cover, so Baikal didn't try again. Now the cover appears as soon as you close the sheet.

### Beta 1.14.1 (2026-11-30)

#### Fixed
- **"Open in WebView" crashed Baikal** ("The installed version of WebView caused Baikal to crash")
  and pages loaded only partly. The WebView screen had Baikal's frosted bars, which draw the page a
  second time to blur it, and a WebView page can't be drawn twice. It now has plain bars. If a page
  still crashes the WebView, Baikal reopens it once instead of crashing.
- **Nerpa's end-of-chapter peek** sits above the reader's page number instead of under it.

### Beta 1.14.0 (2026-11-30)

#### Added
- **More control while casting**, all from the casting screen:
  - Change or turn off subtitles, and change the audio track.
  - Switch quality or source; casting carries on from where it was.
  - Playback speed, subtitle size, previous and next episode, and the TV's volume.
- **Remove series from Continue**: the × on a row removes it, with Undo. "Clear Continue" in the top
  bar removes everything shown, after asking. A removed series comes back if you read or watch it
  again.
- **Bulk migration searches by every name a series goes by.** It gets each title's English,
  romanised Japanese, Japanese and other names from AniList and tries each on the new source. For
  example, My Hero Academia is found where it's listed as Boku no Hero Academia.

#### Fixed
- **Subtitles changed language when casting** (e.g. English on the phone, Arabic on the TV). The TV
  was given the source's first subtitle track. It now gets the same one as the phone, or none if
  there's no match, rather than another language.
- **The phone could keep playing along under the TV.** While casting, it's now muted and stays
  paused.

### Beta 1.13.2 (2026-11-30)

#### Fixed
- **Chromecast: some sites' episodes still wouldn't play** ("Expected URL scheme…"). These sites
  serve the stream's playlist without a .m3u8 name, so Baikal didn't recognise it and passed it on
  to the TV unchanged. The TV then couldn't find the video segments it lists. Baikal now recognises
  playlists by what's in them.

#### Removed
- **Nerpa's home screen widget.**

### Beta 1.13.1 (2026-11-30)

#### Fixed
- **Chromecast showed the episode's title, then went back to the TV's idle screen.**
  - Streams are now checked before casting, and the TV is told what kind of video segments they
    use. When it isn't told, it guesses, and a wrong guess stops playback without an error.
  - Segments some sites disguise as pictures reach the TV as plain video.
  - Casting works with a VPN on the phone.
- **When the TV can't play something, the casting screen now says why**: the TV couldn't reach the
  phone, the video site refused, or the TV's own error. There's also a Try again button.

### Beta 1.13.0 (2026-11-30)

#### Changed
- **Nerpa's widget moves.** Each time of day is a short loop:
  - Night: asleep, with z's drifting up and away under twinkling stars.
  - Morning: Nerpa blinks, waves and stretches.
  - Afternoon: it dives after a passing fish and comes back with it, star-eyed.
  - Evening: a swaying song.

  The water ripples underneath, and it's all seen through aquarium glass.
- **The cover on the cover screen fills it** edge to edge, and stays upright however you turn the
  phone.
- **Continue sits at the top of More**, right under Incognito mode.

#### Fixed
- **Nerpa peeks at the end of every chapter**: on the last page, or the last spread in dual-page,
  with or without animated page turns. Before, it only showed on the separate between-chapters
  page, which is off by default. It slides back down after five seconds.

#### Added
- **See all of Nerpa's tips** in Settings → Appearance.

#### Removed
- **Your year with Nerpa.**

### Beta 1.12.0 (2026-11-30)

#### Added
- **Chromecast, like YouTube.** A cast button shows in the player when there's a Chromecast or
  Google TV on your Wi-Fi. Pick one and the episode carries on on the TV from where you were, and
  the phone becomes the remote: play/pause, seek, skip back or forward 10 seconds, and stop, with
  the usual cast notification on the lock screen. Next episodes go to the TV too. Stop casting and
  it carries on on the phone from where the TV got to. Downloaded episodes and subtitles cast too;
  styled subtitles lose their styling. The phone needs to stay on the same Wi-Fi with Baikal open.
- **Continue** (More → Continue): every series you're partway through, anime and manga, newest
  first, with a progress bar and how many are left. Tap one for the series, or Read/Watch for the
  next chapter or episode.
- **Your year with Nerpa** (More): swipe through your year: chapters and episodes, time spent,
  favorite series, your longest streak, busiest month, favorite day, and the rank Nerpa gives
  you.
- **Nerpa's home screen widget**: Nerpa on its ice floe on Lake Baikal, drawn in text. It sleeps
  under the moon at night, has a fish in the afternoon, and gets snow in winter. Under it is the
  last series you were on. Tap it for Continue.
- **Nerpa's tips**: now and then (at most every six hours) Nerpa offers a tip in a bubble. At the
  end of a chapter it peeks up from the bottom with what's next. Settings → Appearance → Nerpa's
  tips turns both off.
- **Backups to the cloud** (Settings → Data and storage): pick a file in Google Drive, Dropbox,
  OneDrive or any app that offers files, and each automatic backup is copied over it.

### Beta 1.11.0 (2026-11-30)

#### Added
- **Cover on the cover screen** (Reader settings → General, and Settings → Reader). On a foldable,
  while you read unfolded, the cover of what you're reading shows on the outside screen. This uses
  Android's dual-screen display mode, so it only works on foldables that allow apps to use it (the
  Pixel Fold does); elsewhere the option does nothing.
- **Bunny ears for Nerpa** from Palm Sunday to Easter Monday.

### Beta 1.10.0 (2026-11-29)

#### Fixed
- **Jump to bottom with a controller now focuses the last chapter or episode** instead of the back
  button. The series screens weren't telling the button where to land.
- **The fish stays eaten.** After Nerpa catches it, the pill slides back up empty. The fish also
  flies straight up into Nerpa's mouth now, instead of arcing over it and coming back down.

#### Changed
- **Nerpa is always there**: the setting to turn it off is gone.
- **A little more frost along the bottom of the library's bar.**

### Beta 1.9.0 (2026-11-29)

#### Added
- **Feed Nerpa.** Pulling the library down to refresh brings down a fish, which flaps once it's
  pulled far enough. Let go and it's tossed up in an arc into Nerpa's mouth, and Nerpa gets stars
  in its eyes: (★⩊★)っ)3.

#### Fixed
- **Downloaded chapters keep up with fast page turning.** Two pages now decode at once instead of
  one, and downloaded chapters decode further ahead: 5 pages, or 8 in dual-page.
- **Endless category swiping is for swiping only.** With a controller, the d-pad and L1/R1 stop at
  the first and last categories, and left from the first category reaches the rail.
- **Jump to bottom with a controller lands on the last chapter or episode.**
- **Single chapters and episodes can be downloaded with a controller**: right from the row goes to
  its download button, and left goes back.

### Beta 1.8.0 (2026-11-29)

#### Added
- **Nerpa naps.** Left alone for half a minute, the library seal dozes off, (-⩊-)っ)3, with z's
  drifting up and away from it. Any touch or button wakes it.
- **Holiday hats for Nerpa**: Santa's through Christmas, a witch's for Halloween, a party hat for
  New Year.
- **Nerpa pull-to-refresh**: pulling the library down, Nerpa slides down on its belly, delighted
  once it's far enough, and wiggles while the library refreshes.
- **A sad Nerpa when a search finds nothing**, (╥⩊╥)っ)3 or (´;⩊;)っ)3, in the library and in Settings.
- **"Jump to bottom" for episodes**, as for chapters.

#### Fixed
- **Nerpa's roll shows all of it**, all the way round, instead of being cut off.
- **The d-pad no longer pulls the library's refresh down** at the top of the list. Only a finger
  does.
- **"Jump to bottom" says what it does**, has its own double-arrow icon rather than the download
  one, lines up with the download buttons below it, and works with a controller. After the jump,
  focus goes down with the list.
- **Endless category swiping is in Settings → Library**, where search finds it, as well as in the
  library's display options.

#### Changed
- **"Close Baikal?" is frosted glass**: the screen behind blurs under a see-through, ice-rimmed
  card (Android 12 and up, where the system's blur is on).
- **Faster quick swiping through online chapters**: pages download three at a time, eight ahead of
  where you are. They're downloaded only, not decoded, so this uses storage, not memory.

### Beta 1.7.0 (2026-11-29)

#### Added
- **Tap the library seal to pick up where you left off**: the last chapter read on the Manga tab,
  the last episode watched on the Anime tab (a note if there's nothing yet).
- **Hold the seal** for a little buzz, a delighted (>⩊<)っ)3, a roll on the ice, and a wave that
  tips the covers one after another, corner to corner.
- **Swipe round the categories endlessly** (library display options → Tabs): past the last
  category is the first again, both ways.
- **Jump to the bottom of a series' chapters** with the button on the chapters header.
- **B in the library asks before closing Baikal**, so one stray press can't. It can be turned off
  in Settings → Controller.

#### Fixed
- **Quicker back to the library from a series**: the way back takes 300 ms whatever the transition,
  and the droplet no longer draws both screens offscreen while it runs.
- **Unfolded, pages are ready however fast you turn them**: the reader decodes whole spreads ahead
  (three turns ahead, two back), and the next spread right after the one showing.
- **Controllers no longer get stuck in the bottom bar or rail**: up from the bottom bar and across
  from the rail go into the library, open or closed.
- **Controllers no longer get stuck on sliders** (the library frost slider and the rest): left and
  right change them, up and down move on.
- **Back to the top of a settings list with a controller, the first option shows** rather than
  hiding behind the top bar.
- **B and Select close the player's More, audio and subtitle menus.**
- **In the player, B with the controls up leaves the episode** (Select, then B, is a quick way
  out). With the controls hidden it does nothing, so a stray press can't end an episode.

#### Changed
- **A little more frost along the library's top bar** (about 10%).
- **The waving seal sits under the About text**, above the GitHub link.
- **Builds come from version updates**: GitHub builds a release when the version changes (or on
  demand), not on every commit.

### Beta 1.6.0 (2026-11-29)

#### Fixed
- **Snappier again.** The frost behind each screen ran its noise shader over the whole screen on
  every frame the content moved. It's now drawn once into a cached layer and reused, compiled once
  for the app, and skipped where there's no frost. Cover tilt no longer creates an animation for
  every cover as the grid scrolls: one per grid drives the cover being touched.
- **No more flashing loading circles**: spinners only show for loads that take a while (400 ms).
- **Controllers never get stuck in a top bar.** Down from any top bar goes into the screen, and a
  screen opened with a controller starts with focus in its content (Settings included, without
  pressing right first).
- **"How does this series read?" and other sheets work with a controller**: they open on their
  first option, and focus no longer stops on the sheet's background.
- **The player's More menu (and its other sheets) work with a controller**: the d-pad and A get
  around them, and B closes them.
- **With a controller connected, an episode starts with the controls hidden**: the controller is on
  the video, and Select brings the controls up.

#### Changed
- **Library frost: light, normal or heavy** (Settings → Appearance). Light is as it first was,
  normal as it is now. The frost no longer reaches down across the library's top bar; instead it
  runs subtly along the bar's bottom edge.
- **The rail and Start / Resume are plain frosted glass**: clear, with what's behind them showing
  through, and no frost texture of their own.
- **The seal sits right beside the search button**, whatever the library's name and however wide
  the screen.
- **A slimmer, sleeker scrollbar.**

### Beta 1.5.0 (2026-11-29)

#### Added
- **Settings → Controller**: what each controller button does in the library, reader and player.
  Pick an action and press the button for it; a button already used in that section swaps over.
  You can reset everything to the defaults. The d-pad, A and B stay Android's, for getting around.
- **Getting around the player with a controller.** Select switches from controlling the video to
  navigating the player's buttons (lock, skip intro, tracks, more). The controls stay up, the
  d-pad moves a ringed focus between them and A presses one. Select or B goes back to the video.
- **Controller bindings from the player**: with a controller connected, the player's top bar has a
  controller button that opens its bindings right there.
- **The series' big cover tilts** under your finger, as covers do in the library.
- **A seal waves hello** on the About page.

#### Changed
- **The navigation rail is milky frosted glass** when a foldable is open, matching the navigation
  bar. It has a frost body of its own, since nothing scrolls behind a rail.
- **Start / Resume is milky frosted glass**, readable on the page, rather than a dark tinted button.
- **With a controller, down from Start / Resume** goes to the first chapter or episode. The d-pad
  carries on down the list from there.
- **The library's frost is stronger** and reaches down across its top bars and tabs, where covers
  washed the usual frost out. Everywhere else keeps the usual, subtler frost.
- **The seal sits beside the search button** in the library header.
- **Watch / Read** fit on one line like the rest, and open the other side in place of the series:
  back now leads straight to the library, however often they were pressed.

### Beta 1.4.0 (2026-11-29)

#### Added
- **Make your own themes.** Settings → Appearance → Theme has a *New theme* tile: pick a main
  color (and, if you like, a second color, an accent and a background tint), a style
  (balanced, vibrant, expressive or faithful to the colors) and a name. Baikal builds full,
  readable light and dark schemes from them, previewed as you go. Your themes sit with the
  premade ones: tap one to use it, hold it to edit or delete it.
- **Controller support** for Android handhelds and gamepads. The d-pad and stick move focus, A
  selects and B goes back. Focus is now easy to see: a stronger highlight throughout, and in the
  library the focused cover lifts inside a ring.
  - **Library**: L1/R1 change category, L2/R2 change tab.
  - **Reader** (both engines): L1/R1 turn pages, L2/R2 change chapter, Y or Start opens the menu.
  - **Player**: A (with the controls hidden) or Start plays and pauses, X or Select shows the
    controls, L1/R1 change episode, L2/R2 seek.
- **Watch anime / Read manga** on every series page. If the same series is in your other library,
  it opens straight away; otherwise that side's global search opens, already searching for it
  (season numbers and bracketed extras set aside).
- **The seal in the library header**, (•⩊•)っ)3, beside Anime and Manga. Settings → Appearance can
  turn it off.

#### Changed
- **Ice and the Baikal visual effects for everyone**: updating to 1.4.0 switches them on once.
  Anything you change afterward stays changed.
- **The navigation rail is frosted glass** when a foldable is open, like the navigation bar it
  replaces, with its icy edge facing the content.
- **Start / Resume is frosted glass**, tinted with the theme's color. So are the other floating
  buttons.
- About and Settings name the app: "Baikal stable v1.4.0".

#### Fixed
- Pressing a cover no longer slices the lifted, tilted cover flat along its sides, and no longer
  paints a box over the frost around it. The press shows on the cover itself.
- A collapsed description no longer paints a band of background color over the frost under its
  expand arrow. The last line now fades into whatever is behind it. The series backdrop fades
  the same way.

### Beta 1.3.0 (2026-11-29)

Install this one: 1.2.0 builds don't have the changes below. **Settings → About** should say 1.3.0.

#### Changed
- **Frosted Ice is subtler, and strictly in the background.** It's now a soft rime around the
  screen's edges, a little heavier in the corners and finely grained on Android 13 and newer, at
  a lower opacity. It's drawn as part of each screen's background, so covers, icons and text
  always sit on top of it. The snowflakes, frost ferns and the icicles hanging off the bars are
  gone; bars and sheets keep their frosted glass, a faint frost and a crisp icy edge, all within
  their own bounds.
- **3D cover tilt follows your finger across the library.** The grid tracks the finger and tilts
  whichever cover it's over, up to 18°, lifting a little with a glint of ice. Press, hold a moment
  and slide to sweep the tilt across covers without scrolling. A quick drag still scrolls, a
  horizontal swipe still changes category, and a long press still selects.
- Builds of `main` now carry the app version in their name (`baikal-arm64-v8a-v1.3.0-main-…apk`,
  "Baikal v1.3.0 (latest)"), and tagged releases are published, not left as drafts.

#### Fixed
- The frost shader used uniforms not every AGSL compiler accepts; it now compiles everywhere,
  and falls back to plain gradients rather than failing wherever shaders can't run.

#### Verified
- **Visual effects tested as they're drawn.** New rendering tests draw Frosted Ice and the cover
  tilt off-device, the way a phone renders them, and touch them as a finger would. They check
  that a fresh install has every effect on, that the frost is subtle, stays at the edges and sits
  behind icons and text (light and dark, with and without the shader), and that frosted bars draw
  nothing over the content. On the library's own grid inside the category pager, they check that
  a pressed cover tilts and springs back, that a slide after a hold carries the tilt to the next
  cover, and that tapping, long-press selection and category swipes still work.

### Beta 1.2.0 (2026-11-28)

#### Added
- **Baikal visual effects**, under **Settings → Appearance**, with a master switch and one for each:
  - **Frosted Ice**: top bars, the navigation bar, search bars and sheets as frozen glass — what scrolls behind them blurred (Android 12 and newer; tinted before), a crisp icy 1dp edge, and frost gathering along the outer edge. Sheets blur the whole app behind them where the device allows it.
  - **3D cover tilt**: press a library cover and drag, and it tilts toward your finger with a glint of icy light, springing back flat when you let go. Scrolling and long-press selection work as before.
  - **Opening a series**: *Droplet* spreads the series' screen in a circle from the exact point you tapped, with ripples at its edge, and draws back into it when you go back; or *Thaw* (from a frosted blur to sharp), *Rise* (up from below), or *Standard*.

### Beta 1.1.0 (2026-11-28)

#### Added
- **Reading modes for categories.** Give a manga category a reading mode (the new button on its row in **More → Categories**), and series in it without one of their own open in it — no question on first opening. Tag your Western comics "Comics", set it to left to right, and keep right to left as the default.
- **Ice**, Baikal's own theme and now its default: snow-white and Baikal blue by day, lake-night navy and glacier cyan in the dark.
- **Library look** under **Settings → Appearance**: cover corners and the space between covers.
- **Export / import extension repos** under **Settings → Browse**: your repos alone, in a small file, to set a fresh install up in seconds.
- **Skip openings marked in the video.** Chapters named like "Opening", "OP", "Ending" or "ED" in the file now get the Skip button, and an episode with a known opening teaches its series the intro length for the quick skip.

#### Fixed
- The choices in "How does this series read?" were cut short ("Paged (left…"); they're now full-width rows that fit, on the cover screen too.

### Beta 1.0.0 (2026-11-28)

The first release of Baikal.

#### Added
- **Two-page spreads for foldables.** "When unfolded" shows two pages on a foldable's inner screen and one on its cover screen, switching in place as the phone folds and unfolds. "Shift spread pages" in the bottom bar pairs a chapter the other way round.
- **Interactive page curl**, the default page transition, for single pages and spreads, plus a choice of other transitions and an optional page-turn sound.
- **Bubble zoom**: double-tap or long-press a speech bubble to open it enlarged and sharpened; swipe from bubble to bubble. **Zoom to panel** frames the panel under your finger.
- **High quality renderer**: the GPU-drawn reader all of the above runs in, on by default, with the classic reader a switch away in **Settings → Reader**.
- **First-open reading mode**: a series opened for the first time asks how it reads.
- **Bulk migration**: **Migrate all** moves every entry of a source to another at once, for anime and manga.
- **Bottom edge menu**, a tap zone layout where only the bottom edge opens the menu.

#### Improved
- Opening a chapter no longer flashes a loading circle when it loads quickly.
