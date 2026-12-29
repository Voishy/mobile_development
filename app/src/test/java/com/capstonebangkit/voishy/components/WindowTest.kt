package com.capstonebangkit.voishy.components

import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.components.Window.LOW
import com.capstonebangkit.voishy.components.Window.MEDIUM
import com.capstonebangkit.voishy.components.Window.NARROW
import com.capstonebangkit.voishy.components.Window.WIDE
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowTest {
    private fun of(width: Int, height: Int) = windowOf(width.dp, height.dp)

    @Test
    fun `each size has its layout`() {
        assertEquals(NARROW, of(360, 740))
        assertEquals(LOW, of(740, 360))
        assertEquals(NARROW, of(599, 900))
        assertEquals(MEDIUM, of(600, 900))
        assertEquals(MEDIUM, of(839, 900))
        assertEquals(WIDE, of(840, 900))
        assertEquals(LOW, of(900, 479))
        assertEquals(WIDE, of(900, 480))
    }

    @Test
    fun `half of an upright phone has no room for two columns`() =
        assertEquals(NARROW, of(360, 340))
}
