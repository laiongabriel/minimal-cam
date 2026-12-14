package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GridStyleTest {
    @Test
    fun `aurea fica em 38 e 62 por cento`() {
        assertEquals(listOf(0.382f, 0.618f), GridStyle.GOLDEN.lineFractions)
    }

    @Test
    fun `desligada nao desenha linhas`() {
        assertTrue(GridStyle.OFF.lineFractions.isEmpty())
    }

    @Test
    fun `3x3 e 4x4 usam as fracoes certas`() {
        assertEquals(listOf(1f / 3f, 2f / 3f), GridStyle.THIRDS.lineFractions)
        assertEquals(listOf(0.25f, 0.5f, 0.75f), GridStyle.QUARTERS.lineFractions)
    }
}
