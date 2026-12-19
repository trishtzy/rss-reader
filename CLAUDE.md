# RSS Reader for Android

Kotlin and Jetpack Compose. No backend: the app fetches feeds itself and keeps everything in SQLite.

## Commands

Run everything inside the flake shell: `nix develop . --impure --command <cmd>`, or use direnv.

- `./gradlew assembleDebug` builds the app.
- `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=dev.trishtzy.rssreader.ScaleTest -Pandroid.testInstrumentationRunnerArguments.scaleFeeds=1000` measures a library of that many feeds, with the fixture server running. The numbers go to logcat under `Scale`. Rerun it after changing `Store`, refresh or search.
- `ANDROID_SERIAL=emulator-5554 FIXTURE_PORT=3210 test-support/check.sh` runs the whole suite: fixture server, JVM tests, lint and instrumented tests. When several emulators run at once, give each its own fixture port.

## Layout

- `data/` has no Compose or UI code. Everything except `Store` and `Repository` runs in JVM tests.
- `Repository.library` holds the feeds and counts, never the articles: a large library has far too many. Lists read a page at a time with `rememberListing`, and read again whenever the library's `revision` changes.
- `AppViewModel` holds navigation and actions shared by screens. State used by one screen lives with that screen.
- `ui/Theme.kt` (`Palette`, `sans`, `serif`), `ui/Icons.kt` and `ui/Components.kt` carry the design. Use them rather than raw colours, fonts or Material defaults.
- One file per screen in `ui/`.
- `test-support/fixture-server.mjs` serves the design's sample feeds. Scenarios: `normal`, `offline`, `updated`, `broken`.

## Rules

- 1 CSS px in the design is 1 dp, or 1 sp for text.
- No dead controls: every button does something, or is left out.
- Touch targets are at least 44dp. Icon-only buttons have a content description.
- The app uses HTTPS. `http://` addresses are upgraded, and a feed is fetched without encryption only after the person confirms it for that feed; its stored `http://` address records that. Nothing else may fetch `http://`: `Http.get` trusts its caller, so pass it only upgraded or confirmed addresses.
- Nothing may read every article on the main thread or hold them all in memory. Search is the one place that reads them all, a page at a time.
- A refresh shows what it brings as it goes, the feeds on screen first. Article rows are keyed so the list holds its place, except at the very top.
- Saving an article copies it onto the device. Nothing is sent to archive.org unless publishing is switched on in Settings with both account keys, because that makes the article's address public.
- Instrumented tests extend `ReaderTest`. Find elements by visible text or content description first, and by test tag when those are ambiguous.
- `journeys/*.xml` are agent-evaluated UI tests. A passing instrumented test does not mean a journey passed. Never record a step that was not executed.
- Commits are small, unsigned (`--no-gpg-sign`), and squash merged to `main`.
