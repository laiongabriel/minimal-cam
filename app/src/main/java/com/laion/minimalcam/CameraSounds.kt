package com.laion.minimalcam

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

internal class CameraSounds(context: Context) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val shutterId = soundPool.load(context, R.raw.camera_click, 1)
    private val videoStartId = soundPool.load(context, R.raw.video_record, 1)

    fun shutter(enabled: Boolean) {
        if (enabled) play(shutterId)
    }

    fun startVideo(enabled: Boolean) {
        if (enabled) play(videoStartId)
    }

    fun release() {
        soundPool.release()
    }

    private fun play(soundId: Int, volume: Float = VOLUME, rate: Float = 1f) {
        if (soundId == 0) return
        try {
            soundPool.play(soundId, volume, volume, 1, 0, rate)
        } catch (t: Throwable) {
            Log.w(TAG, "Falha ao tocar o som da câmera", t)
        }
    }

    private companion object {
        const val TAG = "MinimalCam"
        const val VOLUME = 0.25f
    }
}
