# Architecture

```
:core  pure Kotlin, package app.glow.core        every rule, no Android, unit tested
:app   Android, package app.glow                 screens, services, storage, ads, billing
```

The package stays `app.glow` whatever the app is called. The visible name, mascot name and `applicationId` come from `branding.properties`.

## One loop drives everything

```
GuardService (every ~1 s while the screen is on)
   -> Engine.check()
        Device   which app is open, usage events, permissions
        Store    settings, session, break pass (one StateFlow)
        :core    UsageCalculator, GlowEngine, BlockDecider, StreakEngine
   -> Snapshot (used time, score, streak, reason to block)
        -> BlockOverlay shows or hides the cover
        -> notification, widget
        -> Compose screens (they collect the same snapshot)
```

| File | Job |
|---|---|
| `App.kt` | Builds the object graph once; `context.graph` reaches it |
| `Engine.kt` | The only place that changes a session, a break or a pass |
| `data/Store.kt` | Settings in SharedPreferences, written with `commit()` so a kill can't lose them |
| `data/History.kt` | One row per finished day, plain SQLite |
| `device/Device.kt` | Usage events, app list, permission checks, apps that are never blocked |
| `service/GuardService.kt` | Foreground service of type special use, and restart after boot or update |
| `service/BlockOverlay.kt` | The cover: a Compose view in an overlay window |
| `ui/BreakActivity.kt` | Every way to get a break or leave a lock. An activity, because ads and Play Billing need one |
| `ui/MascotCanvas.kt` | Draws `core/MascotScene.kt` for the app, widget and share card |
| `money/Ads.kt`, `money/Billing.kt` | AdMob and RevenueCat behind small interfaces, with test versions |

## Things that are easy to break
- **Time.** Use `Clock` and `Stamp`, never `System.currentTimeMillis()` for a timer. The wall clock can be changed by the user.
- **Usage totals** are recalculated from events each time. Do not add them up.
- **The cover and the break screen.** The cover hides while `BreakActivity` is open. If you add a screen that must sit above a blocked app, go through `Engine`.
- **A paid pass** is marked as used only when it is granted (`PassLedger`). Do not grant it at app start.
- **AGP 9 has Kotlin built in.** Do not apply `org.jetbrains.kotlin.android`.
