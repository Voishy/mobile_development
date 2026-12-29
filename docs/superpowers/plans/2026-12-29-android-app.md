# Voishy Android App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the app of 2023 in steps into one that scores spoken English on the phone (offline build) or through the server (online build), with articles, a film journal and a report.

**Architecture:** The code of 2023 stays and is changed part by part. One Gradle module with two product flavors. Three interfaces differ per flavor (`Scorer`, `ArticleSource`, `ReportSource`); screens become functions of a state object, first with sample states, later with ViewModels. The model is exported by `machine_learning`, published on GitHub Releases and put into the offline APK at build time.

**Tech Stack:** Kotlin 2.4.21 (Hilt cannot read 2.5 yet), AGP 9.5.3, Gradle 9.9.4, JDK 21, Compose BOM 2026.12.00, Navigation Compose 2.10.2, Hilt 2.61, KSP 2.3.16, Room 2.8.5, DataStore 1.3.0, Gson, coroutines 1.11.0, ONNX Runtime 1.32.0, Retrofit 3.0.0, OkHttp 5.5.1, Robolectric 4.18.1.

**Spec:** `docs/specs/app.md`

## Where the code of 2023 goes

A pull request that replaces a part also deletes the old one. Files are moved with `git mv` first, so that the history follows them.

| 2023 | Becomes | Task |
|---|---|---|
| Build files, `Theme.kt`, `Color.kt`, `Type.kt` | Current tools; colours of the icon, Rubik | 3, 4 |
| `VoishyApp.kt`, `navigation/` | The same Navigation Compose with four tabs and more routes | 4, 5 |
| `HomeScreen` | Latihan | 4, 7 |
| `VoiceScreen`, `ResultScreen` | Record and Result | 4, 10 |
| `VoiceViewModel` with Android's speech recognition, `DataStoreManager` | Deleted in 4; `PracticeViewModel` with a real recording in 10 | 4, 10 |
| `MaterialsScreen` | `ArticlesScreen` and `FilmsScreen` | 5 |
| `ArticleDetailScreen`, `MovieDetailScreen` | `ArticleScreen`, `FilmScreen` | 5 |
| `ArticleRepository`, `ApiServiceArticle` (Firebase) | `ArticleSource`: Room offline, the Voishy server online | 7, 12 |
| `Repository`, `ApiService`, `MovieDetailResponse`, `TopRatedMovieResponse` (TMDB), Coil | Films in Room | 6, 7 |
| `Injection`, `ViewModelFactory` | Hilt | 7 |
| `CardItem`, `CardItemCoil`, `SectionText`, `profile.png` | Deleted | 4, 5 |

Task 13 checks that no unused file of 2023 is left. Parts that were already made (theme, icon, font, manifest rules, model download, their tests) come from the local branch `chore/v-24-clean-start`, which is never pushed.

## Approvals

Approving this plan is Nabiel's yes to these. Anything else is asked first.

| # | Decision |
|---|---|
| 1 | The spec, with model A as the beta on the phone |
| 2 | Installing Android SDK platform 37.1 (the Compose version needs it; done) and the libraries above, from Google, Maven Central and Gradle |
| 3 | Replacing the 2023 code in steps, as in the table above. It stays in the history and under the tag |
| 4 | Claude writes the first two workflows of this repository. After they are merged, Claude does not edit them |
| 5 | Installing debug builds on the vivo over USB and deleting `/data/local/tmp/voishy-try` there |
| 6 | The look "Fjord" and the five learning helps (Tasks 5A to 5C and 8A), and merging the first screens before it |

**Asked every time:** each push, each pull request, publishing the model (Task 2) and the first release (Task 14).

## Global Constraints

- Branch `<type>/v-NN-<slug>`, title `type(scope): lowercase description`, `Refs: V-NN`, author KonekkoNekko, no AI trailer. At most about 1,000 new handwritten lines per pull request; above 400 a separate reviewer reads it first. Only Nabiel merges, by squash. gitleaks before each push.
- `minSdk` 26, `compileSdk` 37.1, `targetSdk` 36, `arm64-v8a` only, id `com.capstonebangkit.voishy`, online suffix `.online`, `versionName` `2.0.0-beta1` (`2.0.0-alpha1` until Task 13), `versionCode` 2.
- From Task 7 the offline build has no `INTERNET` permission and `android:allowBackup` is `"false"`. No recording is written to storage or logged in either build.
- A score is always shown with "beta", with one decimal and a comma in Indonesian. Needs practice is a score below 6. Never say that an unmarked word is correct. No red.
- Recording: 16 kHz, mono, 16-bit, stops at 14 s. A text has at most 30 words.
- Colours, sizes and texts as in the spec. Default strings are Indonesian (`values/`), English in `values-en/`. No text in Kotlin code.
- No weights, audio or keys in git. The 2023 TMDB key is never used, copied or tested. The test half of speechocean762 is not used.
- Cost Rp0.

## Review Focus

- The app is closed or turned while recording or scoring: the microphone is released and no old result appears on another sentence. (Task 10)
- A review of only spaces, emoji, digits or another language: it can be saved, and Bacakan explains why it cannot be scored. (Tasks 8 and 10)
- Curly apostrophes, hyphens and emoji before a marked word: the right letters are marked. (Task 4)
- The phone has little memory while the model loads: the app says so and does not close. (Task 11)
- The server gives a new key only once: two requests at the same time must not register twice. (Task 12)

