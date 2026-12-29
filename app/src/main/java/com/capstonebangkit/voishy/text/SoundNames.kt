package com.capstonebangkit.voishy.text

private val NAMES =
    mapOf(
        "AA" to "ah", "AE" to "ae", "AH" to "uh", "AO" to "aw", "AW" to "ow", "AY" to "ai",
        "DH" to "th", "EH" to "e", "EY" to "ei", "HH" to "h", "IH" to "i", "IY" to "ee",
        "JH" to "j", "OW" to "oh", "UH" to "u", "UW" to "oo"
    ) + "B CH D ER F G K L M N NG OY P R S SH T TH V W Y Z ZH".split(" ")
        .associateWith { it.lowercase() }

/** How a sound of CMUdict, without its digit, is shown to the user. Null if it is unknown. */
fun soundName(sound: String): String? = NAMES[sound]
