# Journey 07: Search

- Date: 2026-12-16
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3224 (device `127.0.0.1:3210` via `adb reverse`), scenario `normal`
- Setup: `.agent/seed.sh emulator-5558 3224 .agent/app-debug.apk` (data cleared, seven feeds subscribed and refreshed). Before step 1, Today showed "9 unread", All 9, Tech 4, Design 3, Culture 2.

## Result

**PASS**: 51 of 51 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Verify Today header has "Search" left of "Mark all as read" | pass | "Search" icon at x 845–903, "Mark all as read" at x 972–1030, same row (y 146–204). |
| 2 | Tap "Search" | pass | Search screen opened. |
| 3 | Verify field with placeholder "Search articles" is focused and keyboard is open | pass | Field shows grey "Search articles", orange focus border and cursor; `focused=true` on the EditText; keyboard visible in screenshot (`mInputShown=true`). |
| 4 | Verify "Back" left of field, no "Clear search" | pass | "Back" arrow at x 45–103, field starts at x 153. No "Clear search" node and no X in the screenshot. |
| 5 | Verify hint text under a thin line, above the keyboard | pass | "Find any article by its title, text, author or feed, read or not." centred at y 329–437, below a hairline under the field; keyboard top at about y 1517. |
| 6 | Verify bottom tab bar is not shown | pass | No Today/Saved/Sources/Settings nodes; none in screenshot. |
| 7 | Type "TEXT plain" | pass | Field shows "TEXT plain". |
| 8 | Verify line under field says "1 article" | pass | "1 article". |
| 9 | Verify only result is "Why plain text keeps outliving every app" from "Low Tech Notes", with excerpt and orange unread dot | pass | One row: "Low Tech Notes · 12m", bold title, excerpt "Notes I wrote years ago still open everywhere. Most of the clever editors I moved to since then do not.", orange dot at right. |
| 10 | Tap "Clear search" at right end of field | pass | X at x 929–987 tapped. |
| 11 | Verify field empty, shows "Search articles", hint back | pass | Placeholder "Search articles" and the hint text shown; "Clear search" gone; no results. |
| 12 | Type "mara" | pass | Field shows "mara". |
| 13 | Verify "3 articles" | pass | "3 articles". |
| 14 | Verify results order | pass | "Why plain text keeps outliving every app" (12m), "A week with a paper calendar" (3d), "RSS never left" (5d), top to bottom, all Low Tech Notes. |
| 15 | Tap "Clear search" | pass | Field empty, hint shown. |
| 16 | Type "week" | pass | Field shows "week". |
| 17 | Verify "2 articles" | pass | "2 articles". |
| 18 | Verify "A week with a paper calendar" above "Slow software, fast trains" from "Signal Weekly" | pass | Calendar title at y 471, "Signal Weekly · 5h" / "Slow software, fast trains" at y 705–838. |
| 19 | Tap "Clear search" | pass | Field empty, hint shown. |
| 20 | Type "plain zebra" | pass | Field shows "plain zebra". |
| 21 | Verify "No articles match" and the message under it | pass | "No articles match" at y 434–513; under it "Nothing found for “plain zebra”. Try fewer or different words." |
| 22 | Tap "Clear search" | pass | Field empty, hint shown. |
| 23 | Type "e" | pass | Field shows "e". |
| 24 | Verify "9 articles" | pass | "9 articles". |
| 25 | Verify no result hidden behind keyboard: list ends at keyboard's top edge | pass | Results container bounds end at y 1517, where the keyboard begins in the screenshot; the list is clipped there. Confirmed by step 27. |
| 26 | Scroll results down to the end | pass | Five swipes inside the list; list stopped moving. Keyboard stayed open. |
| 27 | Verify "When italics whisper" from "Type Notes" is last and fully visible | pass | Last row "Type Notes · 7 Dec", title, two-line excerpt ending at y 1467, above keyboard top at 1517 (`07-search-end-of-results.png`). |
| 28 | Tap "When italics whisper" | pass | Tapped. |
| 29 | Verify the article opens | pass | Reader: "Type Notes · 1 min read", "When italics whisper", "Jun Park · 7 Dec 2026", body "Emphasis works best when the rest of the page stays calm.", "Mark unread". |
| 30 | Press system Back | pass | KEYCODE_BACK sent. |
| 31 | Verify search screen is back with "e" in field | pass | Field text "e", "Clear search" present. |
| 32 | Verify results still scrolled to end, "When italics whisper" visible | pass | List at its end; "When italics whisper" row at y 2030–2287. |
| 33 | Verify title now grey and regular weight, no unread dot | pass | Screenshot: title light grey, regular weight, no dot; the eight other rows visible are bold black with orange dots (`07-search-after-reading.png`). |
| 34 | Verify keyboard closed, no result hidden behind system bar | pass | `mInputShown=false`, no keyboard in screenshot. Last excerpt ends at y 2287, row divider at about 2334, gesture bar below at about 2365. |
| 35 | Scroll results up to top | pass | First row "Low Tech Notes · 13m" at y 406. |
| 36 | Verify line still says "9 articles" | pass | "9 articles". |
| 37 | Tap "Back" left of field | pass | Tapped. |
| 38 | Verify Today shown with "8 unread" | pass | Title "Today", "8 unread" under it; All 8; tab bar back. |
| 39 | Tap "Search" | pass | Search screen opened. |
| 40 | Verify field empty with "Search articles", hint, no results | pass | Placeholder and hint only; no count line, no rows. |
| 41 | Type "week" | pass | "2 articles": calendar, then Slow software. |
| 42 | Tap "A week with a paper calendar" | pass | Tapped. |
| 43 | Verify article "A week with a paper calendar" opens | pass | Reader: "Low Tech Notes · 1 min read", "A week with a paper calendar", "Mara Ellis · 13 Dec 2026", "It never once asked me to update it.", "Mark unread", "Next article". |
| 44 | Tap "Next article" | pass | Tapped. |
| 45 | Verify "Slow software, fast trains" opens with no "Next article" | pass | Reader: "Signal Weekly", "Slow software, fast trains", "16 Dec 2026", "This feed only includes a link to the article."; bottom bar has "Mark unread" only. |
| 46 | Tap "Mark unread" | pass | Tapped; reader closed. |
| 47 | Verify search screen back with "week" and "2 articles" | pass | Field "week", "2 articles". |
| 48 | Verify "Slow software, fast trains" has orange dot, "A week with a paper calendar" does not | pass | Screenshot: Slow software bold with orange dot; calendar grey, regular, no dot. |
| 49 | Tap "A week with a paper calendar" | pass | Reader opened on that article. |
| 50 | Tap "Back" at top left of article | pass | Tapped. |
| 51 | Verify search screen back with "week" in field | pass | Field "week", "2 articles", same two rows. |

## Logcat

`logcat -b crash` empty and no `FATAL EXCEPTION` or `ANR in` lines for the run (log cleared before step 1). App process still alive at the end.

## Screenshots

- `07-search-end-of-results.png`: step 27, last result above the keyboard.
- `07-search-after-reading.png`: step 33, read row grey with no dot.