---

## Pull request 1, `machine_learning`, `feat/v-47-phone-model`

### Task 1: Export the phone model

**Files:** Create `src/voishy_scoring/phone.py`, `tests/test_phone.py`, `docs/decisions/2026-12-29-phone-model.md`. Modify `pyproject.toml` (extra `phone = ["voishy-scoring[phoneme]", "onnx>=1.24", "onnxruntime>=1.32"]`, added to `dev`), `README.md`.

**Interfaces:** Produces `export(rater: Path, out: Path) -> None`, `class Phone(folder: Path, known=None)` with `score(wav, text) -> Scores`, and the command `python -m voishy_scoring.phone RATER OUT`. `rater` is a safetensors file with the metadata `sounds`, `flag_at`, `refuse_below`, made from model A, copy 0, by a script in `lab`. `OUT` receives:

| File | Content |
|---|---|
| `voishy-listen-int8.onnx` | `wave [1, n]` to `logits [t, 392]`, `hidden [t, 1024]`; opset 17, MatMul only, 8-bit per channel |
| `voishy-rate.onnx` | `heard [n, 1024]`, `sounds [n]` int64, `doubt [n, 3]`, `words [w, n]` (1 where a sound belongs to a word) to `sound [n]`, `word [w]`, `total` |
| `voishy-words.txt` | First pronunciation of each CMUdict word, sorted: `weather W EH1 DH ER0` |
| `voishy-phone.json` | `version`, `flag_at`, `refuse_below`, `sounds`: name (`AH0`, `ER0`, or without stress) to `{"token", "index"}` |
| `voishy-check.json` | One artificial sound and five alignment cases with the expected results, see Step 1 |

- [ ] **Step 1: Failing tests** in `tests/test_phone.py`, with a tiny listening network and a random rating network:
  - `test_rating_equals_the_original`: for word lengths `[1]`, `[2, 3, 4]`, `[5] * 30`, the ONNX answers differ at most 1e-5 from `RatingNetwork`.
  - `test_words_file_equals_the_lexicon`: 126,052 lines, sorted, and for 200 fixed words equal to `Lexicon().sounds(word)[0]`.
  - `test_every_sound_has_a_place`: each sound of the words file is found in `sounds`, with the order of `IPA`.
  - `test_phone_scores_like_phoneme`: `Phone` and `Phoneme` with the same tiny networks in 32-bit differ at most 1e-3; a refusal in one is a refusal in the other.
  - `test_check_file_is_repeatable`: two exports give the same `voishy-check.json`. Its sound is `0.2 * (sin(2π·220t) + sin(2π·660t) + sin(2π·1400t)) * (0.5 + 0.5 * sin(2π·3t))` for 4 seconds, scored for "I think the weather is nice today" without refusal. The alignment cases include the same sound twice in a row and one with too few rows (`null`).
- [ ] **Step 2:** `pytest tests/test_phone.py`. Expected: FAIL, no module `phone`.
- [ ] **Step 3: Implement.** Two traps: write the attention of `RatingNetwork.context` out as matrix products, because the exporter fixes the length of `nn.TransformerEncoder`; and call `.eval()` on the wrapper, because the exporter otherwise turns dropout on afterwards. The least value of a word is `(each[None] + (1 - words[..., None]) * 1e9).amin(1)`.
- [ ] **Step 4:** Full suite, ruff, pyright. Expected: all pass.
- [ ] **Step 5:** Write the decision: the phone uses model A, why, what it fails, that no exam was run, and that the server keeps the first beta.
- [ ] **Step 6:** Commit `feat(scoring): export the model for the phone`.

### Task 2: Measure and publish

**Interfaces:** Produces the pre-release `model-v0.2.0-beta` with the five files and the rater.

- [ ] **Step 1:** Export from the real rater. Expected: 356 MB and 5.3 MB.
- [ ] **Step 2:** Run checks 1, 2, 6, 7, 9, 10, 15 with `Phone` on the training-half speakers of fold 0, whom copy 0 never heard, next to the same copy in 32-bit. Run it in parts at the same time, in the background. The trial of 2026-12-29 gave 0.945 and 0.946 for check 9, and 0.114 and 0.113 for check 10. Expected: about the same, and none more than 0.02 worse. **If one is, stop and report.**
- [ ] **Step 3:** Write the table to `docs/results/2026-12-29-phone-model.md`, with the phone measurements of the spec. Commit `docs(scoring): report the phone model`.
- [ ] **Step 4:** Ask to push and to open the pull request. After the merge, ask to publish the pre-release, with the credits of the first beta and the CMUdict licence in its text.

---

## Pull request 2, `refactor/v-24-modern-build`

### Task 3: The app of 2023 with current tools

**Files:** Modify the build files, `data/ArticleRepository.kt`, `data/Repository.kt`, and all Kotlin files for style. Create `gradle/libs.versions.toml`, `dev.ps1`, `README.md`, `docs/legacy.md`, `.claude/settings.json`, `.github/workflows/ci.yml`. Test `ui/screen/NoServerTest.kt`.

