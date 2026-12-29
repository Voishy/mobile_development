package com.capstonebangkit.voishy.scoring

import com.capstonebangkit.voishy.data.SentenceRef

interface Scorer {
    /** Why [text] cannot be scored, known before the user reads it. Null if nothing is known. */
    suspend fun check(text: String): Attempt?

    /** [samples] are 16-bit mono at 16 kHz. [from] is null for a text that is in no article. */
    suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt
}
