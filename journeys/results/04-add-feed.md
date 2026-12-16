# 04 Add a feed

- Date: 2026-12-16
- Device: emulator-5556, API 36, 1080x2400
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3222, scenario `normal`, reached from the device at `http://127.0.0.1:3210` through `adb reverse`
- Setup: APK installed, `pm clear`, app launched (Today showed "No feeds yet")

## Result

**PASS**: 45 of 45 actions passed, 0 failed, 0 not executed.

Logcat: crash buffer empty, no `FATAL EXCEPTION` or `ANR` for the app during the run.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources screen opened; the Sources tab is the selected one |
| 2 | Verify that the header says "No feeds yet" | pass | Subtitle under "Sources" reads "No feeds yet" |
| 3 | Verify that the screen shows "Follow your first site" | pass | "Follow your first site", then "Add a blog or news site and its new posts will be waiting for you in Today." |
| 4 | Tap the "Add a feed" button | pass | Tapped the "Add a feed" button in the empty state |
| 5 | Verify that a screen titled "Add a feed" opens | pass | Title "Add a feed" with a Close button |
| 6 | Verify that the "Website or feed URL" field shows the placeholder "example.com" | pass | Empty field with grey "example.com" |
| 7 | Verify that the "Tech" folder chip is selected | pass | Tech is checked and filled black; Design and Culture are outlined |
| 8 | Verify that the "Subscribe to Tech" button is disabled | pass | Button is not enabled and drawn grey |
| 9 | Tap the "Website or feed URL" field | pass | Field focused, orange border, keyboard opened |
| 10 | Verify that the keyboard has a URL layout, with a "/" key | pass | Gboard shows "/" left of the space bar; input type 0x11 (URI) |
| 11 | Verify that the "Subscribe to Tech" button is visible above the keyboard | pass | Whole button sits directly above the keyboard |
| 12 | Type http://127.0.0.1:3210/nofeed | pass | Field reads "http://127.0.0.1:3210/nofeed" |
| 13 | Verify that "No feed found at this address" appears | pass | "No feed found at this address" under the field |
| 14 | Verify that "Subscribe to Tech" is still disabled | pass | Still not enabled |
| 15 | Replace the text in the field with http://127.0.0.1:3210/lowtechnotes | pass | Cleared (placeholder returned), then field reads "http://127.0.0.1:3210/lowtechnotes" |
| 16 | Verify that the heading "Found 2 feeds" appears | pass | "Found 2 feeds" |
| 17 | Verify that the cards "Low Tech Notes" and "Low Tech Notes — Links" are listed | pass | Both cards listed, in that order |
| 18 | Verify that the "Low Tech Notes" card is the selected one | pass | Checked, black border, filled radio; the Links card is not |
| 19 | Verify that the "Low Tech Notes" card says "About 3 posts a week" | pass | "About 3 posts a week" (Links card: "About 1 post a week") |
| 20 | Tap the "Low Tech Notes — Links" card | pass | Tapped |
| 21 | Verify that "Low Tech Notes — Links" is now the selected card | pass | Links card checked, "Low Tech Notes" unchecked |
| 22 | Tap the "Low Tech Notes" card | pass | "Low Tech Notes" checked again, Links unchecked |
| 23 | Tap "New folder" | pass | Tapped the dashed "New folder" chip |
| 24 | Verify that a "New folder" dialog opens with its "Add" button disabled | pass | Dialog "New folder", field "Folder name", Cancel enabled, Add not enabled |
| 25 | Type Science | pass | Field reads "Science"; Add became enabled |
| 26 | Tap "Add" | pass | Dialog closed |
| 27 | Verify that a selected "Science" chip appears | pass | Chips Tech, Design, Culture, Science; only Science is checked |
| 28 | Verify that the button says "Subscribe to Science" | pass | "Subscribe to Science", enabled |
| 29 | Tap the "Design" chip | pass | Design checked, Science unchecked |
| 30 | Verify that the button says "Subscribe to Design" | pass | "Subscribe to Design" |
| 31 | Tap "Subscribe to Design" | pass | Add a feed closed, Sources showing |
| 32 | Verify that the message "Subscribed to Low Tech Notes" appears | pass | Snackbar "Subscribed to Low Tech Notes" above the tab bar |
| 33 | Verify that the Sources header says "1 feed in 1 folder" | pass | "1 feed in 1 folder" |
| 34 | Verify that "Low Tech Notes" is listed under "DESIGN" | pass | "DESIGN" heading with the "Low Tech Notes" row under it; no other folder |
| 35 | Verify that the "Low Tech Notes" row shows "lowtechnotes.blog" | pass | "lowtechnotes.blog" under the name |
| 36 | Verify that the "Low Tech Notes" row has an unread badge of 3 | pass | Badge "3" ("3 unread"); All articles also shows 3 |
| 37 | Tap the "Add a feed" button in the header | pass | Add a feed opened |
| 38 | Verify that the "Website or feed URL" field is empty again, with no results below it | pass | Placeholder "example.com", no results; Tech selected, button "Subscribe to Tech" disabled |
| 39 | Type http://127.0.0.1:3210/lowtechnotes in the field | pass | Tapped the field, typed; field reads "http://127.0.0.1:3210/lowtechnotes" |
| 40 | Verify that the heading "Found 2 feeds" appears | pass | "Found 2 feeds", "Low Tech Notes" selected |
| 41 | Tap "Subscribe to Tech" | pass | Tapped; the button was enabled |
| 42 | Verify that "You're already subscribed to Low Tech Notes" appears | pass | "You're already subscribed to Low Tech Notes" in red under the cards |
| 43 | Verify that the "Add a feed" screen is still open | pass | Title "Add a feed", field and results still showing |
| 44 | Tap "Close" | pass | Sources showing |
| 45 | Verify that Sources still says "1 feed in 1 folder" | pass | "1 feed in 1 folder"; Low Tech Notes still under DESIGN with 3 |

## Not covered by a step

- After step 37 the folder chips were Tech, Design and Culture: the unused "Science" folder from step 26 was gone, and Tech and Culture were offered although Sources lists only DESIGN.
- The avatar on the result cards was blue at step 16 and brown at step 40 for the same feed; the subscribed row in Sources is blue.
- With the keyboard open and two results showing, the folder chips are partly hidden behind the Subscribe bar (see `04-found-feeds.png`). I did not scroll the form.

Screenshots: `04-found-feeds.png` (step 16 to 19), `04-subscribed.png` (step 32 to 36).
