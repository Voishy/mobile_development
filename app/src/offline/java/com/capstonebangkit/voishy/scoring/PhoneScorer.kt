package com.capstonebangkit.voishy.scoring

import android.content.Context
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.text.findWords
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Knows the words. The networks that score come later. */
@Singleton
class PhoneScorer @Inject constructor(@param:ApplicationContext private val context: Context) :
    Scorer {
    private val dictionary by lazy {
        context.assets.open("voishy-words.txt").bufferedReader().useLines(::Dictionary)
    }

    override suspend fun check(text: String): Attempt? = withContext(Dispatchers.IO) {
        findWords(text).map { it.text }.distinct().filter { dictionary.sounds(it) == null }
            .ifEmpty { null }?.let { Attempt.UnknownWords(it) }
    }

    override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt =
        Attempt.Failed(Trouble.MODEL)
}
