# Instructions for any coding agent

You are continuing an Android app for an owner who is not a programmer. Work on your own from here, in small steps.

## Read in this order
1. `STATE.json`: what is done, in progress, blocked, and the exact next step.
2. `docs/HANDOFF.md`: how to build, known problems, where to resume.
3. `docs/BACKLOG.md`: tasks with acceptance criteria. Take the first open one.
4. `docs/PRD.md` for the requirement ids a task names, `docs/ARCHITECTURE.md` before touching code, `docs/DECISIONS.md` before changing a choice.

## The loop
1. Take one task. 2. Change code and its tests. 3. Run `./gradlew :core:test :app:assembleDebug :app:lintDebug` (or push and let Actions run it). 4. For anything visible, look at the screenshots on the `ci-shots-36` and `ci-shots-26` branches. 5. Update `STATE.json`, and the backlog and handoff if they changed. 6. Commit with a plain message and push.

## Rules
- Never call something working until a build or test showed it. Write "not checked on a phone" where that is true.
- Rules, limits, prices and scores live in `:core`, with a test for each. No Android imports there.
- Never skip, delete or loosen a test to get a green build.
- **This repo is public.** Never commit keys, signing files, `secrets.properties`, or anyone's personal details.
- Never copy art, text, screens or code from another app. The mascot is drawn in `MascotScene.kt`.
- Keep the free way out of every block (PRD 5 and R-PLEDGE-4). Never add shaming, fake urgency or hidden prices.
- The accessibility service may do only what its notices in the app say. Any new use needs its own notice and consent, and new texts in `PLAY_STORE.md` and `PRIVACY_POLICY.md`. Do not add `QUERY_ALL_PACKAGES` or the exact-alarm permission.
- Every visible text goes into both `strings.xml` files (`docs/LANGUAGES.md`), never into Kotlin.
- No server, login or analytics SDK without the owner's yes.
- UI text: short, warm, simple English. The firefly's own lines come in Hinglish and in English. The mascot says "raha hoon", never "rahi hoon".
- Ask the owner only about money, accounts, legal matters, publishing or a change of goal. Decide the rest and record it in `docs/DECISIONS.md`.
- Only the owner can accept terms, open accounts, enter keys, pay, or publish.
