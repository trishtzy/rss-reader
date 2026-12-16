# Journey 08: Settings

- Date: 2026-12-16
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3224 (device `127.0.0.1:3210` via `adb reverse`), scenario `normal`
- Setup: removed `feeds.opml` and an older export `feeds.opml (1)` from `/sdcard/Download`, pushed `.agent/feeds.opml` there, then `.agent/seed.sh emulator-5558 3224 .agent/app-debug.apk` (data cleared, so text size is Default; seven feeds, nine articles). Today showed "9 unread" before step 1.

## Result

**PASS**: 58 of 58 actions passed, 0 failed, 0 not executed.

Sizes below are pixel bounds from uiautomator; selected state is the `checked` attribute of the row, checked against screenshots at steps 5, 9, 18, 28 and 40.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap "Why plain text keeps outliving every app" | pass | Reader opened. |
| 2 | Verify body starts with "Every few years" | pass | First paragraph "Every few years I move my notes into a new app. Each one promises…". Baseline: first paragraph 400px tall (y 749–1149), second 400px. |
| 3 | Tap "Back" in top bar | pass | Today shown, "8 unread". |
| 4 | Tap Settings tab | pass | Settings opened. |
| 5 | Verify title "Settings" and groups "READING", "FEEDS", "ABOUT" | pass | Title "Settings", subtitle "Reading, feeds and about"; headers "READING", "FEEDS", "ABOUT". |
| 6 | Verify "Small", "Default", "Large" under "Text size" | pass | Three radio rows in that order under "Text size" and the sample sentence. |
| 7 | Verify "Default" is selected | pass | Default row `checked=true`, filled radio in screenshot; Small and Large empty. |
| 8 | Tap "Large" | pass | Tapped. |
| 9 | Verify "Large" selected and "Default" not | pass | Large `checked=true` with filled radio; Default and Small unchecked (`08-settings-large.png`). |
| 10 | Verify sample sentence is larger than before | pass | Sample sentence, still two lines, 186px tall (y 497–683) against 160px at Default; visibly larger type in the screenshot. |
| 11 | Tap "Small" | pass | Small `checked=true`, others unchecked. |
| 12 | Verify sample sentence smaller than at first | pass | Two lines, 144px tall (y 497–641) against 160px at Default. |
| 13 | Tap "Large" | pass | Large `checked=true`; sample 186px again. |
| 14 | Tap Today tab | pass | Today shown, Today tab `selected=true`. |
| 15 | Tap "Why plain text keeps outliving every app" | pass | Reader opened. |
| 16 | Verify body text larger than the first time | pass | First paragraph 465px tall (y 749–1214) against 400px; second 558px against 400px (wraps to one more line). |
| 17 | Tap "Text size" ("Aa") in top bar | pass | Menu with Small, Default, Large opened under the button. |
| 18 | Verify "Large" is highlighted in menu | pass | "Large" in orange and `checked=true`; Small and Default black. |
| 19 | Tap "Large" | pass | Menu closed; body unchanged (first paragraph still 465px). |
| 20 | Tap "Back" in top bar | pass | Today shown. |
| 21 | Close the app and remove it from recent apps | pass | Home, then recents (card "RSS Reader"), swiped the card away; launcher shown, `pidof` returned nothing. |
| 22 | Open the app again | pass | Launched from the launcher intent; Today shown, "8 unread". |
| 23 | Tap Settings tab | pass | Settings opened. |
| 24 | Verify "Large" still selected | pass | Large `checked=true`; sample sentence 186px tall. |
| 25 | Tap Today tab | pass | Today shown. |
| 26 | Tap "Why plain text keeps outliving every app" | pass | Reader opened; first paragraph 465px tall. |
| 27 | Tap "Text size" ("Aa") | pass | Menu opened. |
| 28 | Verify "Large" still highlighted | pass | "Large" orange and `checked=true` in menu. |
| 29 | Tap "Default" | pass | Menu closed; first paragraph back to 400px (y 749–1149). |
| 30 | Tap "Back" in top bar | pass | Today shown. |
| 31 | Tap Settings tab | pass | Settings opened. |
| 32 | Verify "Default" selected again | pass | Default `checked=true`; sample sentence 160px. |
| 33 | Tap "Import from OPML" | pass | System file picker opened. |
| 34 | Open "Downloads" from "Show roots" if not already showing | pass | Picker already on "Downloads" ("Files in Downloads"); nothing to do. |
| 35 | Tap "feeds.opml" | pass | Only file listed: "feeds.opml", 1.11 kB. Tapped; picker closed. |
| 36 | Verify message "All 7 feeds are already in your sources" | pass | Dark bar above the tab bar: "All 7 feeds are already in your sources". |
| 37 | Tap "Export to OPML" | pass | System save picker opened in Downloads. |
| 38 | Verify picker offers to save a file named "feeds.opml" | pass | Name field reads "feeds.opml", "SAVE" button beside it. |
| 39 | Tap "SAVE" | pass | Picker closed, back on Settings. |
| 40 | Verify message "Feeds exported" | pass | Dark bar: "Feeds exported" (`08-settings-exported.png`). |
| 41 | Verify "Version" row shows "0.1.0" | pass | "Version" … "0.1.0". |
| 42 | Tap "Open source licences" | pass | Waited about 4s for the message bar to go (see Notes), then tapped. |
| 43 | Verify page titled "Open source licences" | pass | Top bar: "Back", "Open source licences". |
| 44 | Verify "Inter" and "Newsreader" under "SIL OPEN FONT LICENSE 1.1" | pass | Header "SIL OPEN FONT LICENSE 1.1", then "Inter", "Newsreader", each with "Read". |
| 45 | Verify "jsoup" under "MIT LICENSE" | pass | Header "MIT LICENSE", then "jsoup". |
| 46 | Scroll down until "OkHttp" is visible | pass | One swipe; "OkHttp" at y 1848. |
| 47 | Verify "AndroidX", "Coil", "Kotlin coroutines", "OkHttp" under "APACHE LICENSE 2.0" | pass | Under "APACHE LICENSE 2.0": Accompanist, AndroidX, Coil, Compose Multiplatform, Guava ListenableFuture, JetBrains Annotations, JSpecify, Kotlin, Kotlin coroutines, Kotlin serialization, OkHttp, Okio; no other header in between. |
| 48 | Scroll back to top | pass | "SIL OPEN FONT LICENSE 1.1" at y 277 again. |
| 49 | Tap "Inter" | pass | Row's "Read" became "Hide". |
| 50 | Verify text starting "Copyright 2020 The Inter Project Authors" under "Inter" | pass | Text block under "Inter" starts "Copyright 2020 The Inter Project Authors (https://github.com/rsms/inter)". |
| 51 | Verify text includes "SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007" | pass | Exact string found in the block's text. |
| 52 | Tap "Inter" again | pass | Tapped. |
| 53 | Verify licence text hidden | pass | Block gone, "Hide" back to "Read", "Newsreader" back at y 564. |
| 54 | Tap "Back" in top bar | pass | Tapped. |
| 55 | Verify Settings shown, Settings tab selected | pass | Title "Settings"; Settings tab `selected=true`. |
| 56 | Tap "Open source licences" | pass | Licences page shown. |
| 57 | Press system back | pass | KEYCODE_BACK sent. |
| 58 | Verify Settings shown, Settings tab selected | pass | Title "Settings"; Settings tab `selected=true`. |

## Notes

- Tester slip at step 35, no effect on the app: my first tap command asked for a second "feeds.opml" match that did not exist, so the tool exited before touching the device. The picker was unchanged and I repeated the tap correctly.
- The "All 7 feeds…" and "Feeds exported" bars sit over the "Open source licences" row while shown (bar text at y 2006–2058, row label at y 1984–2039). The row is not reachable until the bar goes, about 4 seconds.
- Because `feeds.opml` was already in Downloads, the system picker saved the export as `feeds.opml (1)` (1228 bytes). It contains all seven feeds in their three folders.

## Logcat

`logcat -b crash` empty and no `FATAL EXCEPTION` or `ANR in` lines for the run (log cleared before step 1). The process ended once, at step 21, when it was swiped out of recents.

## Screenshots

- `08-settings-large.png`: step 9, Large selected with the larger sample sentence.
- `08-settings-exported.png`: step 40, "Feeds exported".
