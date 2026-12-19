# Journey 06: Import from an OPML file

- Date: 2026-12-19
- Device: emulator-5556 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from 8e1d6d9
- Fixture: host port 3222, scenario `normal`
- Setup: `seed.sh emulator-5556 3222 empty`, then `logcat -c`. feeds.opml, plain.opml and bulk.opml were in Downloads.

## Result

**PASS**: 17 of 17 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Tap the Sources tab | pass | Sources opened with "No feeds yet" |
| 2 | Tap the "Add a feed" button | pass | Tapped the large button under "Follow your first site"; the "Add a feed" screen opened |
| 3 | Tap "Import from an OPML file" | pass | System file picker opened |
| 4 | Open "Downloads" from "Show roots" if not already showing | pass | The picker was already in Downloads (bulk.opml, feeds.opml, plain.opml), so nothing to do |
| 5 | Tap "feeds.opml" | pass | Picker closed |
| 6 | Message "7 feeds added" appears | pass | Shown at the bottom of Sources |
| 7 | "Add a feed" screen has closed and Sources is showing | pass | Sources, with its tab selected |
| 8 | Header says "7 feeds in 3 folders" | pass | "7 feeds in 3 folders" |
| 9 | Folders "TECH", "DESIGN" and "CULTURE" are listed | pass | All three, with 3, 2 and 2 feeds |
| 10 | "All articles" row shows 9 | pass | 9 |
| 11 | Tap the "Add a feed" button in the header | pass | Add a feed opened |
| 12 | Tap "Import from an OPML file" | pass | Picker opened in Downloads |
| 13 | Tap "feeds.opml" in the picker | pass | Picker closed |
| 14 | Message "All 7 feeds are already in your sources" appears | pass | Shown at the bottom of the Add a feed screen |
| 15 | "Add a feed" screen is still open | pass | Still open, field empty, Tech selected |
| 16 | Tap "Close" | pass | Back on Sources |
| 17 | Sources still says "7 feeds in 3 folders" | pass | Unchanged, All articles 9 |

## Findings

- Step 14 (not a failure): the message sits exactly over the "Subscribe to Tech" button while it shows, so the button is hidden for a few seconds (`06-already-imported.png`). The button is disabled at that moment anyway.

## Logcat

`logcat -d -b crash` was empty. No "FATAL EXCEPTION" or "ANR in" lines.

## Screenshots

- `06-imported.png`: steps 6 to 10, Sources with "7 feeds added".
- `06-already-imported.png`: steps 14 and 15, the message on the Add a feed screen.
