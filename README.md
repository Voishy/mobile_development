# Voishy for Android

Voishy helps people who are shy to speak English. You read one sentence aloud and see which words to practise. It was first built at Bangkit 2023 (team CH2-PS580) and is now refactored step by step.

**Beta.** There is no release yet, and the app has not been checked on a phone. Two builds come from the same code:

| Build | Where the score is made | Size |
|---|---|---|
| `offline` | On the phone, by the [beta model](https://github.com/Voishy/machine_learning/releases/tag/model-v0.2.0-beta) inside the APK. It has no internet permission. | about 380 MB |
| `online` | On the [Voishy server](https://github.com/Voishy/cloud_computing), which is not online: you run it yourself. The published APK has no server address. | about 3 MB |

## Before and after

The 2023 app turned speech into text on the phone and compared that text with one speech. A word counted as right as soon as the phone could guess it. This version judges how each word sounds, with articles, everyday sentences, a film journal and a report. See [the 2023 version](docs/legacy.md).

## How the score is made

The app records 16 kHz sound. A model writes down which sounds it hears, these are aligned with the sounds that a dictionary gives for the words, and a second small network gives a score from 0 to 10 for each sound, each word and the sentence. A word below 6 is marked as needing practice. The [model reports](https://github.com/Voishy/machine_learning/tree/main/docs/results) say how good this is.

## What the beta cannot do

- It misses mistakes, and it can mark a word that was said well. A word without a mark is not proven right.
- Its score is less to trust in a noisy place.
- It judges American pronunciation, also for British and Australian sentences.
- It knows only the words of its dictionary, at most 30 words and 14 seconds at a time.

See the [design](docs/specs/app.md), the [plan](docs/superpowers/plans/2026-12-29-android-app.md) and [the 2023 version](docs/legacy.md).

## Build it

You need JDK 21, the Android SDK and, for `dev.ps1`, `adb` and [scrcpy](https://github.com/Genymobile/scrcpy). Android Studio is not needed.

```powershell
./dev.ps1 offline   # build, install on the connected phone, start, and show the phone
./gradlew ktlint testOfflineDebugUnitTest testOnlineDebugUnitTest
./gradlew connectedOfflineDebugAndroidTest   # the model on the connected phone
```

The first build downloads the model (362 MB). One test runs it on the laptop and compares the scores with the model release. Add `-Pvoishy.model=false` to build without it, as GitHub does.

Films and articles are JSON files in the APK. The app copies them into its database on the phone.

Releases are described in [docs/release.md](docs/release.md).

## Licences

A licence for the code of this repository is not chosen yet. Parts made by others:

| Part | Licence |
|---|---|
| Base model wav2vec2-lv-60-espeak-cv-ft (Facebook), changed to 8-bit ONNX | [Apache 2.0](app/src/main/assets/licences/Apache-2.0.txt) |
| Android, Kotlin, Gson, OkHttp and Retrofit libraries | [Apache 2.0](app/src/main/assets/licences/Apache-2.0.txt) |
| ONNX Runtime (offline build) | [MIT](app/src/offline/assets/licences/onnxruntime-MIT.txt) |
| CMUdict pronunciation dictionary (offline build) | [BSD](docs/licences/CMUdict.txt) |
| speechocean762, training data of the scorer (Zhang and others) | CC BY 4.0 |
| Rubik font | [SIL Open Font License 1.1](app/src/main/assets/licences/Rubik-OFL.txt) |

Most code in this repo is written with Claude (an AI coding agent) and reviewed by Nabiel Setiawan.
