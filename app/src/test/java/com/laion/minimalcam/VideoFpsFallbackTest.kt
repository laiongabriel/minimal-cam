package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoFpsFallbackTest {
    @Test
    fun `60 fps so aparece com AE e tamanho escolhido suportando`() {
        assertEquals(listOf(30, 60), videoFpsOptions(aeHas60 = true, maxFpsForSelectedSize = 60))
        assertEquals(listOf(30, 60), videoFpsOptions(aeHas60 = true, maxFpsForSelectedSize = 59))
        assertEquals(listOf(30, 60), videoFpsOptions(aeHas60 = true, maxFpsForSelectedSize = null))
        assertEquals(listOf(30), videoFpsOptions(aeHas60 = true, maxFpsForSelectedSize = 30))
        assertEquals(listOf(30), videoFpsOptions(aeHas60 = false, maxFpsForSelectedSize = 60))
    }

    @Test
    fun `bind em 60 fps tenta 30 fps antes de desistir`() {
        assertEquals(listOf(60, 30), videoBindFpsAttempts(60))
        assertEquals(listOf(30), videoBindFpsAttempts(30))
    }
}
