package com.capstonebangkit.voishy.scoring

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlignmentTest {
    @Test
    fun `finds the sounds where the model release finds them`() {
        val cases = Check.read().alignments
        assertEquals(5, cases.size)
        for (case in cases) {
            val found = align(case.log_probs, case.targets)
            assertEquals(case.spans?.map { it[0] until it[1] }, found?.spans)
            case.doubt?.forEachIndexed { sound, doubt ->
                assertArrayEquals(doubt, found!!.doubt[sound], 1e-4f)
            }
        }
    }

    @Test
    fun `finds nothing without rows or without sounds`() {
        assertNull(align(emptyArray(), intArrayOf(1)))
        assertNull(align(arrayOf(floatArrayOf(0f, -1f)), intArrayOf()))
    }
}
