package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PhotoSizeTest {
    private val ptBr = Locale.forLanguageTag("pt-BR")

    private val sizes = listOf(
        PhotoSize(4080, 3060),
        PhotoSize(4000, 3000),
        PhotoSize(4000, 1844),
        PhotoSize(3840, 2160),
        PhotoSize(2992, 2992),
        PhotoSize(1920, 1440),
        PhotoSize(1440, 1080),
        PhotoSize(960, 720),
        PhotoSize(640, 480),
        PhotoSize(352, 288),
    )

    @Test
    fun `lista todos os tamanhos reais por proporcao`() {
        val options = buildPhotoSizeOptions(sizes)

        assertEquals(
            listOf(
                "4000x1844",
                "3840x2160",
                "4080x3060",
                "4000x3000",
                "1920x1440",
                "1440x1080",
                "960x720",
                "2992x2992",
            ),
            options.map { it.key },
        )
        assertEquals(CaptureAspectRatio.FULL, options.first().aspect)
        assertEquals(CaptureAspectRatio.SQUARE, options.last().aspect)
        assertTrue(options.none { it.key == "640x480" })
        assertTrue(options.none { it.key == "352x288" })
    }

    @Test
    fun `padrao e o maior 4x3`() {
        val options = buildPhotoSizeOptions(sizes)

        assertEquals("4080x3060", defaultPhotoSize(options)?.key)
        assertEquals("12,5 MP", formatMegapixels(4080L * 3060, ptBr))
    }

    @Test
    fun `rotulo mostra os megapixels reais`() {
        assertEquals("12,5 MP", formatMegapixels(4080L * 3060, ptBr))
        assertEquals("12 MP", formatMegapixels(4000L * 3000, ptBr))
        assertEquals("2,8 MP", formatMegapixels(1920L * 1440, ptBr))
        assertEquals("1,6 MP", formatMegapixels(1440L * 1080, ptBr))
        assertEquals("12.5 MP", formatMegapixels(4080L * 3060, Locale.US))
        assertEquals("2.8 MP", formatMegapixels(1920L * 1440, Locale.US))
    }
}
