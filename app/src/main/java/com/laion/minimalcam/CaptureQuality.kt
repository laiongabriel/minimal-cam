package com.laion.minimalcam

import android.annotation.SuppressLint
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.camera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.ImageCapture
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy

@SuppressLint("RestrictedApi")
internal fun buildImageCapture(
    cameraInfo: CameraInfo,
    photoAspect: CaptureAspectRatio,
    targetSize: Size?,
    jpegQuality: Int,
    photoFormat: PhotoFormat,
    targetRotation: Int = Surface.ROTATION_0,
): ImageCapture {
    val characteristics = runCatching {
        Camera2Interop.getCameraCharacteristics(cameraInfo)
    }.getOrNull()
    val edgeModes = characteristics
        ?.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
        ?.toSet()
        .orEmpty()
    val noiseReductionModes = characteristics
        ?.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
        ?.toSet()
        .orEmpty()

    val edgeMode = when {
        CaptureRequest.EDGE_MODE_OFF in edgeModes -> CaptureRequest.EDGE_MODE_OFF
        CaptureRequest.EDGE_MODE_FAST in edgeModes -> CaptureRequest.EDGE_MODE_FAST
        else -> null
    }
    val noiseReductionMode = when {
        CaptureRequest.NOISE_REDUCTION_MODE_OFF in noiseReductionModes ->
            CaptureRequest.NOISE_REDUCTION_MODE_OFF
        CaptureRequest.NOISE_REDUCTION_MODE_MINIMAL in noiseReductionModes ->
            CaptureRequest.NOISE_REDUCTION_MODE_MINIMAL
        else -> null
    }

    val cameraId = runCatching {
        Camera2Interop.getCameraId(cameraInfo)
    }.getOrElse { "?" }
    Log.i(
        TAG,
        "Captura: id=$cameraId " +
            "aspect=${photoAspect.label} target=$targetSize " +
            "quality=$jpegQuality format=$photoFormat rotation=$targetRotation " +
            "EDGE_MODE=${edgeMode.label()} NOISE_REDUCTION_MODE=${noiseReductionMode.label()}",
    )

    val resolutionSelector = ResolutionSelector.Builder()
        .setAllowedResolutionMode(
            ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE,
        )
        .apply {
            if (targetSize == null) {
                setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            } else {
                setResolutionStrategy(
                    ResolutionStrategy(
                        targetSize,
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                    ),
                )
            }
            if (photoAspect.use16x9) {
                setAspectRatioStrategy(
                    AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY,
                )
            }
        }
        .build()

    val builder = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
        .setJpegQuality(jpegQuality)
        .setTargetRotation(targetRotation)

    if (targetSize != null) {
        // O ResolutionSelector público não expressa 1:1/Full; a lista ordenada
        // é o único caminho para o arquivo sair no tamanho real escolhido.
        @Suppress("DEPRECATION")
        builder.setCustomOrderedResolutions(listOf(targetSize))
    } else {
        builder.setResolutionSelector(resolutionSelector)
    }

    if (photoFormat == PhotoFormat.ULTRA_HDR) {
        builder.setOutputFormat(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR)
    }

    // Camera2Interop.Extender (V1) foi depreciado na CameraX 1.7; o DSL V2 é o substituto estável.
    // Uma falha de interop opcional não pode impedir a câmera inteira de abrir.
    runCatching {
        builder.camera2Interop {
            edgeMode?.let { stillCaptureRequest[CaptureRequest.EDGE_MODE] = it }
            noiseReductionMode?.let {
                stillCaptureRequest[CaptureRequest.NOISE_REDUCTION_MODE] = it
            }
        }
    }.onFailure {
        Log.w(TAG, "Interop de still indisponível; usando o padrão do aparelho", it)
    }

    return builder.build()
}

private fun Int?.label(): String = when (this) {
    null -> "padrão do aparelho"
    CaptureRequest.EDGE_MODE_OFF, CaptureRequest.NOISE_REDUCTION_MODE_OFF -> "OFF"
    CaptureRequest.EDGE_MODE_FAST, CaptureRequest.NOISE_REDUCTION_MODE_FAST -> "FAST"
    CaptureRequest.NOISE_REDUCTION_MODE_MINIMAL -> "MINIMAL"
    CaptureRequest.EDGE_MODE_HIGH_QUALITY, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY ->
        "HIGH_QUALITY"
    else -> toString()
}

private const val TAG = "MinimalCam"
