# Timtim: product requirements

Version 1.0 of this document, 31 December 2026. "Timtim" is a working name; see section 16.

How to read it: every requirement has an id (for example **R-BLOCK-3**). `docs/BACKLOG.md` tracks work, `STATE.json` says what is done, and `docs/DECISIONS.md` says why each choice was made. Where the code and this document disagree, fix one of them in the same commit.

---

## 1. Summary

Timtim is an Android app that helps people in India stop losing hours to reels and feeds. A small firefly lives on the phone. Its glow falls as time goes into the apps you chose, and rises when you focus. When your daily limit is spent, or while you are in a focus session, Timtim covers those apps with a block screen and offers an honest way back.

- **Price:** free with ads, or Pro at ₹49 a month, ₹299 a year or ₹599 once.
- **Cost to run:** close to zero. No server, no login, nothing leaves the phone except what ads and purchases need.
- **Difference from the original idea's inspiration:** its own character, words, art, layout and pricing. Nothing is copied from another app.

## 2. The problem

1. Short video feeds have no natural end. People open one for a minute and lose forty.
2. Android's own Digital Wellbeing shows numbers and has a timer that is dismissed in seconds. It gives no reason to come back and no feeling of progress.
3. Strong blockers exist, but many are priced for the US, need an account, or ask for the Accessibility permission, which can read the whole screen.
4. For exam students the cost is high and visible: a missed study block today and a worse rank later.

### Why not just use Digital Wellbeing?

| | Digital Wellbeing | Timtim |
|---|---|---|
| Daily limit | Per app, easy to switch off | One shared budget across chosen apps |
| At the limit | Greyed icon, a small dialog | Full screen, with a pause before you get back in |
| Focus sessions | Focus mode, no timer or reward | 25, 50 or custom minutes that restore the glow |
| Reason to return | Charts | A character, streaks, outfits, a card to share |
| Commitment | None | Strict mode, focus lock, an optional price on quitting |

If a user only wants numbers, Digital Wellbeing is enough. Timtim is for people who already know the number and still can't stop.

## 3. Who it is for

**Aarav, 19, JEE or NEET repeater (main user).** Studies at home or in a hostel. A mid-range phone with aggressive battery saving. Spends little on apps, pays by UPI. Wants long study blocks and hates being preached at.

**Meera, 24, UPSC aspirant.** Needs the phone for current affairs and Telegram groups, so blanket blocking fails. Wants fixed study windows, morning and night.

**Kabir, 27, first job in a metro.** Loses evenings to reels. Will pay ₹299 a year if it works in the first week.

**Not for:** parents controlling a child's phone, companies managing staff phones. Timtim only works for the person holding it.

## 4. Goals and measures

| Goal | Measure | Target for the first 90 days |
|---|---|---|
| It works | Installs that finish setup with both permissions | 55% |
| It helps | Median daily use of chosen apps, week 2 against day 1 | 25% lower |
| People stay | Day 7 retention | 20% |
| It pays | Installs that become Pro within 30 days | 1.5% |
| It is stable | Crash-free sessions (Play Console) | 99.5% |

These are starting targets, not forecasts. There is no analytics SDK in v1, so they are read from Play Console, AdMob and RevenueCat. "It helps" can only be seen on the user's own phone in v1.

**Non-goals for v1:** iPhone, tablets, web, accounts or sync, parental control, friends and leaderboards, blocking websites, AI features.

## 5. Principles

1. **Kind, never cruel.** Lines can tease the habit, never the person. No line shames someone for not paying. India's 2023 dark-pattern guidelines name "confirm shaming": using a prompt that creates "fear, shame, ridicule or guilt" to push a consumer.
2. **There is always a free way out.** Every block, including a paid focus lock, has a free exit. Emergency apps are never blocked.
3. **Say it before asking.** Before each permission, say what it reads, why, and that it stays on the phone.
4. **One place for each rule.** Limits, prices and scores live in `:core`, with tests.
5. **Works on a cheap phone.** 480×854 screens, 2 GB RAM, Android 8 and up.

## 6. Version 1 at a glance

