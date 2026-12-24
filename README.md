<div align="center">

<img src="docs/icon.svg" width="96" alt="">

# Złotówka OS

**Android budget app in Polish złoty: shows how much you can spend today after setting money aside for your goals.**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![CI](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/pi0trdotsys/Zlotowka-OS)](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
[![License](https://img.shields.io/github/license/pi0trdotsys/Zlotowka-OS)](LICENSE)

[**Download**](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest) · [Changelog (in Polish)](CHANGELOG.md) · [Report a problem](https://github.com/pi0trdotsys/Zlotowka-OS/issues)

</div>

Złotówka OS tracks income and expenses and is made for everyday life in Poland: Żabka, a city transport ticket, payday on the 10th. You enter what you earn and what you want to put aside, and the app splits the rest into days. Every expense is an entry in the ledger, and every saved złoty raises your Saving Pulse. The app is in English and Polish.

The repository holds the native Android app in [`android/`](android) and, in [`src/`](src), the web mockup it was built from.

## Screenshots

| ![Dashboard: money left until the end of the month, how much that is a day, the Saving Pulse, and income and expenses of the last 7 days](docs/screenshots/en/02-dashboard.png) | ![New expense: a switch between expense and income, amount, date, category, note, and card or cash](docs/screenshots/en/03-add-expense.png) | ![Budget: the plan for the month, what is left in each category and a suggestion where to save](docs/screenshots/en/05-budget.png) | ![Goals: the main goal, rewards and what to cut to get there sooner](docs/screenshots/en/06-goals.png) |
|:---:|:---:|:---:|:---:|
| Dashboard | New expense | Budget | Goals |

<details>
<summary>More screens</summary>

| ![Start screen: Grosik, the coin mascot, the name of the app, a sentence about the history of the złoty and the NullPointer Studio logo](docs/screenshots/en/01-splash.png) | ![Categories with monthly limits](docs/screenshots/en/04-categories.png) | ![Goal details: forecast and history of deposits](docs/screenshots/en/07-goal-detail.png) | ![Comparison of this week with the previous one](docs/screenshots/en/08-comparisons.png) | ![Settings: notifications and updates](docs/screenshots/en/09-settings.png) |
|:---:|:---:|:---:|:---:|:---:|
| Start | Categories | Goal details | Comparisons | Settings |

</details>

*Taken on a phone with Android 17. The budget is invented.*

## Features

- **Daily limit.** Enter your estimated monthly income; the app takes off what goes to your goals and divides the rest by the days left in the month.
- **Expenses and income.** Amount, category, date, and card or cash. Entries can be backdated, edited, deleted and filtered.
- **Categories with limits.** Each has its own emoji, colour and monthly limit, and a bar shows how much of it is used or exceeded. Income has separate categories.
- **Savings goals.** A deadline, a monthly amount, quick top-ups, rewards at 25, 50, 75 and 100%, and a forecast from the deposits you really make.
- **Suggestions what to cut.** For example "Entertainment −60 zł a month, 2 weeks sooner". One tap lowers the limit of that category and adds the difference to the goal.
- **Saving Pulse, 0–100.** One score for keeping limits, saving and days without impulse spending, with badges for a streak. Grosik, the coin mascot, changes its mood with it.
- **Comparisons.** Week to week, month to month, category by category, and your most expensive day of the week.
- **Notifications with their own sound.** A daily summary, a weekly report, a tip in the morning, unlocked rewards, and a reminder in the evening if you have not entered anything.
- **Home-screen widget in four sizes.** What is left for today, the Pulse, a 7-day chart, and an expense of 10, 20 or 50 zł added without opening the app.
- **English and Polish.** The app follows the language of the phone, or the one you choose in the settings.
- **Updates from inside the app.** With the full list of changes, including those of skipped versions.

## Getting started

### Install

1. On a phone with Android 8 or newer, download the APK from the [latest release](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest) and open it. The first time, Android asks you to allow installing it. From a computer: `adb install zlotowka-os-<version>-debug.apk`.
2. The app starts empty, with default categories. On the **Budget** screen tap **Set income** and enter your estimated monthly income.
3. On the **Goals** screen add what you are saving for and how much a month. The dashboard now shows how much is left for today.

The files in the releases are debug builds, meant for installing outside the Play Store.

### Update

When you open the app, at most every 6 hours, it looks for a new version and shows what has changed since the one you have. About once a day it also checks in the background, even if you never open it, and sends one notification per version, with the list of changes and an **Update** button. A switch in the **Updates** section turns the notifications off. Tap **Update** and, if Android asks, confirm; your data stays. You can also check by hand in the settings.

Versions older than 1.4.0 cannot do this yet. Install the newest APK over them once; the entries stay.

### Build from source

You need JDK 21 and the Android SDK (platform 36).

```bash
git clone https://github.com/pi0trdotsys/Zlotowka-OS.git
cd Zlotowka-OS/android
./gradlew assembleDebug
```

The APK is written to `android/app/build/outputs/apk/debug/`. You can also open the `android/` folder in Android Studio.

## How it counts

- **Limit for today.** Estimated income, minus the monthly amounts for goals, minus what you have already spent this month, divided by the days that are left.
- **Saving Pulse.** 40% is keeping the limits of categories, 30% is the part of your income you have not spent, and 30% is the streak of days without an expense in a category marked as impulsive (full marks after 30 days).
- **Badges** come after 3, 7, 14 and 30 such days: Pierwszy Grosz, Oszczędny, Twarda Waluta and Żelazny Budżet.
- **Forecast of a goal** uses your average deposits from the last two months, not the amount you planned.
- **Amounts** are kept in grosze as whole numbers, so nothing is lost in rounding.

## Design

The budget is treated like a control panel: dark background, one strong colour for each meaning and figures of equal width.

| Colour | Value | Used for |
|---|---|---|
| Graphite night | `#14161A` | Background |
| Neon lime | `#C8F751` | Accent, income, everything within the limit |
| Cyan | `#6FE3E1` | Savings |
| Coral | `#F2704E` | Exceeded limits and expenses |

Text is set in Space Grotesk and amounts in JetBrains Mono. The start screen shows Grosik with a fact about the złoty and is signed by NullPointer Studio.

## Privacy

- No account, no ads and no analytics.
- Entries, goals and the budget stay in a database on the phone. Android's own backup may include them.
- The app uses the internet only for updates: when you open it and about once a day in the background, it asks GitHub about new versions, and it downloads one when you agree. It sends nothing from your budget; like every website, GitHub sees your IP address.

## Tech stack

- **App:** Kotlin, Jetpack Compose with Material 3, Navigation Compose, Coroutines and Flow.
- **Data:** Room for entries and goals, DataStore for settings.
- **Background and home screen:** WorkManager for notifications and the widget, Glance for the widget itself.
- **Web mockup:** TypeScript, React, TanStack Start and Router, Tailwind CSS.

## Development

The same checks run in CI:

```bash
cd android && ./gradlew testDebugUnitTest assembleDebug   # app
bun install && bun run lint && bun run build              # mockup, in the main folder
```

`bun run dev` starts the mockup in a browser. It also has a page with the specification the app was built from (`/dokumentacja`); the mockup is in Polish.

| Path | What is inside |
|---|---|
| `android/app/src/main/java/pl/nullpointerstudio/zlotowka/data/` | Room entities and queries, repository, settings |
| `…/domain/` | Calculations without Android: amounts, Pulse, goals, comparisons |
| `…/ui/` | Theme, components, navigation, screens, start screen, mascot |
| `…/notifications/` | Channels and scheduled notifications, restored after a restart |
| `…/widget/` | Home-screen widget and the quick expense |
| `…/update/` | Updates from inside the app |
| `src/` | Web mockup: six screens, widget and design tokens |

## Project status

Active. Known limits:

- Amounts are only in złoty.
- There is no export or import of data.
- The **Notification sound** switch in the settings does not change anything yet. Turn the sound off in the notification settings of Android.
- A quick expense from the widget is saved as food paid by card; you can change it in the app.

## License

[MIT](LICENSE). The fonts Space Grotesk and JetBrains Mono are under the SIL Open Font License 1.1.
