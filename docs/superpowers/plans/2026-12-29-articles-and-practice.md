# Whole Articles and Everyday Practice Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Articles read like articles and can be practised in place; Latihan gets everyday sentences with a US, UK or Australian flavour.

**Architecture:** Both kinds of text stay in the tables `Article` and `Sentence`, told apart by a new `kind`. Scores, "Latih lagi", the report and the route `record/{article}/{number}/{of}` therefore keep working. The recording screen shows the whole article around the sentence if the text has paragraphs.

**Tech Stack:** Kotlin, Compose, Room, Hilt, DataStore, as in `gradle/libs.versions.toml`. No new library.

**Spec:** `docs/superpowers/specs/2026-12-29-articles-and-practice-design.md`, approved by Nabiel on 2026-12-29. Its picture is not in this repository. Update `docs/specs/app.md` (Latihan, Artikel, Meanings) in the task that changes each part.

**When:** after Task 11 of `2026-12-29-android-app.md`, before Task 13A. Start from the last branch of the stack at that time and read `VoishyApp.kt`, `PracticeViewModel.kt` and `RecordScreen.kt` again: this plan was written against `feat/v-28-record`.

## Global Constraints

- All rules of `CLAUDE.md` and the Global Constraints of `2026-12-29-android-app.md` apply. Above 400 new lines a separate reviewer reads the branch. Ask Nabiel before each push.
- One recording is at most 14 seconds, one sentence at most 30 words. Our sentences have 3 to 20 words.
- Each word of our texts is in `voishy-words.txt`. *arvo*, *brekkie*, *cuppa*, *ute*, *thongs* and *capsicum* are not.
- An unmarked word is never called right. A score always says "beta". No red.
- The 2023 speech is shown only in the museum, without a changed word. The new articles are never called articles of 2023.
- App text is Indonesian by default and English in `values-en/`. Articles, sentences and titles are always English.
- A phone in English has no meanings, so it has no underlined words and no popup.
- Database version 1 changes again: allowed only before the first release. Uninstall the app from the phone first.

## Review Focus

- A hard word next to a comma, with a capital, or twice in one article: only the first place is underlined, and the punctuation is not. (Task 2)
- Large text or a phone on its side: the popup and its button stay in reach, and the highlighted sentence is not hidden behind the buttons. (Tasks 2 and 3)
- The user stops at sentence 9 and returns, also after Android closed the app: practice goes on at the first sentence without a score. (Task 3)
- An article from the server without paragraphs or hard words: shown as one paragraph, still possible to practise. (Task 1)
- UK is chosen and the phone has no British voice: another installed English voice reads, without an error. (Task 5)

---

## Pull request A, `feat/v-29-whole-articles`

If it has more than about 1,000 new lines, make two: Tasks 1 and 2, then Task 3.

### Task 1: Articles with paragraphs and hard words

**Files:** Modify `data/{VoishyDatabase,Content,Sources,Practices}.kt`, offline `LocalArticles.kt`, `src/offline/assets/articles.json`, `src/main/assets/meanings.json`. Test `ContentTest`, `ArticleWordsTest`, `LocalReportTest`.

**Interfaces, produces:**

```kotlin
enum class Kind { ARTICLE, MUSEUM, THEME }
data class Article(id: Int, title: String, level: String, place: Int, kind: Kind = Kind.ARTICLE)
data class Sentence(article: Int, number: Int, text: String, paragraph: Int = 0)
@Entity(primaryKeys = ["article", "word"])
data class HardWord(val article: Int, val word: String, val meaning: String, val note: String)
data class ReadSentence(val text: String, val score: Double?, val paragraph: Int = 0)
data class ArticleText(title, level, sentences, place, kind: Kind = Kind.ARTICLE, hard: List<HardWord> = emptyList())
```

`articles.json`, version 2: `{"id", "title", "level", "kind"?, "paragraphs": [["…", "…"]], "hard": [{"word", "meaning", "note"}]}`. A missing `kind` is `ARTICLE`. `number` counts through the whole article from 0.

