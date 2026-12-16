# 03 Read an article

- Date: 2026-12-16 (device clock 21:09 to 21:11 +08; `adb shell date` gave Wed Dec 16 2026)
- Device: emulator-5554, Android 16 (API 36), 1080x2400 at 420 dpi
- App: `.agent/app-debug.apk`, built from `main` at 4617430, package `dev.trishtzy.rssreader`
- Fixture: `test-support/fixture-server.mjs` on host port 3221, scenario `normal`, reached from the device as `http://127.0.0.1:3210` through `adb reverse`
- Setup: `.agent/seed.sh emulator-5554 3221 .agent/app-debug.apk` (clears app data, so text size is at its default; subscribes the seven feeds; starts the app). Today showed "9 unread" before step 1.

## Result

**PASS**: 36 of 36 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the article titled "A small job queue that never drops a message" | pass | Row was fully on screen; tapped; reader opened. |
| 2 | Verify that the reader shows the title "A small job queue that never drops a message" | pass | Large bold serif title "A small job queue that never drops a message" on two lines. |
| 3 | Verify that "Kernel Diary" is shown above the title | pass | "Kernel Diary" with its brown "K" badge on the line above the title. |
| 4 | Verify that "2 min read" is shown next to "Kernel Diary" | pass | "Kernel Diary · 2 min read" on one line. |
| 5 | Verify that the line under the title starts with "Ivo Lindqvist ·" followed by today's date | pass | "Ivo Lindqvist · 16 Dec 2026"; the device date was 16 Dec 2026. |
| 6 | Verify that the body shows the heading "The table" | pass | Bold heading "The table" after the first paragraph. |
| 7 | Verify that a code block starting with "CREATE TABLE jobs (" is shown under the heading | pass | Grey rounded monospace block directly under the heading: "CREATE TABLE jobs (", "id bigserial PRIMARY KEY,", "payload jsonb NOT NULL", ");". |
| 8 | Verify that the title appears only once on the screen | pass | One node and one visible occurrence of the title; the body starts with "The old runner lost jobs…". |
| 9 | Tap the "Text size" button, shown as "Aa", in the top bar | pass | Tapped the "Aa" button (content description "Text size"). |
| 10 | Verify that a menu lists "Small", "Default" and "Large" | pass | Menu with "Small", "Default", "Large" in that order; the "Default" item was the checked one. |
| 11 | Tap "Large" | pass | Tapped. |
| 12 | Verify that the menu has closed | pass | "Small", "Default" and "Large" no longer on screen; reader visible. |
| 13 | Verify that the body text is larger than before | pass | First paragraph went from three lines (240 px tall) to four lines (372 px tall); "The table" heading and the code block are visibly larger in the screenshot. Title and meta lines unchanged. |
| 14 | Tap the "Save for later" button in the top bar | pass | Tapped; content description became "Remove from saved". |
| 15 | Verify that the bookmark in the top bar is now filled in orange | pass | Screenshot: bookmark icon solid orange (it was a black outline before). |
| 16 | Scroll down until "No broker to run" is visible | pass | At Large size "No broker to run" was already the last visible line; one slow swipe brought it to mid-screen with the rest of the lists. |
| 17 | Verify that the orange progress line under the top bar is partly filled | pass | Screenshot: orange line covers roughly the left tenth of the width under the top bar. |
| 18 | Verify that the numbered items "1. Claim", "2. Work" and "3. Delete" follow the bullet items | pass | "• No broker to run", "• No message lost", then "1. Claim", "2. Work", "3. Delete". |
| 19 | Scroll down to the end of the article | pass | Four slow swipes; the view stopped with "Open in browser" at the bottom. |
| 20 | Verify that the orange progress line under the top bar spans the full width | pass | Screenshot: orange line runs edge to edge under the top bar. |
| 21 | Verify that "Open in browser" is shown after the last paragraph | pass | Orange "Open in browser" link with an external-link icon under the last "Each step runs in a single transaction…" paragraph. |
| 22 | Tap "Next article" in the bottom bar | pass | Tapped. |
| 23 | Verify that the reader shows a different article, starting from its feed name and title at the top | pass | "Field Guide · 1 min read", title "The quiet return of the personal website", "Sana Okafor · 16 Dec 2026", shown from the top. |
| 24 | Verify that the body text is still the larger size | pass | Body paragraph is set at the same size as the Large text in step 13 (three lines, 279 px, 93 px per line; same line height as the four-line 372 px paragraph). |
| 25 | Tap "Mark unread" in the bottom bar | pass | Tapped. |
| 26 | Verify that the Today list is shown again | pass | Today with "8 unread"; "The quiet return of the personal website" has its "Unread" dot again and "A small job queue…" has none. |
| 27 | Tap the article titled "Slow software, fast trains" | pass | Row was fully on screen; tapped; reader opened. |
| 28 | Verify that "Signal Weekly" is shown above the title | pass | "Signal Weekly · 1 min read" above the title "Slow software, fast trains". |
| 29 | Verify that the line under the title is only a date, with no author | pass | "16 Dec 2026" only. |
| 30 | Verify that the text "This feed only includes a link to the article." is shown | pass | "This feed only includes a link to the article." |
| 31 | Verify that a "Comments" link is shown under "Open in browser" | pass | Black "Open in browser" button, and under it an orange "Comments" link with an external-link icon. |
| 32 | Tap the "Back" button in the top bar | pass | Tapped the arrow (content description "Back"). |
| 33 | Verify that the Today list is shown again | pass | Today with "7 unread". |
| 34 | Tap the article titled "Slow software, fast trains" | pass | Tapped; the same reader screen opened. |
| 35 | Tap "Open in browser" | pass | Tapped. |
| 36 | Verify that a browser opens | pass | Chrome came to the front (`com.android.chrome/…ChromeTabbedActivity` is the resumed activity) with "signalweekly.example/slow-software" in the address bar. The page itself shows "This site can't be reached" because the fixture host name does not exist. |

## Notes

- The link-only article in steps 28 and 34 is labelled "1 min read" although it has no body text.
- No step covers the image in the job queue article ("Diagram of the queue"). Looked at after step 36: it is drawn as a 3 px dot between "3. Delete" and the next paragraph. The fixture serves a 1x1 PNG for it, so the app is showing it at its natural size.

## Logcat

`logcat -c` before the journey. Afterwards `logcat -d -b crash` was empty and there was no `FATAL EXCEPTION` or `ANR in` line for `dev.trishtzy.rssreader`.

## Screenshots

- `03-large-text-progress.png`: steps 15 to 18.
- `03-link-only.png`: steps 28 to 31.
