# Journey 12: Publishing to archive.org is opt-in
- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario normal
- Setup: `seed.sh emulator-5558 3223` (clears the app's data; Seeded: 9 unread), then `logcat -c`. The keys typed are made up. No article was saved while publishing was on, and "Get your keys" was not tapped.

## Result
**PASS**: 36 of 36 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|---|---|---|
| 1 | Tap the Settings tab | pass | Tapped |
| 2 | Verify that the groups are "READING", "FEEDS", "SAVED ARTICLES" and "ABOUT", in that order | pass | Headers top to bottom: READING, FEEDS, SAVED ARTICLES, ABOUT |
| 3 | Verify that "Publish to archive.org" is listed under "SAVED ARTICLES" with "Saving an article also asks the Wayback Machine for a public snapshot of it" under it | pass | "Publish to archive.org" under SAVED ARTICLES with that sentence under it |
| 4 | Verify that its switch is off | pass | Switch is grey with the knob on the left (screenshot) |
| 5 | Verify that no fields for keys are shown | pass | Nothing between the row and "ABOUT"; no key fields |
| 6 | Tap "Publish to archive.org" | pass | Tapped |
| 7 | Verify that the switch is on | pass | Switch is orange with the knob on the right (screenshot) |
| 8 | Verify that text appears saying archive.org only accepts this from an account, and naming archive.org/account/s3.php | pass | "archive.org only accepts this from an account. Sign in there, then copy your two keys from archive.org/account/s3.php." |
| 9 | Verify that an "Access key" field and a "Secret key" field appear, both empty | pass | Two outlined fields with placeholders "Access key" and "Secret key", both empty |
| 10 | Verify that "Nothing is published until both keys are filled in." is shown | pass | Shown under the fields |
| 11 | Verify that a "Get your keys" button is shown | pass | Black "Get your keys" button under that line (not tapped) |
| 12 | Tap the "Access key" field | pass | Tapped; field focused, keyboard open |
| 13 | Type ABCDEFGH12345678 | pass | Field reads ABCDEFGH12345678 |
| 14 | Verify that "Nothing is published until both keys are filled in." is still shown | pass | Still shown |
| 15 | Tap the "Secret key" field | pass | Tapped; field focused |
| 16 | Type secret1234 | pass | Typed |
| 17 | Verify that the "Secret key" field shows dots, not the text typed | pass | Field shows ten dots |
| 18 | Verify that the "Access key" field shows ABCDEFGH12345678 | pass | Shows ABCDEFGH12345678 |
| 19 | Verify that the text under the fields now says "Articles you save from now on are published." | pass | "Articles you save from now on are published." |
| 20 | Close the keyboard | pass | Pressed Back; keyboard closed, Settings still shown |
| 21 | Close the app and remove it from recent apps | pass | Pressed Home, waited 2 s, then `am force-stop dev.trishtzy.rssreader` |
| 22 | Open the app again | pass | Launched; Today, "9 unread" |
| 23 | Tap the Settings tab | pass | Tapped, then scrolled down to the group |
| 24 | Verify that the "Publish to archive.org" switch is still on, the "Access key" field still shows ABCDEFGH12345678, and "Articles you save from now on are published." is shown | pass | Switch on (orange); access key ABCDEFGH12345678; secret key ten dots; "Articles you save from now on are published." (screenshot) |
| 25 | Tap the "Secret key" field and delete all of its text | pass | Tapped the field, moved to the end, pressed delete until empty; placeholder "Secret key" back |
| 26 | Verify that the text under the fields says "Nothing is published until both keys are filled in." | pass | "Nothing is published until both keys are filled in." |
| 27 | Close the keyboard | pass | Pressed Back; keyboard closed |
| 28 | Tap "Publish to archive.org" | pass | Tapped |
| 29 | Verify that the switch is off and the fields are no longer shown | pass | Switch grey, knob left; explanation, both fields, the status line and "Get your keys" gone; "ABOUT" follows the row directly (screenshot) |
| 30 | Tap the Today tab | pass | Tapped |
| 31 | Tap the article "Designing for the second read" | pass | Tapped; reader opened on The Margin "Designing for the second read" |
| 32 | Tap the "Save for later" button | pass | Tapped (publishing off and secret key empty at this point) |
| 33 | Verify that the button is now "Remove from saved" | pass | Button is "Remove from saved", bookmark filled orange |
| 34 | Verify that no message mentioning archive.org appears | pass | Screenshot 0.7 s after the tap and dumps then and 2 s later: no message at all, nothing mentioning archive.org |
| 35 | Scroll down to the end of the article | pass | Swiped up; the article fits on one screen and ends with "Open in browser" |
| 36 | Verify that no "View on archive.org" link is shown | pass | No "View on archive.org" anywhere on the screen |

## Findings
- No fault found in the app.
- Steps 9 to 11: at 1080x2400 the fields are below the fold when the switch is turned on from the top of Settings; a scroll is needed to see them, which the journey does not mention. With the keyboard open, "Get your keys" is covered by it.
- Step 34: saving shows no message of any kind, so there is nothing that could mention archive.org.
- Step 35: the article is one short paragraph, so there is nothing to scroll.

## Logcat
`logcat -d -b crash` was empty; no "FATAL EXCEPTION" or "ANR in" lines; no line mentioning archive.org.

## Screenshots
- `12-publishing-switched-on.png`: steps 7 to 11, switch on with empty fields.
- `12-publishing-both-keys.png`: steps 17 to 19, secret key as dots and the "published" line.
