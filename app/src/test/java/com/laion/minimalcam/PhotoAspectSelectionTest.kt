package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoAspectSelectionTest {
    private val backStandard = PhotoSizeOption(4080, 3060, CaptureAspectRatio.STANDARD)
    private val backWide = PhotoSizeOption(3840, 2160, CaptureAspectRatio.WIDE)
    private val frontStandard = PhotoSizeOption(4000, 3000, CaptureAspectRatio.STANDARD)
    private val frontWide = PhotoSizeOption(3840, 2160, CaptureAspectRatio.WIDE)
    private val frontSquare = PhotoSizeOption(3000, 3000, CaptureAspectRatio.SQUARE)

    @Test
    fun `trocar de lente preserva 3x4`() {
        val option = pickPhotoOptionForAspect(
            currentOptions = listOf(backWide, backStandard),
            currentKey = backStandard.key,
            targetOptions = listOf(frontWide, frontStandard, frontSquare),
        )

        assertEquals(frontStandard, option)
    }

    @Test
    fun `escolhe o maior tamanho real da mesma proporcao`() {
        val smaller = PhotoSizeOption(2000, 1500, CaptureAspectRatio.STANDARD)

        val option = bestPhotoOptionForAspect(
            options = listOf(smaller, frontStandard),
            aspect = CaptureAspectRatio.STANDARD,
        )

        assertEquals(frontStandard, option)
    }

    @Test
    fun `nao inventa proporcao que a lente de destino nao tem`() {
        val option = pickPhotoOptionForAspect(
            currentOptions = listOf(backStandard),
            currentKey = backStandard.key,
            targetOptions = listOf(frontWide, frontSquare),
        )

        assertNull(option)
    }
}
