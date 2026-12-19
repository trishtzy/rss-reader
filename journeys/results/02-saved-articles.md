# Journey 02: Saved articles
- Date: 2026-12-19
- Device: emulator-5554 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3221, scenario `normal`
- Setup: `seed.sh emulator-5554 3221` (clears the app, imports feeds.opml, waits for "9 unread"), then `adb -s emulator-5554 logcat -c`

## Result
**PASS**: 26 of 26 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the "Saved" tab | pass | Tapped. |
| 2 | Verify that the screen title is "Saved" | pass | Title reads "Saved". |
| 3 | Verify that the line under the title says "No saved articles" | pass | "No saved articles". |
| 4 | Verify that the screen says "Nothing saved yet" | pass | "Nothing saved yet" is shown. |
| 5 | Verify that the screen says "Open an article and tap Save for later to keep it here." | pass | "Open an article and tap Save for later to keep it here." is shown under it. |
| 6 | Tap the "Today" tab | pass | Tapped; Today shown. |
| 7 | Tap the article "Designing for the second read" | pass | Tapped; the reader opened on the article. |
| 8 | Tap the "Save for later" button | pass | Tapped the bookmark button in the top bar. |
| 9 | Verify that the button is now "Remove from saved" | pass | The button's description changed to "Remove from saved". |
| 10 | Press the system Back button | pass | Returned to Today. |
| 11 | Tap the "Saved" tab | pass | Tapped. |
| 12 | Verify that the line under the title says "1 article" | pass | "1 article". |
| 13 | Verify that the list shows only "Designing for the second read" from "The Margin" | pass | One row only: "The Margin · 48m / Designing for the second read" with its excerpt. |
| 14 | Verify that its title is grey and regular weight, with no unread dot | pass | Screenshot: title grey and regular weight; no dot (no "Unread" description). |
| 15 | Tap the "Today" tab | pass | Tapped. |
| 16 | Tap the article "A small job queue that never drops a message" | pass | Tapped; the reader opened on the article. |
| 17 | Tap the "Save for later" button | pass | Tapped; the button became "Remove from saved". |
| 18 | Press the system Back button | pass | Returned to Today. |
| 19 | Tap the "Saved" tab | pass | Tapped. |
| 20 | Verify that the line under the title says "2 articles" | pass | "2 articles". |
| 21 | Verify that "Designing for the second read" is listed above "A small job queue that never drops a message" | pass | "Designing for the second read" (The Margin) is the first row, "A small job queue that never drops a message" (Kernel Diary) the second. |
| 22 | Tap the article "Designing for the second read" | pass | Tapped; the reader opened. |
| 23 | Tap the "Remove from saved" button | pass | Tapped; the button became "Save for later". |
| 24 | Press the system Back button | pass | Returned to Saved. |
| 25 | Verify that the line under the title says "1 article" | pass | "1 article". |
| 26 | Verify that only "A small job queue that never drops a message" is listed | pass | One row only: "Kernel Diary · 2h / A small job queue that never drops a message". |

## Findings
None.

## Logcat
`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing.

## Screenshots
- `02-saved-one.png`: Saved with "1 article", the title grey with no dot (steps 12 to 14).
- `02-saved-two.png`: "2 articles", "Designing for the second read" above "A small job queue…" (steps 20 and 21).
- `02-after-remove.png`: back on Saved after removing, "1 article" (steps 25 and 26).
