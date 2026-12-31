# Blauncher

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher"><img src="docs/google-play-badge.png" alt="Get it on Google Play" height="64"></a>
</p>

<p align="center">
  <b>Free on <a href="https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher">Google Play</a></b> · no ads · no internet permission<br>
  <a href="https://bradflaugher.github.io/Blauncher/">Website</a> ·
  <a href="https://bradflaugher.github.io/Blauncher/privacy/">Privacy policy</a> ·
  <a href="https://github.com/bradflaugher/Blauncher/releases/tag/latest">Latest APK</a>
</p>

A minimal, monochrome, gesture-driven Android launcher that gets out of the way.
The home screen is a plain black screen (or white, for e-ink) with an optional built-in Date widget
(centered and bold) up top, optional borderless standard Android widgets in the
open middle, and 0 to 6 monochrome icon-only buttons along the bottom (no text
or borders — defaulting to **Apps & search** and your password manager).
Everything else is a gesture away.

**Tap the search button** (or bind **Apps & search** to a swipe gesture) for
your apps and combo web search. **Long-press** empty space for settings. On
first run a small tip card teaches those gestures, then what the date and
dock buttons do, one at a time, and gets out of the way; **Settings → Help
and FAQ** has the rest on one page, and the **[user guide](GUIDE.md)** covers
everything. Settings also has **Send feedback** (a new GitHub issue), **Share
Blauncher** and **Rate Blauncher** (its Google Play page; the app never asks
for a rating).

## Screens

<p align="center">
  <img width="16%" src="docs/screenshots/tips.png" alt="First run: the home screen with the centered bold date, a tip card above the borderless icon dock reading Welcome, tip 1 of 3, Tap the search button for your apps">
  <img width="16%" src="docs/screenshots/home.png" alt="Home screen: a borderless monochrome standard Android digital clock widget and five borderless monochrome icon-only dock buttons along the bottom with Search centered">
  <img width="16%" src="docs/screenshots/folder.png" alt="An open dock folder: the Agents icon is lit and its folder, drawn in outline above the dock, lists ChatGPT, Claude, Gemini, Perplexity and Copilot by name">
  <img width="16%" src="docs/screenshots/light.png" alt="The light theme: the same home screen and open Agents folder in black on white">
  <img width="16%" src="docs/screenshots/drawer.png" alt="App drawer: full-width combo search bar at the top, then categories, each with its own monochrome glyph and a small app count">
  <img width="16%" src="docs/screenshots/settings.png" alt="Settings: sticky Search settings bar, Jump-to-section chips, Home dock with custom borderless icons, Icon spacing and Icon size">
</p>

<p align="center"><sub>First run &nbsp;·&nbsp; Home &nbsp;·&nbsp; Dock folder &nbsp;·&nbsp; Light &nbsp;·&nbsp; App drawer &nbsp;·&nbsp; Settings</sub></p>

## What it does

- **Dark, light, or your wallpaper.** Plain black by default, a black-on-white
  light theme that suits e-ink screens, or follow the system. Prefer a picture?
  Turn on **Wallpaper** and pick one in your phone's own wallpaper picker;
  a soft veil keeps everything readable.
- **A calm home screen with a 0–6 icon-only dock.** Along the bottom
  sit 0 to 6 crisp, borderless monochrome icon buttons with no text beneath them
  (choose **Icon spacing** between *Balanced*, *Spread*, and *Compact*, set
  **Icon size** to *Large* on a tablet, or clear all buttons for a pure gesture
  screen). Pin **Apps & search**, any installed
  Android app, Android pinned shortcuts (such as ConnectBot hosts), web links,
  or direct `ssh://` links. On first run you get **Apps & search** (`🔍`) plus
  your installed password manager (Bitwarden, 1Password, Proton Pass, KeePassDX,
  and others). Drag or tap arrows in **Settings → Home dock** to reorder
  instantly, or long-press any dock button on Home to edit or slide it left
  and right in place.
- **Folders in the dock.** Make any dock button a folder for a category, say
  Agents: tap its icon and the apps pop up as a clean list of names, most used
  first; tap again to close it. Have up to six, one per category, in any
  position. You choose how many apps are listed; a big category ends in a
  **+ 92 more** row that opens it in the drawer. Add one in **Settings → Home
  dock**, or long-press a category in the drawer, where you can rename it too.
