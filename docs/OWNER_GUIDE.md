# Your guide, in plain words

You do not need to read code. This is everything only you can do, in the order that saves time.

## Try the app
1. On GitHub, sign in and open this repo, then **Actions**.
2. Open the newest run with a green tick. Under **Artifacts**, download **test-app**.
3. Unzip it, send the `.apk` to your phone and open it. Android will ask you to allow installs from that app.
4. Follow `PHONE_TEST.md`.

Test ads say "Test Ad", and purchases in this version are pretend. No money moves.

## 1. Google Play account
Sign up at play.google.com/console. There is a one-time fee (US$25 at the time of writing; check the page).

| | Personal | Organization |
|---|---|---|
| Needs | Your ID | A registered business and a D-U-N-S number (free, can take weeks) |
| Before launch | 12 testers for 14 days in a row | No such test required |
| Shown on Play | Your legal name. An address too if the app earns money | The business name and address |

**My suggestion:** if you have a registered company you are happy to launch under, use organization. If not, start personal now, because the 14 days can run while other things get ready.

Then, in Play Console:
1. Create the app with the package name `com.timtim.focus`. **This can never change later.**
2. Set up a payments profile and bank account.
3. Create subscriptions `monthly_49` (₹49 a month) and `annual_299` (₹299 a year).
4. Create one-time products `lifetime_599`, `pass_10`, `pass_29`, `pass_49`, `pass_99`.
5. Paste the forms from `PLAY_STORE.md`. Read each statement before you submit it, because it is your word.

## 2. AdMob (ads)
1. Sign up at admob.google.com and add an Android app.
2. Create two ad units: **Banner** and **Rewarded**.
3. Keep the app id and the two unit ids.
4. Never tap your own live ads. Google closes accounts for that.

## 3. RevenueCat (keeps track of purchases)
1. Sign up at revenuecat.com. It is free up to a monthly sales limit; check their pricing page.
2. Add a project and a Play Store app, and connect it to Play with their steps.
3. Add the products above. Make one entitlement called `pro` with the two subscriptions and lifetime in it. Leave the passes out of it.
4. Mark lifetime as **non-consumable** and the four passes as **consumable**, so a pass can be bought again.
5. Keep the **public** Android key. It starts with `goog_`.

## 4. The signing key
This key proves updates come from you. An agent can give you the one command that makes it. Run it on your own computer, and keep the file and its password in two safe places. Never put it in this repo or in a chat.

## 5. Paste the keys into GitHub
Repo > **Settings > Secrets and variables > Actions > New repository secret**. Use these exact names:

`ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_REWARDED_ID`, `REVENUECAT_KEY`, `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`

The repo is public, but secrets are not: nobody can read them there, not even you.

Then **Actions > Release > Run workflow** makes the signed file for Play, called **play-bundle**. It has not been run yet, because the keys don't exist.

## 6. Before launch
- [ ] Pick a support email and a privacy policy page.
- [ ] Ask a lawyer about users under 18 (PRD section 12).
- [ ] Ask a chartered accountant about GST and Google's fee.
- [ ] Search the name on the Play Store and in India's trademark registry.
- [ ] Find 12 or more testers if you use a personal account.

## If your AI's limit runs out
Open any coding agent on this repo and paste this:

> Read AGENTS.md and STATE.json in this repo, then continue from the next step. Work on your own, keep the files up to date, and only ask me about money, accounts, legal matters or publishing.

It needs access to this GitHub repo. It does not need this chat.
