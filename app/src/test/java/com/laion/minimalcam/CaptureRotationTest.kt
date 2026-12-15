package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Test

class CaptureRotationTest {
    @Test
    fun `rotacao da captura acompanha a orientacao do aparelho`() {
        assertEquals(0, captureRotationForOrientation(0))
        assertEquals(90, captureRotationForOrientation(90))
        assertEquals(180, captureRotationForOrientation(180))
        assertEquals(270, captureRotationForOrientation(270))
        assertEquals(0, captureRotationForOrientation(-360))
        assertEquals(90, captureRotationForOrientation(450))
    }
}
