package com.laion.minimalcam

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrightPreviewTest {
    @Test
    fun `video 3x4 nao usa contraste mesmo com foto 9x16`() {
        assertFalse(
            usesBrightPreview(
                captureMode = CaptureMode.VIDEO,
                photoAspect = CaptureAspectRatio.WIDE,
                videoAspect = CaptureAspectRatio.STANDARD,
            ),
        )
    }

    @Test
    fun `video 9x16 usa contraste`() {
        assertTrue(
            usesBrightPreview(
                captureMode = CaptureMode.VIDEO,
                photoAspect = CaptureAspectRatio.STANDARD,
                videoAspect = CaptureAspectRatio.WIDE,
            ),
        )
    }

    @Test
    fun `foto full e 9x16 usam contraste`() {
        assertTrue(
            usesBrightPreview(
                captureMode = CaptureMode.PHOTO,
                photoAspect = CaptureAspectRatio.FULL,
                videoAspect = CaptureAspectRatio.STANDARD,
            ),
        )
        assertTrue(
            usesBrightPreview(
                captureMode = CaptureMode.PHOTO,
                photoAspect = CaptureAspectRatio.WIDE,
                videoAspect = CaptureAspectRatio.STANDARD,
            ),
        )
    }

    @Test
    fun `foto 3x4 e 1x1 usam a barra padrao`() {
        assertFalse(
            usesBrightPreview(
                captureMode = CaptureMode.PHOTO,
                photoAspect = CaptureAspectRatio.STANDARD,
                videoAspect = CaptureAspectRatio.WIDE,
            ),
        )
        assertFalse(
            usesBrightPreview(
                captureMode = CaptureMode.PHOTO,
                photoAspect = CaptureAspectRatio.SQUARE,
                videoAspect = CaptureAspectRatio.WIDE,
            ),
        )
    }
}