| Area | Free | Pro |
|---|---|---|
| Apps to limit | 2 | Unlimited |
| Focus windows | 1 | Unlimited |
| Daily limit, focus sessions, streaks, widget, share card | Yes | Yes |
| Short break | Watch an ad, or the free slow unlock | 15 seconds of breathing, no ad |
| Strict mode | No | Yes |
| Outfits | Earned by streak | All at once |
| Ads | One banner on Home, optional rewarded ad | None |
| Focus lock with a price on quitting | Yes, adults only | Yes, adults only |

## 7. Requirements

### 7.1 Onboarding

- **R-ONB-1** Order: welcome, goal, age, daily limit, disclosure, access, choose apps.
- **R-ONB-2** Goals: prepare for an exam, focus at work, scroll less. The goal only changes wording.
- **R-ONB-3** Ask "Are you 18 or older?" with neutral wording and no default. Do not ask for a birth date.
- **R-ONB-4** Daily limit from 15 minutes to 3 hours, in 15 minute steps, 60 by default.
- **R-ONB-5** The disclosure is its own screen, before any permission. It says that Timtim reads which apps are used and for how long, sees the list of installed apps, and draws over the apps the user chose, and that this stays on the phone. It needs a tap on "I agree". Leaving without agreeing must leave the app usable but not tracking.
- **R-ONB-6** The access screen lists three rows with live state: usage access, display over other apps, notifications (optional). Each opens the right settings page and turns to "On" when the user returns.
- **R-ONB-7** Permissions can be skipped and finished later. Home then shows a plain "Tracking is off" card with one button.
- **R-ONB-8** No paywall during onboarding.
- **R-ONB-9** On Android 13 or newer, when the app didn't come from the Play Store and the person returns from Android's access page with the access still off, show how to allow restricted settings, with a button to the app's info page. Same note on Home and Me.

### 7.2 Choosing apps

- **R-APPS-1** Show launchable apps with icon, name and search. Popular feed and short video apps come first if installed.
- **R-APPS-2** Free users pick up to 2. A third pick opens the Pro screen and never drops an earlier pick.
- **R-APPS-3** Never offer, and never block: the phone and emergency dialer, the default SMS app, Settings, the launcher, the Play Store, UPI payment apps, Timtim itself. Someone must always be able to call, pay and change their mind. WhatsApp can be chosen even though it takes payments, because it is also a feed.
- **R-APPS-4** If Pro ends, the first two apps stay protected. The rest are kept in the list and switched off.

### 7.3 Tracking

- **R-TRACK-1** Time comes from Android's usage events (`UsageStatsManager`). Only chosen apps count.
- **R-TRACK-2** A day runs from local midnight to midnight, including days with a clock change.
- **R-TRACK-3** Two apps on split screen count once, not twice. Time with the screen off does not count.
- **R-TRACK-4** The total is recalculated from the events each time, never added up in memory, so a restart cannot corrupt it.
- **R-TRACK-5** Changing the phone's clock must not end a session or a break early. Timers use the time since boot, with the wall clock only across a restart.

### 7.4 The glow score

- **R-GLOW-1** 0 to 100. No use: 100. Limit exactly used: 40. Twice the limit: 0. Straight lines between those points.
- **R-GLOW-2** Each finished focus session adds 10, up to 30 a day.
- **R-GLOW-3** Five moods: bright 80–100, steady 60–79, flicker 40–59, dim 20–39, ember 0–19. Each has its own pose, light and lines.
- **R-GLOW-4** The mascot never dies. The next morning starts bright again.

### 7.5 Blocking

- **R-BLOCK-1** A chosen app is covered when, in this order: a focus lock runs, a focus session runs, a focus window is active, or the daily limit is spent.
- **R-BLOCK-2** The cover appears within 2 seconds of the app opening, measured on a real mid-range phone.
- **R-BLOCK-3** It shows the mascot, one line, the reason, "Back to focus" (goes to the home screen) and a quieter "I need a short break".
- **R-BLOCK-4** It leaves by itself when the user leaves the blocked app or the rule ends.
- **R-BLOCK-5** Lines are Hinglish in Roman script, matched to the reason, the goal, the hour and the glow, and recent ones are not repeated. The mascot always speaks of itself in the masculine. The person chooses Hinglish or English lines while setting up and can change it under Me.
- **R-BLOCK-6** The guard restarts after a reboot or an app update. The Me tab says whether the guard is running and links to the battery setting.
- **R-BLOCK-7** v1 blocks whole apps. It does not look inside them.

