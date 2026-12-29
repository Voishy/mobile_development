# Voishy for Android

Voishy helps people who are shy to speak English. You read one sentence aloud and see which words to practise. It was first built at Bangkit 2023 (team CH2-PS580) and is now refactored step by step.

**Work in progress.** This is still the app of 2023 with current build tools: it asks for one fixed speech, not one sentence. Its [article server is gone](docs/legacy.md), so it shows no articles, and it does not judge how a word is said yet. The goal is two builds of the same code. Both exist already, but they are still equal:

| Build | Where the score will be made |
|---|---|
| `offline` | On the phone, by the [beta model](https://github.com/Voishy/machine_learning/releases/tag/model-v0.2.0-beta) inside the APK, without internet permission |
| `online` | On the [Voishy server](https://github.com/Voishy/cloud_computing), which is not online: you run it yourself |

See the [design](docs/specs/app.md), the [plan](docs/superpowers/plans/2026-12-29-android-app.md) and [the 2023 version](docs/legacy.md).

## Build it

You need JDK 21, the Android SDK and, for `dev.ps1`, `adb` and [scrcpy](https://github.com/Genymobile/scrcpy). Android Studio is not needed.

```powershell
./dev.ps1 offline   # build, install on the connected phone, start, and show the phone
./gradlew ktlint testOfflineDebugUnitTest testOnlineDebugUnitTest
```

Films come from TMDB and need your own key: put `tmdb.key=` in `local.properties`. Without it the app shows no films.

The font is [Rubik](docs/licences/Rubik-OFL.txt), under the SIL Open Font License.

Most code in this repo is written with Claude (an AI coding agent) and reviewed by Nabiel Setiawan.
