# Journey 11: Saved articles keep their own copy
- Date: 2026-12-19
- Device: emulator-5556 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3222, scenario "normal" for actions 1 to 13, "offline" from action 14 to 40, back to "normal" at action 41
- Setup: `seed.sh emulator-5556 3222` (app data cleared, feeds.opml imported, Today showed "9 unread"), then `logcat -c`. One complete run from that seed; Settings was not opened after the data clear, so publishing to archive.org was whatever a fresh install gives.

## Result
**PASS**: 41 of 41 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the article "The quiet return of the personal website" from "Field Guide" | pass | Reader opened: "Field Guide · 1 min read", the title, "Sana Okafor · 19 Dec 2026". |
| 2 | Verify the body is the single sentence followed by "Open in browser" | pass | Body was only "Hand-made homepages are back, and this time their owners mean to keep them.", then the "Open in browser" link. |
| 3 | Verify "Full article saved on this device" is not shown | pass | Not on screen, also not after waiting a further 3 seconds. |
| 4 | Tap the "Save for later" button | pass | Bookmark icon turned solid orange. |
| 5 | Verify the button is now "Remove from saved" | pass | Content description read "Remove from saved". |
| 6 | Verify "Full article saved on this device" appears under the author and date line | pass | Shown in small grey text directly under "Sana Okafor · 19 Dec 2026", above the divider. It was already there in the first dump after the tap. |
| 7 | Verify the body continues with a paragraph starting "For a decade the advice was" | pass | "For a decade the advice was to write where the readers already were. ..." followed the first sentence and the picture. |
| 8 | Verify an orange picture is shown between the first sentence and that paragraph | pass | A plain orange rectangle with rounded corners (content description "A hand-drawn homepage") sat between the two, seen in the screenshot. |
| 9 | Verify no message about archive.org appeared | pass | A screenshot taken right after the tap and two dumps over the next few seconds showed no message at the bottom at all. |
| 10 | Scroll down to the end of the article | pass | Swiped up until the text stopped moving; the last thing shown was "Open in browser". |
| 11 | Verify the heading "A page that stays put" and the sentence "They only have to outlast them." are shown | pass | Heading in bold serif; last paragraph "Nobody expects them to replace the platforms. They only have to outlast them." |
| 12 | Verify "About" and "written by Sana Okafor" are not part of the article | pass | Read the full text of every element at the top and at the end of the article: no "About" menu word and no "written by" anywhere. (The body sentence "a short page about the author" is the article's own text.) |
| 13 | Press the system Back button | pass | Back on Today, now "8 unread". |
| 14 | Switch the fixture server to the "offline" scenario | pass | Server answered `{"scenario":"offline"}`. |
| 15 | Tap the Sources tab | pass | "7 feeds in 3 folders"; Field Guide under CULTURE with count 0. |
| 16 | Long-press "Field Guide" | pass | Menu with "Move to folder" and "Unsubscribe". |
| 17 | Tap "Unsubscribe" | pass | Dialog "Unsubscribe from Field Guide?" opened. |
| 18 | Verify the dialog text | pass | "This deletes its articles from this device. Articles you saved are kept." with "Cancel" and "Unsubscribe". |
| 19 | Tap "Unsubscribe" in the dialog | pass | Dialog closed. |
| 20 | Verify the message "Unsubscribed from Field Guide" appears | pass | Shown in the dark bar at the bottom. |
| 21 | Verify "Field Guide" is no longer listed and the header says "6 feeds in 3 folders" | pass | Header "6 feeds in 3 folders"; CULTURE held only Signal Weekly. |
| 22 | Tap the Today tab | pass | Today, "8 unread". |
| 23 | Verify the article is not in the list | pass | Scrolled to "You're all caught up": eight articles, none of them "The quiet return of the personal website" and none from Field Guide. |
| 24 | Verify the "Culture" chip reads "Culture 1" | pass | Chip showed "Culture" with the count "1". |
| 25 | Tap the Saved tab | pass | Saved screen opened. |
| 26 | Verify the line under the title says "1 article" | pass | "1 article". |
| 27 | Verify the list shows the article from "Field Guide" | pass | One row: "Field Guide · 3h", "The quiet return of the personal website", and the one-sentence summary. |
| 28 | Close the app and remove it from recent apps | pass | Ran `am force-stop dev.trishtzy.rssreader`, then opened recent apps and swiped the RSS Reader card away; it was gone from the list and no app process was left. |
| 29 | Open the app again | pass | Opened on Today, "8 unread", Culture 1, with "Couldn't refresh. Check your connection." at the bottom (fixture offline). |
| 30 | Tap the Saved tab | pass | "1 article", same row as before. |
| 31 | Tap the article | pass | Reader opened. |
| 32 | Verify no "Next article" button, "Field Guide" above the title and "Full article saved on this device" under the author and date | pass | Bottom bar had only "Mark unread". "Field Guide · 1 min read" above the title; "Full article saved on this device" under "Sana Okafor · 19 Dec 2026". |
| 33 | Verify the orange picture is shown | pass | Same orange rectangle under the first sentence, with the fixture offline and the feed unsubscribed. |
| 34 | Scroll down to the end of the article | pass | Reached "Open in browser". |
| 35 | Verify "They only have to outlast them." is shown | pass | Last paragraph ended with it; "A page that stays put" heading above. |
| 36 | Scroll back up to the top | pass | Title and "Full article saved on this device" back on screen. |
| 37 | Tap the "Remove from saved" button | pass | Tapped the bookmark. |
| 38 | Verify the reader closes by itself and the Saved screen says "Nothing saved yet" | pass | Without any other input the Saved screen was showing: "No saved articles" under the title, "Nothing saved yet", "Open an article and tap Save for later to keep it here." |
| 39 | Tap the Sources tab | pass | Sources opened. |
| 40 | Verify the header still says "6 feeds in 3 folders" and "Field Guide" is not listed | pass | "6 feeds in 3 folders"; no Field Guide. Each remaining feed showed "Couldn't refresh" under its name, as the fixture was offline. |
| 41 | Switch the fixture server back to "normal" | pass | Server answered `{"scenario":"normal"}`. |

## Findings
- No action failed.
- Not covered by a step: after saving, the reader shows the whole article (six paragraphs, a heading and a picture) but the line above the title still says "1 min read", the figure for the one-sentence summary. It may well still be right at this length; noted only because the figure did not change.
- Step 24: the chip is two pieces of text, "Culture" and "1", read here as "Culture 1".
- Tester's note: between actions 21 and 22 a mistyped tool command failed to tap Today and two swipes went to the Sources screen instead. The list did not move and nothing changed; the run continued from the same state.

## Logcat
`adb -s emulator-5556 logcat -d -b crash`: empty. `logcat -d | grep -E "FATAL EXCEPTION|ANR in"`: no lines.

## Screenshots
- `11-saved-full-copy.png`: after Save for later (actions 5 to 8), "Full article saved on this device", the orange picture and the paragraph that follows.
- `11-offline-after-unsubscribe.png`: the saved article reopened after unsubscribing and restarting, fixture offline, no "Next article" (actions 32 and 33).
- `11-reader-closed-after-remove.png`: the Saved screen the reader fell back to after "Remove from saved" (action 38).
