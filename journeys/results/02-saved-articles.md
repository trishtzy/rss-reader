# 02 Saved articles

- Date: 2026-12-16 (device clock 21:08 to 21:09 +08)
- Device: emulator-5554, Android 16 (API 36), 1080x2400 at 420 dpi
- App: `.agent/app-debug.apk`, built from `main` at 4617430, package `dev.trishtzy.rssreader`
- Fixture: `test-support/fixture-server.mjs` on host port 3221, scenario `normal`, reached from the device as `http://127.0.0.1:3210` through `adb reverse`
- Setup: `.agent/seed.sh emulator-5554 3221 .agent/app-debug.apk` (clears app data, subscribes the seven feeds, starts the app). Today showed "9 unread" before step 1.

## Result

**PASS**: 26 of 26 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the "Saved" tab | pass | Tapped; Saved screen shown. |
| 2 | Verify that the screen title is "Saved" | pass | Title reads "Saved". |
| 3 | Verify that the line under the title says "No saved articles" | pass | "No saved articles". |
| 4 | Verify that the screen says "Nothing saved yet" | pass | "Nothing saved yet". |
| 5 | Verify that the screen says "Open an article and tap Save for later to keep it here." | pass | "Open an article and tap Save for later to keep it here." |
| 6 | Tap the "Today" tab | pass | Tapped; Today shown with "9 unread". |
| 7 | Tap the article "Designing for the second read" | pass | Reader opened: "The Margin", "1 min read", title "Designing for the second read", "Noor Haddad · 16 Dec 2026". |
| 8 | Tap the "Save for later" button | pass | Tapped the bookmark button in the top bar (content description "Save for later"). |
| 9 | Verify that the button is now "Remove from saved" | pass | Content description is now "Remove from saved"; screenshot shows the bookmark filled orange. |
| 10 | Press the system Back button | pass | Back on Today, now "8 unread". |
| 11 | Tap the "Saved" tab | pass | Tapped; Saved screen shown. |
| 12 | Verify that the line under the title says "1 article" | pass | "1 article". |
| 13 | Verify that the list shows only "Designing for the second read" from "The Margin" | pass | One row: "The Margin · 48m / Designing for the second read" with its excerpt. |
| 14 | Verify that its title is grey and regular weight, with no unread dot | pass | Screenshot: title grey and regular weight; nothing at the right edge of the feed line, no "Unread" node. |
| 15 | Tap the "Today" tab | pass | Tapped; Today shown with "8 unread". |
| 16 | Tap the article "A small job queue that never drops a message" | pass | Row was fully on screen. Reader opened: "Kernel Diary", "2 min read", "Ivo Lindqvist · 16 Dec 2026". |
| 17 | Tap the "Save for later" button | pass | Tapped; content description became "Remove from saved". |
| 18 | Press the system Back button | pass | Back on Today, now "7 unread". |
| 19 | Tap the "Saved" tab | pass | Tapped; Saved screen shown. |
| 20 | Verify that the line under the title says "2 articles" | pass | "2 articles". |
| 21 | Verify that "Designing for the second read" is listed above "A small job queue that never drops a message" | pass | Row 1 "The Margin · 49m / Designing for the second read", row 2 "Kernel Diary · 2h / A small job queue that never drops a message". Both titles grey. |
| 22 | Tap the article "Designing for the second read" | pass | Reader opened on that article; bookmark button reads "Remove from saved". |
| 23 | Tap the "Remove from saved" button | pass | Tapped; content description became "Save for later". |
| 24 | Press the system Back button | pass | Returned to the Saved screen. |
| 25 | Verify that the line under the title says "1 article" | pass | "1 article". |
| 26 | Verify that only "A small job queue that never drops a message" is listed | pass | One row: "Kernel Diary · 2h / A small job queue that never drops a message". |

## Notes

- In step 9 the orange progress line under the reader's top bar is already full width; the article fits on one screen without scrolling.

## Logcat

`logcat -c` before the journey. Afterwards `logcat -d -b crash` was empty and there was no `FATAL EXCEPTION` or `ANR in` line for `dev.trishtzy.rssreader`.

## Screenshots

- `02-reader-saved.png`: step 9.
- `02-saved-two.png`: steps 20 and 21.
