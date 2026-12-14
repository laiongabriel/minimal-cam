package com.laion.minimalcam.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.laion.minimalcam.CaptureAspectRatio
import com.laion.minimalcam.FlashMode
import com.laion.minimalcam.R
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.MinimalCamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CameraTopBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun menuDeProporcaoAbreETrocaPara916() {
        var selected: CaptureAspectRatio? = null
        composeRule.setContent {
            MinimalCamTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Ink),
                ) {
                    TestTopBar(
                        nightModeSupported = false,
                        onAspectRatioSelected = { selected = it },
                    )
                }
            }
        }

        composeRule.onNodeWithText("3:4").performClick()
        composeRule.onNodeWithText("9:16").assertIsDisplayed().performClick()

        assertEquals(CaptureAspectRatio.WIDE, selected)
    }

    @Test
    fun modoNoturnoNaoApareceQuandoNaoSuportado() {
        composeRule.setContent {
            MinimalCamTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Ink),
                ) {
                    TestTopBar(nightModeSupported = false)
                }
            }
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.night_mode))
            .assertDoesNotExist()
    }

    @Composable
    private fun TestTopBar(
        nightModeSupported: Boolean,
        onAspectRatioSelected: (CaptureAspectRatio) -> Unit = {},
    ) {
        CameraTopBar(
            flashMode = FlashMode.OFF,
            hasFlash = true,
            timerSeconds = 0,
            exposureEnabled = true,
            exposurePanelOpen = false,
            selectedAspectRatio = CaptureAspectRatio.STANDARD,
            availableAspectRatios = CaptureAspectRatio.entries,
            timerEnabled = true,
            enabled = true,
            nightModeSupported = nightModeSupported,
            nightModeEnabled = false,
            isDark = false,
            onFlashClick = {},
            onTimerClick = {},
            onExposureClick = {},
            onNightClick = {},
            onAspectRatioSelected = onAspectRatioSelected,
            onSettingsClick = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
