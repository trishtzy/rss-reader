# 05 Manage sources

- Date: 2026-12-16
- Device: emulator-5556, API 36, 1080x2400
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3222, scenario `normal`, reached from the device at `http://127.0.0.1:3210` through `adb reverse`
- Setup: `pm clear`, `/sdcard/Download` emptied of `feeds*`, `.agent/feeds.opml` pushed as the only file there, app launched (Today showed "No feeds yet")

## Result

**PASS**: 49 of 49 actions passed, 0 failed, 0 not executed.

This is the second run. In the first run every step up to 18 behaved the same apart from step 6 (see that row), but my dump at step 19 left out the tab bar, so the selected tab was not observed. That was my slip, not the app's; I reset to the setup above and ran the journey again from step 1. The table is the second run only.

Logcat: crash buffer empty, no `FATAL EXCEPTION` or `ANR` for the app during the run.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources opened, header "No feeds yet", Sources tab selected |
| 2 | Tap "More options" | pass | Menu opened under the three-dot button |
| 3 | Verify that the menu offers "Import from OPML" | pass | The menu's only item is "Import from OPML" |
| 4 | Verify that the menu does not offer "Refresh all" or "Export to OPML" | pass | Neither is in the menu |
| 5 | Tap "Import from OPML" | pass | System file picker opened |
| 6 | In the system file picker, open "Downloads" from "Show roots" if it is not already showing | pass | Picker was already showing "Downloads" / "Files in Downloads", so nothing was tapped. (In the first run it opened on "Recent" and Show roots, then Downloads, worked.) |
| 7 | Tap "feeds.opml" | pass | Tapped the only file, "feeds.opml" 1.11 kB; picker closed |
| 8 | Verify that Sources shows the message "7 feeds added" | pass | Snackbar "7 feeds added" |
| 9 | Verify that the header says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders" |
| 10 | Verify that the "All articles" row shows 9 | pass | "9" ("9 unread") |
| 11 | Verify that "TECH" lists Low Tech Notes (3), Kernel Diary (1) and Query Plan (0) | pass | TECH: Low Tech Notes 3, Kernel Diary 1, Query Plan 0 (a grey "0" badge) |
| 12 | Verify that "DESIGN" lists The Margin (2) and Type Notes (1) | pass | DESIGN: The Margin 2, Type Notes 1 |
| 13 | Verify that "CULTURE" lists Field Guide (1) and Signal Weekly (1) | pass | CULTURE: Field Guide 1, Signal Weekly 1 |
| 14 | Verify that "Low Tech Notes" shows "lowtechnotes.blog" under its name | pass | "lowtechnotes.blog" |
| 15 | Tap "The Margin" | pass | Article list titled "The Margin", "2 unread", two The Margin articles |
| 16 | Verify that the Today tab is selected | pass | Today tab selected. The title reads "The Margin", and none of the All/Tech/Design/Culture chips is checked |
| 17 | Tap the Sources tab | pass | Sources, "7 feeds in 3 folders", Sources tab selected |
| 18 | Tap "All articles" | pass | List titled "Today", "9 unread", "All" chip checked |
| 19 | Verify that the Today tab is selected | pass | Today tab selected |
| 20 | Tap the Sources tab | pass | Sources, Sources tab selected |
| 21 | Long-press "Kernel Diary" | pass | Menu opened at the row |
| 22 | Verify that a menu offers "Move to folder" and "Unsubscribe" | pass | "Move to folder", "Unsubscribe" |
| 23 | Tap "Move to folder" | pass | Dialog opened |
| 24 | Verify that a "Move to folder" dialog lists Tech, Design and Culture | pass | Title "Move to folder"; Tech, Design, Culture; Cancel |
| 25 | Verify that "Tech" is the selected folder in the dialog | pass | Tech is checked with a filled radio; the other two are empty |
| 26 | Tap "Design" | pass | Dialog closed |
| 27 | Verify that "Kernel Diary" is now listed under "DESIGN" | pass | DESIGN: Kernel Diary 1, The Margin 2, Type Notes 1. TECH: Low Tech Notes 3, Query Plan 0 |
| 28 | Verify that the header still says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders" |
| 29 | Long-press "Field Guide" | pass | Menu "Move to folder", "Unsubscribe" |
| 30 | Tap "Unsubscribe" | pass | Dialog opened |
| 31 | Verify that a dialog asks "Unsubscribe from Field Guide?" | pass | "Unsubscribe from Field Guide?" |
| 32 | Verify that the dialog warns that the feed's articles are deleted, including saved ones | pass | "This deletes its articles from this device, including the ones you saved." |
| 33 | Tap "Cancel" | pass | Dialog closed |
| 34 | Verify that "Field Guide" is still listed | pass | Field Guide under CULTURE, header "7 feeds in 3 folders" |
| 35 | Long-press "Field Guide" | pass | Menu "Move to folder", "Unsubscribe" |
| 36 | Tap "Unsubscribe" | pass | Dialog "Unsubscribe from Field Guide?" with Cancel and Unsubscribe |
| 37 | Tap "Unsubscribe" in the dialog | pass | Dialog closed |
| 38 | Verify that the message "Unsubscribed from Field Guide" appears | pass | Snackbar "Unsubscribed from Field Guide" |
| 39 | Verify that "Field Guide" is no longer listed | pass | CULTURE lists only Signal Weekly 1 |
| 40 | Verify that the header says "6 feeds in 3 folders" | pass | "6 feeds in 3 folders" |
| 41 | Verify that the "All articles" row shows 8 | pass | "8" ("8 unread") |
| 42 | Tap "More options" | pass | Menu: "Refresh all", "Import from OPML", "Export to OPML" |
| 43 | Tap "Refresh all" | pass | Menu closed, Sources showing |
| 44 | Verify that no feed says "Couldn't refresh" | pass | Three seconds later all six rows show their site address; no "Couldn't refresh" anywhere; counts unchanged (8) |
| 45 | Tap "More options" | pass | Menu with the same three items |
| 46 | Tap "Export to OPML" | pass | System file picker opened in Downloads |
| 47 | Verify that the system file picker offers to save a file named "feeds.opml" | pass | Name field reads "feeds.opml", next to a "SAVE" button |
| 48 | Tap "SAVE" | pass | Picker closed, Sources showing |
| 49 | Verify that Sources shows the message "Feeds exported" | pass | Snackbar "Feeds exported" |

## Not covered by a step

- "Refresh all" showed no feedback that I could observe. In the run, three seconds after the tap there was no message on screen. Afterwards, outside the journey (seven feeds, fixture `normal`), I tapped it again and took six screenshots in a row: the first still shows the menu, the other five show the plain Sources list with no message and no progress indicator. An indicator shorter than the gap between two screenshots could have been missed.
- The export was saved by the system as `feeds.opml (1)` because `feeds.opml` was already in Downloads; the suffix goes after the extension. The file holds the six remaining feeds, with Kernel Diary under Design and no Field Guide.

Screenshots: `05-move-to-folder.png` (step 24 to 25), `05-exported.png` (step 49).
