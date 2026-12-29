package com.capstonebangkit.voishy.scoring

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.Reader

/** [token] is the column of a sound in what the first network gives, [index] its number for the
 * second. */
data class SoundPlace(val token: Int, val index: Int)

/** What `voishy-phone.json` says about the two networks. */
class PhoneModel(
    /** A word needs practice below this rating of 0 to 10. */
    @SerializedName("flag_at") val flagAt: Double,
    /** A recording is unclear if its mean doubt is below this. */
    @SerializedName("refuse_below") val refuseBelow: Double,
    private val sounds: Map<String, SoundPlace>
) {
    /** `AH0` has a place of its own. Other sounds share one for each stress. */
    fun place(sound: String): SoundPlace =
        sounds[sound] ?: sounds.getValue(sound.trimEnd('0', '1', '2'))

    companion object {
        fun read(json: Reader): PhoneModel = Gson().fromJson(json, PhoneModel::class.java)
    }
}
