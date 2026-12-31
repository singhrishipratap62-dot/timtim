# Play Store listing and forms (drafts to paste)

The owner checks and submits each form. Statements in them are the owner's to confirm.

## Listing
**App name (30 max):** Timtim: Screen Time & Focus
**Short description (80 max):** Limit reels and feeds with a firefly that glows when you focus.
**Category:** Productivity. **Contains ads:** yes. **In-app purchases:** ₹10 to ₹599.

**Full description**

> Bas ek reel? We know how that goes.
>
> Timtim is a small firefly that lives on your phone. When you scroll, its light goes down. When you focus, it glows.
>
> Choose the apps that eat your time and set one daily limit. When the limit is over, Timtim covers those apps and sends you back with a smile.
>
> WHAT YOU GET
> • One daily limit across the apps you choose, from 15 minutes to 3 hours
> • Focus sessions of 25, 50 or your own minutes
> • Focus windows for fixed study or work hours
> • Block only Reels and Shorts, and keep messages, search and long videos
> • Streaks, and outfits you earn by keeping them
> • A home screen widget and a picture to share
> • Focus lock: put a price on quitting, pay nothing if you finish (18+)
>
> FAIR BY DESIGN
> • There is always a free way to take a break
> • Calls, messages, Settings and UPI apps are never blocked
> • Your app use stays on your phone. No login, no account
>
> TIMTIM PRO
> Unlimited apps and windows, strict mode, every outfit, no ads. Monthly, yearly or once for life. Plans renew until you cancel in Google Play.
>
> PERMISSIONS
> Usage access counts your time. Display over other apps shows the block screen. Accessibility access is optional and off by default. If you choose to block only Reels and Shorts, Timtim uses it to notice when they are on screen in the apps you pick and to cover them. If you ask, it also closes the floating video of a blocked app. Nothing it sees is saved or sent.

**Pictures:** the icon and banner are in `docs/store/`. The five phone pictures there, `shot-1` to `shot-5`, are real screens from the virtual phone. To remake them after a design change: `tools/store-shots.sh <folder with the ci-shots-36 pictures> docs/store`.

## Foreground service form (special use)
**What it does:** The user picks apps and a daily limit or focus time. The service checks which app is in front about once a second and shows the user's own block screen over a chosen app when the limit or focus time applies.
**Why no other type fits:** It is not media, location, camera, calls, a data transfer, health or a short task. It has to run as long as the user keeps limits on.
**What happens if it is stopped or delayed:** Blocked apps open normally, so the feature the user installed the app for does not work.
**How the user controls it:** A notification shows while it runs. Removing the chosen apps stops it.

**Video, under 60 seconds:** 1. Choose an app and set 15 minutes. 2. Show the notification. 3. Start a focus session. 4. Open the chosen app; the block screen appears. 5. Tap "Back to focus". 6. End the session and show that the app opens again.

## Accessibility declaration
Timtim is **not** an accessibility tool, and the app doesn't claim to be one. Answer "No" to that question.

**Which features need it:** Blocking only the short-video part of an app (Instagram Reels, YouTube Shorts, Snapchat Spotlight, Facebook Reels), and, as a separate choice, closing the small floating video of an app that the user has blocked.
**Why no other way works:** Usage access only says which app is open, not which part of it. Without this, the user would have to block the whole app, including messages and search.
**What the service does:** It gets events only from the short-video apps the user switched on. It checks whether the view that plays short videos fills the screen, and the app then covers that area with the user's own block screen. When the user taps "Back to Instagram", it presses Back once. If the user also agreed to close floating videos, then while a block runs it reads which app a floating window belongs to and closes it if the user limited that app.
**Data collected or shared through it:** None. Nothing on screen is stored, logged or sent.
**Consent:** Both uses are off by default. Each has its own notice inside the app that says what is accessed and what is done with it, with "No thanks" and "I agree". Android's settings open only after "I agree".

**Video (short, no login, captions on, screen recording of the release build):**
1. Open Timtim. Tap Limits, then "Block only Reels and Shorts".
2. Show the whole notice. Scroll slowly from "What it needs" to "Your choice", so every line can be read.
3. Tap "No thanks". Show that nothing changed and the daily limit still works.
4. Open the same page again, so that reviewers see how to come back. Tap "I agree".
5. Switch on YouTube Shorts. Tap "Open accessibility settings", find Timtim, turn it on and tap Allow.
6. Open YouTube. Home and search stay open. Tap Shorts: the cover appears above the tab bar. Tap "Back to YouTube".
7. Back in Timtim, tap "Close floating videos too". Show its notice, tap "I agree", then show a floating video of a limited app closing when a focus session starts.
8. Tap "Turn this off completely".

**If Google refuses it:** the rest of the app doesn't need this access. Remove the service from the manifest and the row on the Limits tab, and submit again.

## Data safety form

| Question | Answer |
|---|---|
| Collects or shares data? | Yes (through AdMob and RevenueCat) |
| Encrypted in transit | Yes |
| Deletion | In the app: Me > Delete all my data |
| Device or other IDs | Collected and shared, for advertising (AdMob) |
| App interactions, diagnostics, approximate location | Collected, for advertising (AdMob). Check Google's current AdMob disclosure page when filling this in |
| Purchase history | Collected, for app functionality (RevenueCat) |
| Installed apps, app usage | Not collected: used only on the phone |

## Other forms
- **Ads:** yes. **Advertising ID:** yes, for advertising.
- **Target audience:** owner decides, 13+ or 18+ (PRD section 12). 18+ is simpler.
- **Content rating:** no violence, no user content, digital purchases yes.
- **Financial features:** none. The focus lock is a one-time digital purchase; no money is held or returned.
- **App access:** no login. Tell reviewers: "Open the app, allow usage access and display over other apps, choose any app, start a 10 minute focus session and open that app."

## If Google refuses the special-use service
Reply with the text above, the video, and this line: "The service only runs after the user chooses apps and turns limits on, a notification is shown while it runs, and it stops when the user removes the apps." If it is refused again, take task T-20 (Accessibility as the main method) before resubmitting.
