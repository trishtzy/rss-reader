# Journey 05: Manage sources

- Date: 2026-12-19
- Device: emulator-5556 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3222, scenario `normal`
- Setup: `seed.sh emulator-5556 3222 empty`, then `logcat -c`. feeds.opml, plain.opml and bulk.opml were in Downloads.

## Result

**PASS**: 49 of 49 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources opened, "No feeds yet" |
| 2 | Tap "More options" | pass | Menu opened |
| 3 | Menu offers "Import from OPML" | pass | It is the only item |
| 4 | Menu does not offer "Refresh all" or "Export to OPML" | pass | Neither is in the menu |
| 5 | Tap "Import from OPML" | pass | System file picker opened on "Recent" |
| 6 | Open "Downloads" from "Show roots" | pass | Show roots listed Recent, Documents, Downloads, sdk_gphone64_arm64; Downloads showed bulk.opml, feeds.opml, plain.opml |
| 7 | Tap "feeds.opml" | pass | Picker closed, Sources showed |
| 8 | Message "7 feeds added" | pass | Shown at the bottom of Sources |
| 9 | Header says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders" |
| 10 | "All articles" row shows 9 | pass | 9 |
| 11 | TECH lists Low Tech Notes (3), Kernel Diary (1), Query Plan (0) | pass | In that order with 3, 1 and 0 |
| 12 | DESIGN lists The Margin (2) and Type Notes (1) | pass | 2 and 1 |
| 13 | CULTURE lists Field Guide (1) and Signal Weekly (1) | pass | 1 and 1 |
| 14 | "Low Tech Notes" shows "lowtechnotes.blog" | pass | Under the name |
| 15 | Tap "The Margin" | pass | A list titled "The Margin", "2 unread", with its two articles |
| 16 | Today tab is selected | pass | Today is the selected tab (see findings about the chips) |
| 17 | Tap the Sources tab | pass | Sources |
| 18 | Tap "All articles" | pass | Title "Today", "9 unread", "All 9" chip selected |
| 19 | Today tab is selected | pass | Selected |
| 20 | Tap the Sources tab | pass | Sources |
| 21 | Long-press "Kernel Diary" | pass | Menu opened |
| 22 | Menu offers "Move to folder" and "Unsubscribe" | pass | Exactly those two |
| 23 | Tap "Move to folder" | pass | Dialog opened |
| 24 | Dialog lists Tech, Design and Culture | pass | Those three, and Cancel |
| 25 | "Tech" is the selected folder | pass | Tech is checked |
| 26 | Tap "Design" | pass | Dialog closed |
| 27 | "Kernel Diary" is now under "DESIGN" | pass | DESIGN: Kernel Diary (1), The Margin (2), Type Notes (1); TECH: Low Tech Notes, Query Plan |
| 28 | Header still says "7 feeds in 3 folders" | pass | Unchanged |
| 29 | Long-press "Field Guide" | pass | Menu with Move to folder and Unsubscribe |
| 30 | Tap "Unsubscribe" | pass | Dialog opened |
| 31 | Dialog asks "Unsubscribe from Field Guide?" | pass | That title |
| 32 | Dialog says articles are deleted and saved articles kept | pass | "This deletes its articles from this device. Articles you saved are kept." |
| 33 | Tap "Cancel" | pass | Dialog closed |
| 34 | "Field Guide" is still listed | pass | Still under CULTURE, header 7 feeds |
| 35 | Long-press "Field Guide" | pass | Menu |
| 36 | Tap "Unsubscribe" | pass | Dialog |
| 37 | Tap "Unsubscribe" in the dialog | pass | Dialog closed |
| 38 | Message "Unsubscribed from Field Guide" | pass | Shown at the bottom |
| 39 | "Field Guide" no longer listed | pass | CULTURE has only Signal Weekly |
| 40 | Header says "6 feeds in 3 folders" | pass | "6 feeds in 3 folders" |
| 41 | "All articles" row shows 8 | pass | 8 |
| 42 | Tap "More options" | pass | Menu now has Refresh all, Import from OPML, Export to OPML |
| 43 | Tap "Refresh all" | pass | "All feeds refreshed" appeared |
| 44 | No feed says "Couldn't refresh" | pass | No row said "Couldn't refresh", straight after the tap and three seconds later; "All feeds refreshed" was showing |
| 45 | Tap "More options" | pass | Menu |
| 46 | Tap "Export to OPML" | pass | System picker opened in Downloads |
| 47 | Picker offers to save "feeds.opml" | pass | File name field reads "feeds.opml", with a SAVE button |
| 48 | Tap "SAVE" | pass | Picker closed |
| 49 | Message "Feeds exported" | pass | Shown at the bottom of Sources |

## Findings

- Step 16 (not a failure): after tapping a feed the screen is titled "The Margin" and no filter chip (All, Tech, Design, Culture) is selected. The step only asks that the Today tab is selected, which it is; whether an unselected chip row is intended is not covered.
- Step 48 (not a failure): Downloads already held the seeded feeds.opml, so Android saved the export as "feeds (1).opml". It listed the six remaining feeds with Kernel Diary under Design. I deleted that file afterwards.

## Logcat

`logcat -d -b crash` was empty. No "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots

- `05-imported.png`: steps 9 to 14, Sources after the import.
- `05-move-to-folder.png`: steps 24 and 25, the Move to folder dialog.
- `05-exported.png`: step 49, "Feeds exported".
