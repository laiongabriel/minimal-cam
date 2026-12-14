package com.laion.minimalcam

import android.os.Handler
import android.os.Looper
import androidx.camera.core.ImageCapture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ScreenFlashController : ImageCapture.ScreenFlash {
    private val handler = Handler(Looper.getMainLooper())
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()
    private var generation = 0

    override fun apply(
        expirationTimeInMs: Long,
        listener: ImageCapture.ScreenFlashListener,
    ) {
        handler.post {
            generation++
            val currentGeneration = generation
            _active.value = true
            handler.postDelayed({
                if (currentGeneration == generation) {
                    listener.onCompleted()
                }
            }, 80L)
            // O CameraX chama clear() quando a captura termina; o timeout é só segurança.
            handler.postDelayed({
                if (currentGeneration == generation) {
                    _active.value = false
                }
            }, 5_000L)
        }
    }

    override fun clear() {
        handler.post {
            generation++
            _active.value = false
        }
    }
}