**Interfaces:** Produces the flavors `offline` and `online` (still equal), `dev.ps1 <offline|online> [-NoMirror]`, and `./gradlew ktlint [-Pfix]`. `ci.yml` already passes `-Pvoishy.model=false`, which does nothing until Task 6, so that the workflow does not change later.

- [x] **Step 1:** Build the old code with the new tools. It needed no change.
- [x] **Step 2: Failing tests** `NoServerTest`: Home and Materials open without the article server, and no film is asked for without a key. They failed: the app closed.
- [x] **Step 3:** No articles in place of an exception. The TMDB key leaves the source; an own key can be set in `local.properties`.
- [x] **Step 4:** Style with ktlint, tests, lint and both builds pass.
- [x] **Step 5:** Commit `refactor(app): build the 2023 app with current tools`.
- [ ] **Step 6:** (On Android 15 and later the status bar icons can be hard to see until Task 4 replaces the theme.) Open it on the phone with `dev.ps1`. Expected: the four old screens work.
- [ ] **Step 7:** Reviewer, then ask to push. CI must be green.

---

## Static screens, three pull requests: `feat/v-26-look` (theme, icon, `Page`, `SentenceText`, `Sentences.kt`), `feat/v-26-static-practice` (the rest of Task 4) and `feat/v-29-static-library`

### Task 4: Practice screens with sample states

**Files:** Take over from `chore/v-24-clean-start`: `ui/theme/Theme.kt`, `res/font/rubik.ttf`, `docs/licences/Rubik-OFL.txt`, the vector icon, the themes, `ThemeTest.kt`. Modify `HomeScreen.kt`, `VoishyApp.kt`, `navigation/Screen.kt`; move `VoiceScreen.kt` to `RecordScreen.kt` and change it and `ResultScreen.kt`. Create `scoring/Attempt.kt`, `text/Sentences.kt`, `components/{SentenceText,MainButton,Notice}.kt`, `ui/screen/onboarding/OnboardingScreen.kt`, `Samples.kt`, strings in both languages. Tests beside each. Delete `VoiceViewModel.kt` and `DataStoreManager.kt`.

**Interfaces:** Produces:

```kotlin
data class SentenceRef(val article: Int, val number: Int)
data class SoundScore(val sound: String, val score: Double)
/** start and end count UTF-16 units of the text. */
data class WordScore(val text: String, val start: Int, val end: Int, val score: Double,
                     val needsPractice: Boolean, val sounds: List<SoundScore>)
enum class Trouble { NO_SERVER, NO_CONNECTION, BUSY, LIMIT, BLOCKED, GONE, MODEL, GENERAL }
sealed interface Attempt {
    data class Scored(val score: Double, val words: List<WordScore>) : Attempt
    data object Unclear : Attempt
    data object TooLong : Attempt
    data class UnknownWords(val words: List<String>) : Attempt
    data class Failed(val why: Trouble) : Attempt
}

data class FoundWord(val text: String, val start: Int, val end: Int)   // text in lower case
fun findWords(text: String): List<FoundWord>
fun cutIntoSentences(review: String): List<String>                     // at most 20 words each

@Composable fun SentenceText(text: String, read: Int?, marked: List<IntRange>)  // read: words already filled; null: all
```

Each screen is `XScreen(state: XState, onEvent: (XEvent) -> Unit)`. `Screen` gets the routes `home, record, result, articles, article/{id}, films, film/{slug}, entry/{id}, report, about, onboarding`; the four tabs keep their own history with the `saveState` code of 2023.

- [ ] **Step 1: Failing tests.**
  - `SentencesTest`: `findWords("Let’s re-do it")` gives `let's, re, do, it` with places 0–5, 6–8, 9–11, 12–14; `findWords("😀 think")[0]` starts at 3; `findWords("  … 😀")` is empty; `cutIntoSentences("Good. Really good!\nYes")` gives 3; 25 words with a comma after word 12 are cut there, without a comma after word 20.
  - `SentenceTextTest`: a marked word has the state description "perlu dilatih"; at font scale 2 a sentence of 30 words can be scrolled to its end.
  - `ResultScreenTest`: shows "7,8" and "beta"; with marked words "Latih lagi: think"; without them the exact warning of the spec; each `Attempt` and `Trouble` shows its own text.
  - `OnboardingScreenTest`: Lewati on each page ends it; "how it works" advises a quiet place; without a server there are three pages; "Suara tetap di ponsel Anda" appears only in the offline build.
  - `NavigationTest`: back from a tab goes to Latihan; a tab returns to where it was.
- [ ] **Step 2:** Run. Expected: FAIL to compile.
- [ ] **Step 3: Implement** the screens as in `docs/specs/app/look.png`. Record fills one word each 0.45 s; with animations off all words are filled.
- [ ] **Step 4:** Tests and lint. Expected: PASS, no missing translation.
- [ ] **Step 5:** Commit `feat(app): show the practice screens with samples`. Reviewer if above 400 lines, then ask to push.

### Task 5: Article, film, journal and report screens with sample states

