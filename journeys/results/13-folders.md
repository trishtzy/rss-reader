# Journey 13: Folders: remembered and renamed
- Date: 2026-12-19
- Device: emulator-5554 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3221, scenario `normal`
- Setup: `seed.sh emulator-5554 3221` (clears the app, imports feeds.opml, waits for "9 unread"), then `adb -s emulator-5554 logcat -c`

## Result
**PASS**: 43 of 43 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the "Design" chip | pass | Tapped. |
| 2 | Verify that "Design" is the filled chip and the line under the title says "3 unread" | pass | Screenshot: "Design" filled black, the others outlined; "3 unread". |
| 3 | Close the app and remove it from recent apps | pass | Ran `adb shell am force-stop dev.trishtzy.rssreader` in place of swiping the app out of recents. |
| 4 | Open the app again | pass | Started it again from the launcher intent. |
| 5 | Verify that Today is shown with "Design" as the filled chip | pass | Today, "3 unread", "Design" filled black (screenshot identical to the one before closing). |
| 6 | Verify that the list shows exactly "Designing for the second read", "Grids are a promise, not a cage" and "When italics whisper" | pass | Exactly those three rows, in that order, then "You're all caught up". |
| 7 | Tap the Sources tab | pass | Tapped; "7 feeds in 3 folders", headers "TECH", "DESIGN", "CULTURE". |
| 8 | Tap the folder name "DESIGN" | pass | Tapped the "DESIGN" header. |
| 9 | Verify that a menu offers "Rename folder" | pass | A menu with the single item "Rename folder" opened by the header. |
| 10 | Tap "Rename folder" | pass | Tapped. |
| 11 | Verify that a "Rename folder" dialog opens with "Design" in its field and its "Rename" button disabled | pass | Dialog "Rename folder" with "Design" (selected) in the "Folder name" field; "Rename" is grey and its button node is `enabled=false`. |
| 12 | Replace the text in the field with tech | pass | Deleted the text and typed tech; the field held exactly "tech". |
| 13 | Verify that "There's already a folder called Tech." is shown and "Rename" is disabled | pass | "There's already a folder called Tech." in orange-red under the field; "Rename" grey, `enabled=false`. |
| 14 | Replace the text in the field with Reading | pass | Deleted the text and typed Reading; the field held exactly "Reading". |
| 15 | Verify that "Rename" is enabled and the message about Tech is gone | pass | "Rename" turned orange-red, `enabled=true`; the message was gone. |
| 16 | Tap "Rename" | pass | Tapped; the dialog closed. See findings for a slip of mine before this tap. |
| 17 | Verify that the folder is now headed "READING", in the same place between "TECH" and "CULTURE" | pass | Headers in order: "TECH", "READING", "CULTURE"; "READING" sits where "DESIGN" was (same position on screen). |
| 18 | Verify that "READING" lists The Margin and Type Notes | pass | Under "READING": The Margin (themargin.design, 2) and Type Notes (typenotes.example, 1). |
| 19 | Verify that no folder is headed "DESIGN" and the header still says "7 feeds in 3 folders" | pass | No "DESIGN" on screen; header "7 feeds in 3 folders". |
| 20 | Long-press the folder name "CULTURE" | pass | Long-pressed the "CULTURE" header. |
| 21 | Verify that the menu offers "Rename folder" | pass | A menu with "Rename folder" opened by the header. |
| 22 | Press the system Back button | pass | Pressed Back. |
| 23 | Verify that the menu has closed and Sources is still shown | pass | The menu was gone and Sources was showing. |
| 24 | Long-press "Kernel Diary" | pass | Long-pressed; menu with "Move to folder" and "Unsubscribe". |
| 25 | Tap "Move to folder" | pass | Tapped. |
| 26 | Verify that the dialog lists Tech, Reading and Culture, and not Design | pass | Dialog "Move to folder" lists Tech, Reading, Culture and "Cancel"; no Design. |
| 27 | Tap "Cancel" | pass | Tapped; the dialog closed. |
| 28 | Tap the Today tab | pass | Tapped. |
| 29 | Verify that the chips read "All 9", "Tech 4", "Reading 3" and "Culture 2", in that order | pass | "All 9", "Tech 4", "Reading 3", "Culture 2", in that order. |
| 30 | Verify that "Reading" is the filled chip and the list still shows the same three articles | pass | Screenshot: "Reading" filled black; "3 unread"; the same three articles. |
| 31 | Close the app and remove it from recent apps | pass | Ran `adb shell am force-stop dev.trishtzy.rssreader` again. |
| 32 | Open the app again | pass | Started it again from the launcher intent. |
| 33 | Verify that "Reading" is the filled chip | pass | Screenshot: Today, "Reading 3" filled black, the same three articles. |
| 34 | Tap the Sources tab | pass | Tapped. |
| 35 | Tap the "Add a feed" button | pass | Tapped the "+" button; "Add a feed" opened. |
| 36 | Verify that the folder chips are "Tech", "Reading" and "Culture", followed by "New folder" | pass | Under "Add to folder": "Tech", "Reading", "Culture", then "New folder". |
| 37 | Tap "Close" | pass | Tapped; back on Sources. |
| 38 | Tap the folder name "READING" | pass | Tapped the "READING" header; the menu opened. |
| 39 | Tap "Rename folder" | pass | Tapped; the dialog opened with "Reading" in the field. |
| 40 | Replace the text in the field with reading | pass | Deleted the text and typed reading; the field held exactly "reading". |
| 41 | Verify that "Rename" is enabled | pass | "Rename" is orange-red and `enabled=true`; no message under the field. |
| 42 | Tap "Cancel" | pass | Tapped; the dialog closed. |
| 43 | Verify that the folder is still headed "READING" | pass | Headers still "TECH", "READING", "CULTURE"; "7 feeds in 3 folders". |

## Findings
- No step failed.
- Steps 3 and 31: the app was closed with `am force-stop`, not by swiping it out of recent apps, and reopened with the launcher intent.
- Step 16, my slip: my first tap command for "Rename" did not tap anything, and the commands queued behind it sent one system Back while the dialog was still open. The dialog stayed open with "Reading" in the field and "Rename" enabled (checked again), so I tapped "Rename" and carried on without reseeding. It also shows that one Back did not dismiss the dialog; the on-screen keyboard was open at the time.
- Step 41 passes as written. Whether renaming "Reading" to "reading" should be allowed was not tried, because the step cancels.
- Not the app: the emulator's floating keyboard toolbar covers the left edge of the dialog in the screenshots.

## Logcat
`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing.

## Screenshots
- `13-rename-clash.png`: "tech" in the field, "There's already a folder called Tech.", "Rename" disabled (steps 12 and 13).
- `13-renamed-sources.png`: Sources with "READING" between "TECH" and "CULTURE" (steps 17 to 19).
- `13-reading-chip-after-restart.png`: Today after the restart with "Reading 3" filled (step 33).
