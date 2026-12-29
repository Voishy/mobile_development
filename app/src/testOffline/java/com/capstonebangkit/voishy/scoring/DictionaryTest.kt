package com.capstonebangkit.voishy.scoring

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.text.findWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** With the files of the model that are in the APK. */
@RunWith(RobolectricTestRunner::class)
class DictionaryTest {
    private val assets = ApplicationProvider.getApplicationContext<Context>().assets
    private val dictionary =
        assets.open("voishy-words.txt").bufferedReader().useLines(::Dictionary)
    private val model = assets.open("voishy-phone.json").bufferedReader().use(PhoneModel::read)

    private fun sounds(text: String) = findWords(text).map { dictionary.sounds(it.text) }

    @Test
    fun `gives the sounds of a word`() {
        assertEquals(listOf(listOf("W", "EH1", "DH", "ER0")), sounds("weather"))
        assertEquals(listOf(listOf("L", "EH1", "T", "S")), sounds("Let’s"))
    }

    @Test
    fun `does not know every word`() {
        for (word in listOf("blorpt", "42", "bagus", "", "weather W")) {
            assertNull(word, dictionary.sounds(word))
        }
    }

    @Test
    fun `gives the networks the numbers that the model release gives them`() {
        val check = Check.read()
        val places = sounds(check.text).flatMap { it!! }.map(model::place)
        assertEquals(check.sounds.map { SoundPlace(it[0], it[1]) }, places)
    }

    @Test
    fun `the model knows every sound of the dictionary`() {
        val names = assets.open("voishy-words.txt").bufferedReader().useLines { lines ->
            lines.flatMap { it.split(' ').drop(1) }.toSet()
        }
        names.forEach(model::place)
        assertEquals(8.308, model.flagAt, 0.001)
        assertEquals(-5.720, model.refuseBelow, 0.001)
    }
}