- [ ] **Step 1: Move the 53 sentences out of the way.** Copy the current eight texts to `src/offline/assets/themes.json` in their old form. Nothing reads the file until Task 4.
- [ ] **Step 2: Failing tests.** `ContentTest`: two paragraphs of two sentences give numbers 0 to 3 and paragraphs 0, 0, 1, 1; a broken new version keeps the old hard words too. `LocalReportTest`: `one(id)` gives paragraphs and hard words together with the last scores. `ArticleWordsTest`, on the real file:

```kotlin
assertEquals(listOf("A1","A1","A2","A2","B1","B1","B2","B2"), articles.filter { it.kind == ARTICLE }.map { it.level })
assertEquals(1, articles.count { it.kind == MUSEUM })
// words per level, all paragraphs together
mapOf("A1" to 70..100, "A2" to 100..140, "B1" to 140..200, "B2" to 200..260)
// each article: at least 2 paragraphs, 5..10 hard words, each hard word occurs in its text
// each sentence 3..20 words; every word is in voishy-words.txt
// the museum's sentences joined by a space equal SPEECH, a constant in the test copied from VoiceScreen.kt in d299246
```

- [ ] **Step 3:** Run `./gradlew -Pvoishy.model=false testOfflineDebugUnitTest --tests '*ContentTest' --tests '*ArticleWordsTest' --tests '*LocalReportTest'`. Expected: FAIL to compile.
- [ ] **Step 4: Implement**, then write the texts. Eight new articles about speaking with other people, on the same eight subjects as now, as real stories or advice and not as loose lines. Ids 11 to 18, museum 19 with the title "The speech of 2023" and an empty level. The speech has seven sentences in two paragraphs, as in the picture.
- [ ] **Step 5: Meanings.** `meanings.json` keeps the words of `themes.json`. A hard word gets its meaning from the article. Other article words may have none: the word card then shows none, as it does already. Change the test: every word of `themes.json` has a meaning and none is left over.
- [ ] **Step 6:** Run the same tests. Expected: PASS. Write the new texts, hard words and notes to `I:\_revamp\bangkit-voishy\isi-untuk-diperiksa.md` for Nabiel, in place of the old articles.
- [ ] **Step 7:** Commit `feat(app): write whole articles with hard words`.

### Task 2: Read an article

**Files:** Create `components/Passage.kt`. Modify `ui/screen/articles/{ArticleScreen,ArticlesScreen}.kt`, `VoishyApp.kt`, both `strings.xml`. Test `PassageTest`, `ArticleScreenTest`.

**Interfaces, produces:**

```kotlin
/** The paragraphs. With [active] that sentence is highlighted and hard words are plain text. */
@Composable fun Passage(
    sentences: List<ReadSentence>, hard: List<HardWord>, active: Int? = null,
    onWord: (HardWord) -> Unit = {}, onSentence: ((number: Int) -> Unit)? = null)
fun minutesToRead(words: Int): Int            // words / 150, rounded up, at least 1
@Composable fun ArticleScreen(article: ArticleText, onSay: (String) -> Unit, onRecord: (number: Int) -> Unit)
```

- [ ] **Step 1: Failing tests.** `minutesToRead`: 0 gives 1, 150 gives 1, 151 gives 2. `PassageTest` with the text "Although it rained, we went. I was late, although I ran." and the hard word `although`: one link, over "Although" only. On an English phone: no link. `ArticleScreenTest`: "Belum dibaca" does not exist; a tap on a hard word shows its meaning and note; Dengar calls `onSay` with the word; back closes the popup and not the article; with `fontScale = 2f` on `w740dp-h360dp-land` the button Dengar is displayed; the museum shows its story and the label "Museum Voishy".
- [ ] **Step 2:** Run with `--tests '*PassageTest' --tests '*ArticleScreenTest'`. Expected: FAIL to compile.
- [ ] **Step 3: Implement.** Words are `LinkAnnotation.Clickable` with a dotted underline drawn behind the text or, if that needs more than a few lines, a plain underline. TalkBack then offers them as links. The popup is a `Popup` at the bottom with `focusable = true`, so back and a tap outside close it. Under the title: "B2 · 2 menit baca". The story of the museum is `R.string.museum_story`:
  - Indonesian: "Pada 2023, setiap pengguna Voishy membaca pidato ini untuk melawan rasa malu berbicara. Ponsel hanya menebak kata-katanya. Sekarang Anda bisa melatihnya kalimat demi kalimat."
  - English: "In 2023, every user of Voishy read this speech to fight the shyness of speaking. The phone only guessed the words. Now you can practise it sentence by sentence."
