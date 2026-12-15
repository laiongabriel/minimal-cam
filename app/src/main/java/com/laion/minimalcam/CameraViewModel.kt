package com.laion.minimalcam

import android.Manifest
import android.app.Application
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.media.MediaRecorder
import android.net.Uri
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.util.Range
import android.util.Rational
import android.util.Size
import android.view.Surface
import android.widget.Toast
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.MeteringPoint
import androidx.camera.core.MirrorMode
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.atan

data class CameraUiState(
    val isReady: Boolean = false,
    val isRebinding: Boolean = false,
    val pendingPhotos: Int = 0,
    val errorMessage: String? = null,
    val captureError: String? = null,
    val aspectRatio: CaptureAspectRatio = CaptureAspectRatio.STANDARD,
    val lensFacing: CameraLens = CameraLens.BACK,
    val canSwitchLens: Boolean = false,
    val hasUltrawide: Boolean = false,
    val ultrawideZoomFactor: Float = 1f,
    val hasVideo: Boolean = false,
    val flashMode: FlashMode = FlashMode.OFF,
    val hasFlash: Boolean = false,
    val hasAutoFocus: Boolean = false,
    val hasMetering: Boolean = false,
    val timerSeconds: Int = 0,
    val countdown: Int? = null,
    val zoomRatio: Float = 1f,
    val exposureRange: IntRange = 0..0,
    val exposureStepEv: Float = 0f,
    val exposureIndex: Int = 0,
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val isStopping: Boolean = false,
    val canTakePhotoDuringVideo: Boolean = false,
    val recordingSeconds: Int = 0,
    val lastMediaUri: Uri? = null,
    val lastMediaIsVideo: Boolean = false,
    val captureFlashId: Int = 0,
    val backPhotoSizeOptions: List<PhotoSizeOption> = emptyList(),
    val ultrawidePhotoSizeOptions: List<PhotoSizeOption> = emptyList(),
    val frontPhotoSizeOptions: List<PhotoSizeOption> = emptyList(),
    val backPhotoSizeKey: String = "",
    val ultrawidePhotoSizeKey: String = "",
    val frontPhotoSizeKey: String = "",
    val photoQuality: Int = 100,
    val photoFormat: PhotoFormat = PhotoFormat.JPEG,
    val photoFormatOptions: List<PhotoFormat> = listOf(PhotoFormat.JPEG),
    val hdrSupported: Boolean = false,
    val hdrAutoEnabled: Boolean = true,
    val nightModeSupported: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val isDark: Boolean = false,
    val backVideoSizeOptions: List<VideoSizeOption> = emptyList(),
    val ultrawideVideoSizeOptions: List<VideoSizeOption> = emptyList(),
    val frontVideoSizeOptions: List<VideoSizeOption> = emptyList(),
    val backVideoSizeKey: String = "",
    val ultrawideVideoSizeKey: String = "",
    val frontVideoSizeKey: String = "",
    val videoAspect: CaptureAspectRatio = CaptureAspectRatio.WIDE,
    val fpsOptions: List<Int> = listOf(30),
    val selectedVideoFps: Int = 30,
    val stabilizationSupported: Boolean = false,
    val stabilizationEnabled: Boolean = false,
    val captureSounds: Boolean = true,
    val gridStyle: GridStyle = GridStyle.OFF,
    val settingsRevision: Int = 0,
) {
    val isCapturing: Boolean get() = pendingPhotos > 0
}

internal data class PhotoBindAttempt(
    val targetSize: PhotoSize?,
    val photoFormat: PhotoFormat,
    val useNightMode: Boolean,
    val useViewPort: Boolean,
    val label: String,
)

internal fun videoFpsOptions(
    aeHas60: Boolean,
    maxFpsForSelectedSize: Int?,
): List<Int> {
    val supports60 = aeHas60 && (maxFpsForSelectedSize == null || maxFpsForSelectedSize >= 59)
    return if (supports60) listOf(30, 60) else listOf(30)
}

internal fun videoBindFpsAttempts(selectedFps: Int): List<Int> =
    if (selectedFps > 30) listOf(selectedFps, 30) else listOf(selectedFps)

