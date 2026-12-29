package com.capstonebangkit.voishy.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundNamesTest {
    private val sounds = (
        "AA AE AH AO AW AY B CH D DH EH ER EY F G HH IH IY JH K " +
            "L M N NG OW OY P R S SH T TH UH UW V W Y Z ZH"
        ).split(" ")

    @Test
    fun `each sound of the dictionary has a short name`() {
        assertEquals(39, sounds.size)
        for (sound in sounds) {
            assertEquals(sound, true, soundName(sound)?.matches(Regex("[a-z]{1,2}")))
        }
        assertEquals("th", soundName("TH"))
        assertEquals("ng", soundName("NG"))
        assertEquals("k", soundName("K"))
    }

    @Test
    fun `an unknown sound has no name`() = assertNull(soundName("QQ"))
}
