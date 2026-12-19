# Journey 15: A large library
- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario normal
- Setup: `seed.sh emulator-5558 3223 empty` (Seeded: no feeds), then `logcat -c`. Steps 5 to 11 were run as one scripted sequence of taps and screenshots, because the refresh lasts only a short while.

## Result
**PASS**: 37 of 37 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|---|---|---|
| 1 | Tap the Sources tab | pass | Tapped; Sources says "No feeds yet" |
| 2 | Tap "More options" | pass | Tapped; a menu with "Import from OPML" opened |
| 3 | Tap "Import from OPML" | pass | Tapped; system file picker opened |
| 4 | In the system file picker, open "Downloads" from "Show roots" if it is not already showing | pass | Picker opened on Downloads already; nothing to do |
| 5 | Tap "bulk.opml" | pass | Tapped |
| 6 | Verify that the message "120 feeds added" appears within a few seconds, before the refresh has finished | pass | "120 feeds added" on screen 1.3 s after the tap, while the header read "Refreshing 72 of 120 feeds" |
| 7 | Verify that the line under "Sources" counts feeds as they are refreshed, in the form "Refreshing 117 of 120 feeds" | pass | "Refreshing 72 of 120 feeds" at 1.3 s, "Refreshing 119 of 120 feeds" from about 3 s on, still so in the last timed frame at about 13 s |
| 8 | Verify that a thin orange line moves under the header while that count is shown | pass | Thin orange line under the header sits at a different place in each of the frames taken about a second apart over 13 s (screenshot) |
| 9 | Tap the Today tab | pass | Tapped about 1.5 s after the import |
| 10 | Verify that articles titled like "Bulk 7 post 0" are already listed while the thin line under the chips is still moving | pass | Today showed "1,440 unread" with "Bulk 1 post 0" to "Bulk 5 post 0" listed; the short orange line under the chips was at the far left in one frame and further right 0.2 s later |
| 11 | Tap the Sources tab | pass | Tapped |
| 12 | Wait until the line under "Sources" says "120 feeds in 1 folder" | pass | Still "Refreshing 119 of 120 feeds" 13 s after the import; the next look, some seconds later (not timed), read "120 feeds in 1 folder" |
| 13 | Verify that the thin line under the header is no longer moving | pass | No orange line in two frames taken a second apart, and the "Refreshing" element is gone from the UI tree |
| 14 | Verify that the "All articles" row shows 2,380 | pass | "All articles" 2,380 |
| 15 | Scroll down to the end of the feed list | pass | Flung to the end: the last feed is "Bulk 120". Scrolled back up a little to bring Bulk 99 to 101 on screen |
| 16 | Verify that "Bulk 100" says "Couldn't refresh" and has an unread count of 0 | pass | "Bulk 100" has "Couldn't refresh" under it and a count of 0 (screenshot) |
| 17 | Verify that "Bulk 99" shows "bulk99.example" and an unread badge of 20 | pass | "Bulk 99" shows "bulk99.example" and 20 |
| 18 | Tap the Today tab | pass | Tapped |
| 19 | Verify that the line under the title says "2,380 unread" and the chips read "All 2,380" and "Bulk 2,380" | pass | "2,380 unread"; chips "All 2,380" and "Bulk 2,380" |
| 20 | Verify that the first article is "Bulk 1 post 0" | pass | First row is Bulk 1, "Bulk 1 post 0" |
| 21 | Fling the list upward until an article whose title ends in "post 2" is shown, which is more than 238 articles down | pass | 36 fast swipes up: after 12 the list was at "Bulk 113 post 0", after 24 at "Bulk 108 post 1", after 36 at "Bulk 103 post 2" to "Bulk 107 post 2", roughly 340 articles down |
| 22 | Verify that the list got there without stopping at an end, and that "You're all caught up" is not shown | pass | Each round of swipes moved on by about the same amount; "You're all caught up" never appeared; header still "2,380 unread" |
| 23 | Tap the "Search" button | pass | Tapped; search opened with the keyboard |
| 24 | Type post | pass | Field reads "post" |
| 25 | Verify that the line under the field says "The first 300 articles" | pass | "The first 300 articles" |
| 26 | Clear the field and type bulk 57 post 7 | pass | Tapped "Clear search", typed; field reads "bulk 57 post 7" |
| 27 | Verify that "Bulk 57 post 7" is listed among the first results | pass | "20 articles": Bulk 57 post 0 to post 19 in that order. "Bulk 57 post 7" is the eighth, reached after scrolling the results a little |
| 28 | Tap the result "Bulk 57 post 7" | pass | Tapped |
| 29 | Verify that the article opens with "Bulk 57" above the title and the body "Post 7 of feed 57, with a sentence or two of text so that it weighs what a summary usually weighs." | pass | Reader shows "Bulk 57" above the title "Bulk 57 post 7", "14 Dec 2026", and that body sentence |
| 30 | Verify that a "Next article" button is shown | pass | "Next article" button shown |
| 31 | Tap the "Back" button at the top left of the article | pass | Tapped; search screen back with "bulk 57 post 7" in the field |
| 32 | Tap the "Back" button to the left of the field | pass | Tapped; Today shown, "2,379 unread", list still at "Bulk 105 post 2" |
| 33 | Tap the "Mark all as read" button at the top right | pass | Tapped |
| 34 | Verify that the message "2,379 articles marked as read" appears with "Undo" | pass | "2,379 articles marked as read" with "Undo" at the bottom (screenshot) |
| 35 | Verify that the line under the title says "No unread articles" | pass | "No unread articles"; chips lost their counts; titles grey |
| 36 | Tap "Undo" | pass | Tapped |
| 37 | Verify that the line under the title says "2,379 unread" | pass | "2,379 unread"; chips "All 2,379" and "Bulk 2,379" |

## Findings
- No fault found in the app.
- Step 7: the example count "117 of 120" was never seen. The count went from 72 to 119 within two seconds and then stayed at 119 for at least ten seconds waiting on Bulk 100, so the form is right but the number in the step is only an example.
- Steps 15 and 16: Bulk 100 is not at the end of the list; the list ends at Bulk 120, so one has to scroll back up to see Bulk 99 and 100.
- Step 27: "among the first results" is loose. The search returns all 20 posts of Bulk 57 (every one of them contains "bulk", "57", "post" and a "7"), in order of post number, so "Bulk 57 post 7" is eighth and not on the first screen while the keyboard is open.
- Step 10: in one frame taken 0.3 s after switching to Today, a small grey arc showed at the top centre of the list, just under the chips; it was gone in the next frame. It looks like the pull-to-refresh indicator peeking out.
- Until a feed has been refreshed for the first time its row shows "127.0.0.1" under the name; it changes to "bulkN.example" once refreshed.

## Logcat
`logcat -d -b crash` was empty; no "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots
- `15-large-library-refreshing.png`: steps 6 to 8, "120 feeds added" with "Refreshing 72 of 120 feeds" and the orange line.
- `15-large-library-bulk-100.png`: steps 16 and 17, Bulk 99 and Bulk 100.
- `15-large-library-marked-read.png`: steps 34 and 35, "2,379 articles marked as read" with Undo.
