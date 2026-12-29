package com.capstonebangkit.voishy.scoring

import com.google.gson.Gson

/** `voishy-check.json` of the model release: what our steps have to give. */
class Check(
    val text: String,
    val sounds: List<IntArray>,
    val doubt: Double,
    val total: Double,
    val words: List<Double>,
    val alignments: List<Case>
) {
    /** [spans] end before their second number. Without [spans] there are too few rows. */
    class Case(
        val log_probs: Array<FloatArray>,
        val targets: IntArray,
        val spans: List<IntArray>?,
        val doubt: List<FloatArray>?
    )

    companion object {
        fun read(): Check =
            checkNotNull(Check::class.java.getResourceAsStream("/voishy-check.json"))
                .bufferedReader().use { Gson().fromJson(it, Check::class.java) }
    }
}
