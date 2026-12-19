# Journey 08: Settings
- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario normal
- Setup: `seed.sh emulator-5558 3223` (Seeded: 9 unread), then `logcat -c`

## Result
**PASS**: 58 of 58 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|---|---|---|
| 1 | Tap the article titled "Why plain text keeps outliving every app" | pass | Tapped; reader opened |
| 2 | Verify that the reader shows body text starting with "Every few years" | pass | First paragraph starts "Every few years I move my notes into a new app..." (paragraph box y 749-1149) |
| 3 | Tap the "Back" button in the top bar | pass | Tapped; Today shown |
| 4 | Tap the Settings tab | pass | Tapped |
| 5 | Verify that the screen is titled "Settings" and has the groups "READING", "FEEDS", "SAVED ARTICLES" and "ABOUT" | pass | Title "Settings"; READING, FEEDS, SAVED ARTICLES and ABOUT headers all on screen |
| 6 | Verify that under "Text size" the choices "Small", "Default" and "Large" are listed | pass | "Small", "Default", "Large" listed under "Text size" |
| 7 | Verify that "Default" is the selected choice | pass | Radio button filled on "Default" only (screenshot) |
| 8 | Tap "Large" | pass | Tapped |
| 9 | Verify that "Large" is the selected choice and "Default" no longer is | pass | Radio filled on "Large", empty on "Default" (screenshot) |
| 10 | Verify that the sample sentence "Articles are set in this size, so pick the one that reads easily." is larger than before | pass | Sample sentence box grew from 160 px tall to 186 px; visibly larger type |
| 11 | Tap "Small" | pass | Tapped |
| 12 | Verify that the sample sentence is smaller than it was at first | pass | Sample sentence box 144 px tall, smaller than the 160 px at Default |
| 13 | Tap "Large" | pass | Tapped; radio on "Large" |
| 14 | Tap the Today tab | pass | Tapped |
| 15 | Tap the article titled "Why plain text keeps outliving every app" | pass | Tapped; reader opened |
| 16 | Verify that the body text is larger than it was the first time | pass | First paragraph now y 749-1214 (465 px, was 400 px); type visibly larger |
| 17 | Tap the "Text size" button, shown as "Aa", in the top bar | pass | Tapped; menu with Small, Default, Large opened |
| 18 | Verify that "Large" is the highlighted choice in the menu | pass | "Large" is in orange, the other two in black (screenshot) |
| 19 | Tap "Large" | pass | Tapped; menu closed, text stayed large |
| 20 | Tap the "Back" button in the top bar | pass | Tapped; Today shown, "8 unread" |
| 21 | Close the app and remove it from recent apps | pass | Pressed Home, waited 2 s, then `am force-stop dev.trishtzy.rssreader` (the brief allows this in place of swiping it out of recents) |
| 22 | Open the app again | pass | Launched from the launcher intent; Today shown, "8 unread" |
| 23 | Tap the Settings tab | pass | Tapped |
| 24 | Verify that "Large" is still the selected choice | pass | Radio filled on "Large"; sample sentence 186 px tall (screenshot) |
| 25 | Tap the Today tab | pass | Tapped |
| 26 | Tap the article titled "Why plain text keeps outliving every app" | pass | Tapped; reader opened in large type |
| 27 | Tap the "Text size" button, shown as "Aa", in the top bar | pass | Tapped; menu opened |
| 28 | Verify that "Large" is still the highlighted choice in the menu | pass | "Large" in orange (screenshot) |
| 29 | Tap "Default" | pass | Tapped; first paragraph back to y 749-1149 |
| 30 | Tap the "Back" button in the top bar | pass | Tapped |
| 31 | Tap the Settings tab | pass | Tapped |
| 32 | Verify that "Default" is the selected choice again | pass | Radio filled on "Default"; sample sentence 160 px tall (screenshot) |
| 33 | Tap "Import from OPML" | pass | Tapped; system file picker opened |
| 34 | In the system file picker, open "Downloads" from "Show roots" if it is not already showing | pass | Picker opened on Downloads already; nothing to do |
| 35 | Tap "feeds.opml" | pass | Tapped |
| 36 | Verify that Settings shows the message "All 7 feeds are already in your sources" | pass | Settings shows "All 7 feeds are already in your sources" at the bottom |
| 37 | Tap "Export to OPML" | pass | Tapped; system file picker opened in Downloads |
| 38 | Verify that the system file picker offers to save a file named "feeds.opml" | pass | File name field reads "feeds.opml", with a SAVE button |
| 39 | Tap "SAVE" | pass | Tapped |
| 40 | Verify that Settings shows the message "Feeds exported" | pass | Settings shows "Feeds exported" (screenshot). Downloads now also holds "feeds (1).opml" |
| 41 | Verify that the "Version" row shows the versionName set in app/build.gradle.kts | pass | After scrolling down: "Version" row shows 0.1.2; `versionName = "0.1.2"` in app/build.gradle.kts |
| 42 | Tap "Open source licences" | pass | Tapped |
| 43 | Verify that a page titled "Open source licences" is shown | pass | Page titled "Open source licences" with a Back button |
| 44 | Verify that "Inter" and "Newsreader" are listed under "SIL OPEN FONT LICENSE 1.1" | pass | "Inter" and "Newsreader" under the header "SIL OPEN FONT LICENSE 1.1" |
| 45 | Verify that "jsoup" is listed under "MIT LICENSE" | pass | "jsoup" under "MIT LICENSE" |
| 46 | Scroll down until "OkHttp" is visible | pass | Swiped up; "OkHttp" visible |
| 47 | Verify that "AndroidX", "Coil", "Kotlin coroutines" and "OkHttp" are listed under "APACHE LICENSE 2.0" | pass | Under "APACHE LICENSE 2.0": Accompanist, AndroidX, Coil, Compose Multiplatform, Guava ListenableFuture, JetBrains Annotations, JSpecify, Kotlin, Kotlin coroutines, Kotlin serialization, OkHttp, Okio; no other header in between |
| 48 | Scroll back up to the top of the list | pass | Swiped back to the top |
| 49 | Tap "Inter" | pass | Tapped; row label changed from "Read" to "Hide" |
| 50 | Verify that text starting with "Copyright 2020 The Inter Project Authors" appears under "Inter" | pass | Text under "Inter" starts "Copyright 2020 The Inter Project Authors (https://github.com/rsms/inter)" |
| 51 | Verify that the text includes "SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007" | pass | Full text read from the UI tree contains "SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007" |
| 52 | Tap "Inter" again | pass | Tapped |
| 53 | Verify that the licence text is hidden | pass | Text gone; "Newsreader" directly under "Inter" again, label back to "Read" |
| 54 | Tap the "Back" button in the top bar | pass | Tapped |
| 55 | Verify that Settings is shown, with the Settings tab selected | pass | Settings shown, Settings tab highlighted (screenshot) |
| 56 | Tap "Open source licences" | pass | Tapped; licences page shown |
| 57 | Press the system back button | pass | Pressed Back |
| 58 | Verify that Settings is shown, with the Settings tab selected | pass | Settings shown, Settings tab highlighted (screenshot) |

## Findings
- No fault found in the app.
- Step 5: at 1080x2400 the "ABOUT" header is the last thing visible above the tab bar; its rows ("Version", "Open source licences") need a scroll, which step 41 does not mention.
- Step 38: the picker offers "feeds.opml" although Downloads already holds a file of that name; Android saved the export as "feeds (1).opml".
- Steps 7, 9, 24, 32: the selected choice is shown only by the radio button; the UI tree does not mark the row as selected, so these were judged from screenshots.

## Logcat
`logcat -d -b crash` was empty; no "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots
- `08-settings-large.png`: step 9, "Large" selected and the sample sentence larger.
- `08-settings-exported.png`: step 40, "Feeds exported".