- [ ] **Step 4:** Run the same tests. Expected: PASS. Look at pictures in light, dark, tablet and on its side.
- [ ] **Step 5:** Commit `feat(app): show articles as articles`.

### Task 3: Practise inside the article

**Files:** Modify `ArticleScreen.kt`, `ui/screen/voice/{PracticeViewModel,PracticeScreen,RecordScreen}.kt`, `VoishyApp.kt`, both `strings.xml`. Test `ArticleScreenTest`, `PracticeViewModelTest`, `RecordScreenTest`, `VoishyAppTest`.

**Interfaces:** Consumes `Passage`. Produces `PracticeState.passage: List<ReadSentence>` and `RecordState.passage: List<ReadSentence>`, both empty for a theme, a review and the onboarding.

- [ ] **Step 1: Failing tests.**
  - `ArticleScreenTest`: "Latih per kalimat" highlights the first sentence without a score, or the first if all have one, and shows "Kalimat 3 dari 14", Rekam, Contoh and "Kembali baca"; a tap on another sentence highlights that one; Rekam calls `onRecord` with its number; "Kembali baca" brings the hard words back; back does the same and does not close the article; the mode survives `StateRestorationTester`.
  - `RecordScreenTest`: with a passage the whole text exists, the active sentence is marked as selected for TalkBack, and with a long article it is displayed for the last number too; without a passage the large sentence stays.
  - `PracticeViewModelTest`: an article fills `passage`, a review does not; after `next()` the passage stays and `number` grows.
  - `VoishyAppTest`: article, "Latih per kalimat", Rekam, cancel, and the same article is there again.
- [ ] **Step 2:** Run with `--tests '*ArticleScreenTest' --tests '*RecordScreenTest' --tests '*PracticeViewModelTest' --tests '*VoishyAppTest'`. Expected: FAIL.
- [ ] **Step 3: Implement.** The highlight is `Voishy.colors.mark` behind the sentence, the other sentences are `soft`. `RecordScreen` scrolls to the active sentence. The word-by-word pace is only for the large sentence. After each result "Berikutnya" goes on inside the article, as now.
- [ ] **Step 4:** Run the same tests. Expected: PASS. Then the full CI command and gitleaks.
- [ ] **Step 5:** Commit `feat(app): practise a sentence inside its article`. Reviewer, then ask to push.

---

## Pull request B, `feat/v-28-everyday-practice`

### Task 4: Everyday sentences in Latihan

**Files:** Modify `Sources.kt`, `Content.kt`, `VoishyDatabase.kt`, offline `LocalArticles.kt`, online source, `themes.json`, `ui/screen/home/{HomeViewModel,HomeScreen}.kt`, `VoishyApp.kt`, both `strings.xml`. Test `ContentTest`, `ArticleWordsTest`, `LocalReportTest`, `HomeViewModelTest`, `HomeScreenTest`.

**Interfaces, produces:**

```kotlin
enum class Region { US, UK, AUS }
data class Article(…, region: Region? = null)          // null: for all three
interface ArticleSource {
    suspend fun all(): Loaded<List<Article>>           // articles and the museum, never themes
    suspend fun themes(region: Region): Loaded<List<Article>>   // of this region and of all
    suspend fun one(id: Int): Loaded<ArticleText>      // any kind
}
class HomeViewModel { fun load(); fun another() }
```

`themes.json`: `{"version", "themes": [{"id", "title", "region"?, "sentences": […]}]}`, ids from 101, kind `THEME`, level empty, one paragraph. It has its own row in `CopiedFile`: a new version of one file must not delete the texts of the other.

