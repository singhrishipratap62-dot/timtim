# Texts and languages

## Where words live
| What | Where |
|---|---|
| Everything on a screen, a button, a notification or the widget | `app/src/main/res/values/strings.xml` |
| The same in Hindi, **not yet checked by a native reader** | `app/src/debug/res/values-hi/strings.xml` |
| What the firefly says | `core/.../Lines.kt`, once in Hinglish and once in English |
| The store page and policy | `docs/PLAY_STORE.md`, `docs/PRIVACY_POLICY.md` |

In Kotlin, use `tr(R.string.key, …)` and `trn(R.plurals.key, n)` from `Texts.kt`. Never type visible words into a Kotlin file. A new text goes into **both** `strings.xml` files.

## Two separate choices
- **App language** follows the phone, or Android's own per-app setting (Android 13 and newer). It changes every text on a screen.
- **How the firefly talks** (Hinglish or English) is chosen while setting up and under Me. It changes only the firefly's own lines. A Hindi screen can keep a Hinglish firefly.

## Why Hindi is only in test builds
The Hindi was written by the coding agent. Nobody who grew up with Hindi has read it, and this app talks about habits, money and permissions, where a clumsy sentence costs trust. So the file sits in `app/src/debug`, and the release build has English only. On a phone set to Hindi the test build shows Hindi by itself.

## To release Hindi
1. A native reader goes through `values-hi/strings.xml` next to the English file. Look hardest at the permission notices, the focus lock and the Pro page: they must promise exactly what the English does. The firefly speaks in the masculine.
2. Move the file to `app/src/main/res/values-hi/`.
3. Set `more_languages` to `true` in `app/src/main/res/values/languages.xml`, and add `<locale android:name="hi" />` to `app/src/main/res/xml/locales_config.xml`. Then delete the debug copies of those two files.
4. Translate the store page and the privacy policy too, then note who checked it and when in `docs/DECISIONS.md`.
5. Run the phone tests and look at the pictures `90-hi-*` to `96-hi-*`.

## To add another language
Copy the English file to `app/src/debug/res/values-<code>/`, translate, add the code to the debug `locales_config.xml`, then follow the same steps. The font, Baloo 2, covers Latin and Devanagari. Tamil, Telugu, Bengali and others need their own font or the phone's.