- **340+ open-source monochrome icons + Custom SVG import.** Choose from
  340+ categorized, searchable monochrome icons powered by Lucide, Simple
  Icons, and LobeHub Icons — including AI & coding agents (ChatGPT, Gemini,
  Claude, Claude Code, Antigravity, Herdr, Grok, Codex, OpenCode, Cursor,
  Perplexity, DeepSeek, Copilot, Ollama, Mistral, Kimi, Qwen, Devin, Windsurf,
  and more), 100+ popular app brands (Bitwarden, 1Password, Signal, WhatsApp,
  Spotify, Obsidian, GitHub, Tailscale, etc.), and general line-art glyphs —
  import your own **custom `.svg` icons** from your device, or use Android
  15's automatic monochrome app icon or the original app icon.
- **Parent lock.** Handing the tablet to a child? **Settings → Parent lock**
  puts a math question, for about age 10 and up, in front of Blauncher's
  settings, and the app drawer too if you like. There is no code to remember,
  and the buttons pinned to Home keep working. It covers Blauncher only, not
  other apps or Android's own settings.
- **Optional standard Android widgets + built-in Date widget.** Keep the
  middle of Home blank for gestures, or place up to 3 clean, borderless standard
  Android widgets via **Settings → Widgets** (searchable widget picker, system
  bind & configure support, drag-to-resize, reorderable, plus optional
  **Monochrome widgets**). Tapping a widget opens its app, long-pressing it
  opens its menu, and swipe gestures keep working across it. Blauncher's built-in centered, bold **Date** (taps
  open your calendar; long-press picks the app) can be toggled on or off in
  **Settings → Widgets** whenever you prefer a standard Android clock or
  calendar widget.
- **Searchable Settings with Jump-to-Section.** Settings opens with a sticky
  **Search settings** bar and quick jump chips (**Home dock**, **Widgets**,
  **Gestures**, **Drawer & search**, **Web & SSH links**, **Display**, **Parent
  lock**, **About**) so
  any option is a tap or a couple of letters away.
- **Home and the drawer are one surface.** Tap the **Apps & search** dock
  button (or bind **Apps & search** to swipe up, left, or right) and the
  sheet lifts cleanly with a full-width combo app/web search bar and your
  categories below it. What you type finds your apps, listed under the bar,
  to tap, and Enter (or the filled `→` button that appears while typing)
  sends your query to the engine you choose (divid3 by default, or
  DuckDuckGo, Google, Bing, Brave, Kagi, Startpage, Ecosia, Perplexity,
  ChatGPT) in your default browser, or hands it to the browser's own engine.
  An app opens only when you tap it, and Enter always searches the web.
  Swipe down from the bar or the top of the list, or go back, and it all
  settles back to the quiet home screen.
  Swipe down on Home for notifications; swipe up, left or right for three
  apps (or **Apps & search**) of your choice (the first swipe each way asks
  which).
- **Search, or pick a category.** With nothing typed, your apps come up as a
  short list of categories sorted on-device (Agents, Messages, Family, News,
  Video, Audio, Books, Games, Money, Shopping, Travel, Dining, Events, Health,
  and Tools), each with a small monochrome glyph and its app count. A compact
  on-device semantic embedding model places unfamiliar apps into the closest
  available category automatically, so there is no catch-all "Other" bucket.
  Tap one to list its apps; opening another closes it, so the list always
  fits above the keyboard. Long-press an app to change its categories,
  including several at once, or tap **New category** right there (or in
  **Settings → App drawer & search → Custom categories**) to create your own
  categories with custom names, monochrome icons, bulk app assignment, pinning,
  smart ordering, and Home dock folders. To keep distracting apps or web links out of your
  categories without disabling them or breaking deep links, open **Settings →
  App drawer & search → Hidden from browse** to tick items in bulk, or toggle
  **Hide from categories (search-only)** directly in an app's Group sheet or a
  web link's editor — hidden items stay out of categories, while searching
  still finds everything and **Show hidden apps** at the bottom of the drawer
  gives you a temporary one-visit peek at the full list. **Add an app** sits
  beside **Add a web link** and **Add an SSH link** at the bottom of the drawer
  and asks to open your app store (defaults to Google Play Store when installed,
  or configurable in **Settings → App drawer & search → App store** for devices
  with Galaxy Store, F-Droid, Aurora Store, Obtainium, Accrescent, or any other
  store app).