### 7.6 Breaks

- **R-BREAK-1** The free slow unlock is always there: breathe for 60 seconds, type a shown sentence, get 5 minutes.
- **R-BREAK-2** Up to 3 quick breaks a day of 10 minutes: free users watch a rewarded ad they choose, Pro users breathe for 15 seconds.
- **R-BREAK-3** If no ad is available, the ad option is hidden and the slow unlock stays.
- **R-BREAK-4** When a break ends the cover returns.

### 7.7 Focus sessions

- **R-FOCUS-1** 25, 50 or a custom 10 to 180 minutes. The countdown shows in the app and in the notification.
- **R-FOCUS-2** Finishing gives +10 glow and a small celebration. Ending early gives nothing and takes nothing.
- **R-FOCUS-3** A session survives the app being killed and the phone restarting.

### 7.8 Focus windows

- **R-WIN-1** A window has a name, days, a start and an end. It may cross midnight ("Raat ki padhai", 21:00 to 00:30).
- **R-WIN-2** For a window that crosses midnight, the day chosen is the day it starts.
- **R-WIN-3** One window for free, any number on Pro.

### 7.9 Focus lock: a price on quitting

- **R-PLEDGE-1** Before starting a session, an adult may choose a price for quitting: ₹10, ₹29, ₹49 or ₹99. No money moves at that point.
- **R-PLEDGE-2** Finishing costs nothing, and the app says so before the start.
- **R-PLEDGE-3** Ways out of a lock: finish; buy the chosen pass (opens the apps for 15 minutes, the lock goes on); or ask for the free exit, which ends the lock after a 10 minute wait.
- **R-PLEDGE-4** The free exit is on the same screen, in readable text, and is never hidden behind the payment.
- **R-PLEDGE-5** The pass is a one-time Google Play purchase. If the app dies after the payment, the pass is given the next time the break screen opens. A paid pass is never lost.
- **R-PLEDGE-6** Never offered to under-18s. Open to free and Pro adults. `Plan.PLEDGE_PRO_ONLY` is the one switch that makes it a Pro feature.
- **R-PLEDGE-7** Ordinary limits and sessions never ask for money to open an app.

### 7.10 Strict mode (Pro)

- **R-STRICT-1** While a block is running, changes that weaken it are refused: removing an app, raising the limit, editing the active window, turning strict off.
- **R-STRICT-2** Making things stricter is always allowed.
- **R-STRICT-3** It cannot stop anyone uninstalling Timtim or changing Android settings, and the app says so. Google Play does not allow an app to prevent its own removal.

### 7.11 Streaks and outfits

- **R-STREAK-1** A day counts if use stayed within the limit plus 5 minutes of grace.
- **R-STREAK-2** One day without tracking neither adds nor breaks the streak. Two in a row end it.
- **R-STREAK-3** Outfits: scarf at 3 days, topper at 7, astronaut at 21, by best streak ever. A broken streak never takes one away. Pro has them all.

### 7.12 Widget

- **R-WIDGET-1** Shows the mascot, its glow and today's time against the limit. A tap opens the app.
- **R-WIDGET-2** Updates while the guard runs, without a separate wake-up.

### 7.13 Share card

- **R-SHARE-1** A 1080×1350 picture with the mascot, the glow and the streak, shared through Android's share sheet.
- **R-SHARE-2** App names and exact minutes are off unless the user turns them on.

### 7.14 Settings

- **R-SET-1** Permissions and guard status, outfit, strict mode, restore purchases, manage subscription, privacy policy, contact, delete all my data.

### 7.15 Weekly recap

- **R-WEEK-1** On Sundays Home shows a card with the past seven days: average time a day, the difference to the week before, days inside the limit and finished sessions.
- **R-WEEK-2** It appears only with enough tracked days to say something true. A worse week gets a plain number and a fresh start, never blame.

