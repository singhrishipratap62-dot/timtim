# Decisions

Newest last. To change one, add a new entry that names the old one.

| Id | Decision | Why |
|---|---|---|
| D-001 | Name "Timtim", mascot a firefly | Owner's choice. "Ullu" (owl) means fool and is an adult streaming app |
| D-002 | v1 blocks whole apps; Reels and Shorts alone is version 2, committed | Owner's choice. It needs the Accessibility permission, which Google reviews harder. v1 must not depend on that review |
| D-003 | No server, no login, no analytics SDK | Near-zero running cost, and app use stays private |
| D-004 | One foreground service that reads usage events, with an overlay | The only way to block without Accessibility. "Special use" is the only service type that fits |
| D-005 | Pay-to-break is a one-time Play purchase chosen before the session | No money is held, so no escrow, refunds or server. A refundable deposit is in PRD section 10 |
| D-006 | Every lock has a free exit after 10 minutes | Fair to the user, and safer under Play and Indian dark-pattern rules |
| D-007 | Pay-to-break is open to all adults, not only Pro. Switch: `Plan.PLEDGE_PRO_ONLY` | The owner was open to either; more people can try it |
| D-008 | Free plan limits 2 apps | The first brief said both 2 and "unlimited"; 2 leaves a reason to buy Pro |
| D-009 | Outfits come from streaks, or all at once with Pro | The brief said both; this keeps both |
| D-010 | Strict mode does not try to stop uninstalling | Google Play forbids it |
| D-011 | SharedPreferences and plain SQLite, not DataStore and Room | A few settings and one table. Fewer libraries, faster build, no code generation |
| D-012 | RemoteViews widget, no navigation library | Smaller app, fewer moving parts |
| D-013 | AdMob's established SDK (25.x), not the Next-Gen SDK | Widely used and documented. Moving is task T-19 |
| D-014 | Ads on Home only, plus rewarded ads the user asks for | Play forbids disruptive ads, and ads on a block screen would feel like a trap |
| D-015 | Repo is public | Owner's choice |
| D-016 | CI saves screenshots to branches | Any later agent can look at the app without a phone |
| D-017 | The mascot speaks in the masculine | "Jugnu" is masculine in Hindi; mixed forms read as mistakes |
| D-018 | On the break screen every way out looks the same, and "Stay focused" is the bright button | Paying or watching an ad should never be the pushed choice |
| D-019 | No exact-alarm permission | Play keeps it for alarm and calendar apps; the end of a session can wait a few minutes |
| D-020 | A middle tone behind the clock on the block screen | Android colours those icons for the app underneath, so they can come out dark or light |
| D-021 | A help note for "Controlled by restricted setting", shown only after a visit to Android's settings that left the access off, and only on Android 13 or newer when the app didn't come from the Play Store | It stopped the owner on the first real phone. Android doesn't tell an app that its switch was greyed out, so this is the closest we can detect |
| D-022 | Blocking only Reels and Shorts is free for everyone | It is the thing people come for, and the accessibility access is a big ask. Pro stays about more apps and more schedules |
| D-023 | The feed cover ends above the app's tab bar and does not take the Back button | Someone who came for a message can go straight to it. A cover over everything would be whole-app blocking again |
| D-024 | When a rule stops matching, leave the feed open and say so once | Covering the wrong thing in someone's messages is worse than missing a Reel |
| D-025 | The accessibility service gets events only from the apps switched on, and looks only at windows those apps announced | The least it can do and still work, and easy to explain to Google and to people |
| D-026 | Closing floating videos is asked for separately, with its own notice | It uses the accessibility access for something the first notice did not mention |
| D-027 | A session's end uses an exact alarm inside the running guard, with ordinary alarms behind it. Still no exact-alarm permission | Refines D-019: on time in normal use, and nothing extra to explain to Google. In deep sleep it can still be a few minutes late |
| D-028 | Font: Baloo 2 | Round and friendly like the firefly, made in India, covers Latin and Devanagari, open licence |
| D-029 | Hindi only in test builds until a native reader has checked it | Clumsy wording around permissions and money costs trust |
| D-030 | How the firefly talks is separate from the app's language | Plenty of people use a phone in English and joke in Hinglish |
| D-031 | The weekly recap is a card on Home on Sundays, not a notification | It is a kind look back, not one more thing that buzzes |