**Files:** Move `MaterialsScreen.kt` to `ui/screen/articles/ArticlesScreen.kt`, `ArticleDetailScreen.kt` to `ui/screen/articles/ArticleScreen.kt` and `MovieDetailScreen.kt` to `ui/screen/films/FilmScreen.kt`, and change them. Create `ui/screen/films/{FilmsScreen,EntryScreen,FilmCover,Stars}.kt`, `ui/screen/report/{ReportScreen,AboutScreen}.kt`. Delete the cards, `SectionText.kt` and `profile.png`. Extend `Samples.kt` and the strings. Tests beside each.

**Interfaces:** Produces the states that Tasks 7 and 8 fill, and `Stars(value: Int?, onChange: ((Int?) -> Unit)?)` with 1 to 10 for half to five stars.

- [ ] **Step 1: Failing tests.** `StarsTest`: tap on star 4 gives 8, again 7, again none; TalkBack hears "3,5 dari 5 bintang" and can change it. `EntryScreenTest`: tomorrow cannot be chosen; at 2,000 characters no more can be typed; delete asks first; Bacakan is off without words. `ReportScreenTest`: a week without practice is not shown as 0; an empty report invites to practise. `AboutScreenTest`: says that noise makes the score less reliable; names CMUdict, Rubik, the base model and speechocean762 with their licences.
- [ ] **Step 2:** Run. Expected: FAIL to compile.
- [ ] **Step 3: Implement.** `FilmCover` is the title in the big style on `ink`, `mark` or `soft`, chosen by the place in the list. The 12 weeks are bars with a text for TalkBack.
- [ ] **Step 4:** Tests and lint. Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): show the library and report screens with samples`. Ask to push.

---

## The look "Fjord", three pull requests

Nabiel judged the first look from pictures and chose a new one. The screens of Tasks 4 and 5 are merged first, because their state objects, navigation and tests stay. These tasks change only how they look, plus the parts for the learning helps, still with samples.

### Task 5A: Theme, landscape and home, `feat/v-26-fjord-look`

**Files:** Change `ui/theme/Theme.kt`, `components/{Page,Parts}.kt`, `VoishyApp.kt`, `HomeScreen.kt`, `OnboardingScreen.kt`. Create `components/{Hills,Landscape,Window}.kt`. Tests beside each.

**Interfaces:** Produces `Colors(snow, ink, soft, mist, sky, sun, mark, onSun)`, `@Composable fun Hills(heights: List<Float>, marked: Set<Int> = emptySet(), modifier: Modifier)` with heights from 0 to 1, `@Composable fun Landscape(modifier: Modifier)`, `enum class Window { NARROW, LOW, MEDIUM, WIDE }`, `fun windowOf(width: Dp, height: Dp): Window`, and `Page(header, side, footer, content)` that puts `side` and `footer` in a right column when the window is `LOW`. `HomeState` gets `week: List<Int>` (seven, today last) and `again: List<String>`.

- [ ] **Step 1: Failing tests.** `ColorsTest`: every pair of the spec reaches its contrast, light and dark. `windowOf`: 360x740 `NARROW`, 740x360 `LOW`, 599 and 600, 839 and 840, a height of 479 and 480. `VoishyAppTest`: tabs at the bottom on a phone and at the side at 740x360 and 1040x760; no tabs on Record. `HomeScreenTest`: seven days have a text for TalkBack ("Sabtu, 5 latihan"); `Latih lagi` is absent when empty; at 200% every button can be reached.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement with `Canvas` and Material's `NavigationBar` and `NavigationRail`; no new library. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Draw all screens in light, dark, 200%, on its side and as a tablet, and compare with the pictures in the spec. Commit `feat(app): give the app the fjord look`.

### Task 5B: Record and result, `feat/v-26-fjord-practice`

**Files:** Change `RecordScreen.kt`, `ResultScreen.kt`, `SentenceText.kt`, `Samples.kt`. Create `components/WordCard.kt`, `text/SoundNames.kt`. Tests beside each.

**Interfaces:** Produces `fun soundName(sound: String): String?` for the 39 sounds of CMUdict without digits (`TH` gives "th", `NG` gives "ng"), `ResultState(sentence, attempt, meanings: Map<String, String>, canPlay: Boolean)`, and callbacks `onExample(text: String)` and `onYourVoice(word: Int)`. `SentenceText` gets `onWord: ((Int) -> Unit)?`.

- [ ] **Step 1: Failing tests.** All 39 sounds have a name, an unknown one gives `null`; the card opens on the first marked word and is absent if none is marked; a tap on another word changes it; an unmarked word names no weak sound and is never called right; no meaning leaves no empty line; words can be chosen with TalkBack; a sentence of 16 words fits or scrolls at 200%.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Draw as in 5A. Commit `feat(app): show each word as a hill`.

### Task 5C: Library and report, `feat/v-29-fjord-library`

**Files:** Change the screens in `articles`, `films` and `report`. Create `components/Cover.kt`. Tests beside each.

**Interfaces:** Produces `@Composable fun Cover(title: String, place: Int, modifier: Modifier)`.

- [ ] **Step 1: Failing tests.** Articles have one, two and three covers in a row at 360, 600 and 1040 dp, films two on a phone; a title of 40 letters at 200% is not cut; the 12 weeks keep one text each for TalkBack; the button beside a weak word is announced with that word.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Draw as in 5A. Commit `feat(app): give films and articles their covers`.
- [ ] **Step 6: Stop.** Install on the phone, open scrcpy, send Nabiel screenshots of every screen, light and dark. Go on after his yes. Changes he asks for are made here.

---

## Pull request 5, `feat/v-29-content` (Task 6), then `feat/v-29-practice-data` and `feat/v-29-sources-and-report` (Task 7)

### Task 6: Articles and films in the app

**Files:** Create `app/src/main/assets/films.json`, `app/src/offline/assets/articles.json`, `data/{VoishyDatabase,Content}.kt`; from the kept branch the model download (`FetchModel`, `gradle/model.properties`) with the CMUdict licence. The TMDB code stays until Task 7. Test `data/ContentTest.kt`, `testOffline/.../ArticleWordsTest.kt`.

**Interfaces:** Produces the Room database `voishy.db`, version 1, schema exported to `app/schemas/`, tables `Film(slug PK, title, year, director, summary, place)`, `Article(id PK, title, level, place)`, `Sentence(article, number, text)`. `suspend fun Content.refresh()` copies a JSON file when its `version` differs from the saved one, in one transaction with that version, which is in the table `CopiedFile(name PK, version)`. Later tasks add tables to version 1 until the first release.

- [ ] **For the word card:** `app/src/main/assets/meanings.json`, one short Indonesian meaning for every word of the eight articles, written by us and checked by Nabiel. The test fails if a word has none.
- [ ] **Step 1: Failing tests.** `ContentTest`: 12 films with the titles of the spec; `refresh()` twice changes nothing; a new version replaces content. `ArticleWordsTest`: 8 articles, two each of A1, A2, B1 and B2, with 5 to 10 sentences; each sentence has 3 to 16 words and every word is in `voishy-words.txt`.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Write the texts ourselves, about speaking up in daily life. Look up the Letterboxd average of each film; report any below 3.5 and any that could not be read.
- [ ] **Step 4:** Implement. Tests PASS. Commit `feat(app): add articles and films`.

### Task 7: Sources, practice and report

**Files:** Create `data/{ArticleSource,ReportSource,Settings}.kt`, `offline/data/{LocalArticles,LocalReport}.kt`, `offline/di/ModeModule.kt`, `online/di/ModeModule.kt` (every answer `NO_SERVER` until Task 12), `ui/screen/report/ReportViewModel.kt`, `ui/screen/onboarding/OnboardingViewModel.kt`; from the kept branch `VoishyApplication.kt`, the manifests, `no_transfer.xml` and `ManifestTest.kt`. Change `ArticleViewModel`, `HomeViewModel` and `MaterialsViewModel` (moved to `ArticlesViewModel`) to Hilt. Delete the TMDB code with its responses, Coil, `Injection.kt`, `ViewModelFactory.kt`, `ArticleRepository.kt`, `data/network/`, `NoServerTest.kt`. Tests beside each.

**Interfaces:** Produces:

```kotlin
sealed interface Loaded<out T> { data class Ready<T>(val value: T) : Loaded<T>; data class Not(val why: Trouble) : Loaded<Nothing> }
interface ArticleSource { suspend fun all(): Loaded<List<ArticleTitle>>; suspend fun one(id: Int): Loaded<ArticleText> }
interface ReportSource {
    suspend fun remember(from: SentenceRef?, scored: Attempt.Scored)   // does nothing online: the server did it
    suspend fun report(): Loaded<Report>
    suspend fun erase(): Trouble?                                      // null: done
}
data class Report(val practices: Int, val finished: Set<Int>, val weeks: List<Week>, val words: List<WeakWord>)
data class Week(val start: LocalDate, val practices: Int, val score: Double?)
data class WeakWord(val word: String, val score: Double, val times: Int)
fun <T> List<T>.ofDay(day: LocalDate): T?                              // this[epochDay mod size]
```

Tables `Practice(id, at, score, article?, sentence?)`, where `sentence` is the text in the article, and `PractisedWord(practice, word, score)`.

- [ ] **Content first:** screens wait for the first `Content.refresh()`, so that they never show an empty list. An error there must not close the app.
- [ ] **For the home screen:** table `Day(date PK, practices)`, written in both builds after each `Scored`, keeps seven days and is emptied by `erase()`. `Latih lagi` joins the weakest words of the report with the first sentence of an article that has the word. Tests: midnight in the phone's time zone; a word without a sentence is left out.
- [ ] **Step 1: Failing tests** for `LocalReport`: 12 weeks that start on Monday in the phone's time zone, also over New Year; a week without practice has `score == null`; a word with an average of 5.9 is listed and 6.0 is not; at most 10, lowest first; a typed text counts as practice but not its words; an article is finished when each current sentence was scored; `erase()` empties practices and journal and keeps articles and films.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement and connect the ViewModels. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): keep practices and report them`. Reviewer, then ask to push.

