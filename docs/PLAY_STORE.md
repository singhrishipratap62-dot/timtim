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
> Usage access counts your time. Display over other apps shows the block screen. Timtim does not use the Accessibility permission.

**Pictures:** the icon and banner are in `docs/store/`. The five phone pictures there, `shot-1` to `shot-5`, are real screens from the virtual phone. To remake them after a design change: `tools/store-shots.sh <folder with the ci-shots-36 pictures> docs/store`.

## Foreground service form (special use)
**What it does:** The user picks apps and a daily limit or focus time. The service checks which app is in front about once a second and shows the user's own block screen over a chosen app when the limit or focus time applies.
**Why no other type fits:** It is not media, location, camera, calls, a data transfer, health or a short task. It has to run as long as the user keeps limits on.
**What happens if it is stopped or delayed:** Blocked apps open normally, so the feature the user installed the app for does not work.
**How the user controls it:** A notification shows while it runs. Removing the chosen apps stops it.

**Video, under 60 seconds:** 1. Choose an app and set 15 minutes. 2. Show the notification. 3. Start a focus session. 4. Open the chosen app; the block screen appears. 5. Tap "Back to focus". 6. End the session and show that the app opens again.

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
