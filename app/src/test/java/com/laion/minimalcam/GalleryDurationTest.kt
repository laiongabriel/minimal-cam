package com.laion.minimalcam

import com.laion.minimalcam.ui.formatMediaDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GalleryDurationTest {
    @Test
    fun `duracao desconhecida nao vira texto`() {
        assertNull(formatMediaDuration(0L))
        assertNull(formatMediaDuration(-1L))
    }

    @Test
    fun `segundos usam minuto e segundo`() {
        assertEquals("0:04", formatMediaDuration(4_000L))
        assertEquals("1:05", formatMediaDuration(65_000L))
    }

    @Test
    fun `duracao longa inclui hora`() {
        assertEquals("1:00:00", formatMediaDuration(3_600_000L))
        assertEquals("2:03:04", formatMediaDuration(7_384_000L))
    }
}