---

## Pull request 6, `feat/v-30-film-journal`

### Task 8: Film journal

**Files:** Create `data/Journal.kt`, `ui/screen/films/{FilmViewModel,EntryViewModel}.kt`. Tests beside each.

**Interfaces:** Produces table `Entry(id, film, watchedOn, stars?, review, spokenScore?)` and the DAO `Journal { suspend fun of(film: String): List<Entry>; suspend fun one(id: Long): Entry?; suspend fun save(entry: Entry); suspend fun delete(id: Long); suspend fun spoken(id: Long, review: String, average: Double) }`. The screens read again when the user comes back, as all others do.

- [ ] **From Task 7:** `erase()` in both builds also empties the journal. `FilmsViewModel` exists already. A new table in version 1 of the database: uninstall the app from the phone before installing. After the first release, only migrations.
- [ ] **Step 1: Failing tests:** two entries for one film, newest date first; a new version of the content leaves entries alone; changing the review clears `spokenScore`, changing the stars does not; `spoken` for a review that changed meanwhile saves nothing; the text in the form survives turning the phone; reviews `"   "`, `"😀"`, `"42"` and `"Filmnya bagus sekali"` can be saved, and Bacakan is off for the first two, which have no words.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): keep a film journal`. Reviewer, then ask to push.

---

## Pull request, `feat/v-28-example-voice`

### Task 8A: Hear an example

**Files:** Create `recording/ExampleVoice.kt`; change `AndroidManifest.xml` (`<queries>` with `android.intent.action.TTS_SERVICE`) and the ViewModels of home and result. Test `ExampleVoiceTest.kt`.

**Interfaces:** Produces the ViewModel `ExampleVoice { val missing: StateFlow<Boolean>; fun say(text: String); fun stop(); fun close() }`, one for all screens. The engine starts with the first example. `VoishyApp` stops it when the screen changes.

- [ ] **Step 1: Failing tests.** Of several English voices only one that needs no network and has no `KEY_FEATURE_NOT_INSTALLED` is chosen, US before others; none gives `MISSING`; `say` stops the running example; opening Record stops it, so that the microphone does not hear it; the engine is shut down with the app.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement with `TextToSpeech`. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): read an example aloud`.

