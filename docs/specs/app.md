# Spec: the Voishy Android app

Date: 2026-12-29. Backlog V-05, V-06, V-24 to V-34, V-47. Status: approved. The look and the five learning helps were changed and approved on 2026-12-29.

The words Recording, Text, Word, Sound, Score, Needs practice, Unclear, Unknown word, Article, Practice and Report mean what [the server's CONTEXT.md](https://github.com/Voishy/cloud_computing/blob/main/CONTEXT.md) says.

## Why

Voishy helps people who are shy to speak English. They read one sentence aloud and see which words to practise. The 2023 app only compared text, and its article server is gone.

This refactoring is also portfolio work for "Android and full-stack AI". A recruiter should be able to install one APK and get a real score from a model that runs on the phone, with no server and no internet.

## Goals

1. Two builds from one codebase. **Offline** has the model, articles and films inside the APK. **Online** uses the server of `cloud_computing`.
2. A score within 10 seconds for a 5 second recording on the test phone, a vivo V2030 (Snapdragon 665, 8 GB, Android 12).
3. A film journal, like Letterboxd, whose review the user can read aloud for a score.
4. A calm Scandinavian look in the colours of the 2023 icon, that fits a phone, a phone on its side and a tablet.
5. Help to learn, not only a score: hear an example, hear yourself, and practise weak words again.
6. Tests and builds on GitHub, and one command on the laptop that builds, installs and shows the phone.

## Not in this version

- A deployed server. The online build is complete, but its published APK says that the server is not available yet.
- A journal on the server. It is a later step in `cloud_computing`, because that server has no login and promises not to keep typed text.
- Films from TMDB. Its terms limit storage to 6 months and restrict use with machine learning.
- Tips on how to form a sound, streaks, reminders, sharing, iOS, Google Play.

## What would make it a failure

- It says or suggests that an unmarked word was said correctly. The model misses many badly said words.
- A recording leaves the phone in the offline build, or stays in storage in either build.
- The user is punished for a low score: no red, no "wrong", no lost points.
- Nabiel needs Android Studio or an emulator.

## Approaches

| | Trade-off | |
|---|---|---|
| **One codebase, two product flavors** | Only the sources of scores, articles and reports differ. The online APK stays small | **Nabiel chose this:** each build is only online or only offline |
| One APK with a switch | One file to publish, but the online user also downloads some 350 MB | No |
| Two apps | Every change is made twice | No |

How to get there from the code of 2023:

| | Trade-off | |
|---|---|---|
| **Refactor in steps** | The code of 2023 stays on `master` and is replaced part by part, so the history shows what changed. More work, and at the end most of the code is new anyway | **Nabiel chose this** on 2026-12-29 |
| Start again | Easier to test from the start, but the old code disappears in one step | No. An empty new project was made and is only used as a source of parts |

Each step builds, passes its tests and opens on the phone. The step that replaces a part also deletes its old code. Until the first release the app on `master` may show sample data.

## The model on the phone

Measured on 2026-12-29 on the test phone with ONNX Runtime 1.32 on 4 threads:

| | Limit | 8-bit | 16-bit |
|---|---|---|---|
| File | APK at most 400 MB | 356 MB | 632 MB |
| 5 second recording | 10 s | 4.7 to 5.3 s | 8.4 to 9.2 s |
| 10.7 second recording | | 10.7 to 12.1 s | |
| Peak memory | 1.5 GB | 0.52 GB (0.63 GB for 10.7 s) | 1.92 GB |

On 2,500 recordings of the training half, each scored by a model that never heard its speaker, 8-bit equals 32-bit: check 1 is 0.807 and 0.807, check 2 is 0.678 and 0.677, check 15 is 0.616 and 0.616.

- The offline build uses **model A** of [the second model report](https://github.com/Voishy/machine_learning/blob/main/docs/results/2026-12-28-second-model.md), the first of its five trained copies, without more training. That report ended without a release. Nabiel changes this decision for the phone, because A needs one large network and the beta needs two. It fails check 8 and just misses check 9 (0.948 of 0.95).
- It is a **beta** everywhere a score is shown.
- The test half stays closed. The published copy was measured alone on the 25 training-half speakers it never heard (500 recordings), as 32-bit and 8-bit: check 9 is 0.945 and 0.946, check 10 is a fall of 0.114 and 0.113, check 1 is 0.713 and 0.711. So 8-bit costs almost nothing, but **this copy misses check 10 (at most 0.05) on these speakers: noise makes its scores clearly less reliable**. All five copies together, on all 125 speakers, had a fall of 0.050. With 25 speakers for each copy we cannot tell whether this copy is weaker or its speakers are harder, so no copy is chosen by these numbers. The app advises a quiet place in the onboarding and in Tentang. Very short texts are refused less well: in a check with made-up sounds, a hum got 6.7 for the one word "nice".
- The exported files are measured again before they are published. They are not published if a check is more than 0.02 worse than with 32-bit.

The steps, equal to a new Python version in `voishy_scoring` that part 1 adds:

1. Take the recording as numbers from -1 to 1, subtract the mean, divide by `sqrt(variance + 1e-7)`.
2. The **listening network** gives, for each 20 ms, one row for 392 symbols and one row of 1,024 numbers.
3. The dictionary gives the sounds of each word. An alignment finds where each sound is, and three numbers of doubt per sound.
4. If the average doubt is below the refusal threshold, the recording is unclear.
5. The **rating network** rates sounds, words and the recording. Word scores are stretched so that the model's own threshold becomes 6.

The dictionary is the original CMUdict (BSD licence). It has the same 126,052 words and first pronunciations as the GPL Python package, which is not shipped.

`machine_learning` gets a command that exports the two networks and a file with the thresholds and sounds. They are published as a pre-release on GitHub. The app's build downloads them, checks their SHA-256 and puts them into the offline APK. No weights are committed. The training code of model A stays outside the repository, as for the first beta. The trained rating network is published next to the exported files, and the report names its settings.

To prove that the Kotlin code is right, the export also has alignment cases and one artificial sound with the scores that the 8-bit files give on a laptop, with the refusal turned off. On a laptop the app gives the same scores. The phone may differ by 0.6 for the recording and 1.5 for a word, because processors round differently and this model makes that larger, above all for tones. On 79 recordings of the training half, a change in the last digit of the input moved the score by 0.01 in the middle, by more than 0.3 in 2 recordings, and changed 2 of 542 marks.

## What the user does

**First start.** Four screens, each can be skipped: welcome; how it works, with the advice to read in a quiet place; the microphone permission with its reason; one real sentence, "Nice to meet you." The published online APK has no server and leaves the fourth out. They are shown once. The offline build loads the model meanwhile. Without the permission everything else works, and Rekam asks again. If Android no longer asks, the button opens the app's settings.

**Latihan (home).** An everyday sentence below the title of its theme, with **Rekam** and **Contoh**. The theme of today is number `day since 1970 modulo number of themes`. **Kalimat lain** gives the next sentence, and after the last one the first of the next theme. The chosen sentence stays for the day, and after a recording it goes on after the last sentence that was read. Rekam goes on to the end of the theme. The sentences are not from the articles, and a theme is never listed as an article or as finished. The user chooses **US**, **UK** or **AUS**, at first US: each has two themes of its own, next to the themes for all. **Contoh** uses a voice of that country, then an American one, then any English one on the phone. If the phone has no voice of the chosen country, the app says so once. Articles and reviews always use the American voice. The app says that the beta score uses American pronunciation, also on the result of a UK or AUS sentence. Below it: **Minggu ini** and **Latih lagi**. The online build takes the sentences from the articles of the server and has no choice of region.

**Contoh** reads the sentence aloud with the English voice of the phone, before or after a recording. The app only uses a voice that is installed and needs no network. Without one, the button opens Android's voice settings and says why. The example is a help, not the measure for the score.

**Minggu ini** has one hill for each of the last seven days, today last. Its height is the number of practices, up to five. A day without practice is flat, and nothing is said about it. The phone keeps the days itself, in both builds.

**Latih lagi** shows up to three of the weakest words of the report. A tap opens a sentence of an article with that word, because the model learned from sentences and not from single words. A word without such a sentence is not shown. The list is hidden while it is empty.

**Recording.** The sentence is large. Its words fill with colour at a steady pace, as a guide. **This is not live scoring**, and the text says so once, in the onboarding. A blinking dot with "Merekam" says that the microphone is open; without animations it does not blink. The user stops. At 14 seconds it stops by itself, **and that recording is not scored**, because words that were cut off would count as badly said. If the phone has animations turned off, the text is one colour. While the score is made, the screen says so. Who leaves gives the score up: it is not shown or counted. The loudness of the voice grows as hills above water.

**Result.** The score with one decimal and "beta", the sentence with the words that need practice marked by a light background and an underline, and "Latih lagi: …". No percentages. If no word is marked, the screen says "Tidak ada kata yang ditandai. Model beta ini bisa melewatkan kesalahan." Buttons: Ulangi, Berikutnya. Each word is a hill as high as its score, and a marked word is a yellow hill. TalkBack skips the hills, because the text says the same. The **word card** shows the first marked word, and a tap on another word shows that one: its score, its meaning, its sounds, **Contoh** for the word and **Suara Anda**, which plays the user's own recording of the word. In a marked word the lowest sound is named: "Bunyi yang mungkin perlu dilatih: th". Other sounds are not called right. The recording stays in memory until the user leaves the result, and is never stored. On the model's own check the sounds agree with experts at 0.66 (limit 0.45), so "mungkin" stays.

**Meanings** are ours: one short Indonesian meaning for each word of the everyday sentences, and for the hard words of our articles, in files in the APK. A word without one, as in reviews and in articles of the server, shows none. A phone in English shows none.

**Artikel.** The offline build has eight articles that we write, two each of A1, A2, B1 and B2, with about 80 words in A1 and up to 260 in B2. They have paragraphs and five to ten hard words, each with a meaning and a short note. The ninth is the **museum**: the speech that every user of the 2023 app read, without a change. It is shown only there. The online build shows what the admin of the server wrote, as one paragraph. A list with level and a mark for a finished article, then the whole text with the time to read it (150 words in a minute). The first place of each hard word has a dotted line. A tap shows its meaning, its note and **Dengar**. A phone in English has none. **Latih per kalimat** stays in the text: one sentence is highlighted, a tap chooses another, and the buttons are Rekam, Contoh and Kembali baca. It starts at the first sentence without a score. A sentence that was scored shows its last score. While recording, the text stays with the highlighted sentence in view.

**Film.** Twelve films with title, year, director and a summary that we write in simple English: My Fair Lady, The King's Speech, Singin' in the Rain, Arrival, Dead Poets Society, 12 Angry Men, Before Sunrise, The Social Network, Good Will Hunting, The Shawshank Redemption, The Truman Show, Paddington 2. Letterboxd is the guide for the choice, with an average of at least 3.5. If one is below, Nabiel decides. No reviews, posters or quotes are copied. A cover is a textile pattern with the title.

**Journal.** An entry has a film, the date watched (today or earlier), stars from half to five or none, and a review of at most 2,000 characters or none. A film can have several entries. Entries can be changed, and deleted after a question. **Bacakan** opens the review sentence by sentence. The entry keeps the average of a complete reading, until the review changes. Complete means every sentence that can be scored, in one visit. The last score of a sentence counts.

- A sentence ends at `.`, `!`, `?` or a new line. One of more than 20 words is cut at its last comma before that limit, otherwise after 20 words, so that it fits in 14 seconds.
- Words that the dictionary does not have are named before the recording, with buttons to change the review or skip the sentence. A skipped sentence does not count. The online build learns them from the server's answer.
- A review in another language can be saved. Its words are then unknown, so it cannot be scored.
- The journal is stored on the phone in both builds.

**Rapor.** The last 12 weeks with the number of practices and the average, finished articles, and at most ten words with an average below 6. Words count only from articles. The offline build calculates this on the phone, the online build asks the server. Each week is a hill as high as its average, and each weak word has a button to practise it.

**Tentang.** Opened from Rapor: what the beta can and cannot do, privacy, licences, and "Hapus semua data saya". That deletes practices and the journal, and in the online build also the account on the server. If the server cannot be reached, nothing is deleted and the app says so. This is also true without a key on the phone: after a new installation the server still knows the phone. Without a server address, as in the published online APK, the data on the phone is deleted. Who uses the app again after deleting gets a new, empty account, and the question before says so.

### When something goes wrong

| Case | The app |
|---|---|
| Unclear recording | "Suara belum jelas. Coba lagi di tempat yang lebih tenang." |
| Less than half a second recorded | The same |
| Stopped at 14 seconds | "Waktunya habis. Coba baca sedikit lebih cepat." In the journal also: "atau pendekkan kalimatnya" |
| Unknown words | Names them |
| The microphone is used by another app | "Mikrofon sedang dipakai aplikasi lain." |
| The model cannot be loaded | Says so, with a button to try again. Articles, films and journal still work |
| Online: no server address (the published APK) | "Server belum tersedia." in Latihan, Artikel, Rapor and at Bacakan. Film and journal still work |
| Online: no connection | "Tidak bisa menghubungi server.", with a button to try again. A busy server and a reached limit have the button too |
| Online: the answer takes more than half a second | "Memuat…" |
| Online: busy, limit reached, blocked | As in [the server's guide](https://github.com/Voishy/cloud_computing/blob/main/docs/android.md), section 6 |

## Look

Nabiel chose this look, "Fjord", on 2026-12-29. The first look was too plain, and its sizes were copied from a narrower drawing, so text was about a quarter too small.

![The look](app/look.png)

![On its side and on a tablet](app/wide.png)

The pictures show the idea. Where they and the text differ, the text counts.

| Colour | Light | Dark | For |
|---|---|---|---|
| Snow | `#FBF8FE` | `#17234F` | Background, text on a main button |
| Ink | `#31489A` | `#DCEFFD` | Text, main button |
| Soft | `#4C61A8` | `#A9BCEB` | Small text, words not yet read |
| Mist | `#E3EEFA` | `#22316E` | Word card, second button |
| Sky | `#C2E6FD` | `#2B3F88` | Sky |
| Sun | `#F6C453` | `#F6C453` | The sun, a marked word and its sound. Text on it is `#1F2F6B`. Never the only sign: a line or text says the same |
| Mark | `#FCE9B9` | `#5A4A1E` | Behind a marked word |

- Text has a contrast of at least 4.5 to 1, large text and signs at least 3 to 1. A test checks the table.
- **One idea: your voice draws the hills.** The landscape, the loudness, the words of a result, the week and the report are all hills above water. Only the first start and the home screen have the full landscape with sun, firs and a house. Everything is drawn in code, without pictures of others.
- **Covers** of films and articles are Nordic textile patterns, our own shapes. The number in the list chooses pattern and colours, so a film always has the same cover.
- One font, Rubik (SIL Open Font License), inside the APK. Score 96, the sentence while recording 42, other sentences 31, titles 30, text 16, small 14 (sp). Left-aligned. One main button on each screen, corners of 16 dp. No shadows or gradients.
- A sentence that would need more than six lines gets smaller, not below 28 sp. Then it scrolls.

| Window | Layout |
|---|---|
| Narrower than 600 dp | One column, four tabs with icon and text at the bottom |
| Lower than 480 dp (phone on its side) | Two columns: the sentence on the left, hills and buttons on the right. Tabs at the side |
| From 600 dp | Tabs at the side. Lists have two or three covers in a row. On a phone articles have one and films two, with large text one |
| From 840 dp | Home has a second column with week, words, article and film |

Record and Result never show the tabs. Text lines are at most 640 dp wide. Large text of the phone wins over two columns: at 200% a phone on its side scrolls.

- The microphone icon is drawn again as a vector.
- The phone's dark setting decides. The colours of the wallpaper are not used.
- Hills move only while the user records, and once when a result opens. With animations turned off nothing moves.
- Every control has a text for TalkBack and is at least 48 dp. The text scales to 200%. A marked word is announced as "perlu dilatih".
- Indonesian and English. A phone set to English gets English, every other phone gets Indonesian. Practice texts, articles and film summaries are always English.

## How it is built

- Kotlin, Jetpack Compose, one activity, a ViewModel for each screen, Hilt, Room, coroutines. Kept from 2023: Navigation Compose, DataStore, Gson, the package names and the ViewModels that expose a `StateFlow`. Online only: Retrofit with OkHttp. Offline only: ONNX Runtime.
- One Gradle module with the packages of 2023: `data`, `components`, `navigation`, `ui/screen/<feature>`, `ui/theme`. More modules bring nothing at this size.
- `minSdk` 26, only `arm64-v8a`. The id stays `com.capstonebangkit.voishy`. The online build adds `.online`, so both can be installed.
- **Three seams differ per build:** `Scorer`, `ArticleSource` and `ReportSource`. Everything else is shared.
- **Static first.** Every screen is a function of a state object. The first version shows fixed sample states and is judged by Nabiel on the phone. Later a ViewModel gives the state, and the screen does not change. So this is real, tested code and not a prototype that is thrown away.
- Articles and films are JSON files in the APK that are copied into the database at the first start and when their version changes. User tables are never replaced.
- Only the online build has the internet permission. A debug build may use plain HTTP to `localhost`. The address of the server is the Gradle property `voishy.server`, empty by default; `./dev.ps1 online` uses the server on the laptop.
- The online build registers with the number that Android gives this app, and keeps the key in its private storage. The server gives no score for each sentence, so the phone keeps those. The list of articles is asked at most once a minute, and a text once while the app is open.
- Recordings live in memory only. Android's backup is off, so the journal does not move to a new phone.
- The scorer handles one recording at a time. It frees the model when Android asks for memory in the background, and loads it again when needed. Loading takes about 4 seconds, shows the same text as scoring, and is not part of the 10 seconds.
- The model is read from the APK without a copy in storage. The 0.52 GB above was measured with a file path. Read from the APK, ONNX Runtime needs about 0.3 GB more while it loads on a laptop; the phone is measured before the first release. If that needs more than 1.5 GB of memory, it is copied to storage once, and the app then asks for 400 MB of free space.

## Checks and releases

- GitHub Actions on each pull request: unit and screen tests, Android lint, an online APK, a compiled offline build, and a secret scan. The model is not downloaded, only the word list.
- A tag `v*` builds both signed APKs and puts them on GitHub Releases. Nabiel makes the signing key and enters its passwords himself.
- The laptop is not connected to GitHub as a runner, because the repository is public. `./dev.ps1 offline` or `./dev.ps1 online` builds, installs, starts the app and opens scrcpy.
- On the phone before a release: scores equal the Python code on a fixed artificial sound, and the limits above.

## Order

Each part works on its own and is one or more pull requests, so that none has more than about 1,000 new handwritten lines.

1. `machine_learning`: export and publish the phone model.
2. The app of 2023 with current build tools, without its TMDB key, and open even without its server. `dev.ps1` and checks on GitHub.
3. The theme, and the screens changed one by one, with sample data. **Then Nabiel looks at them on the phone.**
4. Database, articles, films, journal, report. Firebase and TMDB go, and with them the internet permission of the offline build.
5. Recording and the offline scorer. Android's speech recognition goes.
6. The online build.
7. Signed releases and the README.

## Left to the builder

Names of classes, animations, exact spacing, test tools, and the wording of the articles and summaries within the rules above.

## Only Nabiel can do this

Push the tag `bangkit-2023`, choose a code licence, make the signing key, check the summaries and articles, and approve each push, merge and release.
