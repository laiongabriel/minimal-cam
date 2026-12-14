package com.laion.minimalcam

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface

internal fun mirrorJpegExif(contentResolver: ContentResolver, uri: Uri) {
    try {
        contentResolver.openFileDescriptor(uri, "rw")?.use { fileDescriptor ->
            val exif = ExifInterface(fileDescriptor.fileDescriptor)
            val current = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
            val mirrored = when (current) {
                ExifInterface.ORIENTATION_NORMAL -> ExifInterface.ORIENTATION_FLIP_HORIZONTAL
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> ExifInterface.ORIENTATION_NORMAL
                ExifInterface.ORIENTATION_ROTATE_180 -> ExifInterface.ORIENTATION_FLIP_VERTICAL
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> ExifInterface.ORIENTATION_ROTATE_180
                ExifInterface.ORIENTATION_TRANSPOSE -> ExifInterface.ORIENTATION_ROTATE_90
                ExifInterface.ORIENTATION_ROTATE_90 -> ExifInterface.ORIENTATION_TRANSPOSE
                ExifInterface.ORIENTATION_TRANSVERSE -> ExifInterface.ORIENTATION_ROTATE_270
                ExifInterface.ORIENTATION_ROTATE_270 -> ExifInterface.ORIENTATION_TRANSVERSE
                else -> current
            }
            if (mirrored != current) {
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, mirrored.toString())
                exif.saveAttributes()
            }
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Falha ao espelhar o EXIF da selfie", t)
    }
}

private const val TAG = "MinimalCam"