---

## Pull request 7, `feat/v-28-record`

### Task 9: From text and numbers to sounds

**Files:** Create `offline/scoring/{Dictionary,Aligned,PhoneModel}.kt`. Test `testOffline/.../{DictionaryTest,AlignmentTest}.kt` with a copy of `voishy-check.json` in `testOffline/resources`.

**Interfaces:** Produces `class Dictionary(lines: Sequence<String>) { fun sounds(word: String): List<String>? }`, `class Aligned(val spans: List<IntRange>, val doubt: List<FloatArray>)`, `fun align(logProbs: Array<FloatArray>, targets: IntArray): Aligned?`, and `PhoneModel`, which reads `voishy-phone.json` and gives `flagAt`, `refuseBelow` and the `SoundPlace` of each sound.

- [ ] **Step 1: Failing tests:** the five cases give the same spans, and doubt within 1e-4; `null` with too few rows; "weather" gives `W EH1 DH ER0`; the sentence of `voishy-check.json` gives exactly its `sounds` (exact name first, then without the digit); "Let’s" is found; "blorpt" gives `null`.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement the best CTC path over `2n + 1` states (blank, sound, blank, …) with log values, as `torchaudio.functional.forced_align` does. Doubt per sound: mean of its log value in the span; mean of that minus the best non-blank log value; span length times 0.02.
- [ ] **Step 4:** Expected: PASS. Commit `feat(scoring): find the sounds in a recording`.

### Task 10: Recording

**Files:** Create `recording/Recorder.kt`, `scoring/Scorer.kt`; `ui/screen/voice/PracticeViewModel.kt`. Test `ui/screen/voice/PracticeViewModelTest.kt`.

**Interfaces:** Produces:

```kotlin
interface Recorder { fun record(): Flow<Piece> }            // releases the microphone when collection ends
data class Piece(val samples: ShortArray, val loudness: Float)
class MicrophoneBusy : Exception()
interface Scorer {
    suspend fun check(text: String): Attempt?               // UnknownWords or Failed(NO_SERVER), known before the recording
    suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt
}
```

