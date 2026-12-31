# Security

Blauncher is a personal hard fork of Olauncher, distributed on
[Google Play](https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher) and as a signed APK
from this repository's GitHub Releases. The Google Play build is the
`Blauncher.aab` from the same CI run.

## Reporting a vulnerability

Please report vulnerabilities privately via
[GitHub security advisories](https://github.com/bradflaugher/Blauncher/security/advisories/new)
rather than opening a public issue.

## Verifying a release

Each release APK is built by GitHub Actions from the `main` branch and
published alongside a `Blauncher.apk.sha256` checksum. Verify a download with:

```sh
sha256sum -c Blauncher.apk.sha256
```

Each APK and bundle also carries a signed build provenance attestation,
which proves it was built by this repository's CI from a specific commit:

```sh
gh attestation verify Blauncher.apk --repo bradflaugher/Blauncher
```

## Design notes

- The app requests no `INTERNET` permission; nothing is sent off the device.
- The app does not hold `QUERY_ALL_PACKAGES`. It sees only launchable apps
  (what the drawer lists), the home app, installed app stores
  (`CATEGORY_APP_MARKET`), installed widget providers
  (`android.appwidget.action.APPWIDGET_UPDATE`), SSH URI handlers
  (`ssh://`), and the default browser and web-search handler, declared as
  `<queries>` in the manifest.
- Backups are off: `android:allowBackup="false"`, and the data-extraction
  rules exclude every domain from both cloud backup and device-to-device
  transfer (which ignores `allowBackup`), so app data (including locally
  learned launch weights) is never included in a backup or device migration.
- Smart ordering learns only from launches made inside the launcher (which
  groups, at which hours, and a decaying launch count per app to order apps
  inside their groups) and stores its data — along with any apps or web links
  hidden from category browsing — in local app preferences; the system
  usage-stats API is never used. Automatic app categorization runs entirely
  on-device using local rules and a small bundled static embedding table, with
  no network calls.
- The home-screen search bar keeps unsent text as a draft in the same local
  preferences (excluded from backups) until it is sent or cleared. Matching
  the text against app names happens in memory, against the app list shown
  under the bar; opening an app from there sends nothing anywhere. Sending
  the text as a web search
  builds the results URL for the search engine chosen in Settings and opens
  it in the default browser with an `ACTION_VIEW` intent, or, for the
  "Browser default" option, hands the raw text over as an
  `ACTION_WEB_SEARCH` intent. Either way the launcher itself makes no
  network request; from the hand-off on, the text is the browser's and the
  chosen engine's data, subject to their privacy terms.
- Web and SSH links (websites and `ssh://` sessions the user adds to the drawer)
  are stored, with their names, groups, and optional hide-from-browse visibility
  state, in the same local preferences, excluded from backups.
  Only `http`, `https`, and `ssh` addresses are accepted, so a link can never
  carry a `javascript:`, `file:` or `intent:` URI. Tapping a web link opens it
  with an `ACTION_VIEW` intent in the `BROWSABLE` category, aimed at the default
  browser when there is one; tapping an `ssh://` link hands it via `ACTION_VIEW`
  to the user's installed SSH client. The launcher never fetches a page, its
  title, or its icon. Sharing text to Blauncher via Android's Share menu
  (`ACTION_SEND`, `text/plain`) extracts only an `http`, `https`, or `ssh`
  address and opens the link editor for explicit confirmation — nothing is saved
  until the user taps **Save**, and unsupported text or schemes are rejected
  immediately.
- Home dock buttons (0 to 6 round icon-only shortcuts) and standard Android
  widget bindings (`AppWidgetHost` widget IDs and height presets) are stored
  in the same backup-excluded local preferences, as are each dock
  folder's category and app order, any custom categories you create, and any category names you choose. Dock **Web links** enforce
  the same `http`/`https`-only validation, and dock **SSH links** accept only
  `ssh://` URIs handed off via `ACTION_VIEW` to the user's installed SSH
  client (still rejecting `javascript:`, `file:`, or `intent:` URIs). Third-
  party Android widgets render via Android's `AppWidgetHost` sandbox with
  explicit system bind confirmation; Blauncher itself still holds no
  `INTERNET` permission and never reads widget network data.
- The parent lock (a math question before Blauncher's settings and app drawer
  open) keeps young children from changing or opening things by accident. It is
  not an authentication or security boundary: anyone who can multiply passes,
  and it doesn't cover other apps or Android's settings. Its setting is a local
  preference like the rest, and no answers are kept.
- Custom SVG dock icons imported via Android's system document picker
  (`ACTION_OPEN_DOCUMENT`) are parsed locally with XML DTD/external-entity
  resolution disabled, bounded in file size (256 KB) and shape count, and
  stored under app-private storage (`filesDir/custom_icons/`), which is
  excluded from backups and device transfer.
- **Send feedback**, **Share Blauncher** and **Rate Blauncher** in Settings
  are plain intents: an `ACTION_VIEW` of the GitHub new-issue page in the
  browser, the system share sheet (`ACTION_SEND`) with a fixed line and the
  Play link, and an `ACTION_VIEW` of the Play listing (`market://`, falling
  back to the https page). The launcher adds nothing about the device or its
  apps to any of them, uses no in-app review library, and never prompts for
  a rating.
- The swipe-down notifications gesture calls the hidden
  `StatusBarManager.expandNotificationsPanel()` method by reflection (there
  is no public equivalent) under the `EXPAND_STATUS_BAR` permission. If a
  future Android blocks that method, the gesture silently does nothing.
- CI actions are pinned to commit SHAs, the Gradle distribution is checksum
  pinned, Dependabot keeps dependencies and action pins current, and CodeQL
  scans both the Kotlin sources and the workflows.
