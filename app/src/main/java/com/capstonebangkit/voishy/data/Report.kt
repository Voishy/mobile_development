package com.capstonebangkit.voishy.data

import java.time.LocalDate

/** [finished] has the numbers of articles. [weeks] has the oldest first, [words] the lowest. */
data class Report(
    val practices: Int,
    val finished: Set<Int>,
    val weeks: List<Week>,
    val words: List<WeakWord>
)

/** [start] is a Monday. [score] is null without practice. */
data class Week(val start: LocalDate, val practices: Int, val score: Double?)

data class WeakWord(val word: String, val score: Double, val times: Int)