internal fun photoBindAttempts(
    selectedPhotoSize: PhotoSize?,
    photoFormat: PhotoFormat,
    nightModeSupported: Boolean,
): List<PhotoBindAttempt> = listOf(
    PhotoBindAttempt(
        selectedPhotoSize,
        photoFormat,
        nightModeSupported,
        true,
        "configuração escolhida",
    ),
    PhotoBindAttempt(
        null,
        photoFormat,
        nightModeSupported,
        true,
        "resolução padrão",
    ),
    PhotoBindAttempt(
        null,
        PhotoFormat.JPEG,
        false,
        true,
        "JPEG sem modo noturno",
    ),
    PhotoBindAttempt(
        null,
        PhotoFormat.JPEG,
        false,
        false,
        "configuração básica",
    ),
).distinctBy {
    listOf(it.targetSize?.toString(), it.photoFormat.name, it.useNightMode, it.useViewPort)
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = CameraSettingsStore(application)
    private var settings = settingsStore.load()
    private val photoFullAspect: Double = run {
        val metrics = application.resources.displayMetrics
        maxOf(metrics.widthPixels, metrics.heightPixels).toDouble() /
            minOf(metrics.widthPixels, metrics.heightPixels)
    }
    private val _uiState = MutableStateFlow(
        CameraUiState(
            backPhotoSizeKey = settings.photoSizeBack,
            ultrawidePhotoSizeKey = settings.photoSizeUltra,
            frontPhotoSizeKey = settings.photoSizeFront,
            backVideoSizeKey = settings.videoSizeBack,
            ultrawideVideoSizeKey = settings.videoSizeUltra,
            frontVideoSizeKey = settings.videoSizeFront,
            photoQuality = settings.photoQuality,
            photoFormat = settings.photoFormat,
            hdrAutoEnabled = settings.hdrAuto,
            selectedVideoFps = settings.videoFps,
            stabilizationEnabled = settings.stabilization,
            captureSounds = settings.captureSounds,
            gridStyle = settings.gridStyle,
        ),
    )
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val mainExecutor = application.mainExecutor
    private val contentResolver = application.contentResolver
    private val cameraProviderFuture = ProcessCameraProvider.getInstance(application)
    private val screenFlash = ScreenFlashController()
    private val sounds = CameraSounds(application)
    val screenFlashActive: StateFlow<Boolean> = screenFlash.active
    private val cameraErrorMessage = application.getString(R.string.camera_error)
    private val cameraNoneMessage = application.getString(R.string.camera_none)
    private val captureErrorMessage = application.getString(R.string.capture_error)
    private val cameraNotReadyMessage = application.getString(R.string.camera_not_ready)
    private val videoErrorMessage = application.getString(R.string.video_error)
    private val videoStopWaitMessage = application.getString(R.string.video_stop_wait)
    private val videoUnavailableMessage = application.getString(R.string.video_unavailable)

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var videoRecorder: Recorder? = null
    private var deviceOrientation = 0
    private var recording: Recording? = null
    private var recordingStartedAtElapsed = 0L
    private var currentZoom = 1f
    private var countdownJob: Job? = null
    private var videoStartJob: Job? = null
    private var bindGeneration = 0
    private var lastLumaCheckAt = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            CameraDiagnostics.log(getApplication())
            val latest = runCatching {
                loadGalleryItems(contentResolver).firstOrNull()
            }.getOrNull() ?: return@launch
            if (_uiState.value.lastMediaUri == null) {
                _uiState.value = _uiState.value.copy(
                    lastMediaUri = latest.uri,
                    lastMediaIsVideo = latest.isVideo,
                )
            }
        }
        cameraProviderFuture.addListener({
            cameraProvider = try {
                cameraProviderFuture.get()
            } catch (t: Throwable) {
                Log.e(TAG, "Falha ao inicializar o CameraProvider", t)
                null
            }
        }, mainExecutor)
    }

    fun setDeviceOrientation(degrees: Int) {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == deviceOrientation) return
        deviceOrientation = normalized
        Log.i(TAG, "Orientação do aparelho: $normalized")
    }

    private fun captureTargetRotation(): Int = when (
        captureRotationForOrientation(deviceOrientation)
    ) {
        90 -> Surface.ROTATION_90
        180 -> Surface.ROTATION_180
        270 -> Surface.ROTATION_270
        else -> Surface.ROTATION_0
    }

    fun bindPreview(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        aspectRatio: CaptureAspectRatio,
        lensFacing: CameraLens,
        captureMode: CaptureMode,
        viewWidthPx: Int,
        viewHeightPx: Int,
    ) {
        cancelVideoStart()
        cancelCountdown()
        val generation = ++bindGeneration
        val hadPreview = _uiState.value.isReady
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            isRebinding = hadPreview,
        )

        cameraProviderFuture.addListener({
            if (generation != bindGeneration) return@addListener
            val provider = cameraProvider
            if (provider == null) {
                _uiState.value = _uiState.value.copy(
                    isReady = false,
                    isRebinding = false,
                    errorMessage = cameraErrorMessage,
                )
                return@addListener
            }
            try {
                val hasBack = runCatching {
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                }.getOrDefault(false)
                val hasFront = runCatching {
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                }.getOrDefault(false)
                if (!hasBack && !hasFront) {
                    _uiState.value = _uiState.value.copy(
                        isReady = false,
                        isRebinding = false,
                        errorMessage = cameraNoneMessage,
                    )
                    return@addListener
                }
                val ultrawide = detectUltrawide(provider)
                val effectiveLens = when {
                    lensFacing.isFront && hasFront -> CameraLens.FRONT
                    lensFacing == CameraLens.ULTRAWIDE && ultrawide != null ->
                        CameraLens.ULTRAWIDE
                    hasBack -> CameraLens.BACK
                    else -> CameraLens.FRONT
                }
                val ultrawideSelector = ultrawide?.let { ultrawideSelector(it.id) }
                val selector = when (effectiveLens) {
                    CameraLens.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    CameraLens.ULTRAWIDE ->
                        ultrawideSelector ?: CameraSelector.DEFAULT_BACK_CAMERA
                    CameraLens.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val canSwitchLens = hasBack && hasFront
                val hasUltrawide = ultrawide != null

                fun createPreview(): Preview {
                    val builder = Preview.Builder()
                        .setTargetRotation(Surface.ROTATION_0)
                    if (aspectRatio.use16x9) {
                        builder.setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setAspectRatioStrategy(
                                    AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY,
                                )
                                .build(),
                        )
                    }
                    return builder.build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                }
                val cameraInfo = provider.getCameraInfo(selector)
                val hasFlash = runCatching { cameraInfo.hasFlashUnit() }
                    .getOrDefault(false)
                val characteristics = runCatching {
                    Camera2Interop.getCameraCharacteristics(cameraInfo)
                }.getOrNull()
                val afModes = characteristics
                    ?.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                    ?.toSet()
                    .orEmpty()
                val hasAutoFocus = afModes.any {
                    it == CameraCharacteristics.CONTROL_AF_MODE_AUTO ||
                        it == CameraCharacteristics.CONTROL_AF_MODE_MACRO ||
                        it == CameraCharacteristics.CONTROL_AF_MODE_CONTINUOUS_PICTURE ||
                        it == CameraCharacteristics.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                }
                val maxAfRegions = characteristics
                    ?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF)
                    ?: 0
                val maxAeRegions = characteristics
                    ?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE)
                    ?: 0
                val hasMetering = (hasAutoFocus && maxAfRegions > 0) || maxAeRegions > 0
                val backCameraInfo = runCatching {
                    provider.getCameraInfo(CameraSelector.DEFAULT_BACK_CAMERA)
                }.getOrNull()
                val frontCameraInfo = runCatching {
                    provider.getCameraInfo(CameraSelector.DEFAULT_FRONT_CAMERA)
                }.getOrNull()
                val ultrawideCameraInfo = ultrawideSelector?.let { uwSelector ->
                    runCatching { provider.getCameraInfo(uwSelector) }.getOrNull()
                }
                val backPhotoSizeOptions = buildPhotoSizeOptions(
                    backCameraInfo?.let(::jpegSizes).orEmpty(),
                    photoFullAspect,
                )
                val frontPhotoSizeOptions = buildPhotoSizeOptions(
                    frontCameraInfo?.let(::jpegSizes).orEmpty(),
                    photoFullAspect,
                )
                val ultrawidePhotoSizeOptions = buildPhotoSizeOptions(
                    ultrawideCameraInfo?.let(::jpegSizes).orEmpty(),
                    photoFullAspect,
                )
                val backPhotoSizeKey = backPhotoSizeOptions
                    .firstOrNull { it.key == settings.photoSizeBack }
                    ?.key
                    ?: defaultPhotoSize(backPhotoSizeOptions)?.key.orEmpty()
                val ultrawidePhotoSizeKey = ultrawidePhotoSizeOptions
                    .firstOrNull { it.key == settings.photoSizeUltra }
                    ?.key
                    ?: defaultPhotoSize(ultrawidePhotoSizeOptions)?.key.orEmpty()
                val frontPhotoSizeKey = frontPhotoSizeOptions
                    .firstOrNull { it.key == settings.photoSizeFront }
                    ?.key
                    ?: defaultPhotoSize(frontPhotoSizeOptions)?.key.orEmpty()
                val activePhotoSizeOptions = when (effectiveLens) {
                    CameraLens.FRONT -> frontPhotoSizeOptions
                    CameraLens.ULTRAWIDE -> ultrawidePhotoSizeOptions
                    CameraLens.BACK -> backPhotoSizeOptions
                }
                val activePhotoSizeKey = when (effectiveLens) {
                    CameraLens.FRONT -> frontPhotoSizeKey
                    CameraLens.ULTRAWIDE -> ultrawidePhotoSizeKey
                    CameraLens.BACK -> backPhotoSizeKey
                }
                val selectedPhotoSize = activePhotoSizeOptions
                    .firstOrNull { it.key == activePhotoSizeKey }
                    ?: defaultPhotoSize(activePhotoSizeOptions)
                val photoAspect = selectedPhotoSize?.aspect ?: aspectRatio
                val sceneModes = characteristics
                    ?.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
                    ?.toSet()
                    .orEmpty()
                val hdrSupported = CaptureRequest.CONTROL_SCENE_MODE_HDR in sceneModes
                val nightModeSupported =
                    CaptureRequest.CONTROL_SCENE_MODE_NIGHT in sceneModes
                val hdrAutoEnabled = settings.hdrAuto && hdrSupported
                val nightModeEnabled = _uiState.value.nightModeEnabled &&
                    nightModeSupported
                val photoOutputFormats = runCatching {
                    ImageCapture.getImageCaptureCapabilities(cameraInfo)
                        .supportedOutputFormats
                }.getOrDefault(emptySet())
                val ultraHdrSupported = ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR in
                    photoOutputFormats
                Log.i(
                    TAG,
                    "Foto: formatos=$photoOutputFormats hdr=$hdrSupported " +
                        "night=$nightModeSupported",
                )
                val photoFormatOptions = if (ultraHdrSupported) {
                    PhotoFormat.entries.toList()
                } else {
                    listOf(PhotoFormat.JPEG)
                }
                val effectivePhotoFormat = settings.photoFormat
                    .takeIf { it in photoFormatOptions }
                    ?: PhotoFormat.JPEG
                val backVideoSizeOptions = buildVideoSizeOptions(
                    supportedVideoQualities(backCameraInfo),
                    videoSizes(backCameraInfo),
                )
                val ultrawideVideoSizeOptions = buildVideoSizeOptions(
                    supportedVideoQualities(ultrawideCameraInfo),
                    videoSizes(ultrawideCameraInfo),
                )
                val frontVideoSizeOptions = buildVideoSizeOptions(
                    supportedVideoQualities(frontCameraInfo),
                    videoSizes(frontCameraInfo),
                )
                val backVideoSizeKey = backVideoSizeOptions
                    .firstOrNull { it.name == settings.videoSizeBack }
                    ?.name
                    ?: defaultVideoSize(backVideoSizeOptions)?.name.orEmpty()
                val ultrawideVideoSizeKey = ultrawideVideoSizeOptions
                    .firstOrNull { it.name == settings.videoSizeUltra }
                    ?.name
                    ?: defaultVideoSize(ultrawideVideoSizeOptions)?.name.orEmpty()
                val frontVideoSizeKey = frontVideoSizeOptions
                    .firstOrNull { it.name == settings.videoSizeFront }
                    ?.name
                    ?: defaultVideoSize(frontVideoSizeOptions)?.name.orEmpty()
                val activeVideoSizeOptions = when (effectiveLens) {
                    CameraLens.FRONT -> frontVideoSizeOptions
                    CameraLens.ULTRAWIDE -> ultrawideVideoSizeOptions
                    CameraLens.BACK -> backVideoSizeOptions
                }
                val activeVideoSizeKey = when (effectiveLens) {
                    CameraLens.FRONT -> frontVideoSizeKey
                    CameraLens.ULTRAWIDE -> ultrawideVideoSizeKey
                    CameraLens.BACK -> backVideoSizeKey
                }
                val selectedVideoSize = activeVideoSizeOptions
                    .firstOrNull { it.name == activeVideoSizeKey }
                    ?: defaultVideoSize(activeVideoSizeOptions)
                val videoAspect = if (selectedVideoSize?.use16x9 == false) {
                    CaptureAspectRatio.STANDARD
                } else {
                    CaptureAspectRatio.WIDE
                }
                val hasVideo = activeVideoSizeOptions.isNotEmpty()
                val selectableVideoQualities = activeVideoSizeOptions
                    .filter { it.use16x9 == (selectedVideoSize?.use16x9 ?: true) }
                    .map { it.quality }
                    .distinct()
                val selectedQualityName = selectedVideoSize?.quality?.storageKey
                    ?: Quality.FHD.storageKey
                Log.i(
                    TAG,
                    "Vídeo: câmera=${effectiveLens.name} " +
                        "opções=${activeVideoSizeOptions.joinToString { it.label }}",
                )
                val fpsRanges = characteristics
                    ?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    ?.toList()
                    .orEmpty()
                val maxFpsForSelectedSize = maxVideoFpsForSize(
                    characteristics,
                    selectedVideoSize?.let { Size(it.width, it.height) },
                )
                val fpsOptions = videoFpsOptions(
                    aeHas60 = fpsRanges.any { 60 in it },
                    maxFpsForSelectedSize = maxFpsForSelectedSize,
                )
                val selectedFps = settings.videoFps.takeIf { it in fpsOptions } ?: 30
                Log.i(
                    TAG,
                    "Vídeo fps: opções=$fpsOptions maxFpsTamanho=$maxFpsForSelectedSize",
                )
                val stabilizationSupported = hasVideo && runCatching {
                    Recorder.getVideoCapabilities(cameraInfo).isStabilizationSupported()
                }.getOrDefault(false)
                val stabilizationEnabled = settings.stabilization && stabilizationSupported
                if (captureMode == CaptureMode.VIDEO && !hasVideo) {
                    _uiState.value = _uiState.value.copy(
                        captureMode = CaptureMode.PHOTO,
                        hasVideo = false,
                        flashMode = FlashMode.OFF,
                        captureError = videoUnavailableMessage,
                    )
                    return@addListener
                }
                val photoViewPortRatio = selectedPhotoSize
                    ?.let { Rational(it.height, it.width) }
                    ?: Rational(viewWidthPx, viewHeightPx)
                val videoViewPortRatio = selectedVideoSize
                    ?.let { Rational(it.height, it.width) }
                    ?: Rational(9, 16)

                var canTakePhotoDuringVideo = false
                val boundCamera: Camera
                val boundPhotoFormat: PhotoFormat
                val boundNightMode: Boolean
                var boundFps = selectedFps
                val captureRotation = captureTargetRotation()
                if (captureMode == CaptureMode.VIDEO) {
                    val photoOptions = when (effectiveLens) {
                        CameraLens.BACK -> backPhotoSizeOptions
                        CameraLens.ULTRAWIDE -> ultrawidePhotoSizeOptions
                        CameraLens.FRONT -> frontPhotoSizeOptions
                    }
                    fun bindVideoAt(fps: Int): VideoBound? {
                        val recorder = runCatching {
                            buildVideoRecorder(
                                use16x9 = selectedVideoSize?.use16x9 ?: true,
                                supportedQualities = selectableVideoQualities,
                                preferredQualityName = selectedQualityName,
                            )
                        }.getOrNull() ?: return null
                        val video = runCatching {
                            val builder = VideoCapture.Builder(recorder)
                                .setTargetRotation(captureRotation)
                                .setMirrorMode(MirrorMode.MIRROR_MODE_ON_FRONT_ONLY)
                                .setTargetFrameRate(Range(fps, fps))
                            if (stabilizationEnabled) {
                                builder.setVideoStabilizationEnabled(true)
                            }
                            builder.build()
                        }.getOrNull() ?: return null
                        val binding = bindVideoWithPhoto(
                            provider = provider,
                            lifecycleOwner = lifecycleOwner,
                            selector = selector,
                            preview = createPreview(),
                            video = video,
                            viewPort = ViewPort.Builder(
                                videoViewPortRatio,
                                Surface.ROTATION_0,
                            ).build(),
                            cameraInfo = cameraInfo,
                            photoAspect = photoAspect,
                            selectedPhotoSize = selectedPhotoSize?.size,
                            photoOptions = photoOptions,
                            jpegQuality = settings.photoQuality,
                            photoFormat = effectivePhotoFormat,
                            targetRotation = captureRotation,
                            videoAspectLabel = videoAspect.label,
                        ) ?: return null
                        return VideoBound(binding, recorder, video, fps)
                    }
                    var boundVideo: VideoBound? = null
                    for (fps in videoBindFpsAttempts(selectedFps)) {
                        boundVideo = bindVideoAt(fps)
                        if (boundVideo != null) {
                            if (fps != selectedFps) {
                                Log.w(TAG, "Vídeo aberto com fallback: $selectedFps -> $fps fps")
                            }
                            break
                        }
                        Log.w(TAG, "Falha ao abrir vídeo em $fps fps")
                    }
                    if (boundVideo == null) {
                        _uiState.value = _uiState.value.copy(
                            captureMode = CaptureMode.PHOTO,
                            hasVideo = false,
                            flashMode = FlashMode.OFF,
                            captureError = videoUnavailableMessage,
                        )
                        return@addListener
                    }
                    boundCamera = boundVideo.binding.camera
                    videoRecorder = boundVideo.recorder
                    videoCapture = boundVideo.video
                    imageCapture = boundVideo.binding.photo
                    canTakePhotoDuringVideo = boundVideo.binding.photo != null
                    boundPhotoFormat = effectivePhotoFormat
                    boundNightMode = nightModeEnabled
                    boundFps = boundVideo.fps
                    val resolutionInfo = boundVideo.video.resolutionInfo
                    val cameraId = runCatching {
                        Camera2Interop.getCameraId(boundCamera.cameraInfo)
                    }.getOrElse { "?" }
                    Log.i(
                        TAG,
                        "Vídeo pronto; id=$cameraId " +
                            "${effectiveLens.name} ${videoAspect.label} " +
                            "viewport=${viewWidthPx}x$viewHeightPx " +
                            "stream=${resolutionInfo?.resolution} crop=${resolutionInfo?.cropRect}",
                    )
                } else {
                    val binding = bindPhotoWithFallback(
                        provider = provider,
                        lifecycleOwner = lifecycleOwner,
                        selector = selector,
                        createPreview = ::createPreview,
                        viewPortRatio = photoViewPortRatio,
                        cameraInfo = cameraInfo,
                        photoAspect = photoAspect,
                        selectedPhotoSize = selectedPhotoSize?.let {
                            PhotoSize(it.width, it.height)
                        },
                        jpegQuality = settings.photoQuality,
                        photoFormat = effectivePhotoFormat,
                        targetRotation = captureRotation,
                        nightModeSupported = nightModeSupported,
                        effectiveLens = effectiveLens,
                        hasFlash = hasFlash,
                        flashMode = _uiState.value.flashMode,
                    ) ?: throw IllegalStateException("Falha ao abrir a câmera em modo foto")
                    boundCamera = binding.camera
                    imageCapture = binding.photo
                    videoCapture = null
                    videoRecorder = null
                    boundPhotoFormat = binding.photoFormat
                    boundNightMode = nightModeEnabled && binding.usesNightMode
                    val resolutionInfo = binding.photo.resolutionInfo
                    val cameraId = runCatching {
                        Camera2Interop.getCameraId(boundCamera.cameraInfo)
                    }.getOrElse { "?" }
                    Log.i(
                        TAG,
                        "Câmera pronta; id=$cameraId " +
                            "${effectiveLens.name} ${aspectRatio.label} " +
                            "viewport=${viewWidthPx}x$viewHeightPx " +
                            "JPEG=${resolutionInfo?.resolution} crop=${resolutionInfo?.cropRect}",
                    )
                }

                camera = boundCamera
                currentZoom = 1f
                boundCamera.cameraControl.setZoomRatio(1f)
                boundCamera.cameraControl.setExposureCompensationIndex(0)
                boundCamera.cameraControl.enableTorch(false)

                val exposureState = boundCamera.cameraInfo.exposureState
                val exposureRange = if (exposureState.isExposureCompensationSupported) {
                    exposureState.exposureCompensationRange.let { it.lower..it.upper }
                } else {
                    0..0
                }
                Log.i(
                    TAG,
                    "Exposição CameraX: suportada=${exposureState.isExposureCompensationSupported} " +
                        "range=${exposureState.exposureCompensationRange} " +
                        "step=${exposureState.exposureCompensationStep}",
                )

                _uiState.value = _uiState.value.copy(
                    isReady = true,
                    isRebinding = false,
                    errorMessage = null,
                    lensFacing = effectiveLens,
                    canSwitchLens = canSwitchLens,
                    hasUltrawide = hasUltrawide,
                    ultrawideZoomFactor = ultrawide?.zoomFactor ?: 1f,
                    hasVideo = hasVideo,
                    aspectRatio = photoAspect,
                    videoAspect = videoAspect,
                    backPhotoSizeOptions = backPhotoSizeOptions,
                    ultrawidePhotoSizeOptions = ultrawidePhotoSizeOptions,
                    frontPhotoSizeOptions = frontPhotoSizeOptions,
                    backPhotoSizeKey = backPhotoSizeKey,
                    ultrawidePhotoSizeKey = ultrawidePhotoSizeKey,
                    frontPhotoSizeKey = frontPhotoSizeKey,
                    photoQuality = settings.photoQuality,
                    photoFormat = boundPhotoFormat,
                    photoFormatOptions = photoFormatOptions,
                    hdrSupported = hdrSupported,
                    hdrAutoEnabled = hdrAutoEnabled,
                    nightModeSupported = nightModeSupported,
                    nightModeEnabled = boundNightMode,
                    isDark = false,
                    backVideoSizeOptions = backVideoSizeOptions,
                    ultrawideVideoSizeOptions = ultrawideVideoSizeOptions,
                    frontVideoSizeOptions = frontVideoSizeOptions,
                    backVideoSizeKey = backVideoSizeKey,
                    ultrawideVideoSizeKey = ultrawideVideoSizeKey,
                    frontVideoSizeKey = frontVideoSizeKey,
                    fpsOptions = fpsOptions,
                    selectedVideoFps = boundFps,
                    stabilizationSupported = stabilizationSupported,
                    stabilizationEnabled = stabilizationEnabled,
                    captureSounds = settings.captureSounds,
                    gridStyle = settings.gridStyle,
                    hasFlash = hasFlash,
                    hasAutoFocus = hasAutoFocus,
                    hasMetering = hasMetering,
                    exposureRange = exposureRange,
                    exposureStepEv = exposureState.exposureCompensationStep.toFloat(),
                    exposureIndex = 0,
                    zoomRatio = 1f,
                    countdown = null,
                    isRecording = false,
                    isPaused = false,
                    isStopping = false,
                    canTakePhotoDuringVideo = canTakePhotoDuringVideo,
                    recordingSeconds = 0,
                    flashMode = if (captureMode == CaptureMode.VIDEO) {
                        FlashMode.OFF
                    } else {
                        _uiState.value.flashMode
                    },
                )
                applyCaptureOptions()
            } catch (t: Throwable) {
                Log.e(TAG, "Falha ao vincular a câmera", t)
                _uiState.value = _uiState.value.copy(
                    isReady = false,
                    isRebinding = false,
                    errorMessage = cameraErrorMessage,
                )
            }
        }, mainExecutor)
    }

    private fun bindVideoWithPhoto(
        provider: ProcessCameraProvider,
        lifecycleOwner: LifecycleOwner,
        selector: CameraSelector,
        preview: Preview,
        video: VideoCapture<Recorder>,
        viewPort: ViewPort,
        cameraInfo: CameraInfo,
        photoAspect: CaptureAspectRatio,
        selectedPhotoSize: Size?,
        photoOptions: List<PhotoSizeOption>,
        jpegQuality: Int,
        photoFormat: PhotoFormat,
        targetRotation: Int,
        videoAspectLabel: String,
    ): VideoBinding? {
        val fallbackTarget = photoOptions
            .filter {
                it.aspect == photoAspect &&
                    it.width.toLong() * it.height <= 2_000_000
            }
            .maxByOrNull { it.width.toLong() * it.height }
            ?.size
        val targets = listOfNotNull(selectedPhotoSize, fallbackTarget).distinct()

        for (target in targets) {
            val candidate = runCatching {
                buildImageCapture(
                    cameraInfo = cameraInfo,
                    photoAspect = photoAspect,
                    targetSize = target,
                    jpegQuality = jpegQuality,
                    photoFormat = photoFormat,
                    targetRotation = targetRotation,
                )
            }.getOrNull() ?: continue
            val group = UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(video)
                .addUseCase(candidate)
                .setViewPort(viewPort)
                .build()
            try {
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, group)
                Log.i(TAG, "Foto durante vídeo habilitada; target=$target")
                return VideoBinding(camera, candidate)
            } catch (t: Throwable) {
                Log.w(TAG, "Vídeo+foto indisponível para $target", t)
            }
        }

        return try {
            provider.unbindAll()
            val group = UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(video)
                .setViewPort(viewPort)
                .build()
            val camera = provider.bindToLifecycle(lifecycleOwner, selector, group)
            Log.i(TAG, "Foto durante vídeo indisponível; abrindo só vídeo em $videoAspectLabel")
            VideoBinding(camera, null)
        } catch (t: Throwable) {
            Log.w(TAG, "Falha ao abrir vídeo em $videoAspectLabel", t)
            null
        }
    }

    fun setPhotoSize(lens: CameraLens, option: PhotoSizeOption) {
        val current = when (lens) {
            CameraLens.BACK -> settings.photoSizeBack
            CameraLens.ULTRAWIDE -> settings.photoSizeUltra
            CameraLens.FRONT -> settings.photoSizeFront
        }
        if (current == option.key) return
        val next = when (lens) {
            CameraLens.BACK -> settings.copy(photoSizeBack = option.key)
            CameraLens.ULTRAWIDE -> settings.copy(photoSizeUltra = option.key)
            CameraLens.FRONT -> settings.copy(photoSizeFront = option.key)
        }
        val state = _uiState.value
        _uiState.value = state.copy(
            aspectRatio = if (lens == state.lensFacing) option.aspect else state.aspectRatio,
        )
        updateSettings(next, requiresRebind = lens == state.lensFacing)
    }

    fun setVideoSize(lens: CameraLens, option: VideoSizeOption) {
        val current = when (lens) {
            CameraLens.BACK -> settings.videoSizeBack
            CameraLens.ULTRAWIDE -> settings.videoSizeUltra
            CameraLens.FRONT -> settings.videoSizeFront
        }
        if (current == option.name) return
        val next = when (lens) {
            CameraLens.BACK -> settings.copy(videoSizeBack = option.name)
            CameraLens.ULTRAWIDE -> settings.copy(videoSizeUltra = option.name)
            CameraLens.FRONT -> settings.copy(videoSizeFront = option.name)
        }
        val state = _uiState.value
        _uiState.value = state.copy(
            videoAspect = if (lens == state.lensFacing) {
                if (option.use16x9) {
                    CaptureAspectRatio.WIDE
                } else {
                    CaptureAspectRatio.STANDARD
                }
            } else {
                state.videoAspect
            },
        )
        updateSettings(next, requiresRebind = lens == state.lensFacing)
    }

    fun setHdrAuto(enabled: Boolean) {
        if (!_uiState.value.hdrSupported) return
        if (settings.hdrAuto == enabled) return
        updateSettings(settings.copy(hdrAuto = enabled), requiresRebind = false)
        applyCaptureOptions()
    }

    fun toggleNightMode() {
        val state = _uiState.value
        if (!state.nightModeSupported || state.captureMode != CaptureMode.PHOTO) return
        _uiState.value = state.copy(nightModeEnabled = !state.nightModeEnabled)
        applyCaptureOptions()
    }

    fun setVideoFps(fps: Int) {
        if (fps !in _uiState.value.fpsOptions) return
        if (settings.videoFps == fps) return
        updateSettings(settings.copy(videoFps = fps), requiresRebind = true)
    }

    fun setStabilization(enabled: Boolean) {
        if (enabled && !_uiState.value.stabilizationSupported) return
        if (settings.stabilization == enabled) return
        updateSettings(settings.copy(stabilization = enabled), requiresRebind = true)
    }

    fun setPhotoQuality(value: Int) {
        if (value !in PHOTO_QUALITY_OPTIONS) return
        if (settings.photoQuality == value) return
        updateSettings(settings.copy(photoQuality = value), requiresRebind = true)
    }

    fun setPhotoFormat(value: PhotoFormat) {
        if (value !in _uiState.value.photoFormatOptions) return
        if (settings.photoFormat == value) return
        updateSettings(settings.copy(photoFormat = value), requiresRebind = true)
    }

    fun setCaptureSounds(enabled: Boolean) {
        if (settings.captureSounds == enabled) return
        updateSettings(settings.copy(captureSounds = enabled), requiresRebind = false)
    }

    fun setGridStyle(style: GridStyle) {
        if (settings.gridStyle == style) return
        updateSettings(settings.copy(gridStyle = style), requiresRebind = false)
    }

    private fun updateSettings(next: CameraSettings, requiresRebind: Boolean) {
        if (requiresRebind) cancelVideoStart()
        settings = next
        settingsStore.save(next)
        val state = _uiState.value
        _uiState.value = state.copy(
            backPhotoSizeKey = next.photoSizeBack.takeIf { key ->
                state.backPhotoSizeOptions.any { it.key == key }
            } ?: state.backPhotoSizeKey,
            ultrawidePhotoSizeKey = next.photoSizeUltra.takeIf { key ->
                state.ultrawidePhotoSizeOptions.any { it.key == key }
            } ?: state.ultrawidePhotoSizeKey,
            frontPhotoSizeKey = next.photoSizeFront.takeIf { key ->
                state.frontPhotoSizeOptions.any { it.key == key }
            } ?: state.frontPhotoSizeKey,
            backVideoSizeKey = next.videoSizeBack.takeIf { key ->
                state.backVideoSizeOptions.any { it.name == key }
            } ?: state.backVideoSizeKey,
            ultrawideVideoSizeKey = next.videoSizeUltra.takeIf { key ->
                state.ultrawideVideoSizeOptions.any { it.name == key }
            } ?: state.ultrawideVideoSizeKey,
            frontVideoSizeKey = next.videoSizeFront.takeIf { key ->
                state.frontVideoSizeOptions.any { it.name == key }
            } ?: state.frontVideoSizeKey,
            photoQuality = next.photoQuality,
            photoFormat = next.photoFormat.takeIf { it in state.photoFormatOptions }
                ?: PhotoFormat.JPEG,
            hdrAutoEnabled = next.hdrAuto && state.hdrSupported,
            selectedVideoFps = next.videoFps,
            stabilizationEnabled = next.stabilization && state.stabilizationSupported,
            captureSounds = next.captureSounds,
            gridStyle = next.gridStyle,
            settingsRevision = if (requiresRebind) {
                state.settingsRevision + 1
            } else {
                state.settingsRevision
            },
        )
    }

    fun selectVideoAspect(aspectRatio: CaptureAspectRatio) {
        val state = _uiState.value
        if (
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null
        ) {
            return
        }
        val use16x9 = when (aspectRatio) {
            CaptureAspectRatio.WIDE -> true
            CaptureAspectRatio.STANDARD -> false
            else -> return
        }
        val options = when (state.lensFacing) {
            CameraLens.BACK -> state.backVideoSizeOptions
            CameraLens.ULTRAWIDE -> state.ultrawideVideoSizeOptions
            CameraLens.FRONT -> state.frontVideoSizeOptions
        }
        val currentKey = when (state.lensFacing) {
            CameraLens.BACK -> state.backVideoSizeKey
            CameraLens.ULTRAWIDE -> state.ultrawideVideoSizeKey
            CameraLens.FRONT -> state.frontVideoSizeKey
        }
        val current = options.firstOrNull { it.name == currentKey }
        if (current != null && current.use16x9 == use16x9) return
        val option = options
            .firstOrNull { it.use16x9 == use16x9 && it.quality == current?.quality }
            ?: options
                .filter { it.use16x9 == use16x9 }
                .maxByOrNull { it.width.toLong() * it.height }
            ?: return
        setVideoSize(state.lensFacing, option)
    }

    fun setCaptureMode(mode: CaptureMode) {
        cancelVideoStart()
        val state = _uiState.value
        if (state.isRecording || state.countdown != null) return
        if (state.captureMode == mode) return
        if (mode == CaptureMode.VIDEO && !state.hasVideo) return
        camera?.cameraControl?.enableTorch(false)
        _uiState.value = state.copy(
            captureMode = mode,
            flashMode = FlashMode.OFF,
            captureError = null,
        )
    }

    fun selectAspectRatio(aspectRatio: CaptureAspectRatio) {
        val state = _uiState.value
        if (
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null
        ) {
            return
        }
        val options = when (state.lensFacing) {
            CameraLens.BACK -> state.backPhotoSizeOptions
            CameraLens.ULTRAWIDE -> state.ultrawidePhotoSizeOptions
            CameraLens.FRONT -> state.frontPhotoSizeOptions
        }
        val option = bestPhotoOptionForAspect(options, aspectRatio) ?: return
        setPhotoSize(state.lensFacing, option)
    }

    fun toggleLens() {
        cancelVideoStart()
        val state = _uiState.value
        if (
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null ||
            !state.isReady ||
            !state.canSwitchLens
        ) {
            return
        }
        val target = if (state.lensFacing.isFront) {
            CameraLens.BACK
        } else {
            CameraLens.FRONT
        }
        preserveAspectForLens(target)
        val updated = _uiState.value
        camera?.cameraControl?.enableTorch(false)
        _uiState.value = updated.copy(
            lensFacing = target,
            flashMode = FlashMode.OFF,
            captureError = null,
        )
    }

    fun selectLens(lens: CameraLens) {
        cancelVideoStart()
        val state = _uiState.value
        if (
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null ||
            !state.isReady
        ) {
            return
        }
        val available = when (lens) {
            CameraLens.BACK -> true
            CameraLens.ULTRAWIDE -> state.hasUltrawide
            CameraLens.FRONT -> state.canSwitchLens
        }
        if (!available || state.lensFacing == lens) return
        preserveAspectForLens(lens)
        val updated = _uiState.value
        camera?.cameraControl?.enableTorch(false)
        _uiState.value = updated.copy(
            lensFacing = lens,
            flashMode = FlashMode.OFF,
            captureError = null,
        )
    }

    private fun preserveAspectForLens(target: CameraLens) {
        when (_uiState.value.captureMode) {
            CaptureMode.PHOTO -> preservePhotoAspectForLens(target)
            CaptureMode.VIDEO -> preserveVideoAspectForLens(target)
        }
    }

    private fun preserveVideoAspectForLens(target: CameraLens) {
        val state = _uiState.value
        if (state.captureMode != CaptureMode.VIDEO) return
        val currentKey = when (state.lensFacing) {
            CameraLens.BACK -> state.backVideoSizeKey
            CameraLens.ULTRAWIDE -> state.ultrawideVideoSizeKey
            CameraLens.FRONT -> state.frontVideoSizeKey
        }
        val current = videoOptionsFor(state.lensFacing).firstOrNull { it.name == currentKey }
        val use16x9 = current?.use16x9 ?: (state.videoAspect == CaptureAspectRatio.WIDE)
        val options = videoOptionsFor(target)
        val option = options.firstOrNull {
            it.use16x9 == use16x9 && it.quality == current?.quality
        } ?: options
            .filter { it.use16x9 == use16x9 }
            .maxByOrNull { it.width.toLong() * it.height }
            ?: return
        val targetKey = when (target) {
            CameraLens.BACK -> state.backVideoSizeKey
            CameraLens.ULTRAWIDE -> state.ultrawideVideoSizeKey
            CameraLens.FRONT -> state.frontVideoSizeKey
        }
        if (option.name != targetKey) {
            setVideoSize(target, option)
        }
    }

    private fun preservePhotoAspectForLens(target: CameraLens) {
        val state = _uiState.value
        if (state.captureMode != CaptureMode.PHOTO) return
        val currentKey = when (state.lensFacing) {
            CameraLens.BACK -> state.backPhotoSizeKey
            CameraLens.ULTRAWIDE -> state.ultrawidePhotoSizeKey
            CameraLens.FRONT -> state.frontPhotoSizeKey
        }
        val option = pickPhotoOptionForAspect(
            currentOptions = photoOptionsFor(state.lensFacing),
            currentKey = currentKey,
            targetOptions = photoOptionsFor(target),
        ) ?: bestPhotoOptionForAspect(photoOptionsFor(target), state.aspectRatio)
            ?: return
        val targetKey = when (target) {
            CameraLens.BACK -> state.backPhotoSizeKey
            CameraLens.ULTRAWIDE -> state.ultrawidePhotoSizeKey
            CameraLens.FRONT -> state.frontPhotoSizeKey
        }
        if (option.key != targetKey) {
            setPhotoSize(target, option)
        }
    }

    private fun photoOptionsFor(lens: CameraLens): List<PhotoSizeOption> {
        val state = _uiState.value
        return when (lens) {
            CameraLens.BACK -> state.backPhotoSizeOptions
            CameraLens.ULTRAWIDE -> state.ultrawidePhotoSizeOptions
            CameraLens.FRONT -> state.frontPhotoSizeOptions
        }
    }

    private fun videoOptionsFor(lens: CameraLens): List<VideoSizeOption> {
        val state = _uiState.value
        return when (lens) {
            CameraLens.BACK -> state.backVideoSizeOptions
            CameraLens.ULTRAWIDE -> state.ultrawideVideoSizeOptions
            CameraLens.FRONT -> state.frontVideoSizeOptions
        }
    }

    fun cycleFlash() {
        val state = _uiState.value
        if (state.isCapturing || state.isRecording || state.countdown != null || !state.isReady) {
            return
        }
        if (state.captureMode == CaptureMode.VIDEO) {
            if (state.lensFacing.isFront || !state.hasFlash) return
            val next = if (state.flashMode == FlashMode.ON) {
                FlashMode.OFF
            } else {
                FlashMode.ON
            }
            camera?.cameraControl?.enableTorch(next == FlashMode.ON)
            _uiState.value = state.copy(flashMode = next)
            return
        }

        val isFront = state.lensFacing.isFront
        if (!isFront && !state.hasFlash) return

        val next = if (isFront) {
            if (state.flashMode == FlashMode.ON) FlashMode.OFF else FlashMode.ON
        } else {
            when (state.flashMode) {
                FlashMode.OFF -> FlashMode.ON
                FlashMode.ON -> FlashMode.AUTO
                FlashMode.AUTO -> FlashMode.OFF
            }
        }
        imageCapture?.flashMode = when {
            isFront && next == FlashMode.ON -> ImageCapture.FLASH_MODE_SCREEN
            isFront -> ImageCapture.FLASH_MODE_OFF
            else -> next.toImageCaptureMode()
        }
        _uiState.value = state.copy(flashMode = next)
    }

    fun cycleTimer() {
        val state = _uiState.value
        if (
            state.captureMode == CaptureMode.VIDEO ||
            state.isCapturing ||
            state.countdown != null
        ) {
            return
        }
        val next = when (state.timerSeconds) {
            0 -> 3
            3 -> 5
            5 -> 10
            else -> 0
        }
        _uiState.value = state.copy(timerSeconds = next)
    }

    fun setExposureIndex(index: Int) {
        val state = _uiState.value
        if (state.isCapturing || state.isRecording || state.countdown != null || !state.isReady) {
            return
        }
        val range = state.exposureRange
        if (range.first == range.last) return
        val clamped = index.coerceIn(range.first, range.last)
        _uiState.value = state.copy(exposureIndex = clamped)
        applyCaptureOptions()
    }

    @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
    private fun applyCaptureOptions() {
        val boundCamera = camera ?: return
        val state = _uiState.value
        try {
            val builder = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,
                    state.exposureIndex,
                )
            if (state.nightModeSupported || state.hdrSupported) {
                val sceneMode = when {
                    state.captureMode != CaptureMode.PHOTO ->
                        CaptureRequest.CONTROL_SCENE_MODE_DISABLED
                    state.nightModeEnabled ->
                        CaptureRequest.CONTROL_SCENE_MODE_NIGHT
                    state.hdrAutoEnabled ->
                        CaptureRequest.CONTROL_SCENE_MODE_HDR
                    else -> CaptureRequest.CONTROL_SCENE_MODE_DISABLED
                }
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_SCENE_MODE,
                    sceneMode,
                )
            }
            val future = Camera2CameraControl.from(boundCamera.cameraControl)
                .setCaptureRequestOptions(builder.build())
            future.addListener(
                {
                    runCatching { future.get() }
                        .onFailure { t ->
                            Log.e(TAG, "Falha ao aplicar exposição/efeitos", t)
                        }
                },
                mainExecutor,
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Falha ao configurar exposição/efeitos via Camera2", t)
        }
    }

    fun zoomBy(factor: Float) {
        val state = _uiState.value
        if (
            !state.isReady ||
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null
        ) {
            return
        }
        val boundCamera = camera ?: return
        val zoomState = boundCamera.cameraInfo.zoomState.value ?: return
        val next = (currentZoom * factor)
            .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        if (abs(next - currentZoom) < 0.001f) return
        currentZoom = next
        boundCamera.cameraControl.setZoomRatio(next)
        _uiState.value = state.copy(zoomRatio = next)
    }

    fun focus(point: MeteringPoint): Boolean {
        val state = _uiState.value
        if (
            state.isCapturing ||
            state.isRecording ||
            state.countdown != null ||
            !state.isReady
        ) {
            return false
        }
        val boundCamera = camera ?: return false
        val focusCandidates = if (state.hasAutoFocus) {
            listOf(
                "AF+AE" to FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                ).setAutoCancelDuration(3, TimeUnit.SECONDS).build(),
                "AF" to FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AF,
                ).setAutoCancelDuration(3, TimeUnit.SECONDS).build(),
            )
        } else {
            emptyList()
        }
        val candidates = focusCandidates + (
            "AE" to FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AE,
            ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
            )
        val chosen = candidates.firstOrNull { (_, action) ->
            runCatching {
                boundCamera.cameraInfo.isFocusMeteringSupported(action)
            }.getOrDefault(false)
        } ?: run {
            Log.i(TAG, "Foco: nenhuma região AF/AE suportada")
            return false
        }
        if (_uiState.value.exposureIndex != 0) {
            _uiState.value = _uiState.value.copy(exposureIndex = 0)
            applyCaptureOptions()
        }
        val future = runCatching {
            boundCamera.cameraControl.startFocusAndMetering(chosen.second)
        }.getOrNull() ?: return false

        Log.i(
            TAG,
            "Foco: autofoco=${state.hasAutoFocus} modo=${chosen.first}",
        )
        future.addListener({
            try {
                val result = future.get()
                if (chosen.first != "AE") {
                    Log.i(TAG, "Foco: sucesso=${result.isFocusSuccessful()}")
                } else {
                    Log.i(TAG, "Foco: exposição medida (câmera sem autofoco)")
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Foco: falha", t)
            }
        }, mainExecutor)
        return true
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        if (_uiState.value.countdown != null) {
            _uiState.value = _uiState.value.copy(countdown = null)
        }
    }

    fun takePhoto() {
        val state = _uiState.value
        if (state.captureMode == CaptureMode.VIDEO) return
        if (state.countdown != null) {
            cancelCountdown()
            return
        }
        if (!state.isReady || imageCapture == null) {
            _uiState.value = state.copy(captureError = cameraNotReadyMessage)
            return
        }
        if (state.timerSeconds > 0) {
            startCountdown(state.timerSeconds)
            return
        }
        captureNow()
    }

    fun takePhotoDuringVideo() {
        val state = _uiState.value
        if (!state.isRecording || state.isStopping || !state.isReady) return
        if (imageCapture == null) return
        captureNow(duringVideo = true)
    }

    private fun startCountdown(seconds: Int) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            try {
                for (remaining in seconds downTo 1) {
                    _uiState.value = _uiState.value.copy(
                        countdown = remaining,
                        captureError = null,
                    )
                    delay(1_000)
                }
                _uiState.value = _uiState.value.copy(countdown = null)
                captureNow()
            } catch (_: CancellationException) {
                _uiState.value = _uiState.value.copy(countdown = null)
            }
        }
    }

    private fun captureNow(duringVideo: Boolean = false) {
        val state = _uiState.value
        if (!duringVideo && state.captureMode == CaptureMode.VIDEO) return
        if (duringVideo && !state.isRecording) return

        val capture = imageCapture
        if (!state.isReady || capture == null) {
            _uiState.value = state.copy(captureError = cameraNotReadyMessage)
            return
        }

        _uiState.value = state.copy(
            pendingPhotos = state.pendingPhotos + 1,
            captureError = null,
            captureFlashId = state.captureFlashId + 1,
        )
        sounds.shutter(settings.captureSounds && !duringVideo)
        val takenAt = System.currentTimeMillis()
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, newPhotoDisplayName())
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/MinimalCam",
            )
            put(MediaStore.MediaColumns.DATE_TAKEN, takenAt)
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            contentResolver,
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            contentValues,
        ).build()

        capture.targetRotation = captureTargetRotation()
        capture.takePicture(
            outputOptions,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = output.savedUri
                    Log.i(TAG, "Foto salva: $savedUri")
                    if (savedUri == null) {
                        _uiState.value = _uiState.value.copy(
                            pendingPhotos = (_uiState.value.pendingPhotos - 1)
                                .coerceAtLeast(0),
                            captureError = captureErrorMessage,
                        )
                        return
                    }
                    val finish = {
                        _uiState.value = _uiState.value.copy(
                            pendingPhotos = (_uiState.value.pendingPhotos - 1)
                                .coerceAtLeast(0),
                            captureError = null,
                            lastMediaUri = savedUri,
                            lastMediaIsVideo = false,
                        )
                    }
                    if (!state.lensFacing.isFront) {
                        finish()
                        return
                    }
                    viewModelScope.launch(Dispatchers.IO) {
                        mirrorJpegExif(contentResolver, savedUri)
                        mainExecutor.execute(finish)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Falha ao salvar a foto", exception)
                    _uiState.value = _uiState.value.copy(
                        pendingPhotos = (_uiState.value.pendingPhotos - 1)
                            .coerceAtLeast(0),
                        captureError = captureErrorMessage,
                    )
                }
            },
        )
    }

    fun toggleRecording() {
        val state = _uiState.value
        if (state.captureMode != CaptureMode.VIDEO || !state.isReady) return
        if (state.isStopping) return
        if (state.isRecording) {
            if (SystemClock.elapsedRealtime() - recordingStartedAtElapsed < 500) {
                Toast.makeText(
                    getApplication(),
                    videoStopWaitMessage,
                    Toast.LENGTH_SHORT,
                ).show()
                return
            }
            stopRecording()
            return
        }
        if (state.isCapturing || state.countdown != null) return
        if (videoStartJob?.isActive == true) return
        startVideoRecording()
    }

    fun stopRecording() {
        cancelVideoStart()
        val state = _uiState.value
        if (!state.isRecording || state.isStopping) return
        _uiState.value = state.copy(isStopping = true)
        runCatching { recording?.stop() }
            .onFailure {
                Log.e(TAG, "Falha ao parar a gravação", it)
                _uiState.value = _uiState.value.copy(
                    isStopping = false,
                    captureError = videoErrorMessage,
                )
            }
    }

    fun toggleRecordingPause() {
        val state = _uiState.value
        if (!state.isRecording || state.isStopping) return
        val current = recording ?: return
        runCatching {
            if (state.isPaused) {
                current.resume()
            } else {
                current.pause()
            }
        }.onFailure {
            Log.e(TAG, "Falha ao pausar/retomar a gravação", it)
        }
    }

    private fun startVideoRecording() {
        val state = _uiState.value
        val recorder = videoRecorder
        if (recorder == null) {
            _uiState.value = state.copy(captureError = cameraNotReadyMessage)
            return
        }

        val hasAudio = getApplication<Application>().checkSelfPermission(
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val soundEnabled = settings.captureSounds
        if (soundEnabled) {
            sounds.startVideo(true)
        }
        if (soundEnabled && hasAudio) {
            videoStartJob = viewModelScope.launch {
                delay(VIDEO_START_PREROLL_MS)
                if (videoRecorder !== recorder) return@launch
                val current = _uiState.value
                if (current.captureMode != CaptureMode.VIDEO || current.isRecording) {
                    return@launch
                }
                beginVideoRecording(recorder, hasAudio)
            }
        } else {
            beginVideoRecording(recorder, hasAudio)
        }
    }

    private fun beginVideoRecording(recorder: Recorder, hasAudio: Boolean) {
        val state = _uiState.value
        if (recording != null || state.isRecording) return

        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, newVideoDisplayName())
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MOVIES}/MinimalCam",
            )
            put(MediaStore.Video.Media.DATE_TAKEN, System.currentTimeMillis())
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val outputOptions = MediaStoreOutputOptions.Builder(
            contentResolver,
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
        ).setContentValues(contentValues).build()

        try {
            videoCapture?.targetRotation = captureTargetRotation()
            val pending = recorder.prepareRecording(getApplication(), outputOptions)
            if (
                hasAudio &&
                getApplication<Application>().checkSelfPermission(
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                pending.withAudioEnabled()
            }
            recording = pending.start(mainExecutor) { event ->
                handleVideoRecordEvent(event)
            }
            recordingStartedAtElapsed = SystemClock.elapsedRealtime()
            _uiState.value = state.copy(
                isRecording = true,
                isPaused = false,
                isStopping = false,
                recordingSeconds = 0,
                captureError = null,
            )
            Log.i(TAG, "Gravação iniciada; áudio=$hasAudio")
        } catch (t: Throwable) {
            Log.e(TAG, "Falha ao iniciar a gravação", t)
            recording = null
            _uiState.value = state.copy(
                isRecording = false,
                isPaused = false,
                isStopping = false,
                recordingSeconds = 0,
                captureError = null,
            )
            if (!fallbackTo30FpsAfterVideoError()) {
                _uiState.value = _uiState.value.copy(captureError = videoErrorMessage)
            }
        }
    }

    private fun handleVideoRecordEvent(event: VideoRecordEvent) {
        when (event) {
            is VideoRecordEvent.Start -> {
                recordingStartedAtElapsed = SystemClock.elapsedRealtime()
                _uiState.value = _uiState.value.copy(
                    isRecording = true,
                    isPaused = false,
                    isStopping = false,
                    captureError = null,
                )
            }

            is VideoRecordEvent.Pause -> {
                _uiState.value = _uiState.value.copy(isPaused = true)
            }

            is VideoRecordEvent.Resume -> {
                _uiState.value = _uiState.value.copy(isPaused = false)
            }

            is VideoRecordEvent.Status -> {
                val seconds = (
                    event.recordingStats.recordedDurationNanos / 1_000_000_000L
                    ).toInt()
                if (_uiState.value.isRecording && !_uiState.value.isPaused) {
                    _uiState.value = _uiState.value.copy(recordingSeconds = seconds)
                }
            }

            is VideoRecordEvent.Finalize -> {
                recording = null
                camera?.cameraControl?.enableTorch(false)
                val uri = event.outputResults.outputUri
                if (event.hasError()) {
                    Log.e(
                        TAG,
                        "Gravação finalizada com erro: ${event.error}",
                        event.cause,
                    )
                    if (uri != Uri.EMPTY) {
                        runCatching { contentResolver.delete(uri, null, null) }
                            .onFailure {
                                Log.w(TAG, "Falha ao limpar o vídeo com erro", it)
                            }
                    }
                    _uiState.value = _uiState.value.copy(
                        isRecording = false,
                        isPaused = false,
                        isStopping = false,
                        recordingSeconds = 0,
                        flashMode = FlashMode.OFF,
                        captureError = null,
                    )
                    if (!fallbackTo30FpsAfterVideoError()) {
                        _uiState.value = _uiState.value.copy(captureError = videoErrorMessage)
                    }
                } else {
                    Log.i(TAG, "Vídeo salvo: $uri")
                    val savedUri = uri.takeIf { it != Uri.EMPTY }
                    _uiState.value = _uiState.value.copy(
                        isRecording = false,
                        isPaused = false,
                        isStopping = false,
                        recordingSeconds = 0,
                        flashMode = FlashMode.OFF,
                        lastMediaUri = savedUri ?: _uiState.value.lastMediaUri,
                        lastMediaIsVideo = savedUri != null,
                        captureError = null,
                    )
                }
            }
        }
    }

    fun refreshLastMedia() {
        if (_uiState.value.pendingPhotos > 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val latest = runCatching {
                loadGalleryItems(contentResolver).firstOrNull()
            }.getOrNull()
            _uiState.value = _uiState.value.copy(
                lastMediaUri = latest?.uri,
                lastMediaIsVideo = latest?.isVideo ?: false,
            )
        }
    }

    fun unbindPreview() {
        cancelVideoStart()
        cancelCountdown()
        recording?.stop()
        recording = null
        bindGeneration++
        camera = null
        imageCapture = null
        videoCapture = null
        videoRecorder = null
        currentZoom = 1f
        cameraProvider?.unbindAll()
        val previous = _uiState.value
        _uiState.value = previous.copy(
            isReady = false,
            isRebinding = false,
            countdown = null,
            isRecording = false,
            isPaused = false,
            isStopping = false,
            canTakePhotoDuringVideo = false,
            recordingSeconds = 0,
            flashMode = if (previous.captureMode == CaptureMode.VIDEO) {
                FlashMode.OFF
            } else {
                previous.flashMode
            },
        )
    }

    override fun onCleared() {
        cancelVideoStart()
        cancelCountdown()
        recording?.stop()
        recording = null
        sounds.release()
        bindGeneration++
        camera = null
        imageCapture = null
        videoCapture = null
        videoRecorder = null
        cameraProvider?.unbindAll()
    }

    private fun newPhotoDisplayName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "MinimalCam_$timestamp.jpg"
    }

    private fun newVideoDisplayName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "MinimalCam_$timestamp.mp4"
    }

    private fun buildVideoRecorder(
        use16x9: Boolean,
        supportedQualities: List<Quality>,
        preferredQualityName: String,
    ): Recorder? {
        if (supportedQualities.isEmpty()) return null
        val ordered = mutableListOf<Quality>()
        supportedQualities
            .firstOrNull { it.storageKey == preferredQualityName }
            ?.let(ordered::add)
        listOf(Quality.FHD, Quality.HD, Quality.SD).forEach {
            if (it in supportedQualities && it !in ordered) ordered += it
        }
        supportedQualities.forEach {
            if (it !in ordered) ordered += it
        }
        val qualitySelector = QualitySelector.fromOrderedList(
            ordered,
            FallbackStrategy.lowerQualityOrHigherThan(ordered.last()),
        )
        return Recorder.Builder()
            .setQualitySelector(qualitySelector)
            .setAspectRatio(
                if (use16x9) {
                    AspectRatio.RATIO_16_9
                } else {
                    AspectRatio.RATIO_4_3
                },
            )
            .build()
    }

    private fun FlashMode.toImageCaptureMode(): Int = when (this) {
        FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        FlashMode.ON -> ImageCapture.FLASH_MODE_ON
        FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
    }

    private data class VideoBinding(
        val camera: Camera,
        val photo: ImageCapture?,
    )

    private data class VideoBound(
        val binding: VideoBinding,
        val recorder: Recorder,
        val video: VideoCapture<Recorder>,
        val fps: Int,
    )

    private fun maxVideoFpsForSize(
        characteristics: CameraCharacteristics?,
        size: Size?,
    ): Int? {
        if (characteristics == null || size == null) return null
        val map = characteristics
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?: return null
        val minDuration = runCatching {
            map.getOutputMinFrameDuration(MediaRecorder::class.java, size)
        }.getOrNull()?.takeIf { it > 0L } ?: return null
        return (1_000_000_000L / minDuration).toInt()
    }

    private fun fallbackTo30FpsAfterVideoError(): Boolean {
        val state = _uiState.value
        if (state.selectedVideoFps <= 30) return false
        Log.w(TAG, "Gravação em ${state.selectedVideoFps} fps falhou; usando 30 fps")
        updateSettings(settings.copy(videoFps = 30), requiresRebind = true)
        return true
    }

    private data class PhotoBinding(
        val camera: Camera,
        val photo: ImageCapture,
        val photoFormat: PhotoFormat,
        val usesNightMode: Boolean,
    )

    private fun bindPhotoWithFallback(
        provider: ProcessCameraProvider,
        lifecycleOwner: LifecycleOwner,
        selector: CameraSelector,
        createPreview: () -> Preview,
        viewPortRatio: Rational,
        cameraInfo: CameraInfo,
        photoAspect: CaptureAspectRatio,
        selectedPhotoSize: PhotoSize?,
        jpegQuality: Int,
        photoFormat: PhotoFormat,
        targetRotation: Int,
        nightModeSupported: Boolean,
        effectiveLens: CameraLens,
        hasFlash: Boolean,
        flashMode: FlashMode,
    ): PhotoBinding? {
        val attempts = photoBindAttempts(selectedPhotoSize, photoFormat, nightModeSupported)
        for (attempt in attempts) {
            try {
                val capture = buildImageCapture(
                    cameraInfo = cameraInfo,
                    photoAspect = photoAspect,
                    targetSize = attempt.targetSize?.let { Size(it.width, it.height) },
                    jpegQuality = jpegQuality,
                    photoFormat = attempt.photoFormat,
                    targetRotation = targetRotation,
                )
                if (effectiveLens.isFront) {
                    capture.screenFlash = screenFlash
                }
                capture.flashMode = when {
                    !effectiveLens.isFront && hasFlash ->
                        flashMode.toImageCaptureMode()
                    effectiveLens.isFront && flashMode == FlashMode.ON ->
                        ImageCapture.FLASH_MODE_SCREEN
                    else -> ImageCapture.FLASH_MODE_OFF
                }
                val group = UseCaseGroup.Builder()
                    .addUseCase(createPreview())
                    .addUseCase(capture)
                if (attempt.useViewPort) {
                    group.setViewPort(
                        ViewPort.Builder(viewPortRatio, Surface.ROTATION_0).build(),
                    )
                }
                if (attempt.useNightMode) {
                    buildNightAnalysis()?.let(group::addUseCase)
                }
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, group.build())
                if (attempt !== attempts.first()) {
                    Log.w(TAG, "Câmera aberta com fallback: ${attempt.label}")
                }
                return PhotoBinding(
                    camera = camera,
                    photo = capture,
                    photoFormat = attempt.photoFormat,
                    usesNightMode = attempt.useNightMode,
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Falha ao abrir câmera (${attempt.label}); tentando próxima", t)
            }
        }
        return null
    }

    private data class UltrawideCamera(
        val id: String,
        val zoomFactor: Float,
    )

    private fun detectUltrawide(provider: ProcessCameraProvider): UltrawideCamera? {
        val defaultBackInfo = runCatching {
            provider.getCameraInfo(CameraSelector.DEFAULT_BACK_CAMERA)
        }.getOrNull() ?: return null
        val defaultId = runCatching {
            Camera2Interop.getCameraId(defaultBackInfo)
        }.getOrNull() ?: return null
        val defaultCharacteristics = runCatching {
            Camera2Interop.getCameraCharacteristics(defaultBackInfo)
        }.getOrNull() ?: return null
        val mainFov = defaultCharacteristics.horizontalFovDegrees() ?: return null
        val mainFocal = defaultCharacteristics
            .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.minOrNull()
        val mainSensor = defaultCharacteristics
            .get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)

        val candidates = provider.availableCameraInfos.mapNotNull { info ->
            val id = runCatching { Camera2Interop.getCameraId(info) }.getOrNull()
                ?: return@mapNotNull null
            if (id == defaultId) return@mapNotNull null
            val characteristics = runCatching {
                Camera2Interop.getCameraCharacteristics(info)
            }.getOrNull() ?: return@mapNotNull null
            if (characteristics.get(CameraCharacteristics.LENS_FACING) !=
                CameraCharacteristics.LENS_FACING_BACK
            ) {
                return@mapNotNull null
            }
            val fov = characteristics.horizontalFovDegrees() ?: return@mapNotNull null
            val focal = characteristics
                .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                ?.minOrNull()
            val sensor = characteristics
                .get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
            val factor = if (mainFocal != null && mainSensor != null &&
                focal != null && sensor != null
            ) {
                relativeZoomFactor(mainFocal, mainSensor.width, focal, sensor.width)
            } else {
                null
            }
            Triple(id, fov, factor)
        }
        val widest = candidates.maxByOrNull { it.second } ?: return null
        if (widest.second < mainFov + 8f) return null
        return UltrawideCamera(
            id = widest.first,
            zoomFactor = widest.third?.coerceIn(0.3f, 0.9f) ?: 1f,
        )
    }

    private fun ultrawideSelector(id: String): CameraSelector =
        CameraSelector.Builder()
            .addCameraFilter { infos ->
                infos.filter {
                    runCatching { Camera2Interop.getCameraId(it) }.getOrNull() == id
                }
            }
            .build()

    private fun CameraCharacteristics.horizontalFovDegrees(): Float? {
        val focal = get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.minOrNull() ?: return null
        val sensor = get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
        if (focal <= 0f || sensor.width <= 0f) return null
        return Math.toDegrees(
            2.0 * atan((sensor.width / (2.0 * focal)).toDouble()),
        ).toFloat()
    }

    private fun jpegSizes(cameraInfo: CameraInfo): List<PhotoSize> = runCatching {
        Camera2Interop.getCameraCharacteristics(cameraInfo)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?.getOutputSizes(ImageFormat.JPEG)
            ?.map { PhotoSize(it.width, it.height) }
            .orEmpty()
    }.getOrDefault(emptyList())

    private fun supportedVideoQualities(cameraInfo: CameraInfo?): List<Quality> =
        runCatching {
            cameraInfo
                ?.let { Recorder.getVideoCapabilities(it).getSupportedQualities(DynamicRange.SDR) }
                .orEmpty()
        }.getOrDefault(emptyList())

    private fun videoSizes(cameraInfo: CameraInfo?): Set<Pair<Int, Int>> = runCatching {
        cameraInfo
            ?.let {
                Camera2Interop.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(MediaRecorder::class.java)
                    ?.map { size -> size.width to size.height }
                    ?.toSet()
            }
            .orEmpty()
    }.getOrDefault(emptySet())

    private fun buildNightAnalysis(): ImageAnalysis? = runCatching {
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(320, 240),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                        ),
                    )
                    .build(),
            )
            .build()
        analysis.setAnalyzer(mainExecutor) { proxy -> analyzeLuma(proxy) }
        analysis
    }.onFailure {
        Log.w(TAG, "Análise de luz indisponível", it)
    }.getOrNull()

    private fun analyzeLuma(proxy: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastLumaCheckAt < 500) return
            lastLumaCheckAt = now
            val plane = proxy.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val base = buffer.position()
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val step = 8
            var total = 0L
            var samples = 0
            var y = 0
            while (y < proxy.height) {
                val row = y * rowStride
                var x = 0
                while (x < proxy.width) {
                    val index = base + row + x * pixelStride
                    if (index < buffer.limit()) {
                        total += buffer.get(index).toInt() and 0xFF
                        samples++
                    }
                    x += step
                }
                y += step
            }
            if (samples == 0) return
            val average = total / samples
            val wasDark = _uiState.value.isDark
            val isDark = if (wasDark) average < 80 else average < 45
            if (isDark != wasDark) {
                _uiState.value = _uiState.value.copy(isDark = isDark)
            }
        } finally {
            proxy.close()
        }
    }

    private fun cancelVideoStart() {
        videoStartJob?.cancel()
        videoStartJob = null
    }

    private companion object {
        const val TAG = "MinimalCam"
        const val VIDEO_START_PREROLL_MS = 360L
    }
}