- **Websites and SSH sessions, right beside your apps.** Share any web or
  `ssh://` link to Blauncher from Android's Share menu, type a web address or
  `ssh://` URI in the search bar and tap the **Add …** row, or use **Add a web
  link** / **Add an SSH link** at the end of the categories (or **Settings →
  Web & SSH links**). Give it a name and categories if you like (or tick **Hide
  from categories (search-only)** to keep it searchable only). It is listed,
  searched (by name or address) and ordered just like an app; a tap opens web
  links in your browser and `ssh://` links in your installed SSH client (such as
  ConnectBot).
- **An order that follows your day.** Groups shift with the time of day, news
  in the morning, tools during work, video and books in the evening, then sharpen from
  the apps you actually open. Inside each group, the apps you open most come
  first. Pin any groups to the top; Agents is pinned by
  default. Reset the learning any time in Settings.
- **Private by construction.** No internet permission, no usage-stats access,
  no accounts, sync, analytics, accessibility service, or launcher-managed
  wallpaper. What it learns lives in local preferences excluded from backups.
  It does not ask to see every installed app (`QUERY_ALL_PACKAGES`), only
  the launchable ones it lists. Private Space is supported with a
  tap-to-unlock row at the bottom of the drawer. Details in
  [`SECURITY.md`](SECURITY.md).
- **Phones, tablets, foldables and Chromebooks.** Phones stay in portrait;
  larger screens rotate freely and keep your place when they do. With a
  keyboard or mouse, the wheel, the up arrow or Enter opens the apps, a
  letter key starts a search with it, and right-click opens Settings. Back is predictive everywhere
  but Home, and TalkBack gets every gesture as an action.

## Latest Android, no compatibility code

Blauncher targets the latest public stable Android and the toolchain tracks
the latest Android Gradle Plugin and Gradle. It installs on Android 15 and
up, because that is the newest API the code uses (Private Space), not
because it carries code for older phones: there are no version checks.
Full policy in [`AGENTS.md`](AGENTS.md).

## Install

<a href="https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher"><img src="docs/google-play-badge.png" alt="Get it on Google Play" height="56"></a>

Blauncher is free on [Google Play](https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher),
which keeps it up to date. Install it, open it, and tap **Set as default
launcher**. Requires Android 15 or newer.

