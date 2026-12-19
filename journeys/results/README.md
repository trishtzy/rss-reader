# Journey results, 19 December 2026

All fifteen journeys passed: 580 of 580 actions. Agents carried them out step by step on Android 16 (API 36) emulators at 1080x2400, each against its own local fixture server. The app was the debug build of commit `8e1d6d9`, which is 0.1.2 plus folder renaming. The agents were given the journeys and the tools to drive the emulator, and not the app's source.

| Journey | Actions | Report |
| --- | --- | --- |
| Today feed | 38 passed | [Report](01-today-feed.md) |
| Saved articles | 26 passed | [Report](02-saved-articles.md) |
| Read an article | 36 passed | [Report](03-read-article.md) |
| Add a feed | 45 passed on the second run | [Report](04-add-feed.md) |
| Manage sources | 49 passed | [Report](05-manage-sources.md) |
| Import from an OPML file | 17 passed | [Report](06-import-opml.md) |
| Search | 51 passed | [Report](07-search.md) |
| Settings | 58 passed | [Report](08-settings.md) |
| Link-only article | 15 passed | [Report](09-link-only-article.md) |
| A site without HTTPS | 44 passed | [Report](10-site-without-https.md) |
| Saved articles keep their own copy | 41 passed on the second run | [Report](11-saved-copies.md) |
| Publishing to archive.org is opt-in | 36 passed | [Report](12-publishing-settings.md) |
| Folders: remembered and renamed | 43 passed | [Report](13-folders.md) |
| Refreshing: new posts, failures and no connection | 44 passed | [Report](14-refresh.md) |
| A large library | 37 passed | [Report](15-large-library.md) |

## Second runs

- **Add a feed:** on the first run the emulator's keyboard only floated, so the step that checks the Subscribe button stays above the keyboard could not be carried out. The journey was run again in full on an emulator with a docked keyboard.
- **Saved articles keep their own copy:** the first run failed one step, because the journey was wrong. Removing a saved article whose feed has been unsubscribed closes the reader, since the article is no longer kept, and the journey pressed Back after that. The step was corrected and the journey run again in full.

## Journeys reworded after their run

The runs showed steps that were loose or left out a scroll. These journeys were reworded afterwards and not run again, so their reports follow the earlier wording: Settings (scrolling to the Version row), A site without HTTPS (the message after importing, and the title of the last screen), Publishing to archive.org (scrolling to the key fields), Refreshing (one added step for the message "1 feed couldn't be refreshed", which the run saw, and scrolling to the top) and A large library (the count seen while refreshing, and where Bulk 100 is in the list).

## What the agents noticed that no step covers

None of these was changed.

- After importing a file whose only feed then fails, "1 feed added" is replaced within about two seconds by "Couldn't refresh. Check your connection.", which names the wrong cause when the site refused a secure connection.
- In Add a feed, with the keyboard open and two feeds found, the folder chips are half hidden behind the bar that holds the Subscribe button.
- In Add a feed, the letter tile of a found feed is a different colour once that feed is subscribed.
- A feed's row shows its address's host, such as "127.0.0.1", until its first refresh gives it a site.
- A message at the bottom of the screen briefly covers what is under it, such as the Subscribe button.
- On one screenshot, just after switching to Today during a refresh, part of the pull-to-refresh indicator showed at the top of the list for a moment.

## Not covered

Real sites, TalkBack, physical phones, tablets and large system font sizes are not part of these journeys. Publishing to archive.org stops at Settings: no article is saved with keys filled in, because that would send a request to the real service. The list holding its place while articles arrive above it, and reading further back than the first 200 articles in any list but Today, are left to the instrumented tests.
