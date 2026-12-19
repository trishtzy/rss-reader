# Journey 01: Today feed
- Date: 2026-12-19
- Device: emulator-5554 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3221, scenario `normal`
- Setup: `seed.sh emulator-5554 3221` (clears the app, imports feeds.opml, waits for "9 unread"), then `adb -s emulator-5554 logcat -c`

## Result
**PASS**: 38 of 38 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Verify that the screen title is "Today" | pass | Title reads "Today". |
| 2 | Verify that the line under the title says "9 unread" | pass | "9 unread". |
| 3 | Verify that the chips read "All 9", "Tech 4", "Design 3" and "Culture 2", in that order | pass | Left to right: "All 9", "Tech 4", "Design 3", "Culture 2". |
| 4 | Verify that "All" is the filled chip | pass | Screenshot: "All" is filled black with white text; the other three are white with a grey outline. |
| 5 | Verify that the first article is "Why plain text keeps outliving every app" from "Low Tech Notes" | pass | First row: "Low Tech Notes · 12m", title "Why plain text keeps outliving every app". |
| 6 | Verify that this first row has a bold title, an orange unread dot at its right edge and a two-line excerpt | pass | Screenshot: bold black serif title, orange dot at the right edge of the feed line (content description "Unread"), excerpt "Notes I wrote years ago still open everywhere. Most of the clever editors I moved to since then do not." on two lines. |
| 7 | Tap the "Design" chip | pass | Tapped; list changed. |
| 8 | Verify that the line under the title says "3 unread" | pass | "3 unread". |
| 9 | Verify that "Design" is the filled chip | pass | Screenshot: "Design" filled black; "All", "Tech" and "Culture" outlined. |
| 10 | Verify that the list shows exactly "Designing for the second read", "Grids are a promise, not a cage" and "When italics whisper" | pass | Exactly those three rows, in that order (The Margin 49m, The Margin Yesterday, Type Notes 10 Dec). |
| 11 | Verify that "You're all caught up" is shown under the last article | pass | "You're all caught up" centred under "When italics whisper". |
| 12 | Tap the "Tech" chip | pass | Tapped; the list shows four Tech articles. |
| 13 | Verify that the line under the title says "4 unread" | pass | "4 unread". |
| 14 | Tap the "Mark all as read" button at the top right | pass | Tapped. Line became "No unread articles"; chips "All 5", "Tech" (no count), "Design 3", "Culture 2"; snackbar "4 articles marked as read" with "Undo". |
| 15 | Tap "Undo" in the snackbar that says "4 articles marked as read" | pass | Tapped "Undo" straight after the dump that showed the snackbar "4 articles marked as read". |
| 16 | Verify that the line under the title says "4 unread" | pass | "4 unread". |
| 17 | Verify that the chips read "All 9" and "Tech 4" | pass | "All 9", "Tech 4" (also "Design 3", "Culture 2"). |
| 18 | Tap the "All" chip | pass | Tapped. |
| 19 | Verify that the line under the title says "9 unread" | pass | "9 unread". |
| 20 | Scroll down to the article "Slow software, fast trains" from "Signal Weekly" | pass | One slow swipe; the row "Signal Weekly · 5h / Slow software, fast trains" was fully on screen. |
| 21 | Verify that this row has no excerpt and no empty gap under its title | pass | Screenshot: the title is followed directly by the divider; the row is shorter than its neighbours, with no excerpt and no blank line. |
| 22 | Scroll down to the end of the list | pass | Three more slow swipes; the list stopped with "You're all caught up" at the bottom. |
| 23 | Verify that "When italics whisper" is the last article | pass | Last row is "Type Notes · 10 Dec / When italics whisper", then "You're all caught up". |
| 24 | Tap the article "When italics whisper" | pass | Tapped. |
| 25 | Verify that the article opens | pass | Reader: "Type Notes", "1 min read", title "When italics whisper", "Jun Park · 10 Dec 2026", body "Emphasis works best when the rest of the page stays calm.", "Open in browser", "Mark unread". |
| 26 | Press the system Back button | pass | Returned to Today. |
| 27 | Verify that Today is still scrolled to the end, with "When italics whisper" and "You're all caught up" visible | pass | Same scroll position as before opening: "When italics whisper" at the same height, "You're all caught up" under it. |
| 28 | Verify that the title "When italics whisper" is now grey and regular weight, with no unread dot | pass | Screenshot: the title is grey and regular weight, and the row has no orange dot (no "Unread" description); the rows above are still bold with dots. |
| 29 | Verify that the "Design" chip now reads "Design 2" | pass | "Design 2". |
| 30 | Scroll back up to the top of the list | pass | Four swipes down; the list starts with "Why plain text keeps outliving every app". |
| 31 | Verify that the line under the title says "8 unread" | pass | "8 unread". |
| 32 | Swipe down on the article list to pull to refresh | pass | Swiped down from the top row; a refresh indicator appeared at the top of the list (screenshot) and went away. |
| 33 | Verify that the list still starts with "Why plain text keeps outliving every app" and the line under the title still says "8 unread" | pass | First row still "Why plain text keeps outliving every app"; "8 unread"; chips "All 8", "Tech 4", "Design 2", "Culture 2". |
| 34 | Tap the "Tech" chip | pass | Tapped. |
| 35 | Tap the "Mark all as read" button at the top right | pass | Tapped; snackbar "4 articles marked as read" with "Undo". |
| 36 | Verify that the line under the title says "No unread articles" | pass | "No unread articles". |
| 37 | Verify that every title in the list is grey and regular weight, with no unread dots | pass | Screenshot: all four titles (Why plain text…, A small job queue…, A week with a paper calendar, RSS never left) are grey and regular weight; no dots. |
| 38 | Verify that the chips read "All 4", "Tech", "Design 2" and "Culture 2" | pass | "All 4", "Tech" (no count), "Design 2", "Culture 2". |

## Findings
None.

## Logcat
`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing.

## Screenshots
- `01-design-filter.png`: Design chip filled, three articles, "You're all caught up" (steps 8 to 11).
- `01-read-row-at-end.png`: back from the reader at the end of the list, "When italics whisper" grey with no dot, "Design 2" (steps 27 to 29).
- `01-tech-marked-read.png`: Tech marked as read, chips "All 4", "Tech", "Design 2", "Culture 2" (steps 36 to 38).
