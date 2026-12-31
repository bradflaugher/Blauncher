# Blauncher User Guide

Blauncher is a minimal, monochrome, gesture-driven Android launcher that stays
calm by default: a plain black home screen (or white, in the light theme) with an optional built-in Date widget
(centered and bold), optional borderless standard Android widgets in the open
middle, and 0 to 6 borderless icon-only dock buttons along the bottom (no text
beneath them). The app teaches what you need on first run (see [First-run
tips](#first-run-tips)); this page is the full tour, and
[Questions](#questions) answers the usual ones.

## Install and set up

1. Install Blauncher from [Google Play](https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher),
   which keeps it up to date. Prefer to sideload? Download `Blauncher.apk`
   from the
   [latest release](https://github.com/bradflaugher/Blauncher/releases/tag/latest)
   (optionally verify it against `Blauncher.apk.sha256` — see `SECURITY.md`)
   and install it (you may need to allow installs from your browser or file
   manager).
2. Open it and tap **Set as default launcher**.
3. Requires Android 15 (API 35) or newer.

## First-run tips

A fresh install shows a small card above the home dock that teaches one
thing at a time:

1. **Tap Search for your apps.** Your app categories are listed under the
   combo search bar, and typing finds any app. Tap the Search button, or just
   tap the card.
2. **Long-press for settings.** Touch and hold any empty spot, or tap the
   card.
3. **Tap the date or a dock button.** The date opens your calendar and dock
   buttons open your pinned apps, shortcuts, or links (Apps & search and your
   password manager to start); hold any of them to customize. Use one, or tap
   the card to say got it.

Each tip goes away for good once you have done what it says; nothing times
out, so a tip is never gone before it has done its job. The first time the
apps come up, one line under the search bar adds: type to find an app,
long-press an app for its menu. It goes once you open any app's menu,
or tap its **×**.

- **×** on the home card skips all the tips at once.
- **Settings → Help and FAQ** lists every gesture on one page (with the apps
  your swipes are actually set to), answers the usual questions, and has
  **Show tips again** to bring the tips back.
- Updating from a build without tips: if you had already opened settings,
  the tips are skipped for you. If you had already finished the two-tip
  tour, the newer date-and-shortcut tip is skipped too.
- With TalkBack, the home screen offers **Open apps** and **Open settings**
  as actions, and the tip card reads as a button that does what it teaches.

## The home screen

The home screen has three quiet zones:

1. **Built-in Date widget (optional)** centered and bold at the top — taps open
   your calendar; long-press to pick another app. Turn it on or off in
   **Settings → Widgets** if you prefer a standard Android clock or calendar
   widget.
2. **Open middle area (optional standard Android widgets)** — blank by
   default so the whole middle of the screen is open for gestures, or host
   up to **3 borderless standard Android widgets** via **Settings → Widgets**
   (or by pinning a widget from another app).
3. **Home dock (0 to 6 borderless icon-only buttons)** along the bottom — crisp
   monochrome icons with no borders and no text beneath them. Fresh installs
   start with **Apps & search** (`🔍`) and your installed password manager
   (`🔑`); you can customize, reorder, add up to 6 buttons (5 centers a middle
   button like Search), or remove them all for a pure gesture home screen.

Home and the app drawer are one surface. Tap the **Apps & search** dock
button (or a swipe gesture bound to **Apps & search**) and the drawer sheet
lifts with the full-width combo search bar at the top, the keyboard up, and
your app categories filling in below it while the home screen fades away.

| Gesture | What it does |
| --- | --- |
| **Long-press empty space** | Opens **Settings** — this is the big one to know |
| Tap **Apps & search** (dock button or swipe) | Your app categories under the combo app/web search bar, with the keyboard up |
| Swipe up | Opens an app you choose, or **Apps & search** |
| Swipe down | Notification shade (or search — configurable) |
| Swipe left | Opens an app you choose, or **Apps & search** |
| Swipe right | Opens an app you choose, or **Apps & search** |
| Tap a widget | The widget's own button or list item, or its app anywhere else on it |
| Long-press a widget | Its menu: resize, move, settings, remove, and **Blauncher settings** |
| Tap the date | Opens your calendar (when the built-in Date widget is on) |

Until a swipe has an app, swiping that way opens the app picker (with
**Apps & search** at the top) so you can choose one; after that it opens
your choice. Change or turn off any of them in **Settings → Gestures**.

- **Home dock (0–6 borderless icon-only buttons)** — configure in **Settings →
  Home dock**, or long-press any button on Home to edit it directly. Each
  button can target:
  - **Apps & search** — lifts the combo search bar and app drawer.
  - **App** — any installed Android app.
  - **Pinned shortcut** — Android shortcuts exported by apps (for example, a
    specific ConnectBot SSH host shortcut).
  - **Web link** — any `http://` or `https://` URL.
  - **SSH link** — any `ssh://user@host/#session` URL (handed via
    `ACTION_VIEW` to ConnectBot or your installed SSH handler).
  Each button uses one of **340+ categorized, searchable open-source
  monochrome icons** (Lucide, Simple Icons, and LobeHub Icons — including
  ChatGPT, Gemini, Claude, Claude Code, Antigravity, Herdr, Grok, Codex,
  OpenCode, Cursor, Perplexity, DeepSeek, Copilot, Ollama, plus 100+ popular
  app brands and line-art glyphs), your own **imported custom `.svg` icons**
  (tap **Import SVG icon** in the icon picker; long-press a custom icon to
  delete it), Android 15's **Auto monochrome** adaptive app icon, or the app's
  **Original** icon. Drag the grip handle or tap `←` / `→` in
  **Settings → Home dock** to reorder effortlessly, or long-press any button
  on Home to slide it left/right in place. Set **Icon spacing** to **Balanced**
  (default), **Spread** (edge-to-edge), or **Compact**, and **Icon size** to
  **Standard** or **Large** (made for tablets; on a phone, icons grow as far as
  the row has room for).
  An app in a paused work profile or a locked Private Space stays bound until
  it is actually uninstalled.
- **Folders in the dock** — any dock button can be a folder: one app category,
  opened as a list of app names. Add one in **Settings → Home dock → Add button →
  Target → Folder**, or long-press a category in the drawer and choose **Add
  folder to Home**. You can have as many as the dock has room for (6), each
  for its own category, and move them like any other button.
  - **Tap the icon** to open the folder just above the dock. **Tap it again**,
    tap anywhere else, or go back to close it. Tap another folder's icon to
    switch to that one.
  - **Tap a name** to open the app. **Tap the folder's tab** to open the whole
    category in the drawer. **Long-press** the icon or anything in the folder to
    edit it.
  - Apps are in the same order as in the drawer: the ones you open most come
    first. **Which come first** lets you tap apps in an order of your own; the
    rest still follow, most used first. **Automatic** goes back.
  - It lists up to 8 apps (**Apps listed** sets 1 to 12), and fewer when the
    screen or your text size leaves less room. When there are more, the last row
    says so (**+ 92 more**) and opens the category.
  - The icon and name are the category's until you pick your own. To change
    which apps are in it, use **Group** in an app's long-press menu.
  - Apps hidden from browse and Private Space apps never show in it.
- **Standard Android widgets (0–3)** — add in **Settings → Widgets → Add
  Android widget**. The searchable picker groups every installed Android widget
  provider with its preview and default size, handles Android's widget bind
  permission and any widget configuration screen. On Home a widget's own
  buttons and lists work as usual, tapping any other part of it opens its app,
  and your swipe gestures still work across it (a list inside a widget scrolls
  instead). **Long-press a widget** for its menu: **Resize height** (drag the
  handle, then tap the widget or go back to finish), **Widget settings** (when
  the widget exposes a configuration screen), **Move up** / **Move down**,
  **Open \<App\>** (when the widget has no configuration screen of its own),
  **Remove**, and **Blauncher settings**. **Settings → Widgets** has the same menu, with preset heights
  (`Compact`, `Medium`, `Tall`, `Extra tall`). **Monochrome widgets** (on by default) renders third-party
  widgets in calm grayscale without distracting frames so they blend into
  Blauncher's monochrome home screen. Toggle **Date (built-in)** on or off here
  whenever you add your own clock or calendar widget.
- **Combo search bar (in the lifted drawer)** — one search for apps and the
  web, and the only one:
  - As you type, the apps below the bar narrow to the ones your text
    matches, best match first (a name that starts with your text beats one
    that only contains it). Tap any of them to open it; nothing opens by
    itself.
  - **Enter** (the keyboard's Go key) or the filled **send** (`→`) button
    that appears beside the bar while there is text always searches the web,
    even when an app matches: an app opens only when you tap it. So you can
    search for `weather` with a Weather app installed.
  - The box grows to a few lines and then scrolls, and there is no length
    limit, so whole paragraphs are fine. Shift+Enter on a hardware keyboard
    starts a new line. An **×** at the end of the bar clears the text.
  - The results come from the **search engine** picked in Settings → App
    drawer & search: divid3 (a private search router) by default, or DuckDuckGo,
    Google, Bing, Brave Search, Kagi, Startpage, Ecosia, Perplexity, or
    ChatGPT. The launcher builds the results URL itself and opens it, so
    nothing waits for a second enter.
  - **Browser default** is also there: it hands the raw text to the browser
    as a web search and lets the browser choose the engine. Some browsers
    only put the text in their address bar and wait for enter, which is
    why it is not the default. Failing everything, DuckDuckGo opens.
  - Unsent text is a **draft**: it stays if you close the apps, scroll the
    list, open settings, switch apps to copy something, rotate, or the
    launcher restarts. Only a successful web search, opening an app while
    there is text, or the **×** button empties the bar, and if no app could
    take the search the text stays put.
- **Long-press** the built-in date to choose which app it opens.
- **Keyboard and mouse** (Chromebooks, desktop windows): scroll the mouse
  wheel, or press the up arrow or Enter, to bring up your apps; type a letter
  to start a search with it; right-click empty space for Settings.
- **TalkBack**: every home gesture — all apps, Settings, the swipe-left and
  swipe-right apps (when enabled) and the swipe-down action — is also in the
  home screen's custom actions menu.
- Back puts your apps away; with them down it does nothing on the home
  screen, as in any launcher. Everywhere else it is predictive back: start the back swipe and the screen behind
  peeks through before you let go. Phones stay in portrait; tablets,
  unfolded foldables and desktop windows rotate freely, and rotating,
  folding or resizing keeps you on the screen you were on.

## Your apps

Tap the search bar on the home screen. With the keyboard up there is room
for a short list, so your apps come up as **categories** (Agents, Messages,
Family, News, Video, Audio, Books, Games, Money, Shopping, Travel, Dining,
Events, Health, and Tools): one row each, with its small monochrome glyph,
its name and how many apps it holds. A compact on-device embedding model places
every app into the best available category automatically, without an "Other" bucket.

- **Tap a category** to list its apps under it, the ones you open most on
  top (apps you have not opened from here follow, alphabetically); its name
  turns bold. Tap another and that one opens instead, so the list never
  outgrows the room above the keyboard. Tap the open one to close it. Every
  category starts closed each time your apps come up.
- **Long-press a category** to add it to the Home dock as a
  [folder](#the-home-screen) (or take it off), keep it at the top of the drawer,
  or rename it (for built-in categories, an empty name brings back the original;
  for custom categories, choose **Edit category** or **Delete category**).
- **Custom categories** — make your own categories with any name and monochrome
  glyph. Tap **New category** right inside an app's **Group** sheet, a web/SSH
  link editor, or the dock folder chooser, or manage them in **Settings → App
  drawer & search → Custom categories** (where you can also pick apps in bulk).
  Custom categories work everywhere built-in categories do: smart ordering,
  pinning to the top, and Home dock folders. Deleting one removes its dock
  folder and returns apps with no other group to automatic placement.
- The categories are in **smart order** (below): pinned ones first, then
  the ones the launcher guesses you want right now.
- A freshly installed app (marked ✦) shows its ✦ on its category too, until
  it is an hour old.
- An app can sit in several categories; it is listed in each.

- **Search** is the bar above the list. Type and the categories give way to
  the apps that match, best first, each with its category's glyph; an app
  opens only when you tap it. Enter always searches the web.
- Scrolling the list puts the keyboard away so you can browse; the text
  stays.
- **Long-press an app** for its menu: **Uninstall · Rename · Group ·
  Info**. Saving an empty name in **Rename** brings back the original one.
  - **Group** opens a sheet named after the app that lists every category
    with its glyph and shows where the app is now — the automatic pick is
    already ticked. Tick several to have the app appear under each, tap
    **New category** to create one on the spot, or tick
    **Hide from categories (search-only)** to keep the app out of category
    browsing, then **Save**. **Automatic** clears your group picks and lets
    the launcher decide again.
- **Drawer actions** at the bottom of the categories (above Private Space):
  - **Blauncher settings** opens Settings, however full your home screen is.
    Typing `settings` or `blauncher` in the search bar offers it too.
  - **Add a web link** opens the web link editor.
  - **Add an SSH link** opens the SSH link editor (`ssh://user@host/#session` or
    bare `user@host/#session`).
  - **Add an app** asks to open your app store. By default (**Automatic**) it
    prefers Google Play Store when installed, or lets you choose if multiple
    alternative stores are installed without Play Store; change your default
    anytime in **Settings → App drawer & search → App store** (including choosing any
    installed store or another app).
  - **Show hidden apps** (shown whenever at least one app is hidden from
    browse) temporarily reveals hidden apps in your categories for this visit
    and switches to **Hide hidden apps**; closing the drawer or launching an
    app hides them again automatically.
- To choose which apps are hidden from category browsing in bulk, open
  **Settings → App drawer & search → Hidden from browse** to filter by app or
  category, switch between **All** and **Hidden**, and tick any apps you want
  to hide. Hidden apps stay out of categories (and empty categories disappear),
  while searching still finds every app and deep links keep working untouched.
- With **TalkBack**, each category reads its name, its app count and whether
  it is open; each app reads its name with its group and whether it is new,
  in a work profile, or in Private Space. The menu items are offered as
  actions on the app, no long-press needed.
- **Long-press a web or SSH link** (below) for the same menu with **Remove** in
  place of Uninstall and **Edit** in place of Info.
- If your device has a **Private Space**, it appears at the bottom of the
  list with a tap-to-unlock row; once unlocked, its apps are listed in their
  own categories below it.
- Swipe down from the search bar or the top of the list, or go back, to put
  your apps away. Pressing the home button or opening an app does too.

## Parent lock

For a tablet you share with a child. **Settings → Parent lock → Lock** has three
choices:

- **Off** (default).
- **Settings**: Settings, and everything on Home that changes it, ask first:
  long-pressing empty space, a dock button, a folder, a widget or the date.
- **Settings and app drawer**: so do your apps and the search bar, however you
  open them (a dock button, a swipe, a folder's **+ more** row, the keyboard).

The question is a multiplication just past the times tables, such as 17 × 8:
something a grown-up can work out and most children under 10 can't. There is no
code to set or forget. A wrong answer brings a different question, and three in a
row a 30-second pause. It asks every time, so nothing stays unlocked when you
hand the tablet back.

What is pinned to Home keeps working without a question, dock folders included, so
that is where a child's apps go. **Settings → Home dock → Icon size → Large**
makes them easier to hit. A swipe with no app chosen does nothing while the
lock is on.

The lock covers Blauncher only. The notification shade, other apps and
Android's own settings stay open; use the device's parental controls for apps,
purchases and screen time.

## Web & SSH links

Websites and `ssh://` sessions can sit in the list right beside your apps. There
are four ways to add one:

- **Share a link to Blauncher** from any browser or app via Android's Share
  menu (**Add a web link**): the editor opens right over the app you were
  using with the web or `ssh://` address (and title, if provided) filled in;
  saving or closing returns you where you were. If the link is already saved, it
  opens for editing instead of making a duplicate.
- **Type its address in the search bar** (`nytimes.com` or
  `ssh://user@host/#session`). Under any matching apps a row offers **Add … as a
  web link** or **Add … as an SSH link**; tap it and the address is already
  filled in. (Enter still searches the web with it.)
- **Add a web link** or **Add an SSH link** at the end of your categories in the
  drawer.
- **Settings → Web & SSH links → Add a web link / Add an SSH link.**

In the sheet that opens, type its address (a bare `example.com` gets `https://`;
in the SSH sheet a bare `user@host/#session` gets `ssh://`), give it a name if
you like (otherwise it shows the site's host or SSH session/host), and tick the
categories it belongs in (with none ticked it is placed automatically). You can also
tick **Hide from categories (search-only)** to keep a link out of category
browsing while still finding it by name or address in search. Only `http`,
`https`, and `ssh` addresses are accepted.

- A web or SSH link looks just like an app: listed under its categories, ordered
  by smart ordering, and found by search, by its **name or its address** (typing
  `ycomb` finds a link named *HN* pointing at `news.ycombinator.com`, and typing
  a host, user, or session finds an SSH link), so sites, SSH hosts, and apps
  come up together as you type.
- **Tap it** and a web link opens in your default browser (or whichever app
  Android picks), while an `ssh://` link opens in your installed SSH client
  (such as ConnectBot).
- **Settings → Web & SSH links** lists every link with its address; tap one to
  edit its address, name or categories, or to **Remove** it. Long-pressing it in
  the drawer works too.
- Web and SSH links can also be pinned directly to the **Home dock** (0–6
  borderless buttons). They are not offered for the swipe gestures or the date.

## Smart ordering

The order of the groups is not fixed — it follows the time of day (news
surfaces in the morning, tools during work hours, video and books in the evening)
and quietly learns from what you actually open. Learning happens entirely on
this device, is never sent anywhere, and fades after a couple of weeks.
Inside each category the apps you open most come first, learned the same
way; if you know an app's name, searching is quicker than scrolling anyway.
**Reset** (below) forgets both.

In **Settings → App drawer & search**:

- **Search engine** — where combo search sends web queries.
- **App store** — which store **Add an app** opens.
- **Pinned categories** — pin any number of categories to always stay on top,
  in the order you tap them (numbered as you pick). Agents is pinned by default.
- **Custom categories** — create, edit (name, monochrome icon, and bulk app
  selection), or delete your own categories.
- **Hidden from browse** — bulk-hide distracting apps from category browsing
  while keeping them searchable.
- **Right now** — a read-only peek at which groups the launcher would
  surface first at this moment.
- **App groups → Refresh** — clears all manual group choices and
  re-categorizes every app automatically (asks before doing it).
- **Usage learning → Reset** — forgets everything learned from your
  launches (also asks first).

## Settings reference

Long-press any empty part of the home screen to get here. With no empty part
left, long-press a widget and choose **Blauncher settings**, or tap
**Blauncher settings** at the end of your app categories. Use the sticky **Search
settings** bar at the top to filter any setting live, or tap a
**Jump-to-section** chip (**Home dock · Widgets · Gestures · Drawer & search ·
Web & SSH links · Display · Parent lock · About**) to jump straight there.

- **Home dock** — manage your 0 to 6 borderless icon-only bottom buttons (drag
  handle or `←` / `→` arrows to reorder; add Apps & search, apps, pinned
  shortcuts, web links, or `ssh://` links; pick from 340+ open-source
  monochrome icons, custom SVGs, Android 15 auto-monochrome, or original icons)
  and set **Icon spacing** (*Balanced*, *Spread*, or *Compact*) and **Icon size**
  (*Standard* or *Large*).
  A button's target can also be a **folder**: one app category, opened as a list
  of names.
- **Widgets** — toggle the built-in centered, bold **Date** widget on or off
  (long-press to pick its calendar app), add up to 3 borderless standard
  Android widgets (resize, reorder, reconfigure, or remove), and toggle
  **Monochrome widgets**.
- **Gestures** — swipe-up, swipe-left, and swipe-right targets (any app or
  **Apps & search**; long-press any row to disable) and swipe-down action.
- **App drawer & search** — **Search engine**, **App store**, **Pinned
  categories**, **Custom categories**, **Hidden from browse**, **App groups → Refresh**, and **Usage
  learning → Reset**.
- **Web & SSH links** — add, edit, and remove websites and `ssh://` links listed
  with your apps; see [Web & SSH links](#web--ssh-links).
- **Display** — how the launcher looks:
  - **Theme**: *Dark* (the default: white on black), *Light* (black on white,
    made for e-ink screens, with names in a heavier weight) or *Follow system*.
  - **Background**: *Plain* (the default: solid black, or white in the light
    theme) or *Wallpaper*, which shows your phone's wallpaper behind a soft
    veil of the theme's color so icons and text stay readable on any picture.
    **Choose wallpaper…** then opens your phone's own wallpaper picker;
    Blauncher never handles the picture itself.
  - **Text size** scale across the launcher.
- **Parent lock** — a math question before Settings, or Settings and the app
  drawer, open; see [Parent lock](#parent-lock).
- **Blauncher (About)** — set/change default launcher, app info, **Help and
  FAQ**, **Send feedback**, **Share Blauncher**, and **Rate Blauncher**.

## Questions

The same answers are in **Settings → Help and FAQ**.

- **How do I go back to my old launcher?** Settings → Change default
  launcher, then pick it. Android's own Settings → Apps → Default apps →
  Home app works too.
- **Can I add icons or widgets to the home screen?** Yes, optionally. Use
  **Settings → Home dock** to pin 0 to 6 borderless monochrome icon buttons
  along the bottom (no text beneath them), any of them a folder of apps, and **Settings → Widgets** to add up
  to 3 borderless standard Android widgets (with optional monochrome styling) or
  toggle the built-in Date widget. Remove them all any time for a completely
  blank gesture home screen.
- **An app is in the wrong group.** Long-press it, choose **Group**, and
  tick the groups you want.
- **Why did the order of the groups change?** Smart ordering follows the
  time of day and the apps you open. Pin categories or reset the learning in
  Settings → App drawer & search.
- **Can I see fewer apps?** Your apps open as a short list of categories.
  To hide distracting apps from categories while keeping them in search, go to
  **Settings → App drawer & search → Hidden from browse**. Tap **Show hidden apps**
  at the bottom of the drawer whenever you want a temporary peek at the full
  list.
- **Can I set this up for a child?** Yes. Pin their apps to Home, set
  **Settings → Home dock → Icon size** to **Large**, then turn on **Settings →
  Parent lock**. It covers Blauncher only: use the device's own parental
  controls for apps, purchases and screen time.
- **Can I add websites or SSH links?** Yes: share a link to Blauncher from any
  browser or app, type a web or `ssh://` address in the search bar and tap the
  **Add …** row, or tap **Add a web link** / **Add an SSH link** at the end of
  your categories (or in **Settings → Web & SSH links**). Links are listed and
  searched like apps and open in your browser or SSH client. Long-press one to
  rename, regroup, edit or remove it.
- **Does Blauncher go online?** No. It has no internet permission. A search
  opens in your browser, which does the searching.
- **Found a bug, or have an idea?** Settings → **Send feedback** opens a new
  issue on GitHub.

## Privacy notes

The app requests no internet access, uses no usage-stats permission, and its
data (including what smart ordering learns) never leaves the device — it is
even excluded from device backups. Details in `SECURITY.md` and the
[privacy policy](https://bradflaugher.github.io/Blauncher/privacy/).
