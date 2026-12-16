# Journey 09: Link-only article

- Date: 2026-12-16
- Device: emulator-5558 (sdk_gphone64_arm64, 1080x2400, 420dpi), API 36
- App: `dev.trishtzy.rssreader`, debug APK built from `main` at 4617430
- Fixture: `test-support/fixture-server.mjs` on host port 3224 (device `127.0.0.1:3210` via `adb reverse`), scenario `normal`
- Setup: `.agent/seed.sh emulator-5558 3224 .agent/app-debug.apk` (data cleared, seven feeds subscribed and refreshed). Today showed "9 unread" with every row carrying an unread dot before step 1.

## Result

**PASS**: 15 of 15 actions passed, 0 failed, 0 not executed.

| # | Action | Result | Observed |
|---|--------|--------|----------|
| 1 | Scroll down to "Slow software, fast trains" from "Signal Weekly" | pass | Row "Signal Weekly · 5h" / "Slow software, fast trains" in the middle of the screen (title at y 1296–1364). |
| 2 | Verify row shows no excerpt under its title | pass | Nothing between the title (ends y 1364) and the next row's header "The Margin · Yesterday" (y 1460); every other row has an excerpt. |
| 3 | Verify "Comments" does not appear anywhere in the list | pass | Read all nine rows over four scroll positions, down to "You're all caught up": no node containing "Comments". Scrolled back to the row afterwards. |
| 4 | Tap "Slow software, fast trains" | pass | Reader opened. |
| 5 | Verify "Signal Weekly" above the title | pass | "Signal Weekly · 1 min read" at y 283, title "Slow software, fast trains" at y 374, then "16 Dec 2026". |
| 6 | Verify text "This feed only includes a link to the article." | pass | Exact text shown under the divider. |
| 7 | Verify dark "Open in browser" button under that text | pass | Black pill button with white "Open in browser" and an external-link icon, directly under the text (`09-link-only-reader.png`). |
| 8 | Verify "Comments" text link under the button | pass | Orange "Comments" with an external-link icon, no button background, under the button (y 900–956). |
| 9 | Verify "Comments" appears only once | pass | One "Comments" node on screen. |
| 10 | Tap "Comments" | pass | Chrome came to the front. It first showed its own first-run screen ("Make Chrome your own"); I chose "Use without an account" (emulator state, not the app). |
| 11 | Verify browser opens with address "signalweekly.example/item?id=4242" | pass | Chrome address bar: "signalweekly.example/item?id=4242". Page body "This site can't be reached … DNS_PROBE_FINISHED_NXDOMAIN", as expected for a `.example` host (`09-link-only-comments-browser.png`). |
| 12 | Press system Back | pass | KEYCODE_BACK sent; app's MainActivity resumed. |
| 13 | Verify reader shows "Slow software, fast trains" again | pass | Same reader screen: "Signal Weekly", "Slow software, fast trains", the link-only text, "Open in browser", "Comments". |
| 14 | Tap "Open in browser" | pass | Chrome came to the front. |
| 15 | Verify browser opens with address "signalweekly.example/slow-software" | pass | Chrome address bar: "signalweekly.example/slow-software" (same unreachable-host page). |

## Logcat

No entries for the app in `logcat -b crash`, and no `FATAL EXCEPTION` or `ANR in` lines for the run (log cleared before step 1). App process still alive at the end.

## Screenshots

- `09-link-only-reader.png`: steps 5–9, the link-only reader.
- `09-link-only-comments-browser.png`: step 11, Chrome after tapping "Comments".
