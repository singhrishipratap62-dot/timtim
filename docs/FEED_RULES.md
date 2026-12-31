# How the app spots Reels and Shorts

Rules live in `core/src/main/resources/feeds/<key>.properties`. `core/.../Feeds.kt` reads them, `app/.../service/FeedService.kt` uses them.

## What each rule has been tested against

| Feed | Real app | Stand-in app | Where the names come from |
|---|---|---|---|
| YouTube Shorts | **Yes:** YouTube 20.10.41 on a virtual Android 16 phone, 2026-12-31. Opening the Shorts tab was covered, the home page was not, and "Back to YouTube" went back to the home page | Yes, Android 16 and Android 8 | Seen by us in the real app |
| Instagram Reels | **No.** It needs an account | No, only the shared matching rules | The same names turn up in several unrelated public projects, looked up 2026-12-31 |
| Snapchat Spotlight | **No** | No, only the shared matching rules | Public projects; one says it checked the name on a phone in October 2026 |
| Facebook Reels | **No** | No, only the shared matching rules | Public projects, seen on version 585 in November 2026. English labels only |

The YouTube on the virtual Android 8 phone (14.19) is too old to have Shorts. Nothing has been checked on a real phone yet.

## How a rule works
- `ids`: names of the view that holds the feed. `labels`: exact screen-reader labels, for apps that hide their names.
- The view must be visible, contain the middle of the window, and fill `minWidth` and `minHeight` of it. That keeps a row of Shorts on a home page open.
- `tab.ids` and `tab.labels`: the feed's own tab. If that tab is selected for 10 seconds and the feed is not found, the rule counts as broken: nothing is covered and the person is told once per app version.
- The cover stops above the tab bar, so messages and search stay in reach. It leaves two pixels at the right edge free: Android calls a fully covered view invisible, and then the cover would blink.

## When an app changes
1. On a phone with developer options on, open the feed, then run `adb shell uiautomator dump /sdcard/x.xml && adb pull /sdcard/x.xml`. Never commit that file: it holds whatever was on screen.
2. Find the view that fills the screen above the tab bar. Pick a name that is not on the home page, in search or in messages.
3. Put it first in `ids`, keep the older names after it, and raise `version`.
4. Run the core tests, then check by hand: feed covered, home, search, messages, stories and long videos open.
5. Write the app version and date in the table above.

## Known limits
- A Reel or Short that a friend sends opens in the same viewer, so it is covered too. The app says so.
- Facebook works only in English.
- Web versions in a browser are not covered. Block the browser itself for that.
- TikTok-style apps that are nothing but a feed belong in whole-app blocking.
