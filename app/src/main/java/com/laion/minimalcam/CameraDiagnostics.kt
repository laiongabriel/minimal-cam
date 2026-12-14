package com.laion.minimalcam

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import android.util.Size
import java.util.Locale
import kotlin.math.atan

object CameraDiagnostics {
    private const val TAG = "MinimalCamDiag"

    fun log(context: Context) {
        try {
            val manager = context.getSystemService(CameraManager::class.java)
            val cameraIds = manager.cameraIdList
            Log.i(TAG, "IDs de câmera: ${cameraIds.joinToString()}")

            cameraIds.forEach { cameraId ->
                val characteristics = manager.getCameraCharacteristics(cameraId)
                val facing = when (characteristics.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "traseira"
                    CameraCharacteristics.LENS_FACING_FRONT -> "frontal"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "externa"
                    else -> "desconhecida"
                }
                val streamMap = characteristics.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP,
                )
                val normalJpegSizes = streamMap
                    ?.getOutputSizes(ImageFormat.JPEG)
                    ?.toList()
                    .orEmpty()
                val highResolutionJpegSizes = streamMap
                    ?.getHighResolutionOutputSizes(ImageFormat.JPEG)
                    ?.toList()
                    .orEmpty()
                val maxJpeg = (normalJpegSizes + highResolutionJpegSizes)
                    .maxByOrNull { it.width.toLong() * it.height }
                val edgeModes = characteristics
                    .get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
                    ?.toList()
                    .orEmpty()
                val noiseReductionModes = characteristics
                    .get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
                    ?.toList()
                    .orEmpty()
                val sceneModes = characteristics
                    .get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
                    ?.toList()
                    .orEmpty()
                val focalLengths = characteristics
                    .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.toList()
                    .orEmpty()
                val apertures = characteristics
                    .get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                    ?.toList()
                    .orEmpty()
                val afModes = characteristics
                    .get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                    ?.toList()
                    .orEmpty()
                val minimumFocusDistance = characteristics.get(
                    CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE,
                )
                val exposureRange = characteristics.get(
                    CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE,
                )
                val exposureStep = characteristics.get(
                    CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP,
                )
                val sensorSize = characteristics.get(
                    CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE,
                )
                val horizontalFov = focalLengths.firstOrNull()?.let { focalLength ->
                    sensorSize?.let { sensor ->
                        2.0 * atan(sensor.width / (2.0 * focalLength))
                    }
                }
                val fovLog = horizontalFov?.let {
                    String.format(Locale.US, "%.1f°", Math.toDegrees(it))
                }

                Log.i(
                    TAG,
                    "id=$cameraId facing=$facing physical=${characteristics.physicalCameraIds} " +
                        "jpegMax=${maxJpeg?.logString()} " +
                        "jpegNormal=${normalJpegSizes.size} jpegHighRes=${highResolutionJpegSizes.size} " +
                        "edgeModes=$edgeModes noiseReductionModes=$noiseReductionModes " +
                        "sceneModes=$sceneModes " +
                        "focalLengths=$focalLengths apertures=$apertures " +
                        "afModes=$afModes minFocusDistance=$minimumFocusDistance " +
                        "sensorSize=$sensorSize fovH=$fovLog " +
                        "exposureRange=$exposureRange exposureStep=$exposureStep",
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Falha ao ler as características das câmeras", t)
        }
    }

    private fun Size.logString(): String = "${width}x${height}"
}
