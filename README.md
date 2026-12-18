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

A minimal, gesture-driven Android launcher that gets out of the way. The
home screen is a black screen with the date, a search bar, and a shortcut
button (your password manager to start, any app you like after). No app
icons, dock, or widgets. Everything else is a
gesture away.

**Tap the search bar** for your apps. **Long-press** for settings. That is
the whole interface. On first run a small tip card teaches those two gestures, then
what the date and the shortcut do, one at a time, and gets out of the way;
**Settings → Help and FAQ** has the rest on one page, and the
**[user guide](GUIDE.md)** covers everything. Settings also has **Send
feedback** (a new GitHub issue), **Share Blauncher** and **Rate Blauncher**
(its Google Play page; the app never asks for a rating).

## Screens

<p align="center">
  <img width="24%" src="docs/screenshots/tips.png" alt="First run: the home screen with a tip card above the search bar reading Welcome, tip 1 of 3, Tap the search bar for your apps">
  <img width="24%" src="docs/screenshots/home.png" alt="Home screen: the date at the top, and at the bottom a search bar reading Search apps and the web, beside a round shortcut button wearing a key glyph">
  <img width="24%" src="docs/screenshots/drawer.png" alt="App drawer: the search bar at the top, a one-line tip, then categories, each with its own colored glyph and a small app count; People is open, its apps listed under it">
  <img width="24%" src="docs/screenshots/settings.png" alt="Settings: the Blauncher card with Help and FAQ, Send feedback, Share Blauncher and Rate Blauncher, then Smart ordering">
</p>

<p align="center"><sub>First run &nbsp;·&nbsp; Home &nbsp;·&nbsp; App drawer &nbsp;·&nbsp; Settings</sub></p>

## What it does

- **A home screen with almost nothing on it.** The date up top; along the
  bottom, a search bar and a shortcut button. The search bar is one search
  for apps and the web: what you type finds your apps, listed under the
  bar, to tap, and Enter sends your query to the engine you choose
  (divid3 by default, or DuckDuckGo, Google, Bing, Brave, Kagi, Startpage,
  Ecosia, Perplexity, ChatGPT) in your default browser, or hands it to the
  browser's own engine.
  The shortcut button finds an installed password manager (Bitwarden,
  1Password, Proton Pass, KeePassDX, and others) on its own and wears a key;
  point it at any app and give it any of some thirty line-art glyphs.
  Swipe down for notifications; swipe up, left or right for three apps of
  your choice (the first swipe each way asks which).
- **Home and the drawer are one surface.** Tap the search bar and it rides
  up to the top of the screen with the keyboard, your app categories below
  it: type a few letters and they give way to the matching apps, best first. There is one
  search with one rule: an app opens only when you tap it, and Enter always
  searches the web. Swipe down from the bar or the top of the list, or go
  back, and it all settles back to the quiet home screen.
- **Search, or pick a category.** With nothing typed, your apps come up as a
  short list of categories sorted on-device (Agents, Chat, Mail, Social,
  Family, Focus, News, Video, Audio, Books, Travel, Dining, Events, Tools,
  and more), each with a small colored glyph and its app count.
  Tap one to list its apps; opening another closes it, so the list always
  fits above the keyboard. Long-press an app to change its categories,
  including several at once. To keep distracting apps or web links out of your
  categories without disabling them or breaking deep links, open **Settings →
  Smart ordering → Hidden from browse** to tick items in bulk, or toggle
  **Hide from categories (search-only)** directly in an app's Group sheet or a
  web link's editor — hidden items stay out of categories, while searching
  still finds everything and **Show hidden apps** at the bottom of the drawer
  gives you a temporary one-visit peek at the full list. **Add an app** sits
  beside **Add a web link** at the bottom of the drawer and asks to open your
  app store (defaults to Google Play Store when installed, or configurable in
  **Settings → Home screen → App store** for devices with Galaxy Store,
  F-Droid, Aurora Store, Obtainium, Accrescent, or any other store app).
- **Websites, right beside your apps.** Share any link to Blauncher from
  Android's Share menu (**Add a web link**), type an address in the search bar
  and tap **Add … as a web link**, or use **Add a web link** at the end of
  the categories (or Settings). Give it a name and categories if you like (or
  tick **Hide from categories (search-only)** to keep it as a searchable
  bookmark). It is listed, searched (by
  name or address) and ordered just like an app, with no icon, and a tap
  opens it in your browser.
- **An order that follows your day.** Groups shift with the time of day, news
  in the morning, focus during work, video and books in the evening, sleep and
  meditation from about 8:30 pm, then sharpen from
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
     blacks out the wallpaper, sets dark mode and System UI demo mode, and
     brings the first-run tips back (the debug build takes
     `--ez reset_tips true` and `--ez skip_tips true` on its launch intent,
     for screenshot and test runs).
   - `capture.sh <serial> tools/screenshots/raw/<device>/<name>.png` saves
     the current screen as RGB.
   - `caption.py` (`uv run --with pillow tools/screenshots/caption.py`)
     adds the app name, a bold headline and a subline from `captions.tsv`,
     centred over a soft glow in one of the drawer's category colours, and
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
released under the same terms.
