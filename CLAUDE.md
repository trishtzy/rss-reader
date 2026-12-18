# RSS Reader for Android

Kotlin and Jetpack Compose. No backend: the app fetches feeds itself and keeps everything in SQLite.

## Commands

Run everything inside the flake shell: `nix develop . --impure --command <cmd>`, or use direnv.

- `./gradlew assembleDebug` builds the app.
- `ANDROID_SERIAL=emulator-5554 FIXTURE_PORT=3210 test-support/check.sh` runs the whole suite: fixture server, JVM tests, lint and instrumented tests. When several emulators run at once, give each its own fixture port.

## Layout

- `data/` has no Compose or UI code. `Repository.library` is the single source of truth. Everything except `Store` and `Repository` runs in JVM tests.
- `AppViewModel` holds navigation and actions shared by screens. State used by one screen lives with that screen.
- `ui/Theme.kt` (`Palette`, `sans`, `serif`), `ui/Icons.kt` and `ui/Components.kt` carry the design. Use them rather than raw colours, fonts or Material defaults.
- One file per screen in `ui/`.
- `test-support/fixture-server.mjs` serves the design's sample feeds. Scenarios: `normal`, `offline`, `updated`, `broken`.

## Rules

- 1 CSS px in the design is 1 dp, or 1 sp for text.
- No dead controls: every button does something, or is left out.
- Touch targets are at least 44dp. Icon-only buttons have a content description.
- The app uses HTTPS. `http://` addresses are upgraded, and a feed is fetched without encryption only after the person confirms it for that feed; its stored `http://` address records that. Nothing else may fetch `http://`: `Http.get` trusts its caller, so pass it only upgraded or confirmed addresses.
- Saving an article copies it onto the device. Nothing is sent to archive.org unless publishing is switched on in Settings with both account keys, because that makes the article's address public.
- Instrumented tests extend `ReaderTest`. Find elements by visible text or content description first, and by test tag when those are ambiguous.
- `journeys/*.xml` are agent-evaluated UI tests. A passing instrumented test does not mean a journey passed. Never record a step that was not executed.
- Commits are small, unsigned (`--no-gpg-sign`), and squash merged to `main`.
