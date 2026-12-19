# Journey 03: Read an article
- Date: 2026-12-19
- Device: emulator-5554 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3221, scenario `normal`
- Setup: `seed.sh emulator-5554 3221` (clears the app, so the text size is Default; imports feeds.opml; waits for "9 unread"), then `adb -s emulator-5554 logcat -c`

## Result
**PASS**: 36 of 36 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the article titled "A small job queue that never drops a message" | pass | Tapped; the reader opened. |
| 2 | Verify that the reader shows the title "A small job queue that never drops a message" | pass | Title "A small job queue that never drops a message" in large bold serif. |
| 3 | Verify that "Kernel Diary" is shown above the title | pass | "Kernel Diary" with its icon on the line above the title. |
| 4 | Verify that "2 min read" is shown next to "Kernel Diary" | pass | "Kernel Diary · 2 min read" on the same line. |
| 5 | Verify that the line under the title starts with "Ivo Lindqvist ·" followed by today's date | pass | "Ivo Lindqvist · 19 Dec 2026"; the device's date was Sat Dec 19 2026. |
| 6 | Verify that the body shows the heading "The table" | pass | Heading "The table" under the first paragraph. |
| 7 | Verify that a code block starting with "CREATE TABLE jobs (" is shown under the heading | pass | Grey code block directly under the heading: "CREATE TABLE jobs (", "id bigserial PRIMARY KEY,", "payload jsonb NOT NULL", ");". |
| 8 | Verify that the title appears only once on the screen | pass | The title is in the dump once, and once in the screenshot. |
| 9 | Tap the "Text size" button, shown as "Aa", in the top bar | pass | Tapped the "Aa" button. |
| 10 | Verify that a menu lists "Small", "Default" and "Large" | pass | Menu with "Small", "Default" (in orange) and "Large". |
| 11 | Tap "Large" | pass | Tapped. |
| 12 | Verify that the menu has closed | pass | The menu was gone; the reader was showing. |
| 13 | Verify that the body text is larger than before | pass | The first paragraph went from 3 lines, 240 px tall, to 4 lines, 372 px tall (80 px to 93 px a line); the heading and code block grew too. |
| 14 | Tap the "Save for later" button in the top bar | pass | Tapped the bookmark button. |
| 15 | Verify that the bookmark in the top bar is now filled in orange | pass | Screenshot: the bookmark is solid orange; its description is "Remove from saved". |
| 16 | Scroll down until "No broker to run" is visible | pass | One slow swipe; "No broker to run" is on screen. |
| 17 | Verify that the orange progress line under the top bar is partly filled | pass | Full-size crop: the line is orange for about the first eighth of the width and light grey for the rest. |
| 18 | Verify that the numbered items "1. Claim", "2. Work" and "3. Delete" follow the bullet items | pass | "• No broker to run", "• No message lost", then "1. Claim", "2. Work", "3. Delete". |
| 19 | Scroll down to the end of the article | pass | Swiped until the page would move no further; "Open in browser" was fully above the bottom bar. |
| 20 | Verify that the orange progress line under the top bar spans the full width | pass | Screenshot: the orange line runs the full width under the top bar. |
| 21 | Verify that "Open in browser" is shown after the last paragraph | pass | "Open in browser" with an arrow icon follows the last "Each step runs in a single transaction…" paragraph. |
| 22 | Tap "Next article" in the bottom bar | pass | Tapped. |
| 23 | Verify that the reader shows a different article, starting from its feed name and title at the top | pass | "Field Guide · 1 min read", title "The quiet return of the personal website", "Sana Okafor · 19 Dec 2026", scrolled to the top. |
| 24 | Verify that the body text is still the larger size | pass | The body paragraph is 3 lines in 279 px, 93 px a line: the Large size. |
| 25 | Tap "Mark unread" in the bottom bar | pass | Tapped. |
| 26 | Verify that the Today list is shown again | pass | Today is shown, "8 unread" (the first article stays read, the second is unread again). |
| 27 | Tap the article titled "Slow software, fast trains" | pass | Tapped; the reader opened. |
| 28 | Verify that "Signal Weekly" is shown above the title | pass | "Signal Weekly" above the title; no reading time next to it. |
| 29 | Verify that the line under the title is only a date, with no author | pass | "19 Dec 2026" only. |
| 30 | Verify that the text "This feed only includes a link to the article." is shown | pass | "This feed only includes a link to the article." is shown. |
| 31 | Verify that a "Comments" link is shown under "Open in browser" | pass | An orange "Comments" link with an arrow icon sits under the black "Open in browser" button. |
| 32 | Tap the "Back" button in the top bar | pass | Tapped the back arrow. |
| 33 | Verify that the Today list is shown again | pass | Today is shown, "7 unread". |
| 34 | Tap the article titled "Slow software, fast trains" | pass | Tapped; the reader opened. |
| 35 | Tap "Open in browser" | pass | Tapped. |
| 36 | Verify that a browser opens | pass | Chrome came to the front (`mCurrentFocus` com.android.chrome/…ChromeTabbedActivity) at signalweekly.example/slow-software. The page itself is "This site can't be reached", as the address is not a real one. |

## Findings
- No step failed.
- Step 16: at the Large size "No broker to run" is already near the bottom of the first screen before any scrolling. I scrolled one swipe anyway so that the progress line had something to show.
- Not covered by a step: the article's picture ("Diagram of the queue") shows as a dot a few pixels wide under "3. Delete". The fixture's `/images/queue.png` is a 1x1 image, so this is the fixture and not the app.

## Logcat
`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing.

## Screenshots
- `03-large-saved-progress.png`: Large text, orange bookmark, progress line partly filled, bullets then numbered items (steps 13 to 18).
- `03-end-of-article.png`: end of the article, full progress line, "Open in browser" (steps 19 to 21).
- `03-link-only.png`: "Slow software, fast trains" with only a date, the link-only text, "Open in browser" and "Comments" (steps 28 to 31).
