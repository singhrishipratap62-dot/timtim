# Test on a real phone (moto edge 70)

A virtual phone cannot show how a real one treats an app in the background. Give this a week. Tick each line, and note the time and what you saw if it fails.

## Set up
- [ ] Install the test app from the newest green build under Actions (artifact **test-app**).
- [ ] Turn on usage access, display over other apps and notifications when the app asks.
      If Android says "restricted setting": open the app's info page, tap the three dots, tap **Allow restricted settings**, and try again. From 0.1.1 the app shows these steps itself when you come back with the access still off.
- [ ] **Battery:** Settings > Battery > Manage background apps > Background use > find Timtim > **Always allow**.
- [ ] If your phone does not have that page: long-press the Timtim icon > App info > App battery usage > **Unrestricted**.

Where the steps come from: the first is Motorola's own Android 16 help page for another model (razr fold); the second is dontkillmyapp.com's Motorola page. I could not open a page for the edge 70 itself, so the names may differ a little. If they do, please send a screenshot.

## Day 1: does it work?
- [ ] Choose two apps, set 15 minutes, use one of them for 15 minutes. The cover appears.
- [ ] Time the cover: from opening a blocked app to the cover. Under 2 seconds is a pass.
- [ ] "Back to focus" goes to the home screen, and the cover does not stay behind.
- [ ] The slow unlock opens the app for 5 minutes, then the cover returns.
- [ ] Watch a test ad for a 10 minute break.
- [ ] Start a 25 minute session, lock the phone and wait. A notification says it finished within about a minute of the end, and the glow went up.
- [ ] Focus lock: choose ₹10, open a blocked app, buy the pass (simulated). It opens for 15 minutes.
- [ ] Focus lock: ask for the free exit. It ends after 10 minutes.
- [ ] A phone call comes in during a block. You can answer it.
- [ ] A UPI payment works during a block.

## Version 0.2.0: only Reels and Shorts
Limits tab > **Block only Reels and Shorts**. Read the notice, agree, switch on the apps, then turn Timtim on in Android's accessibility settings. If that switch is greyed out, the page shows the same "restricted settings" steps as before.
- [ ] Instagram: tap the Reels tab. It is covered within about a second, and the tab bar still works.
- [ ] Instagram: messages, search, stories and posting stay open.
- [ ] Instagram: open a Reel from the home feed and one from search. Both are covered.
- [ ] YouTube: tap Shorts. Covered. Search and long videos stay open, also in full screen.
- [ ] "Back to Instagram" and the phone's own Back both leave the feed.
- [ ] The sound stops when the cover comes up.
- [ ] "I need a short break" opens Reels for the time you chose, then the cover returns.
- [ ] After a day: did it ever cover something it should not?

If Reels stays open, please note the Instagram version (App info, bottom).

## Version 0.3.0
- [ ] **Floating videos:** Limits tab > **Block only Reels and Shorts** > **Close floating videos too**. Add YouTube to your limited apps, let a video float in a small window, then start a focus session. The small window closes. (Floating YouTube videos can need YouTube Premium. Any limited app that floats a video will do.)
- [ ] With that switch off, a floating video stays.
- [ ] **How Timtim talks:** Me > **How Timtim talks** > English. The lines on Home and on the block screen are in English.
- [ ] **Hindi:** Me > **App language** > Hindi. If your phone is already in Hindi, the app starts in Hindi. Note any sentence that sounds wrong: nobody has checked it yet.
- [ ] **Your week:** open Home on a Sunday after a few days of use. A card compares this week with the one before.
- [ ] The new letters are easy to read, and nothing is cut off.

## Awkward cases
- [ ] Two apps on split screen.
- [ ] Restart the phone during a session. The session is still running, and the block still works.
- [ ] Swipe Timtim away from recent apps. The block still works 10 minutes later.
- [ ] Change the clock forward an hour during a session. The session does not end.
- [ ] Largest text size: nothing is cut off.
- [ ] The widget updates, and opens the app.

## Days 2 to 7
- [ ] Each morning: is the guard still running? (Me tab, bottom.)
- [ ] After a night without charging: does a block still work before you open Timtim?
- [ ] Battery use of Timtim over a day, from Settings > Battery. Under 3% is a pass.
- [ ] Compare today's total with Digital Wellbeing for the same apps. Within 5% is a pass.
- [ ] The streak went up by one overnight on a good day.
- [ ] Turn on Battery Saver. Does the block still work?
