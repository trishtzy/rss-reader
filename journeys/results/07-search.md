# Journey 07: Search
- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario normal
- Setup: `seed.sh emulator-5558 3223` (Seeded: 9 unread), then `logcat -c`. The journey was started twice: see Findings.

## Result
**PASS**: 51 of 51 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|---|---|---|
| 1 | Verify that the Today header has a "Search" button to the left of the "Mark all as read" button | pass | Header shows "Search" at x 845-903 and "Mark all as read" at x 972-1030, same row |
| 2 | Tap the "Search" button | pass | Tapped; search screen opened |
| 3 | Verify that a text field with the placeholder "Search articles" is focused and the keyboard is open | pass | Field shows "Search articles" with orange focus border and cursor; on-screen keyboard open (top edge y=1517) |
| 4 | Verify that a "Back" button is to the left of the field and there is no "Clear search" button | pass | "Back" at x 45-103, left of the field; no "Clear search" in the dump |
| 5 | Verify that the text "Find any article by its title, text, author or feed, read or not." is shown under a thin line, above the keyboard | pass | Hint text shown at y 329-437, under a thin line below the field and well above the keyboard |
| 6 | Verify that the bottom tab bar is not shown | pass | No Today/Saved/Sources/Settings tabs on screen |
| 7 | Type "TEXT plain" in the field | pass | Field reads "TEXT plain" |
| 8 | Verify that the line under the field says "1 article" | pass | "1 article" |
| 9 | Verify that the only result is "Why plain text keeps outliving every app" from "Low Tech Notes", with its excerpt and an orange unread dot | pass | One row: Low Tech Notes, "Why plain text keeps outliving every app", excerpt "Notes I wrote years ago...", orange dot (screenshot) |
| 10 | Tap the "Clear search" button at the right end of the field | pass | Tapped |
| 11 | Verify that the field is empty and shows "Search articles", and the hint text is back | pass | Field shows "Search articles"; hint text back; keyboard still open |
| 12 | Type "mara" in the field | pass | Field reads "mara" |
| 13 | Verify that the line under the field says "3 articles" | pass | "3 articles" |
| 14 | Verify that the results are "Why plain text keeps outliving every app", "A week with a paper calendar" and "RSS never left", in that order | pass | Those three titles in that order, all Low Tech Notes |
| 15 | Tap the "Clear search" button | pass | Tapped |
| 16 | Type "week" in the field | pass | Field reads "week" |
| 17 | Verify that the line under the field says "2 articles" | pass | "2 articles" |
| 18 | Verify that "A week with a paper calendar" is listed above "Slow software, fast trains" from "Signal Weekly" | pass | "A week with a paper calendar" (y 471) above "Slow software, fast trains" from Signal Weekly (y 770) |
| 19 | Tap the "Clear search" button | pass | Tapped |
| 20 | Type "plain zebra" in the field | pass | Field reads "plain zebra" |
| 21 | Verify that "No articles match" is shown with "Nothing found for “plain zebra”. Try fewer or different words." under it | pass | "No articles match" with "Nothing found for “plain zebra”. Try fewer or different words." under it |
| 22 | Tap the "Clear search" button | pass | Tapped |
| 23 | Type "e" in the field | pass | Field reads "e" |
| 24 | Verify that the line under the field says "9 articles" | pass | "9 articles" |
| 25 | Verify that no result is hidden behind the keyboard: the list ends at the keyboard's top edge | pass | Third row's excerpt ends at y 1437, a divider follows, and the keyboard starts at y 1517; nothing drawn under the keyboard (screenshot) |
| 26 | Scroll the results down to the end | pass | Swiped up until the list stopped; keyboard stayed open |
| 27 | Verify that "When italics whisper" from "Type Notes" is the last result and is fully visible | pass | Last row is Type Notes "When italics whisper", excerpt ends at y 1467, above the keyboard at 1517 |
| 28 | Tap the result "When italics whisper" | pass | Tapped |
| 29 | Verify that the article opens | pass | Reader shows Type Notes, "When italics whisper", "Jun Park · 10 Dec 2026" |
| 30 | Press the system Back button | pass | Pressed Back |
| 31 | Verify that the search screen is back with "e" in the field | pass | Search screen with "e" in the field |
| 32 | Verify that the results are still scrolled to the end, with "When italics whisper" visible | pass | List still at its end; "When italics whisper" is the last row |
| 33 | Verify that the title "When italics whisper" is now grey and regular weight, with no unread dot | pass | Title is grey and regular weight, no dot; the other rows keep bold titles and orange dots (screenshot) |
| 34 | Verify that the keyboard is closed and no result is hidden behind the system bar at the bottom | pass | Keyboard closed (mInputShown=false); last excerpt ends at y 2287, above the gesture bar |
| 35 | Scroll the results up to the top | pass | Swiped down to the top |
| 36 | Verify that the line under the field still says "9 articles" | pass | "9 articles" |
| 37 | Tap the "Back" button to the left of the field | pass | Tapped |
| 38 | Verify that the Today tab is shown and the line under the title says "8 unread" | pass | Today with "8 unread"; tab bar back |
| 39 | Tap the "Search" button | pass | Tapped |
| 40 | Verify that the field is empty and shows "Search articles", with the hint text and no results | pass | Empty field showing "Search articles", hint text, no results; keyboard open |
| 41 | Type "week" in the field | pass | Field reads "week"; "2 articles" |
| 42 | Tap the result "A week with a paper calendar" | pass | Tapped |
| 43 | Verify that the article "A week with a paper calendar" opens | pass | Reader shows Low Tech Notes, "A week with a paper calendar", "Mara Ellis · 16 Dec 2026" |
| 44 | Tap "Next article" | pass | Tapped |
| 45 | Verify that the article "Slow software, fast trains" opens and has no "Next article" button | pass | Reader shows Signal Weekly "Slow software, fast trains"; bottom bar has "Mark unread" only |
| 46 | Tap "Mark unread" | pass | Tapped |
| 47 | Verify that the search screen is back with "week" in the field and "2 articles" under it | pass | Search screen, "week" in the field, "2 articles" |
| 48 | Verify that "Slow software, fast trains" has an orange unread dot and "A week with a paper calendar" does not | pass | "Slow software, fast trains" bold with orange dot; "A week with a paper calendar" grey with no dot (screenshot) |
| 49 | Tap the result "A week with a paper calendar" | pass | Tapped; article opened |
| 50 | Tap the "Back" button at the top left of the article | pass | Tapped |
| 51 | Verify that the search screen is back with "week" in the field | pass | Search screen with "week" in the field, "2 articles" |

## Findings
- No fault found in the app.
- Device setup, not the app: on the first attempt the emulator's Gboard showed only a floating toolbar instead of a keyboard, and then opened its "Try out your stylus" demo over the app, which swallowed the typing from step 12 on. I cleared Gboard's data, set `show_ime_with_hard_keyboard` to 1 and `stylus_handwriting_enabled` to 0 on emulator-5558, reseeded and ran the whole journey again from step 1. Everything in the table is from that second run.
- Step 26: the keyboard stays open while the results are scrolled; the journey does not say either way.

## Logcat
`logcat -d -b crash` was empty; no "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots
- `07-search-end-of-results.png`: step 27, the last result fully visible above the keyboard.
- `07-search-after-reading.png`: step 33, the read result grey with no dot, keyboard closed.