Prefer to sideload? Download `Blauncher.apk` from the
[latest release](https://github.com/bradflaugher/Blauncher/releases/tag/latest),
optionally verify it against `Blauncher.apk.sha256`
(see [`SECURITY.md`](SECURITY.md)), then install it the same way.

## Build

Toolchain versions are pinned in Gradle. Building needs a JDK at least as
new as the Java version `compileOptions` targets in `app/build.gradle` (CI
installs the one named in `.github/workflows/build-release.yml`), and an
Android SDK with the platform and build tools named there.

```sh
./gradlew lint test assembleDebug   # what CI runs on every PR
./gradlew assembleRelease           # unsigned release APK
./gradlew bundleRelease             # unsigned release bundle (.aab) for Google Play
```

CI passes the version in through the environment:

```sh
BLAUNCHER_VERSION_CODE=42 BLAUNCHER_VERSION_NAME=1.0.42 ./gradlew assembleRelease
```

The application ID is `com.bradflaugher.blauncher`; the source namespace is
`app.olauncher`.

### Signed releases

Set all four variables or none. A partial configuration fails the build.

```sh
export BLAUNCHER_KEYSTORE_PATH=/absolute/path/to/blauncher.jks
export BLAUNCHER_STORE_PASSWORD=store-password
export BLAUNCHER_KEY_ALIAS=key-alias
export BLAUNCHER_KEY_PASSWORD=key-password
./gradlew assembleRelease
```

### CI

Every push to `main` runs lint and tests and builds a signed release; one
that changes the app also replaces the `latest` release with `Blauncher.apk`, `Blauncher.apk.sha256`,
`Blauncher.aab` (for Google Play), and `mapping.txt` (R8 deobfuscation for
Play crash reports). Pull requests run the same checks and build unsigned
artifacts without publishing. The version code is the workflow run number,
so it only goes up; renaming or recreating the workflow would reset it, and
Play rejects any upload whose version code is not higher than the last.
The same run uploads `Blauncher.aab` to Google Play's Closed testing -
Alpha track and syncs the store listing below to Play; **Actions › Promote
to production** moves a tested build to production (see
[MAINTAINING.md › Releasing](MAINTAINING.md#releasing)).
CodeQL scans Kotlin and the workflows on every push and weekly.

Secrets: `PLAY_SERVICE_ACCOUNT_JSON` (in the `google-play` environment),
`BLAUNCHER_KEYSTORE_BASE64`, `BLAUNCHER_STORE_PASSWORD`,
`BLAUNCHER_KEY_ALIAS`, `BLAUNCHER_KEY_PASSWORD`.

## Google Play

The store listing (title, descriptions, icon, feature graphic, screenshots,
release notes) lives in `fastlane/metadata/android/en-US` in the layout
`fastlane supply` reads.

1. **Upload.** CI uploads every signed `main` build that changes the app to
   Closed testing - Alpha with `mapping.txt` and `changelogs/default.txt`, and syncs this
   listing (`PLAY_SERVICE_ACCOUNT_JSON`, see `MAINTAINING.md`). Use Play App
   Signing; to keep Play and sideloaded installs updating each other, enrol
   the existing `BLAUNCHER_*` key as the app signing key and use a separate
   upload key.
2. **App content.**
   - Privacy policy: <https://bradflaugher.github.io/Blauncher/privacy/>
     (also linked from Settings).
   - Data safety: no data collected or shared. The app has no `INTERNET`
     permission, backups and device transfer are disabled, and web searches
     are handed to another app by intent.
   - Ads: none. App access: no login; set Blauncher as the default home app
     to review it.
   - Target audience: not directed at children. Category: Personalization.
3. **Permissions.** `ACCESS_HIDDEN_PROFILES` shows and unlocks Private Space
   in the drawer (only granted to the default home app); expect a
   justification prompt and attach a short video of unlocking it.
   `REQUEST_DELETE_PACKAGES` backs the drawer's Uninstall action, which
   always goes through the system confirmation. `EXPAND_STATUS_BAR` backs
   the swipe-down-for-notifications gesture.
4. **Screenshots** must be 9:16 or 16:9 PNG or JPEG without alpha. Tablet
   screenshots must be real tablet captures. The ones in `images/` are
   captioned captures of a debug build on an Android emulator with a
   `google_apis` image (so `adb root` works), which `prepare-device.sh`
   sizes as a phone, 7-inch or 10-inch screen, made with the scripts in
   `tools/screenshots/` (all safe to re-run on the same emulator):
   - `prepare-device.sh <serial> phone|seven|ten [landscape]` sizes the
     screen to 9:16 or 16:9, installs the debug APK, makes it the home app,
     blacks out the wallpaper, sets System UI demo mode, and
     brings the first-run tips back (the debug build takes
     `--ez reset_tips true` and `--ez skip_tips true` on its launch intent,
     for screenshot and test runs).
   - `capture.sh <serial> tools/screenshots/raw/<device>/<name>.png` saves
     the current screen as RGB.
   - `caption.py` (`uv run --with pillow tools/screenshots/caption.py`)
     adds the app name, a bold headline and a subline from `captions.tsv`,
     centred over a soft monochrome glow, and
     writes every listed shot into `images/`. Fetch the Roboto variable font
     once (the curl line is at the top of `caption.py`).
   - The README images in `docs/screenshots` are the raw captures, without
     captions.

## Docs

- [`GUIDE.md`](GUIDE.md): gestures, screens, settings
- [`SECURITY.md`](SECURITY.md): reporting, release verification, privacy
- [`AGENTS.md`](AGENTS.md): contributor and agent instructions, latest-only policy
- [`site/`](site/): the website and privacy policy, published to GitHub Pages
  (see [`MAINTAINING.md`](MAINTAINING.md#the-website))

## License

GPL-3.0. See [`LICENSE`](LICENSE). Blauncher began as a fork of
[Olauncher](https://github.com/tanujnotes/Olauncher) by Tanuj Notes and is
released under the same terms. Built-in monochrome dock icons include assets
from [Lucide](https://lucide.dev/) (ISC), [Simple Icons](https://simpleicons.org/)
(CC0-1.0), and [LobeHub Icons](https://lobehub.com/icons) (MIT). On-device
category embeddings are distilled offline from
[minishlab/potion-base-8M](https://huggingface.co/minishlab/potion-base-8M) (MIT).