- [ ] **Step 1: Failing tests.** `ContentTest`: a new version of `themes.json` leaves the articles alone, and the other way round. `LocalReportTest`: `all()` has no theme; `sentencesWith` finds a word that only a theme has; a finished theme is not named in the report. `HomeViewModelTest`: the theme of the day is `themes.ofDay(today)`; `another()` gives the next sentence and after the last one the first of the next theme; `load()` after a recording keeps the chosen sentence on the same day. `HomeScreenTest`: "Kalimat lain" calls `onAnother`; the title of the theme is above the sentence.
- [ ] **Step 2:** Run these tests. Expected: FAIL to compile.
- [ ] **Step 3: Implement.** `SESSION` goes. Rekam opens `Record.of(sentence, theme size)`, so "Berikutnya" goes on to the end of the theme. `sentencesWith` searches `themes` first, then `all`. The online build has no everyday sentences: `themes` returns the same as `all` there, and Task 12 of the app plan keeps that.
- [ ] **Step 4:** Run the same tests in both builds. Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): practise everyday sentences`.

### Task 5: US, UK and Australia

**Files:** Modify `data/Settings.kt`, `recording/ExampleVoice.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `PracticeViewModel.kt`, `PracticeScreen.kt`, `VoishyApp.kt`, `themes.json`, `meanings.json`, both `strings.xml`. Test `SettingsTest`, `ExampleVoiceTest`, `HomeViewModelTest`, `HomeScreenTest`, `ArticleWordsTest`.

**Interfaces, produces:**

```kotlin
suspend fun Settings.region(): Region                  // US if nothing or something unknown is stored
suspend fun Settings.saveRegion(region: Region)
fun ExampleVoice.say(text: String, region: Region = Region.US)
internal fun choose(voices: Collection<Voice>, region: Region): Voice?   // region, then US, then any English
class HomeViewModel { fun choose(region: Region) }
```

- [ ] **Step 1: Failing tests.** `SettingsTest`: default US; UK is kept; the stored text "XX" gives US. `ExampleVoiceTest`: UK takes `en-GB` and the three-letter `eng-GBR` before `en-US`, also if the American voice is better; without a British voice the American one; AUS likewise with `AU` and `AUS`; two calls with another region change the voice. `HomeViewModelTest`: `choose(UK)` stores the region and shows only themes of UK and of all. `HomeScreenTest`: three choices, one selected for TalkBack; the note is shown; without regional themes, as in the online build, the choice is hidden. `ArticleWordsTest`: each region has two themes of five sentences on the same two situations, and all words are in the dictionary.
- [ ] **Step 2:** Run these tests. Expected: FAIL to compile.
- [ ] **Step 3: Implement.** The voice region is the stored one for a theme and US for articles, reviews and the onboarding. Notes, below the choice:
  - Indonesian: "Skor beta memakai pengucapan Amerika."
  - English: "The beta score uses American pronunciation."
- [ ] **Step 4: Write 30 sentences:** the situations "Finding your way" and "Ordering food", five sentences each for US, UK and AUS, with the usual word of the country (elevator, lift; takeout, takeaway; sidewalk, pavement, footpath). Check each regional word in an online dictionary that names the region, and list the source next to it in `isi-untuk-diperiksa.md`. Avoid words that are said very differently, such as *bath*, *schedule* and *tomato*. No joke accents and no rude slang.
- [ ] **Step 5:** Run the tests, the full CI command and gitleaks. Expected: PASS.
- [ ] **Step 6:** Commit `feat(app): practise american, british and australian sentences`. Reviewer, then ask to push.

### For the phone, in Task 13A

- [ ] Tap a hard word with TalkBack, and choose a sentence with TalkBack.
- [ ] Practise the last sentence of the longest article in large text.
- [ ] Contoh in each region, with and without that voice installed.

## Backlog

- Score British and Australian pronunciation: more pronunciations per word, and a check of the model with such speakers.
- Words outside the dictionary: *arvo*, *brekkie*, *cuppa*, *ute*, *thongs*, *capsicum*.
- Paragraphs, hard words and everyday sentences from the server.
