package com.laion.minimalcam

import android.Manifest
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class MediaPermissionsTest {
    @Test
    fun `android 12 pede armazenamento`() {
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            mediaPermissions(32),
        )
    }

    @Test
    fun `android 13 pede fotos e videos`() {
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            ),
            mediaPermissions(33),
        )
    }

    @Test
    fun `android 14 inclui acesso parcial`() {
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
            mediaPermissions(34),
        )
    }
}