### 7.16 Words and letters

- **R-WORD-1** Every visible text lives in `strings.xml`. The app follows the phone's language, or Android's per-app language.
- **R-WORD-2** A language is released only after a native reader has checked it.
- **R-WORD-3** One own font for all screens, with Latin and Devanagari letters and an open licence.

### 7.17 Quality

- **R-Q-1** The guard uses no more than 3% of the battery in a day of normal use on the test phone.
- **R-Q-2** Every tap target is at least 48 dp. Text stays readable at 130% font size and on a 480×854 screen.
- **R-Q-3** The mascot has a spoken description. Colour is never the only signal.
- **R-Q-4** The app works with no internet. Only ads and purchases need it.

## 8. Known limits, told honestly

| Limit | What we do |
|---|---|
| The cover appears about a second late | Say "within a couple of seconds", never "instantly" |
| A video in picture-in-picture can keep playing | From 0.3.0 it closes if the person turned on "Close floating videos too" (R-V2-5) |
| A user can switch off a permission or uninstall | The app says so. The next two untracked days end the streak |
| Some phone makers kill background apps | Battery steps in the app, and `docs/PHONE_TEST.md` |
| Reels in a browser, or inside an app without a rule, cannot be blocked alone | Block that app as a whole |

## 9. Version 2: block only Reels and Shorts (committed)

This is the next version after v1 is stable, not a maybe.

**What:** block Instagram Reels, YouTube Shorts, Facebook Reels and Snapchat Spotlight while leaving messages, search and long videos open.

**How:** Android gives this information only through the Accessibility permission. A small service checks which screen of those apps is open, and shows the same cover.

**What it must include**

- **R-V2-1** Off by default, with its own disclosure and consent before the Android setting opens.
- **R-V2-2** The service looks only at the listed apps, keeps nothing it reads and never presses anything except "back", and the close action of a floating video if R-V2-5 is on.
- **R-V2-3** Screen rules live in one versioned file per app, because those apps change often. When a rule stops matching, fall back to not blocking, and tell the user.
- **R-V2-4** Whole-app blocking keeps working without this permission.
- **R-V2-5** Closing the floating video of a blocked app is a separate choice with its own notice, off by default. During a break, or when nothing is blocked, floating videos are left alone.

**Google Play:** the Accessibility declaration needs a prominent disclosure, consent, a written reason and a video, and Google can refuse it. That is why v1 ships without it: a refusal then can't stop the launch.

## 10. Later versions

| Idea | Why it waits |
|---|---|
| Refundable deposit: put money in, get it back if you finish | Holding user money in India raises payment-regulation questions, needs a server, refunds and support, and Google Play Billing has no "hold". Needs a lawyer first |
| Hindi interface | Written, in test builds only. Waits for a native reader (`LANGUAGES.md`) |
| Tamil, Telugu, Bengali, Marathi interface | After Hindi has been released |
| Study groups and friends | Needs accounts and a server |
| iPhone | Different rules (Screen Time API) and a separate build |
| Website blocking | Needs Accessibility or a VPN |

## 11. Money

| Product | Play id | Price |
|---|---|---|
| Pro monthly | `monthly_49` | ₹49 |
| Pro yearly | `annual_299` | ₹299 |
| Pro lifetime | `lifetime_599` | ₹599 |
| Pass | `pass_10`, `pass_29`, `pass_49`, `pass_99` | ₹10, ₹29, ₹49, ₹99 |

- **R-MONEY-1** The Pro screen shows the exact price and period from Google Play, says that it renews, and says how to cancel. No countdowns, no fake discounts, no pre-ticked choice hidden from view.
- **R-MONEY-2** Ads: one banner on Home, and rewarded ads the user asks for. Never on the block screen, never full-screen by surprise, never outside the app.
- **R-MONEY-3** Pro removes every ad at once.

**What reaches you:** Google's fee is 15% on the first $1 million a year under the standard terms. Newer fees (10% plus 5% for Google's billing) are rolling out by country, and we have not confirmed India. Indian prices include GST, and a developer in India may owe it. Ask a chartered accountant before launch.

