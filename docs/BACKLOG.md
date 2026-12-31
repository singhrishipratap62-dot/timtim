# Backlog

Take the first open task whose needs are met. Move finished ones to the bottom with the commit that proves them. **Owner** means only the owner can do it.

## Before the first real users

| Id | Task | Done when | Needs |
|---|---|---|---|
| T-10 | Week-long test on the moto edge 70 | Every line of `PHONE_TEST.md` is ticked or has a note; each failure is a task here | Owner |
| T-11 | Fix what T-10 finds | Each failed line passes on the same phone | T-10 |
| T-13 | Real keys | Keys from `OWNER_GUIDE.md` are Actions secrets; a signed bundle from Actions uploads to Play's internal testing; a licence tester buys each product and a pass once | Owner accounts |
| T-15 | Privacy policy online | Brackets filled, checked by a lawyer, on a public page, link in `branding.properties` | Owner |
| T-16 | Name check | Play Store and trademark search noted in `DECISIONS.md`; rename if taken | Owner |
| T-17 | Under-18 decision | Audience chosen; if 18+, onboarding stops under-18s; if 13+, `Ads.ADS_FOR_UNDER_18` set as the lawyer says | Owner |
| T-18 | Closed test | 12 or more testers for 14 days in a row, feedback turned into tasks | T-13, Owner |

## Version 2: block only Reels and Shorts (committed)

| Id | Task | Done when |
|---|---|---|
| V2-2b | Check the Instagram, Snapchat and Facebook rules in the real apps | Each version written down in `FEED_RULES.md`. Needs a phone with accounts, so the owner's phone test |
| V2-6b | Record the declaration video and submit the form | The video follows the script in `PLAY_STORE.md`. Needs the owner's Play account |

## Later

| Id | Task | Done when |
|---|---|---|
| T-19 | Move to AdMob's Next-Gen SDK | Banner and rewarded test ads show; app size is not larger. Wait until real ads have run once (T-13), so that a fault has one possible cause |
| T-20 | Plan B if Play refuses the special-use service | Blocking runs from the Accessibility service alone. Only worth building if Google refuses |
| T-22b | Hindi checked by a native reader, then released | Steps in `LANGUAGES.md`. Until then it is only in test builds |
| T-25 | Refundable deposit | Not before a lawyer's written advice (PRD section 10) |

## Done

| Id | Task | Proof |
|---|---|---|
| T-14 | Store pictures: icon, banner and five phone pictures in `docs/store/` | Made from the screens of the build at `19d1de3` |
| T-27 | Help note when Android greys out the access switches | `RestrictedSettings.kt`, a rule test and the end-to-end test `g_helpWhenTheSwitchIsGreyedOut` |
| V2-1 | Accessibility service, off by default, with its own notice and consent | `FeedsPage.kt`, `FeedService.kt`, end-to-end test `h_onlyTheShortVideosAreCovered` |
| V2-2 | YouTube Shorts and Instagram Reels rules | Shorts covered in the real YouTube 20.10.41 (`i_realYouTubeIfItIsHere`). Reels only checked against its rule file, see V2-2b |
| V2-3 | Facebook Reels and Snapchat Spotlight rules | Rule files and core tests only, see V2-2b |
| V2-4 | Versioned rule files and a safe fallback | `FeedsTest`, and the "renamed" part of test h: nothing covered, one notice |
| V2-5 | Close the picture-in-picture gap | `FeedService.closeBlockedFloating`, asked for separately; end-to-end test `j_floatingVideosOfBlockedAppsClose` with a stand-in app. |
| V2-6 | Play declaration | Texts, data answer and video script in `PLAY_STORE.md`; privacy policy updated. Recording and submitting is V2-6b |
| T-21 | English-only lines | `Talk` in `Lines.kt`, asked while setting up and under Me; core tests cover both |
| T-22 | Interface text in `strings.xml`, and a first Hindi | `Texts.kt`, both `strings.xml` files, test `l_hindi`. Not reviewed, see T-22b |
| T-23 | Own font | Baloo 2 (SIL Open Font License, `docs/licences/`), about 200 KB in the app |
| T-24 | Weekly recap | `Recap.kt` with core tests; test `k_weeklyRecapAndHowItTalks` |
| T-26 | On-time session end | `SessionAlarm`; test f: announced under a second after the end with the screen off. Not measured in a phone's deep sleep |
