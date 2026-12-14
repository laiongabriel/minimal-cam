package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class LensMathTest {
    @Test
    fun `fator da ultrawide usa lente e sensor`() {
        val factor = relativeZoomFactor(
            mainFocalLength = 5.54f,
            mainSensorWidth = 8.16f,
            ultrawideFocalLength = 1.74f,
            ultrawideSensorWidth = 4.48f,
        )

        assertEquals(0.57f, factor!!, 0.01f)
        assertEquals("0,6×", formatZoomFactor(factor, Locale.forLanguageTag("pt-BR")))
        assertEquals("0.6×", formatZoomFactor(factor, Locale.US))
    }

    @Test
    fun `dados invalidos nao geram fator`() {
        assertNull(relativeZoomFactor(0f, 8.16f, 1.74f, 4.48f))
        assertNull(relativeZoomFactor(5.54f, 0f, 1.74f, 4.48f))
    }
}
