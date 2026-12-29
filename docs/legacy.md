# The 2023 version

The Bangkit 2023 capstone team (CH2-PS580) built the first Android app here with Jetpack Compose. The code stays in the history of this repository, in commit [`d299246`](https://github.com/Voishy/mobile_development/tree/d299246).

What it did:

- Home and Materials showed articles from the team's Firebase server. Materials also showed top-rated films from TMDB.
- Voice asked the user to read one fixed speech. Android's own speech recognition turned the recording into text, and the app compared that text with the speech. It did not judge how a word was said.
- The result listed the recognised and the missing words.

What the refactoring changes, and why:

- The article server no longer works, see [its own page](https://github.com/Voishy/cloud_computing/blob/main/docs/legacy.md).
- A word counted as correct as soon as the phone could guess it.
- The API key for TMDB is written in the source. It is gone from `master`, but **it stays in the git history, so it must be treated as public**.