- [ ] **As built:** one screen and one `PracticeViewModel` for each visit (`PracticeScreen.kt`), in place of the routes for record and result. `WithMicrophone.kt` asks for the permission. Going to the background ends a recording, and coming back starts it again. In two branches: `feat/v-28-microphone` and `feat/v-28-record`.
- [ ] **From Task 8:** Bacakan does nothing yet (`onRead` in `VoishyApp.kt`). It opens a session over `cutIntoSentences(review)` and ends with `Journal.spoken`, with the review that was read.
- [ ] **From Task 7:** after `Scored` call both `ReportSource.remember` and `Days.count`. `PracticeViewModel` has the sentence already. Recording and result need one shared ViewModel for the samples. `Samples` goes.
- [ ] **Loudness:** it changes many times a second. Take it out of `RecordState`, pass it as `loudness: () -> List<Float>` and read it only where the hills are drawn, so that the page is not built again for each value.
- [ ] **For Suara Anda:** the samples stay in the ViewModel until the user leaves the result. A word is played from its place in the recording, so `WordScore` gets `from` and `to` in samples: offline from the alignment (Task 11). The server does not send them, so online the whole recording is played. Tests: leaving empties the samples; recording again stops the playback.
- [ ] **Step 1: Failing tests** with a fake recorder and scorer: stops by itself at 14 s with `TooLong` and without a call to the scorer; less than 0.5 s gives `Unclear` without a call to the scorer; leaving the screen ends the recording; an answer that comes after leaving or after "Kalimat berikutnya" is dropped and not remembered; turning the phone keeps the recording; `MicrophoneBusy` shows its text; only `Scored` calls `remember`; the average of a review is saved only when every sentence was scored or skipped in this visit, with the last score of each; with all sentences skipped nothing is saved; the reviews "42" and "Filmnya bagus sekali" name their unknown words before the microphone opens.
- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement with `AudioRecord` and source `VOICE_RECOGNITION`. The session, its samples and the running score live in the ViewModel. Until Tasks 11 and 12 the builds bind a scorer that answers `Failed(MODEL)` and `Failed(NO_SERVER)`. **Step 4:** Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): record a sentence`. Reviewer, then ask to push.

---

## Pull request 8, `feat/v-47-offline-scoring`

### Task 11: Score on the phone

**From Task 10:** `PhoneScorer` has `check` and gets the networks here, in place of a new `OnnxScorer`. It loads them at the first score, so there is no `ScorerState` or `prepare()`: an error gives `Failed(MODEL)`, and Ulangi tries again. `WordScore.samples` is the place of the word, with a little room on both sides.

**Files:** Modify `offline/scoring/PhoneScorer.kt`. Test `testOffline/.../PhoneScorerTest.kt`, `androidTestOffline/.../PhoneScoreTest.kt`.

**Interfaces:** `PhoneScorer.score` stays the same and runs behind one `Mutex`.

- [ ] **As built:** ONNX Runtime for the laptop has the same classes, so `OnnxNetworksTest` runs the real model without a phone (0.002 of the file; skipped with `voishy.model=false`). The tolerance of `PhoneScoreTest` is 0.6 and 1.5, because 25 changes of the last input digit alone moved the tones by up to 0.27 and 1.1. The offline APK is only for `arm64-v8a` and has 375 MB. The networks are loaded for the first recording, not after the first screen. `PhoneScoreTest` does not check the doubt, the test on the laptop does.
- [ ] **Telemetry:** the library of ONNX Runtime 1.32 asks for the internet and reports its use to Microsoft. The offline manifest removes both permissions and its provider, and `ORT_DISABLE_TELEMETRY` is set before the library is loaded. Look at the merged manifest again after each update.
- [ ] **Step 1: Failing tests.** Unit, with fake networks: word scores are stretched so that `flag_at` becomes 6 and 10 stays 10; below `refuse_below` gives `Unclear`; an exception or `OutOfMemoryError` while loading gives `Failed(MODEL)`, and the next score loads again; in the app, the example and Suara Anda can be heard from the result, and Ulangi stops them; two calls run one after the other. On the phone: the artificial sound of `voishy-check.json` gives the mean of the first doubt column, before it is multiplied, within 0.3 of `doubt`, the total within 0.3 and each word within 0.6 of the file (the processors round differently).
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3: Implement.** Map the asset with `openFd` and `FileChannel.map`, and give the buffer to `OrtEnvironment.createSession(ByteBuffer, options)`, so that the file is not copied to storage. If that peaks above 1.5 GB, copy the file once, open it by path, and ask for 400 MB of free space first. 4 threads, `setCPUArenaAllocator(false)`. The offline debug APK had 376 MB before ONNX Runtime, so set `packaging.jniLibs.useLegacyPackaging = true` to compress its library. Doubt columns are multiplied by 0.1, 0.1 and 1. Load after the first screen is shown; close on `onTrimMemory` in the background when nothing runs.
- [ ] **Step 4:** Unit tests, then `./gradlew connectedOfflineDebugAndroidTest`. Expected: PASS.
- [ ] **Step 5: Measure on the phone** (moved to Task 13A) with a release-like build: 5 s in at most 10 s, peak (`VmHWM`) at most 1.5 GB, APK at most 400 MB. Then Nabiel reads three sentences, one of them wrong on purpose, and the results are written into the pull request. No recording is kept.
- [ ] **Step 6:** Commit `feat(scoring): score on the phone`. Reviewer, then ask to push.

---

## Pull request 9, `feat/v-27-online-build`

### Task 12: Talk to the server

**Files:** Create `online/server/{ServerApi,Account,ServerScorer,ServerArticles,ServerReport,Wav}.kt`; modify the online `ModeModule.kt`. Test `testOnline/.../{AccountTest,ServerScorerTest,WavTest}.kt` with MockWebServer.

**Interfaces:** Consumes `cloud_computing/openapi.json` and `docs/android.md`, sections 2, 5 and 6. Produces the online versions of `Scorer`, `ArticleSource` and `ReportSource`.

- [x] **From Task 7:** `SentenceRef.number` starts at 0, the server's numbers at 1. `sentencesWith` asks for the articles one by one until each weak word has a sentence. It asks at most once for each article while the app is open. A new `load()` of a ViewModel cancels the one before, so that a late error does not replace good content. `NoServer` goes. The onboarding tries a sentence only if there is a server address. `AboutScreen` shows why nothing was erased.
- [x] **From the review of Task 5:** `ArticlesScreen` and `ReportScreen` need a button to try again (`onRetry`), and the question before "Hapus semua data saya" must name the account on the server.
- [x] **Step 1: Failing tests:** an empty `BuildConfig.SERVER` gives `NO_SERVER` without a request; two first requests at once register once; `device_unknown` registers again and repeats once; `invalid_request` at registration switches to a random UUID; `server_busy` repeats after `Retry-After`, at most twice, then `BUSY`; `unknown_words`, `recording_unclear`, `too_many_requests`, `device_blocked`, `not_found`, a 503 without JSON and no connection each give their `Attempt` or `Trouble`; a review is sent without `article` and `sentence`; the WAV header is right for 2 samples; `erase()` with an account but no connection deletes nothing on the phone; without an account it deletes the phone's data and sends nothing; the key never appears in a log line.
- [x] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement, read timeout 60 s. **Step 4:** Expected: PASS.
- [ ] **Step 5:** (On the laptop the code of the app did all of this against the fake server; the phone is left.) Start the fake server (`compose.fake.yaml`), add two published articles through `manage.py shell`, and use the online build on the phone (moved to Task 13A): register, read an article, see every third word marked, see the report, delete the account. Then stop the containers that this step started.
- [ ] **Step 6:** Commit `feat(app): use the server in the online build`. Ask to push.
- [ ] **Step 7:** Small pull request in `cloud_computing`: `docs/android.md` points to this app in place of its uncompiled example.

---

## Pull request 10, `chore/v-33-release`

### Task 13: Signed release builds

**Files:** Create `.github/workflows/release.yml`, `docs/release.md`, `app/src/main/keepRules/voishy.keep` (the place that AGP 9.3 and newer use for keep rules); modify `app/build.gradle.kts`, `README.md`.

- [x] **Licence of the model:** the APK also has the text of Apache 2.0, which the model needs, and in the offline build the MIT text of ONNX Runtime.
- [x] **Step 1:** Release builds are shrunk by R8, keep `ai.onnxruntime.**`, and are signed only if the four values `VOISHY_KEYSTORE`, `VOISHY_KEYSTORE_PASSWORD`, `VOISHY_KEY`, `VOISHY_KEY_PASSWORD` are present.
- [ ] **Step 2:** `.claude/settings.json` stops Claude from writing workflows, so Claude puts the text in the pull request and Nabiel adds the file. `release.yml` on tags `v*`: all tests, both `assemble<Flavor>Release`, `apksigner verify`, SHA-256 sums, and a **draft** pre-release. It fails if the offline APK is above 400 MB or has the `INTERNET` permission.
- [x] **Step 3:** `docs/release.md`: Nabiel makes the key with `keytool`, keeps a copy outside the laptop, and enters the four secrets on GitHub himself. Losing the key means that nobody can update the app.
- [ ] **Step 4:** (Moved to Task 13A.) Install both release builds on the phone, signed with a throwaway key, and go through every screen once, also in flight mode for offline. Expected: no crash, and "Server belum tersedia" in the online build.
- [ ] **Step 5:** (Done without the screenshots, which come from the phone in Task 13A.) Check that no unused file, string or library of 2023 is left. README: what it is, before and after, screenshots, how the score is made, what the beta cannot do, how to build, licences.
- [ ] **Step 6:** Commit `chore(app): build signed releases`. Ask to push.

### Task 13A: Everything on the phone

Nabiel decided on 2026-12-29 that all checks on the phone come together at the end, before the first release. Uninstall the old app first. Findings are fixed before Task 14.

- [ ] **Task 7 and 8:** films, articles, report and journal with real use; turn the phone; close the app from the background and open it again; TalkBack; large text.
- [ ] **Task 8A:** an example is heard in flight mode; without an English voice "Buka pengaturan" opens the right page.
- [ ] **Task 10:** record, cancel, stop at 14 seconds, another app that uses the microphone; the example is quiet before the microphone opens; the microphone switched off in the quick settings; the permission dialog closed without an answer; TalkBack: is the start of the recording and the result announced, and does TalkBack speak into the microphone?
- [ ] **Task 11, Step 5:** `connectedOfflineDebugAndroidTest`; does a second practice wait long if the first was left while scoring (then stop it with `RunOptions.setTerminate`); peak memory, which decides whether the listening network is copied to storage; say nothing for the one word "Nice." next to a fan; speed, memory, size, and three sentences read by Nabiel.
- [ ] **Task 12, Step 5:** the online build with the fake server on the laptop.
- [ ] **Task 13, Step 4:** both release builds, every screen once.

### Task 14: First release

- [ ] **Step 1:** Nabiel makes the key and the secrets, and pushes the tag `bangkit-2023`.
- [ ] **Step 2:** Ask, then push the tag `v2.0.0-beta1`. Expected: a draft with two APKs.
- [ ] **Step 3:** Install the offline APK from the draft on the phone and score one sentence in flight mode.
- [ ] **Step 4:** Nabiel publishes the draft. Update `HANDOVER.md` and the backlog.
