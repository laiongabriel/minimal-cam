package com.laion.minimalcam

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.bitmapFactoryExifOrientationStrategy
import coil3.decode.ExifOrientationStrategy
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder

class MinimalCamApp : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            // O ImageDecoder da Samsung ignora a orientação 7 (selfie espelhada);
            // o BitmapFactory com EXIF completo desenha todas as fotos na posição certa.
            .bitmapFactoryExifOrientationStrategy(ExifOrientationStrategy.RESPECT_ALL)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(180)
            .build()
}
