# Journey 10: A site without HTTPS
- Date: 2026-12-19
- Device: emulator-5554 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3221, scenario `normal`; reached in this journey as `http://10.0.2.2:3221`
- Setup: `seed.sh emulator-5554 3221 empty` (clears the app, puts plain.opml in Downloads, no feeds), then `adb -s emulator-5554 logcat -c`

## Result
**PASS**: 44 of 44 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Tapped; Sources shows "No feeds yet" and "Follow your first site". |
| 2 | Tap the "Add a feed" button | pass | Tapped the "+" button in the top bar; the "Add a feed" screen opened. |
| 3 | Type http://10.0.2.2:3210/feeds/low-tech-links.xml in the "Website or feed URL" field | pass | Typed http://10.0.2.2:3221/feeds/low-tech-links.xml (3221 is this run's fixture port). No Enter was needed: the app looked the address up by itself. |
| 4 | Verify that "Couldn't connect securely to that site." appears | pass | "Couldn't connect securely to that site." appeared under the field within 3 seconds. |
| 5 | Verify that "Try again" and "Connect without encryption" are offered | pass | Two buttons under the message: "Try again" and "Connect without encryption". |
| 6 | Verify that no feed is listed and the "Subscribe to Tech" button is disabled | pass | No "Found" heading and no feed card. "Subscribe to Tech" is pale grey in the screenshot and its button node is `enabled=false`. |
| 7 | Tap "Connect without encryption" | pass | Tapped. |
| 8 | Verify that a dialog asks "Connect without encryption?" | pass | Dialog titled "Connect without encryption?". |
| 9 | Verify that the dialog says that 10.0.2.2 doesn't offer a secure connection and that anyone on the same network could see or change what you read from it | pass | Body: "10.0.2.2 doesn't offer a secure connection. Anyone on the same network could see or change what you read from it." Buttons "Cancel" and "Connect anyway". |
| 10 | Tap "Cancel" | pass | Tapped; the dialog closed. |
| 11 | Verify that no feed is listed and "Connect without encryption" is still offered | pass | Still no feed card; the message, "Try again" and "Connect without encryption" are still there; "Subscribe to Tech" still disabled. |
| 12 | Tap "Connect without encryption" | pass | Tapped; the same dialog opened. |
| 13 | Tap "Connect anyway" | pass | Tapped. |
| 14 | Verify that the heading "Found 1 feed" appears | pass | "Found 1 feed" replaced the message and the two buttons. |
| 15 | Verify that the card "Low Tech Notes — Links" says "Not secure" | pass | Card: "Low Tech Notes — Links", "About 1 post a week", "Not secure". "Subscribe to Tech" became enabled. |
| 16 | Tap "Subscribe to Tech" | pass | Tapped; the screen closed back to Sources. |
| 17 | Verify that the message "Subscribed to Low Tech Notes — Links" appears | pass | Message at the bottom: "Subscribed to Low Tech Notes — Links". |
| 18 | Verify that Sources lists "Low Tech Notes — Links" under "TECH" with "Not secure · lowtechnotes.blog" under its name | pass | Under "TECH": "Low Tech Notes — Links" with "Not secure · lowtechnotes.blog" under it. Header "1 feed in 1 folder". |
| 19 | Verify that the "Low Tech Notes — Links" row has an unread badge of 2 | pass | Orange badge "2" on the row; "All articles" also 2. |
| 20 | Tap "More options" | pass | Tapped; menu with "Refresh all", "Import from OPML", "Export to OPML". |
| 21 | Tap "Refresh all" | pass | Tapped. |
| 22 | Verify that the message "All feeds refreshed" appears | pass | "All feeds refreshed" at the bottom, seen in two dumps in a row. |
| 23 | Verify that the row does not say "Couldn't refresh" | pass | The row still says "Not secure · lowtechnotes.blog", during and after the message. |
| 24 | Long-press "Low Tech Notes — Links" | pass | Long-pressed; a menu opened. |
| 25 | Verify that the menu offers "Move to folder" and "Unsubscribe" and does not offer "Connect without encryption" | pass | The menu has two items only: "Move to folder" and "Unsubscribe". |
| 26 | Tap "Unsubscribe" | pass | Tapped; dialog "Unsubscribe from Low Tech Notes — Links?" with "This deletes its articles from this device. Articles you saved are kept." |
| 27 | Tap "Unsubscribe" in the dialog | pass | Tapped the dialog's "Unsubscribe"; message "Unsubscribed from Low Tech Notes — Links". |
| 28 | Verify that the header says "No feeds yet" | pass | Header "No feeds yet"; "Follow your first site" is back. |
| 29 | Tap "More options" | pass | Tapped. |
| 30 | Tap "Import from OPML" | pass | Tapped; the system file picker opened. |
| 31 | In the system file picker, open "Downloads" from "Show roots" if it is not already showing | pass | The picker opened on "Downloads" already, showing bulk.opml, feeds.opml and plain.opml, so nothing needed opening. |
| 32 | Tap "plain.opml" | pass | Tapped. |
| 33 | Verify that the message "1 feed added" appears | pass | "1 feed added" at the bottom in the screenshot taken straight after the tap. About two seconds later it had been replaced by "Couldn't refresh. Check your connection." |
| 34 | Verify that the "Low Tech Notes — Links" row says "Couldn't refresh" under its name, and does not say "Not secure" | pass | Under its name the row says "Couldn't refresh" in orange-brown; "Not secure" is nowhere on screen. (For the first second, before the refresh failed, the line read "10.0.2.2".) |
| 35 | Verify that the "All articles" row shows 0 | pass | "All articles" shows 0; the row's badge is 0 too. |
| 36 | Long-press "Low Tech Notes — Links" | pass | Long-pressed; a menu opened. |
| 37 | Verify that the menu offers "Connect without encryption" | pass | Menu: "Move to folder", "Connect without encryption", "Unsubscribe". |
| 38 | Tap "Connect without encryption" | pass | Tapped. |
| 39 | Verify that a dialog asks "Connect without encryption?" and says that 10.0.2.2 may not offer a secure connection | pass | Dialog "Connect without encryption?": "10.0.2.2 may not offer a secure connection. If it doesn't, anyone on the same network could see or change what you read from it." |
| 40 | Tap "Connect anyway" | pass | Tapped. |
| 41 | Verify that the message "Connected to Low Tech Notes — Links" appears | pass | "Connected to Low Tech Notes — Links" at the bottom. |
| 42 | Verify that the row now says "Not secure · lowtechnotes.blog" and has an unread badge of 2 | pass | Row: "Not secure · lowtechnotes.blog", badge 2; "All articles" 2. |
| 43 | Tap the "Low Tech Notes — Links" row | pass | Tapped; the Today tab opened. |
| 44 | Verify that Today lists "A text editor in 500 lines" and "The case for small files" | pass | The Today tab lists "A text editor in 500 lines" (2d) and "The case for small files" (10 Dec), both unread, then "You're all caught up". See findings on the screen's title. |

## Findings
- No step failed.
- Step 33: "1 feed added" is on screen for only about two seconds before "Couldn't refresh. Check your connection." takes its place. A person could easily miss it; a tester has to capture the screen at once.
- Step 44: the step says "Today lists…". The Today tab is selected, but the screen's title is the feed's name, cut short as "Low Tech Notes — Li…", with "2 unread" under it, and neither the "All 2" nor the "Tech 2" chip is filled. The two articles are listed as the step expects.
- Step 6 and others name the button "Subscribe to Tech": with no feeds the Add a feed screen still offers the folders Tech, Design and Culture, with Tech chosen, so the wording matches.

## Logcat
`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing.

## Screenshots
- `10-confirm-dialog.png`: the "Connect without encryption?" dialog on Add a feed, with the disabled "Subscribe to Tech" behind it (steps 8 and 9).
- `10-subscribed-not-secure.png`: Sources after subscribing, "Not secure · lowtechnotes.blog", badge 2 (steps 17 to 19).
- `10-imported-connect-dialog.png`: the imported feed saying "Couldn't refresh" and the "may not offer" dialog (steps 34 to 39).
