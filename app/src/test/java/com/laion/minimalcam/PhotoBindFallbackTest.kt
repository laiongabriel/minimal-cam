package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoBindFallbackTest {
    @Test
    fun `tenta o tamanho escolhido antes da resolucao padrao`() {
        val attempts = photoBindAttempts(
            selectedPhotoSize = PhotoSize(4000, 3000),
            photoFormat = PhotoFormat.JPEG,
            nightModeSupported = false,
        )

        assertEquals(PhotoSize(4000, 3000), attempts.first().targetSize)
        assertTrue(attempts.first().useViewPort)
        assertNull(attempts[1].targetSize)
        assertEquals(PhotoFormat.JPEG, attempts[1].photoFormat)
        assertTrue(attempts.last().label == "configuração básica")
        assertTrue(!attempts.last().useViewPort)
        assertEquals(attempts.size, attempts.distinct().size)
    }

    @Test
    fun `simplifica formato e modo noturno antes de desistir`() {
        val attempts = photoBindAttempts(
            selectedPhotoSize = PhotoSize(4080, 3060),
            photoFormat = PhotoFormat.ULTRA_HDR,
            nightModeSupported = true,
        )

        assertEquals(
            listOf("configuração escolhida", "resolução padrão", "JPEG sem modo noturno", "configuração básica"),
            attempts.map { it.label },
        )
        assertEquals(PhotoFormat.ULTRA_HDR, attempts[0].photoFormat)
        assertTrue(attempts[0].useNightMode)
        assertEquals(PhotoFormat.JPEG, attempts[2].photoFormat)
        assertTrue(!attempts[2].useNightMode)
        assertTrue(attempts[2].useViewPort)
        assertTrue(!attempts[3].useViewPort)
    }

    @Test
    fun `sem tamanho escolhido pula tentativa repetida`() {
        val attempts = photoBindAttempts(
            selectedPhotoSize = null,
            photoFormat = PhotoFormat.JPEG,
            nightModeSupported = false,
        )

        assertEquals(
            listOf("configuração escolhida", "configuração básica"),
            attempts.map { it.label },
        )
    }
}