| | ₹299 yearly plan |
|---|---|
| Paid by the user | ₹299.00 |
| GST at 18%, included | ₹45.61 |
| Google's 15% of the rest | ₹38.01 |
| Left before income tax | about ₹215 |

No revenue forecast is given. Ad earnings per user in India vary too much to promise; read the real figure from AdMob after 1,000 users.

## 12. Privacy, children and the law

- **R-PRIV-1** App use, app list, limits and streaks never leave the phone. There is no server.
- **R-PRIV-2** Backup of this data to the cloud is off.
- **R-PRIV-3** "Delete all my data" clears everything at once.
- **R-PRIV-4** AdMob and RevenueCat send device and purchase data to their own servers. The privacy policy and Play's data safety form say so.
- **R-PRIV-5** Under-18s: no focus lock, and ad requests are tagged for non-personal ads. `Ads.ADS_FOR_UNDER_18` turns ads off for them entirely.

**Needs a lawyer before May 2027.** India's data protection rules bring in, from about mid-May 2027, parental consent that can be verified and a ban on tracking or targeted ads for under-18s. Many exam students are 16 or 17. The safest answer is to turn ads off for under-18s by then, or to set the app's audience to 18 and over. This is not legal advice.

## 13. Google Play rules that shape the app

| Rule | What we do |
|---|---|
| Foreground service of type "special use" must be declared, with a reason and a video | Text and video script in `docs/PLAY_STORE.md` |
| The list of installed apps is sensitive data | Disclosure and consent come first (R-ONB-5). We ask only for launchable apps, not `QUERY_ALL_PACKAGES` |
| Digital goods must use Google Play Billing | Pro and passes go through RevenueCat on Play Billing. No UPI link or Razorpay |
| Ads only inside the app | No ads on the block screen |
| A new personal account needs a closed test with 12 testers for 14 days in a row | Plan in `docs/OWNER_GUIDE.md` |
| New apps must target Android 16 | `targetSdk = 36` |

## 14. How it is built

Kotlin and Jetpack Compose, one app module and one pure Kotlin module.

- `:core`: every rule in section 7, no Android code, fully tested on a plain computer.
- `:app`: screens, the guard service, the cover, the widget, ads and billing.

Details, the main classes and the data flow are in `docs/ARCHITECTURE.md`.

## 15. Launch plan

1. **Owner setup:** Play, AdMob and RevenueCat accounts (`docs/OWNER_GUIDE.md`).
2. **Own phone:** a week on the moto edge 70 with `docs/PHONE_TEST.md`.
3. **Closed test:** 12 or more people, 14 days in a row. An organization account can skip this rule, but the test is still worth doing.
4. **Production at 20%,** watch crashes and reviews for three days, then 100%.
5. **Version 2** starts once crash-free sessions hold above 99.5% for two weeks.

**First users:** short reels about building the app, study Telegram and Reddit groups where the rules allow it, and the share card.

## 16. Name

"Timtim" is short, easy in Hindi and English, and sounds like *timtimana*, to twinkle. The first idea, an owl called "Ullu", was dropped because the word means fool and is also the name of an adult streaming app.

**Still to do before launch:** search the name on the Play Store and in the trademark registry (public search on ipindia.gov.in). To rename, edit `branding.properties`. The `applicationId` can never change after the first upload.

## 17. Risks

| Risk | Chance | Effect | Plan |
|---|---|---|---|
| Phone makers kill the guard | High | Blocks stop | Battery steps, guard status in Me, phone test |
| Play refuses the special-use service | Medium | Launch late | Clear video, reason text, appeal text ready |
| Focus lock seen as a dark pattern | Medium | Bad reviews or refusal | Free exit always shown, adults only, one switch to remove it |
| Low ad income | High | Less money | Pro is the main income, costs are near zero |
| Reels rules break when Instagram changes | High (v2) | v2 stops blocking | One rule file per app, safe fallback, quick updates |

## 18. Open questions for the owner

1. Personal or organization Play account?
2. Support email address and a link for the privacy policy.
3. Audience: 13 and over, or 18 and over? It decides section 12.
