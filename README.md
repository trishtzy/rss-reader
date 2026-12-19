# RSS Reader for Android

A quiet RSS and Atom reader. It fetches feeds directly from each site and keeps everything on the phone: there is no account and no server.

- **Today** lists every article, newest first, with folder filters and Mark all as read.
- **Saved** keeps articles for later.
- **Sources** groups your feeds into folders. Tap a folder's name to rename it. Add a feed from a site's address, such as `news.ycombinator.com`, and the app finds its feed. Feeds can also be imported and exported as OPML.
- **Search** covers every stored article's title, excerpt, author and feed name.
- The **reader** shows the article text the feed provides, in three text sizes.

It needs Android 8.0 or later, and is written in Kotlin with Jetpack Compose.

## Build

You need [Nix](https://nixos.org/download/) with flakes enabled, and an Android SDK with platform 36. The flake provides JDK 17 and Node 22. It looks for the SDK in `ANDROID_HOME`, then `~/Library/Android/sdk` on a Mac or `~/Android/Sdk` on Linux.

```sh
nix develop . --impure          # or: direnv allow
./gradlew installDebug          # with a phone or emulator connected
```

## Test

Use a dedicated emulator. The instrumented tests remove the app from it when they finish.

```sh
ANDROID_SERIAL=emulator-5554 FIXTURE_PORT=3210 test-support/check.sh
```

This runs the fixture server's test, the JVM tests, lint and the instrumented tests. `test-support/fixture-server.mjs` serves sample feeds, so the tests never touch real sites. If port 3210 is taken, or you run several emulators at once, choose another `FIXTURE_PORT`.

## Journeys

The files in `journeys/` describe complete tasks in plain language, in the format of [Android CLI Journeys](https://developer.android.com/tools/agents/android-cli/journeys). An agent carries out each step on an emulator and judges what it sees. They are separate from the Gradle tests, and one passing says nothing about the other. Recorded runs are in [`journeys/results/`](journeys/results/).

Each journey's description says what state the app must be in. To prepare:

```sh
node test-support/fixture-server.mjs &
adb reverse tcp:3210 tcp:3210
./gradlew installDebug
adb shell pm clear dev.trishtzy.rssreader
for file in feeds plain; do curl -s http://127.0.0.1:3210/$file.opml > /tmp/$file.opml && adb push /tmp/$file.opml /sdcard/Download/; done
curl -s 'http://127.0.0.1:3210/bulk.opml?feeds=120' > /tmp/bulk.opml && adb push /tmp/bulk.opml /sdcard/Download/
```

`plain.opml` lists a feed at `10.0.2.2`, the emulator's address for this computer, which the app does not treat as safe the way it does `127.0.0.1`. `bulk.opml` lists 120 feeds for the large-library journey.

Then open the app and import `feeds.opml`, unless the journey starts with no feeds, and wait for Today to say "9 unread": an import returns before its refresh has finished. A journey that switches the scenario needs a fixture server to itself. To switch the fixture scenario (`normal`, `offline`, `updated` or `broken`):

```sh
curl -X POST 'http://127.0.0.1:3210/__scenario?name=offline'
```

## Limits

- Feeds refresh when the app opens, when you pull down on a list, and from Refresh all in Sources. There is no background refresh and there are no notifications.
- A refresh always covers every feed. The feeds of the folder or feed on screen are fetched first, and new articles appear as feeds answer, not when the last one has. Twelve feeds are fetched at a time, three at most from one site.
- Search reads every stored article, so with a very large library an answer takes a second or two. It lists the best 300 matches.
- The app connects over HTTPS. For a site that has none, it asks before reading that one feed without encryption, and marks the feed as not secure.
- Each feed keeps at least its 200 newest articles, and older ones are removed. Saved articles are always kept, also after you unsubscribe from their feed.
- The app shows what the feed contains. If a feed only carries a summary or a link, the rest opens in your browser. Saving an article fetches its page and keeps the full text and pictures on the device, when the page has more than the feed. How well the text is found varies by site.
- Publishing saved articles to archive.org is off by default and needs your archive.org account keys. A copy is only made while the app stays open after saving.

## Licences

The fonts and libraries in the app are listed, with their licences, in Settings. The licence texts are in [`licenses/`](licenses/).
