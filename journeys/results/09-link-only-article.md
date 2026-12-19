# Journey 09: Link-only article
- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario normal
- Setup: `seed.sh emulator-5558 3223` (Seeded: 9 unread), then `logcat -c`

## Result
**PASS**: 15 of 15 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|---|---|---|
| 1 | Scroll down to the article "Slow software, fast trains" from "Signal Weekly" | pass | Swiped up; the Signal Weekly row "Slow software, fast trains" is on screen |
| 2 | Verify that this row shows no excerpt under its title | pass | Row holds the feed line and the title only; the next row (The Margin) starts right after the title |
| 3 | Verify that the word "Comments" does not appear anywhere in the list | pass | Dumped the list at the top, the middle and the end: "Comments" appears nowhere |
| 4 | Tap the article titled "Slow software, fast trains" | pass | Tapped; reader opened |
| 5 | Verify that "Signal Weekly" is shown above the title | pass | "Signal Weekly" above the title "Slow software, fast trains" |
| 6 | Verify that the text "This feed only includes a link to the article." is shown | pass | "This feed only includes a link to the article." shown under the date |
| 7 | Verify that a dark "Open in browser" button is shown under that text | pass | Black pill button "Open in browser" with white text under that line (screenshot) |
| 8 | Verify that a "Comments" text link is shown under the "Open in browser" button | pass | Orange "Comments" text link with an arrow icon under the button (screenshot) |
| 9 | Verify that "Comments" appears only once on the screen | pass | One "Comments" node in the UI tree |
| 10 | Tap "Comments" | pass | Tapped |
| 11 | Verify that a browser opens with the address "signalweekly.example/item?id=4242" | pass | Chrome opened; address bar reads "signalweekly.example/item?id=4242". The page itself is Chrome's "This site can't be reached" (ERR_NAME_NOT_RESOLVED), as expected for a .example host |
| 12 | Press the system Back button | pass | First Back press only dismissed a Chrome first-run tooltip ("Open tabs to visit different pages at the same time") and Chrome stayed in front; a second Back press returned to the app |
| 13 | Verify that the reader shows "Slow software, fast trains" again | pass | Reader shows Signal Weekly "Slow software, fast trains" with both links |
| 14 | Tap "Open in browser" | pass | Tapped |
| 15 | Verify that a browser opens with the address "signalweekly.example/slow-software" | pass | Chrome opened; address bar reads "signalweekly.example/slow-software" (read from the UI tree on a second tap, because the first screenshot cut the address short; same "site can't be reached" page) |

## Findings
- No fault found in the app.
- Step 12: Back had to be pressed twice, because Chrome on this emulator showed a one-time tooltip that took the first press. After step 15, with no tooltip showing, a single Back press returned straight to the app, which is why I put this down to Chrome and not the app.
- Steps 11 and 15: the browser shows the right address but an error page, since signalweekly.example does not exist. Chrome hides the scheme, so whether the links are http or https could not be seen.
- Step 15 was carried out twice (Back in between) to read the whole address.

## Logcat
`logcat -d -b crash` was empty; no "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots
- `09-link-only-reader.png`: steps 5 to 9, the reader with the notice, button and "Comments" link.
- `09-link-only-comments-browser.png`: step 11, Chrome with the comments address (and the tooltip that took the first Back press).
