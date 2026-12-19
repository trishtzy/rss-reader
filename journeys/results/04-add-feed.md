# Journey 04: Add a feed

- Date: 2026-12-19
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3223, scenario `normal`
- Setup: `seed.sh emulator-5558 3223 empty`, then `logcat -c`. The app opened on Today with "No feeds yet". I changed no device settings. Gboard showed a keyboard docked to the bottom of the screen throughout.

## Result

**PASS**: 45 of 45 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources opened |
| 2 | Header says "No feeds yet" | pass | "No feeds yet" under the "Sources" title |
| 3 | Screen shows "Follow your first site" | pass | Shown, with "Add a blog or news site and its new posts will be waiting for you in Today." |
| 4 | Tap the "Add a feed" button in the header | pass | Tapped the header's "Add a feed" icon (there is also an "Add a feed" button under the empty message; see findings) |
| 5 | Screen titled "Add a feed" opens | pass | Title "Add a feed" with a Close button |
| 6 | Field shows placeholder "example.com" | pass | Grey "example.com" in the "Website or feed URL" field |
| 7 | "Tech" chip is selected | pass | Tech chip is black and checked; Design and Culture are white and not checked |
| 8 | "Subscribe to Tech" is disabled | pass | Grey and disabled |
| 9 | Tap the "Website or feed URL" field | pass | Field got an orange border and the docked keyboard came up |
| 10 | Keyboard has a URL layout, with a "/" key | pass | Docked Gboard with a "/" key left of the emoji key and space bar, and a "." key on the right |
| 11 | "Subscribe to Tech" is visible above the keyboard | pass | The button moved up and sits whole just above the keyboard (button 1348 to 1485 px, keyboard from about 1510 px), with "Import from an OPML file" above it |
| 12 | Type http://127.0.0.1:3210/nofeed | pass | Typed with `adb shell input text` while the keyboard was showing; the field shows the address |
| 13 | "No feed found at this address" appears | pass | Shown under the hint line |
| 14 | "Subscribe to Tech" still disabled | pass | Grey and disabled |
| 15 | Replace the text with http://127.0.0.1:3210/lowtechnotes | pass | Deleted everything (the placeholder came back), then typed the new address; the field shows it |
| 16 | Heading "Found 2 feeds" appears | pass | Shown |
| 17 | Cards "Low Tech Notes" and "Low Tech Notes — Links" are listed | pass | Both listed |
| 18 | "Low Tech Notes" card is the selected one | pass | Dark border and filled radio button on it; the other card's radio is empty |
| 19 | "Low Tech Notes" card says "About 3 posts a week" | pass | Shown (the Links card says "About 1 post a week") |
| 20 | Tap the "Low Tech Notes — Links" card | pass | Tapped |
| 21 | "Low Tech Notes — Links" is now selected | pass | Links card checked, the first card not |
| 22 | Tap the "Low Tech Notes" card | pass | First card checked again, Links not |
| 23 | Tap "New folder" | pass | Tapped; with the keyboard up only the top half of the chip row shows above the button bar, but the tap worked |
| 24 | "New folder" dialog opens with "Add" disabled | pass | Dialog "New folder", focused field "Folder name", Cancel, and Add grey and disabled |
| 25 | Type Science | pass | Field shows "Science"; Add became enabled |
| 26 | Tap "Add" | pass | Dialog closed |
| 27 | A selected "Science" chip appears | pass | Black, checked Science chip after Culture; Tech no longer checked. "New folder" is no longer in view on that line |
| 28 | Button says "Subscribe to Science" | pass | "Subscribe to Science" |
| 29 | Tap the "Design" chip | pass | Design checked, Science not |
| 30 | Button says "Subscribe to Design" | pass | "Subscribe to Design" |
| 31 | Tap "Subscribe to Design" | pass | The screen and keyboard closed and Sources showed |
| 32 | Message "Subscribed to Low Tech Notes" appears | pass | Shown in a dark bar at the bottom of Sources |
| 33 | Sources header says "1 feed in 1 folder" | pass | "1 feed in 1 folder" |
| 34 | "Low Tech Notes" is listed under "DESIGN" | pass | DESIGN heading, then Low Tech Notes |
| 35 | Row shows "lowtechnotes.blog" | pass | Under the name |
| 36 | Row has an unread badge of 3 | pass | 3 on the row; "All articles" also 3 |
| 37 | Tap the "Add a feed" button in the header | pass | Add a feed opened |
| 38 | Field is empty again, with no results below it | pass | Placeholder "example.com", no cards or messages, Tech selected, button disabled. The unused Science folder is no longer offered |
| 39 | Type http://127.0.0.1:3210/lowtechnotes | pass | Tapped the field (keyboard came up), then typed; the field shows the address |
| 40 | Heading "Found 2 feeds" appears | pass | Shown, with Low Tech Notes selected |
| 41 | Tap "Subscribe to Tech" | pass | Tapped |
| 42 | "You're already subscribed to Low Tech Notes" appears | pass | Shown in red under the two cards |
| 43 | "Add a feed" screen is still open | pass | Still open with the address and both cards |
| 44 | Tap "Close" | pass | Back on Sources |
| 45 | Sources still says "1 feed in 1 folder" | pass | "1 feed in 1 folder", Low Tech Notes under DESIGN with 3 |

## Findings

- Step 4 is ambiguous: with no feeds, Sources has two "Add a feed" buttons, the header icon and the button under "Follow your first site". I tapped the header icon as the step says; the large button was not tapped in this run.
- Steps 23 to 29, not covered by a step: with the docked keyboard up and two feeds found, the folder chips are half hidden behind the bar that holds the Subscribe button (only the top half of each chip shows), and after "Science" was added the "New folder" chip was out of view. The chips could still be tapped. I did not try scrolling.
- Step 42, not covered by a step: in `04-already-subscribed.png` the letter tiles on the two found cards are brown, while in `04-found-feeds.png` (step 16, before subscribing) they were blue, and the feed's tile on Sources is blue. As an extra look after step 45, I opened Add a feed again and typed the same address: the tiles were brown before I tapped anything, so the colour of the found cards differs once the feed is subscribed, not because of the Subscribe tap. I then closed the screen; Sources still said "1 feed in 1 folder".
- Step 38, not covered by a step: the "Science" folder created in step 26 but not used is gone when Add a feed is opened again. That seems right, but no step says so.
- Steps 12 to 16: Gboard's suggestion strip offered words ("nofeed", "no feed", "nodded") while typing in the URL field. The address itself was not altered.

## Logcat

`logcat -d -b crash` was empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"` printed nothing. Both were run again after the extra look described under Findings, with the same result.

## Screenshots

- `04-keyboard-subscribe.png`: steps 9 to 11, the docked keyboard with its "/" key and the disabled "Subscribe to Tech" button above it.
- `04-found-feeds.png`: steps 16 to 19, two feeds found with the first selected, and the folder chips half hidden.
- `04-already-subscribed.png`: steps 42 and 43, the "already subscribed" message.
