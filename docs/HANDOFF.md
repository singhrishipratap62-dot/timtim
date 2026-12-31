# Handoff

Updated with every meaningful commit. `STATE.json` is the short version for machines.

## Build
- Needs JDK 21 and the Android SDK (platform 37). `./gradlew :core:test :app:assembleDebug :app:lintDebug`
- Without the Android SDK or network: `./tools/core-test-offline.sh` compiles and tests `:core` alone.
- Without any local setup: push to `main`. **Build** in Actions compiles, tests, runs lint, builds the release bundle, then runs the app on two virtual phones (Android 16 at 1080×2400, Android 8 at 480×854).
- Screenshots land on the branches `ci-shots-36` and `ci-shots-26`. `git fetch origin ci-shots-36 && git show FETCH_HEAD:12-blocked.png > x.png`
- A push that changes only docs does not start a build.

## Modes
- **Debug build:** Google's test ads and simulated purchases. Package name ends in `.debug`.
- **Release build without keys:** test ads, purchases off.
- **Release build with keys:** see `OWNER_GUIDE.md`. Workflow **Release**.

## Where things are
`docs/ARCHITECTURE.md`. Limits and prices: `core/.../Plan.kt`. Names: `branding.properties`. Block lines: `core/.../Lines.kt`. Reels and Shorts rules: `core/src/main/resources/feeds/`, explained in `FEED_RULES.md`. Look: `app/.../ui/Theme.kt`. Words and languages: `LANGUAGES.md`.

## Known problems
- Not tested on a real phone yet. Background killing, battery use and cover speed are unknown there (T-10).
- If the phone is in deep sleep, the "session complete" notification may still come a few minutes late. In CI it came within a second with the screen off.
- Instagram, Snapchat and Facebook rules have never met the real apps (V2-2b). YouTube has, on a virtual phone. See `FEED_RULES.md`.
- Closing floating videos has only met a stand-in app, never the real YouTube.
- The Hindi in test builds has not been checked by a native reader (T-22b).
- Billing with real products has never run; only the simulated version has (T-13).
- The Release workflow has never run, because the keys don't exist yet.

## Where to resume
The `next` field of `STATE.json`.
