# Journey results, 16 December 2026

All nine journeys passed: 335 of 335 actions. Agents carried them out step by step on Android 16 (API 36) emulators at 1080x2400, against the local fixture server in its `normal` scenario. The app was the debug build of commit `4617430`.

| Journey | Actions | Report |
| --- | --- | --- |
| Today feed | 38 passed | [Report](01-today-feed.md) |
| Saved articles | 26 passed | [Report](02-saved-articles.md) |
| Read an article | 36 passed | [Report](03-read-article.md) |
| Add a feed | 45 passed | [Report](04-add-feed.md) |
| Manage sources | 49 passed on the second run | [Report](05-manage-sources.md) |
| Import from an OPML file | 17 passed | [Report](06-import-opml.md) |
| Search | 51 passed | [Report](07-search.md) |
| Settings | 58 passed | [Report](08-settings.md) |
| Link-only article | 15 passed | [Report](09-link-only-article.md) |

The first run of Manage sources was abandoned at step 19 because of a mistake by the tester, then started again from the beginning.

## Changed after these runs

The agents noticed three problems that no step covers. They were fixed afterwards, so the reports and screenshots still show the old behaviour:

- A link-only article said "1 min read". It no longer shows a reading time.
- A second export to the same folder was named `feeds.opml (1)`. It is now `feeds (1).opml`.
- Refresh all gave no sign that it had finished. It now says "All feeds refreshed".

The journeys were not run again after these fixes. The whole automated suite was (66 JVM and 76 instrumented tests, and lint, all passing), and each fix was checked by hand.

## Not covered

Real sites, TalkBack, physical phones, tablets and large system font sizes are not part of these journeys. Messages at the bottom of the screen briefly cover what is under them, such as the Subscribe button.
