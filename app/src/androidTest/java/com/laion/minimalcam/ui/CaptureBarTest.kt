package com.laion.minimalcam.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.laion.minimalcam.CameraLens
import com.laion.minimalcam.CaptureMode
import com.laion.minimalcam.ui.theme.MinimalCamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CaptureBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chipsDaUltrawideSelecionamALente() {
        var selected: CameraLens? = null
        composeRule.setContent {
            MinimalCamTheme {
                TestCaptureBar(onSelectLens = { selected = it })
            }
        }

        composeRule.onNodeWithText("0,6×").assertIsDisplayed().performClick()

        assertEquals(CameraLens.ULTRAWIDE, selected)
    }

    @Test
    fun chipsSomemNaFrontal() {
        var front by mutableStateOf(false)
        composeRule.setContent {
            MinimalCamTheme {
                TestCaptureBar(
                    front = front,
                    selectedLens = if (front) CameraLens.FRONT else CameraLens.BACK,
                )
            }
        }

        composeRule.onNodeWithText("0,6×").assertIsDisplayed()
        composeRule.runOnIdle { front = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("0,6×").assertDoesNotExist()
    }

    @Test
    fun controlesDuranteGravacao() {
        composeRule.setContent {
            MinimalCamTheme {
                TestCaptureBar(
                    isRecording = true,
                    canTakePhotoDuringVideo = true,
                )
            }
        }

        composeRule.onNodeWithText("FOTO").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Tirar foto durante o vídeo")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pausar gravação")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Parar gravação")
            .assertIsDisplayed()
    }

    @Composable
    private fun TestCaptureBar(
        front: Boolean = false,
        selectedLens: CameraLens = CameraLens.BACK,
        onSelectLens: (CameraLens) -> Unit = {},
        isRecording: Boolean = false,
        canTakePhotoDuringVideo: Boolean = false,
    ) {
        CaptureBar(
            isReady = true,
            isBusy = isRecording,
            isCountingDown = false,
            isFrontCamera = front,
            selectedLens = selectedLens,
            hasUltrawide = true,
            ultrawideZoomFactor = 0.57f,
            canSwitchLens = true,
            captureMode = CaptureMode.PHOTO,
            hasVideo = true,
            brightPreview = false,
            isRecording = isRecording,
            isPaused = false,
            isStopping = false,
            canTakePhotoDuringVideo = canTakePhotoDuringVideo,
            lastMediaUri = null,
            lastMediaIsVideo = false,
            onPrimaryAction = {},
            onSwitchCamera = {},
            onSelectLens = onSelectLens,
            onModeSelected = {},
            onOpenGallery = {},
            onPauseToggle = {},
        )
    }
}
