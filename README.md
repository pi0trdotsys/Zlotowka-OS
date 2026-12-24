<div align="center">

# ZŁOTÓWKA OS (Zlotowka-OS)

**Future-minimalist PLN budget app - web mockup and native Android · Futurystyczno-minimalistyczny budżet w PLN - makieta web i natywna aplikacja na Androida**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![License](https://img.shields.io/github/license/pi0trdotsys/Zlotowka-OS?style=flat-square&labelColor=14161A)](LICENSE)
[![CI](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1-C8F751?style=flat-square&logo=kotlin&logoColor=14161A&labelColor=14161A)](android)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.12-6FE3E1?style=flat-square&logo=jetpackcompose&logoColor=14161A&labelColor=14161A)](android)
[![Room](https://img.shields.io/badge/Room-2.6-F2704E?style=flat-square&labelColor=14161A)](android)
[![Glance](https://img.shields.io/badge/Glance-widget-B48CF2?style=flat-square&labelColor=14161A)](android)
[![min SDK](https://img.shields.io/badge/minSdk-26-F0B34A?style=flat-square&labelColor=14161A)](android)

</div>

```
> system.boot()
  ██ background   graphite night      #14161A
  ██ accent       neon lime           #C8F751
  ██ savings      cyan                #6FE3E1
  ██ overspend    coral               #F2704E
  ▸ typography    Space Grotesk / JetBrains Mono (tabular)
  ▸ currency      PLN · grosze as Long, never Double
  ▸ signature     NullPointer Studio
```

**ZŁOTÓWKA OS** is an income and expense tracker designed for everyday life in Poland - BLIK, Żabka, a ZTM ticket, payday on the 10th. The budget is treated like a control panel: every expense is a ledger entry, every saved złoty is a point of the Saving Pulse.

The repository has two layers:

| Layer | Path | What it is |
|---|---|---|
| 🎨 Mockup | [`src/`](src) | Visual reference in TypeScript/React (Lovable) - design system, 6 screens, widget |
| 🤖 App | [`android/`](android) | A full native **Kotlin + Jetpack Compose** app, built 1:1 from the mockup |

## Screenshots

<table>
<tr>
<td align="center" width="33%"><img src="docs/screenshots/01-splash.png" width="220"/><br/><sub><b>Splash</b> · Grosik</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/02-dashboard.png" width="220"/><br/><sub><b>Dashboard</b> · Saving Pulse</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/03-add-expense.png" width="220"/><br/><sub><b>Add</b> · 3 taps</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/04-categories.png" width="220"/><br/><sub><b>Categories</b> · limits</sub></td>
<td align="center"><img src="docs/screenshots/05-budget.png" width="220"/><br/><sub><b>Budget</b> · monthly plan</sub></td>
<td align="center"><img src="docs/screenshots/06-goals.png" width="220"/><br/><sub><b>Goals</b> · micro-rewards</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/07-goal-detail.png" width="220"/><br/><sub><b>Goal details</b> · forecast</sub></td>
<td align="center"><img src="docs/screenshots/08-comparisons.png" width="220"/><br/><sub><b>Comparisons</b> · week/month</sub></td>
<td align="center"><img src="docs/screenshots/09-settings.png" width="220"/><br/><sub><b>Settings</b> · NullPointer Studio</sub></td>
</tr>
</table>

## Features

- 💸 **Adding expenses** in 3 taps - amount → category → payment method
- 📊 **Categories and a monthly budget** with limit bars and an overspend signal
- 🎯 **Savings goals** - 25/50/75/100% micro-rewards, date forecast from your real saving pace
- ✂️ **Cut suggestions** - "cut Entertainment by 60 zł → goal closer by 2 weeks"
- 🔥 **Saving Pulse (0–100)** + streaks of days without impulse spending + badges
- ⇄ **Extended comparisons** - week/week, month/month, "most expensive day of the week"
- 🔔 **Notifications** with a custom generated sound - daily summary, weekly report, badges
- 📱 **Home-screen widget** (Glance) - 4×2 day bar and 2×2 pulse with quick BLIK
- 🪙 **Grosik** - a coin mascot whose mood reacts to your saving
- ⬇️ **In-app updates** - the app tells you about a new version, lists every change and installs it
- 🌌 Splash screen with trivia about the złoty and the studio signature

## Tech stack

```
Kotlin 2.1 · Jetpack Compose (BOM 2024.12) · Material 3
Room 2.6 (grosze as Long)       ·  Navigation-Compose
Glance 1.1 (widget)             ·  WorkManager (notifications + widget refresh)
DataStore Preferences           ·  Coroutines / Flow
core-splashscreen               ·  Space Grotesk + JetBrains Mono (tabular figures)
```

**Architecture** (`android/app/src/main/java/pl/nullpointerstudio/zlotowka/`):

```
data/            Room entities, DAOs, repository, settings (DataStore)
domain/          pure logic: PLN, Saving Pulse, goals, comparisons
ui/              Compose — theme, components, navigation, screens, splash, mascot
notifications/   channels, workers (day/week/badges), reschedule after reboot
widget/          Glance AppWidget + quick BLIK
```

The mockup in `src/` uses React, TanStack Start / Router, Tailwind CSS and TypeScript.

## Getting started

Download a ready build (debug, for sideloading) from **[Releases](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest)**:

```bash
adb install zlotowka-os-<version>.apk
```

From 1.4.0 on, later versions install from inside the app (it offers them by itself; you can also check in Settings). This is the only thing the app uses the internet for.

Build locally:

```bash
cd android
./gradlew assembleDebug
# or open the android/ folder in Android Studio
```

## Project status

Active

## License

MIT - see [LICENSE](LICENSE)

---

<div align="center">
<sub><b>NULLPOINTER STUDIO</b></sub>
</div>
