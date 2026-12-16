# 06 Import from an OPML file

- Date: 2026-12-16
- Device: emulator-5556, API 36, 1080x2400
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3222, scenario `normal`, reached from the device at `http://127.0.0.1:3210` through `adb reverse`
- Setup: `pm clear`, `/sdcard/Download` emptied of `feeds*` (including the export left by journey 05), `.agent/feeds.opml` pushed as the only file there, app launched (Today showed "No feeds yet")

## Result

**PASS**: 17 of 17 actions passed, 0 failed, 0 not executed.

Logcat: crash buffer empty, no `FATAL EXCEPTION` or `ANR` for the app during the run.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources opened, "No feeds yet", "Follow your first site", Sources tab selected |
| 2 | Tap the "Add a feed" button | pass | Tapped the empty-state button; screen "Add a feed" opened |
| 3 | Tap "Import from an OPML file" | pass | System file picker opened |
| 4 | In the system file picker, open "Downloads" from "Show roots" if it is not already showing | pass | Picker was already showing "Downloads" / "Files in Downloads", so nothing was tapped |
| 5 | Tap "feeds.opml" | pass | Tapped the only file, "feeds.opml" 1.11 kB; picker closed |
| 6 | Verify that the message "7 feeds added" appears | pass | Snackbar "7 feeds added" |
| 7 | Verify that the "Add a feed" screen has closed and Sources is showing | pass | Title "Sources", Sources tab selected, no Add a feed screen |
| 8 | Verify that the header says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders" |
| 9 | Verify that the folders "TECH", "DESIGN" and "CULTURE" are listed | pass | TECH (Low Tech Notes 3, Kernel Diary 1, Query Plan 0), DESIGN (The Margin 2, Type Notes 1), CULTURE (Field Guide 1, Signal Weekly 1) |
| 10 | Verify that the "All articles" row shows 9 | pass | "9" ("9 unread") |
| 11 | Tap the "Add a feed" button in the header | pass | "Add a feed" opened with an empty field |
| 12 | Tap "Import from an OPML file" | pass | Picker opened in Downloads, showing "feeds.opml" |
| 13 | Tap "feeds.opml" in the system file picker | pass | Picker closed |
| 14 | Verify that the message "All 7 feeds are already in your sources" appears | pass | Snackbar "All 7 feeds are already in your sources" at the bottom of the Add a feed screen |
| 15 | Verify that the "Add a feed" screen is still open | pass | Title "Add a feed", URL field, folder chips and "Import from an OPML file" all showing |
| 16 | Tap "Close" | pass | Sources showing |
| 17 | Verify that Sources still says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders", All articles 9, same seven rows |

## Not covered by a step

- On the Add a feed screen the "All 7 feeds are already in your sources" snackbar sits on top of the "Subscribe to Tech" button and hides it while it is showing (see `06-already-imported.png`).

Screenshots: `06-imported.png` (step 6 to 10), `06-already-imported.png` (step 14 to 15).
