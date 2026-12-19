# Journey 14: Refreshing: new posts, failures and no connection

- Date: 2026-12-19
- Device: emulator-5556 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3222; scenarios `updated`, `normal`, `broken`, `normal`, `offline`, `normal`, in that order
- Setup: `seed.sh emulator-5556 3222` ("Seeded: 9 unread"), then `logcat -c`. The app was on Today.

## Result

**PASS**: 44 of 44 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Switch the fixture to "updated" | pass | `{"scenario":"updated"}` |
| 2 | Swipe down on the list to pull to refresh | pass | Spinner appeared under the chips |
| 3 | "A new post just arrived" from "Low Tech Notes" is first, with an unread dot | pass | First row: Low Tech Notes · Now, "A new post just arrived", orange dot |
| 4 | "10 unread", chips "All 10" and "Tech 5" | pass | "10 unread"; All 10, Tech 5, Design 3, Culture 2 |
| 5 | Spinner has gone and the list is at the top | pass | The spinner was sliding away in a screenshot taken straight after the swipe and gone 3 s later; the new post is the first row under the chips |
| 6 | Tap "A new post just arrived" | pass | Reader opened |
| 7 | Body says "Published while you were reading." | pass | That sentence, then "Open in browser" |
| 8 | Press Back | pass | Today |
| 9 | Switch the fixture to "normal" | pass | `{"scenario":"normal"}` |
| 10 | Tap the Sources tab | pass | Sources |
| 11 | Tap "More options" | pass | Menu |
| 12 | Tap "Refresh all" | pass | Tapped |
| 13 | Message "All feeds refreshed" | pass | Shown at the bottom |
| 14 | Tap the Today tab | pass | Today |
| 15 | "A new post just arrived" still listed, read, and "9 unread" | pass | Still the first row, no unread dot, "9 unread"; All 9, Tech 4 |
| 16 | Switch the fixture to "broken" | pass | `{"scenario":"broken"}` |
| 17 | Swipe down to pull to refresh | pass | Refreshed; the message "1 feed couldn't be refreshed" appeared |
| 18 | Still "9 unread" and no article has disappeared | pass | "9 unread"; scrolling to "You're all caught up" showed all ten articles |
| 19 | Tap the Sources tab | pass | Sources |
| 20 | "Kernel Diary" row says "Couldn't refresh" in place of its site name | pass | "Couldn't refresh" under Kernel Diary |
| 21 | No other feed says "Couldn't refresh" | pass | The other six show their site names |
| 22 | "Kernel Diary" still has an unread badge of 1 | pass | 1 |
| 23 | Long-press "Kernel Diary" | pass | Menu |
| 24 | Menu offers "Move to folder", "Connect without encryption" and "Unsubscribe" | pass | Exactly those three |
| 25 | Press Back | pass | Menu closed, Sources still showing |
| 26 | Switch the fixture to "normal" | pass | `{"scenario":"normal"}` |
| 27 | Tap "More options" | pass | Menu |
| 28 | Tap "Refresh all" | pass | "All feeds refreshed" |
| 29 | "Kernel Diary" row shows "kerneldiary.dev" again | pass | "kerneldiary.dev" |
| 30 | Switch the fixture to "offline" | pass | `{"scenario":"offline"}` |
| 31 | Tap "More options" | pass | Menu |
| 32 | Tap "Refresh all" | pass | Tapped |
| 33 | Message "Couldn't refresh. Check your connection." | pass | Shown at the bottom |
| 34 | Every feed says "Couldn't refresh" | pass | All seven rows |
| 35 | "All articles" row still shows 9 | pass | 9; the feed badges are unchanged |
| 36 | Tap the Today tab | pass | Today, "9 unread" |
| 37 | All ten articles are still listed | pass | All ten titles present. The list had kept the scrolled-down place I left it in at step 18, so I saw the last six first, scrolled to the top, and counted the full ten from the top after step 40 |
| 38 | Tap "Why plain text keeps outliving every app" | pass | Reader opened |
| 39 | Body text starting "Every few years" is shown | pass | "Every few years I move my notes into a new app. ..." and three more paragraphs |
| 40 | Press Back | pass | Today, now "8 unread" |
| 41 | Switch the fixture to "normal" | pass | `{"scenario":"normal"}` |
| 42 | Swipe down to pull to refresh | pass | Refreshed, no message, "8 unread" |
| 43 | Tap the Sources tab | pass | Sources |
| 44 | No feed says "Couldn't refresh" | pass | All seven rows show their site names; All articles 8, Low Tech Notes 2 |

## Findings

- Step 17 (not a failure): pulling to refresh with one broken feed shows the message "1 feed couldn't be refreshed". No step mentions it.
- Step 37 (not a failure): the step does not say to scroll, and Today came back at the bottom of the list where step 18's check had left it, not at the top.
- Steps 37 and 40, my own doing: to get back to the top I made three quick downward swipes each time, with the fixture offline. Once the list was at the top, the later swipes may have counted as extra pulls to refresh that the journey does not ask for. I did not look for a message after them. Steps 39, 42 and 44 do not depend on this.

## Logcat

`logcat -d -b crash` was empty. No "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots

- `14-new-post.png`: steps 3 to 5, the new post first with "10 unread".
- `14-one-feed-broken.png`: steps 20 to 22, only Kernel Diary says "Couldn't refresh".
- `14-offline.png`: steps 34 and 35, every feed says "Couldn't refresh" with the counts kept.
