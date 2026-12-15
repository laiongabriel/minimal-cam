package com.laion.minimalcam.ui

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.laion.minimalcam.CameraLens
import com.laion.minimalcam.CameraViewModel
import com.laion.minimalcam.CaptureAspectRatio
import com.laion.minimalcam.CaptureMode
import com.laion.minimalcam.GridStyle
import com.laion.minimalcam.R
import com.laion.minimalcam.hasMediaReadPermission
import com.laion.minimalcam.iconRotationForGravity
import com.laion.minimalcam.mediaPermissions
import com.laion.minimalcam.ui.theme.ControlSurface
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Paper
import com.laion.minimalcam.ui.theme.Record
import com.laion.minimalcam.usesBrightPreview
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

@Composable
fun CameraScreen(viewModel: CameraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val screenFlashActive by viewModel.screenFlashActive.collectAsStateWithLifecycle()
    var retryKey by remember { mutableIntStateOf(0) }
    var measuredBottomBarHeightPx by remember { mutableIntStateOf(0) }
    var showExposure by remember { mutableStateOf(false) }
    var showGallery by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var galleryMediaUri by remember { mutableStateOf<Uri?>(null) }
    var openGalleryAfterSave by rememberSaveable { mutableStateOf(false) }
    var showZoomFeedback by remember { mutableStateOf(false) }
    var previousZoom by remember { mutableFloatStateOf(uiState.zoomRatio) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var audioPermissionGranted by remember {
        mutableStateOf(
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var audioRequested by remember { mutableStateOf(false) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        audioPermissionGranted = granted
    }
    var mediaPermissionGranted by remember {
        mutableStateOf(context.hasMediaReadPermission())
    }
    var mediaRequested by rememberSaveable { mutableStateOf(false) }
    var galleryRefreshKey by remember { mutableIntStateOf(0) }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        mediaPermissionGranted = context.hasMediaReadPermission()
        galleryRefreshKey++
    }
    val shutterFlash = remember { Animatable(0f) }
    val iconRotation = remember { Animatable(0f) }
    var iconRotationTarget by remember { mutableIntStateOf(0) }
    val activity = LocalActivity.current
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val topBarHeight = statusBarTop + TopBarContentHeight
    val bottomBarHeight = if (measuredBottomBarHeightPx > 0) {
        with(density) { measuredBottomBarHeightPx.toDp() }
    } else {
        CaptureBarHeight + navigationBarBottom
    }
    val interactionsEnabled = uiState.isReady &&
        uiState.countdown == null &&
        !uiState.isRecording
    val exposureEnabled = uiState.exposureRange.first != uiState.exposureRange.last
    val isVideo = uiState.captureMode == CaptureMode.VIDEO
    val screenAspect = if (isVideo) uiState.videoAspect else uiState.aspectRatio
    val flashAvailable = if (isVideo) {
        !uiState.lensFacing.isFront && uiState.hasFlash
    } else {
        uiState.hasFlash || uiState.lensFacing.isFront
    }
    val activePhotoSizeOptions = when (uiState.lensFacing) {
        CameraLens.BACK -> uiState.backPhotoSizeOptions
        CameraLens.ULTRAWIDE -> uiState.ultrawidePhotoSizeOptions
        CameraLens.FRONT -> uiState.frontPhotoSizeOptions
    }
    val availableAspectRatios = activePhotoSizeOptions
        .map { it.aspect }
        .distinct()
        .sortedBy { CaptureAspectRatio.entries.indexOf(it) }
        .ifEmpty { CaptureAspectRatio.entries }
    val activeVideoSizeOptions = when (uiState.lensFacing) {
        CameraLens.BACK -> uiState.backVideoSizeOptions
        CameraLens.ULTRAWIDE -> uiState.ultrawideVideoSizeOptions
        CameraLens.FRONT -> uiState.frontVideoSizeOptions
    }
    val aspectMenuOptions = if (isVideo) {
        activeVideoSizeOptions
            .map { if (it.use16x9) CaptureAspectRatio.WIDE else CaptureAspectRatio.STANDARD }
            .distinct()
            .sortedBy { CaptureAspectRatio.entries.indexOf(it) }
    } else {
        availableAspectRatios
    }
    val aspectMenuSelected = if (isVideo) uiState.videoAspect else uiState.aspectRatio
    val onAspectSelected = if (isVideo) {
        viewModel::selectVideoAspect
    } else {
        viewModel::selectAspectRatio
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        audioPermissionGranted =
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val hadMediaPermission = mediaPermissionGranted
        mediaPermissionGranted = context.hasMediaReadPermission()
        if (!hadMediaPermission && mediaPermissionGranted) {
            galleryRefreshKey++
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.cancelCountdown()
        viewModel.stopRecording()
    }
    LaunchedEffect(uiState.captureMode) {
        showExposure = false
        if (uiState.captureMode == CaptureMode.VIDEO &&
            !audioPermissionGranted &&
            !audioRequested
        ) {
            audioRequested = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(uiState.captureFlashId) {
        if (uiState.captureFlashId > 0) {
            shutterFlash.snapTo(1f)
            delay(30)
            shutterFlash.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 60),
            )
        }
    }
    LaunchedEffect(uiState.lensFacing) {
        showExposure = false
    }
    LaunchedEffect(uiState.zoomRatio) {
        if (abs(uiState.zoomRatio - previousZoom) > 0.01f) {
            previousZoom = uiState.zoomRatio
            showZoomFeedback = true
            delay(1_500)
            showZoomFeedback = false
        }
    }
    LaunchedEffect(
        openGalleryAfterSave,
        uiState.pendingPhotos,
        uiState.lastMediaUri,
        uiState.captureError,
    ) {
        if (!openGalleryAfterSave || uiState.pendingPhotos > 0) return@LaunchedEffect
        openGalleryAfterSave = false
        galleryMediaUri = if (uiState.captureError == null) {
            uiState.lastMediaUri
        } else {
            null
        }
        showGallery = true
    }
    LaunchedEffect(showExposure, uiState.exposureIndex) {
        if (showExposure) {
            delay(3_000)
            showExposure = false
        }
    }
    LaunchedEffect(uiState.isRecording) {
        if (uiState.isRecording) {
            showExposure = false
        }
    }
    LaunchedEffect(screenFlashActive) {
        val window = activity?.window ?: return@LaunchedEffect
        val params = window.attributes
        params.screenBrightness = if (screenFlashActive) {
            1f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = params
    }
    DisposableEffect(activity) {
        onDispose {
            val window = activity?.window
            if (window != null) {
                val params = window.attributes
                params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = params
            }
        }
    }
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                if (x == 0f && y == 0f) return
                val normalized = iconRotationForGravity(x, y, z, iconRotationTarget)
                if (normalized != iconRotationTarget) {
                    iconRotationTarget = normalized
                    viewModel.setDeviceOrientation(normalized)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL,
        )
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
    LaunchedEffect(iconRotationTarget) {
        val current = iconRotation.value
        val target = iconRotationTarget.toFloat()
        val delta = ((target - current + 540f) % 360f) - 180f
        iconRotation.animateTo(
            targetValue = current + delta,
            animationSpec = tween(
                durationMillis = 360,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val aspectRatio = screenAspect
            val contentHeight = (maxHeight - bottomBarHeight - topBarHeight)
                .coerceAtLeast(0.dp)
            val targetPreviewWidth = maxWidth
            val targetPreviewHeight = if (aspectRatio.fillsScreen) {
                maxHeight
            } else {
                targetPreviewWidth / aspectRatio.photoAspect
            }
            val targetPreviewTop = when {
                aspectRatio.fillsScreen -> 0.dp
                targetPreviewHeight <= contentHeight ->
                    topBarHeight + (contentHeight - targetPreviewHeight) / 2
                else -> topBarHeight
            }
            val geometrySpec = tween<androidx.compose.ui.unit.Dp>(
                durationMillis = 320,
                easing = FastOutSlowInEasing,
            )
            val previewWidth by animateDpAsState(
                targetValue = targetPreviewWidth,
                animationSpec = geometrySpec,
                label = "preview-width",
            )
            val previewHeight by animateDpAsState(
                targetValue = targetPreviewHeight,
                animationSpec = geometrySpec,
                label = "preview-height",
            )
            val previewTop by animateDpAsState(
                targetValue = targetPreviewTop,
                animationSpec = geometrySpec,
                label = "preview-top",
            )
            val previewWidthPx = with(density) {
                targetPreviewWidth.roundToPx()
            }
            val previewHeightPx = with(density) {
                targetPreviewHeight.roundToPx()
            }

            Box(
                modifier = Modifier
                    .offset(y = previewTop)
                    .size(previewWidth, previewHeight)
                    .pointerInput(interactionsEnabled, showExposure, uiState.captureMode) {
                        if (!interactionsEnabled || showExposure) return@pointerInput
                        val threshold = 48.dp.toPx()
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            var total = Offset.Zero
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size != 1) return@awaitEachGesture
                                val change = pressed.first()
                                total += change.positionChange()
                                val absX = abs(total.x)
                                val absY = abs(total.y)
                                if (absX >= threshold || absY >= threshold) {
                                    change.consume()
                                    if (absX > absY) {
                                        val next = if (
                                            uiState.captureMode == CaptureMode.PHOTO
                                        ) {
                                            CaptureMode.VIDEO
                                        } else {
                                            CaptureMode.PHOTO
                                        }
                                        val allowed = if (
                                            uiState.captureMode == CaptureMode.PHOTO
                                        ) {
                                            total.x < 0f
                                        } else {
                                            total.x > 0f
                                        }
                                        if (allowed) {
                                            haptics.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove,
                                            )
                                            viewModel.setCaptureMode(next)
                                        }
                                    } else {
                                        haptics.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove,
                                        )
                                        viewModel.toggleLens()
                                    }
                                    while (true) {
                                        val up = awaitPointerEvent(PointerEventPass.Initial)
                                        if (up.changes.none { it.pressed }) break
                                        up.changes.forEach { it.consume() }
                                    }
                                    return@awaitEachGesture
                                }
                                if (!change.pressed) return@awaitEachGesture
                            }
                        }
                    }
                    .clipToBounds()
                    .background(Color.Black),
            ) {
                if ((!showGallery && !showSettings) || uiState.pendingPhotos > 0) {
                    CameraPreview(
                        viewModel = viewModel,
                        aspectRatio = aspectRatio,
                        lensFacing = uiState.lensFacing,
                        captureMode = uiState.captureMode,
                        isRebinding = uiState.isRebinding,
                        hasAutoFocus = uiState.hasAutoFocus,
                        hasMetering = uiState.hasMetering,
                        exposurePanelOpen = showExposure &&
                            exposureEnabled &&
                            interactionsEnabled,
                        onDismissExposure = { showExposure = false },
                        viewWidthPx = previewWidthPx,
                        viewHeightPx = previewHeightPx,
                        interactionsEnabled = interactionsEnabled,
                        retryKey = retryKey + uiState.settingsRevision,
                        pendingPhotos = uiState.pendingPhotos,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (uiState.gridStyle != GridStyle.OFF) {
                    GridOverlay(
                        style = uiState.gridStyle,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (!uiState.isReady &&
                    !uiState.isRebinding &&
                    uiState.errorMessage != null
                ) {
                    CameraStatus(
                        errorMessage = uiState.errorMessage,
                        onRetry = { retryKey++ },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                uiState.countdown?.let { countdown ->
                    TimerCountdown(
                        countdown = countdown,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (!screenFlashActive && shutterFlash.value > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = shutterFlash.value)),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topBarHeight)
                .background(
                    SolidColor(
                        if (screenAspect.fillsScreen) Color.Transparent else Ink,
                    ),
                ),
        ) {
            AnimatedVisibility(
                visible = !uiState.isRecording,
                enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        initialOffsetY = { -it / 4 },
                    ),
                exit = fadeOut(tween(190, easing = FastOutSlowInEasing)) +
                    slideOutVertically(
                        animationSpec = tween(190, easing = FastOutSlowInEasing),
                        targetOffsetY = { -it / 4 },
                    ),
                modifier = Modifier.fillMaxSize(),
            ) {
                CameraTopBar(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    flashMode = uiState.flashMode,
                    hasFlash = flashAvailable,
                    timerSeconds = uiState.timerSeconds,
                    exposureEnabled = exposureEnabled,
                    exposurePanelOpen = showExposure,
                    selectedAspectRatio = aspectMenuSelected,
                    availableAspectRatios = aspectMenuOptions,
                    timerEnabled = !isVideo,
                    nightModeSupported = uiState.nightModeSupported && !isVideo,
                    nightModeEnabled = uiState.nightModeEnabled,
                    isDark = uiState.isDark,
                    enabled = interactionsEnabled,
                    onFlashClick = viewModel::cycleFlash,
                    onTimerClick = viewModel::cycleTimer,
                    onExposureClick = { showExposure = !showExposure },
                    onNightClick = viewModel::toggleNightMode,
                    onAspectRatioSelected = onAspectSelected,
                    onSettingsClick = { showSettings = true },
                    iconRotation = iconRotation.value,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = uiState.isRecording,
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            tween(220, easing = FastOutSlowInEasing),
                            initialScale = 0.9f,
                        ),
                    exit = fadeOut(tween(160)) +
                        scaleOut(tween(180), targetScale = 0.94f),
                ) {
                    RecordingTimer(
                        seconds = uiState.recordingSeconds,
                        paused = uiState.isPaused,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showExposure && exposureEnabled && interactionsEnabled,
            enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                scaleIn(tween(180, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(260, easing = FastOutSlowInEasing)) +
                scaleOut(
                    tween(260, easing = FastOutSlowInEasing),
                    targetScale = 0.97f,
                ),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp),
        ) {
            ExposureControl(
                range = uiState.exposureRange,
                stepEv = uiState.exposureStepEv,
                index = uiState.exposureIndex,
                onIndexChange = viewModel::setExposureIndex,
            )
        }

        AnimatedVisibility(
            visible = showZoomFeedback,
            enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.9f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.95f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight + 12.dp),
        ) {
            ZoomFeedback(
                zoom = uiState.zoomRatio * if (
                    uiState.lensFacing == CameraLens.ULTRAWIDE
                ) {
                    uiState.ultrawideZoomFactor
                } else {
                    1f
                },
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { measuredBottomBarHeightPx = it.height }
                .navigationBarsPadding(),
        ) {
            CaptureBar(
                isReady = uiState.isReady,
                isBusy = uiState.isRecording ||
                    uiState.countdown != null,
                isCountingDown = uiState.countdown != null,
                isFrontCamera = uiState.lensFacing == CameraLens.FRONT,
                selectedLens = uiState.lensFacing,
                hasUltrawide = uiState.hasUltrawide,
                ultrawideZoomFactor = uiState.ultrawideZoomFactor,
                canSwitchLens = uiState.canSwitchLens,
                captureMode = uiState.captureMode,
                hasVideo = uiState.hasVideo,
                brightPreview = usesBrightPreview(
                    captureMode = uiState.captureMode,
                    photoAspect = uiState.aspectRatio,
                    videoAspect = uiState.videoAspect,
                ),
                isRecording = uiState.isRecording,
                isPaused = uiState.isPaused,
                isStopping = uiState.isStopping,
                isProcessingPhoto = uiState.pendingPhotos > 0,
                lastMediaUri = uiState.lastMediaUri,
                lastMediaIsVideo = uiState.lastMediaIsVideo,
                onPrimaryAction = {
                    if (uiState.captureMode == CaptureMode.PHOTO) {
                        viewModel.takePhoto()
                    } else {
                        viewModel.toggleRecording()
                    }
                },
                onSwitchCamera = viewModel::toggleLens,
                onSelectLens = viewModel::selectLens,
                onModeSelected = viewModel::setCaptureMode,
                onOpenGallery = {
                    if (uiState.pendingPhotos > 0) {
                        openGalleryAfterSave = true
                    } else {
                        if (!mediaPermissionGranted && !mediaRequested) {
                            mediaRequested = true
                            mediaPermissionLauncher.launch(mediaPermissions())
                        }
                        galleryMediaUri = uiState.lastMediaUri
                        showGallery = true
                    }
                },
                onPauseToggle = viewModel::toggleRecordingPause,
                canTakePhotoDuringVideo = uiState.canTakePhotoDuringVideo,
                onTakePhotoDuringVideo = viewModel::takePhotoDuringVideo,
                iconRotation = iconRotation.value,
            )
        }

        if (screenFlashActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
            )
        }

        if (uiState.isRebinding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach { it.consume() }
                            }
                        }
                    },
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize(),
        ) {
            SettingsScreen(
                state = uiState,
                viewModel = viewModel,
                onClose = { showSettings = false },
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = showGallery,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize(),
        ) {
            GalleryScreen(
                pendingPhotos = uiState.pendingPhotos,
                openMediaUri = galleryMediaUri,
                refreshKey = galleryRefreshKey,
                onClose = {
                    showGallery = false
                    galleryMediaUri = null
                    viewModel.refreshLastMedia()
                },
                onMediaDeleted = viewModel::refreshLastMedia,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private val TopBarContentHeight = 48.dp
private val CaptureBarHeight = 194.dp

@Composable
private fun RecordingTimer(
    seconds: Int,
    paused: Boolean,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        targetValue = if (paused) ControlSurface else Record,
        animationSpec = tween(durationMillis = 120),
        label = "recording-timer-background",
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (paused) {
            Icon(
                painter = painterResource(R.drawable.ic_pause),
                contentDescription = null,
                tint = Paper,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = formatRecordingTime(seconds),
            style = MaterialTheme.typography.labelLarge,
            color = Paper,
        )
    }
}

private fun formatRecordingTime(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return String.format(
        Locale.US,
        "%02d:%02d:%02d",
        hours,
        minutes,
        remainingSeconds,
    )
}

@Composable
private fun CameraPreview(
    viewModel: CameraViewModel,
    aspectRatio: CaptureAspectRatio,
    lensFacing: CameraLens,
    captureMode: CaptureMode,
    isRebinding: Boolean,
    hasAutoFocus: Boolean,
    hasMetering: Boolean,
    exposurePanelOpen: Boolean,
    onDismissExposure: () -> Unit,
    viewWidthPx: Int,
    viewHeightPx: Int,
    interactionsEnabled: Boolean,
    retryKey: Int,
    pendingPhotos: Int,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPendingPhotos = rememberUpdatedState(pendingPhotos)
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var hasBoundOnce by remember { mutableStateOf(false) }
    var streamState by remember { mutableStateOf(PreviewView.StreamState.IDLE) }
    var streamWasIdle by remember { mutableStateOf(false) }
    var frozenFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var frozenAlpha by remember { mutableFloatStateOf(0f) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val observer = Observer<PreviewView.StreamState> { state ->
            streamState = state
            if (state == PreviewView.StreamState.IDLE) {
                streamWasIdle = true
            }
        }
        previewView.previewStreamState.observe(lifecycleOwner, observer)
        onDispose {
            previewView.previewStreamState.removeObserver(observer)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        frozenFrame?.let { frame ->
            Image(
                bitmap = frame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(frozenAlpha)
                    .blur(22.dp),
            )
        }

        if (interactionsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(previewView, exposurePanelOpen, hasMetering) {
                        detectTapGestures { offset ->
                            if (exposurePanelOpen) {
                                onDismissExposure()
                            }
                            if (hasMetering) {
                                val point = previewView.meteringPointFactory.createPoint(
                                    offset.x,
                                    offset.y,
                                )
                                if (viewModel.focus(point)) {
                                    focusPoint = offset
                                }
                            }
                        }
                    }
                    .pointerInput(previewView) {
                        detectTransformGestures { _, _, zoom, _ ->
                            viewModel.zoomBy(zoom)
                        }
                    },
            )
        }

        TapIndicator(
            point = focusPoint,
            autoFocus = hasAutoFocus,
            onFinished = { focusPoint = null },
        )
    }

    LaunchedEffect(
        lifecycleOwner,
        previewView,
        retryKey,
        aspectRatio,
        lensFacing,
        captureMode,
        viewWidthPx,
        viewHeightPx,
    ) {
        while (latestPendingPhotos.value > 0) {
            delay(50)
        }
        val snapshot = if (hasBoundOnce &&
            !isRebinding &&
            streamState == PreviewView.StreamState.STREAMING
        ) {
            previewView.bitmap?.asImageBitmap()
        } else {
            null
        }
        if (snapshot != null) {
            frozenFrame = snapshot
            frozenAlpha = 1f
            streamWasIdle = false
            withFrameNanos { }
        }
        viewModel.bindPreview(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            aspectRatio = aspectRatio,
            lensFacing = lensFacing,
            captureMode = captureMode,
            viewWidthPx = viewWidthPx,
            viewHeightPx = viewHeightPx,
        )
        hasBoundOnce = true
    }

    LaunchedEffect(isRebinding, streamState, streamWasIdle, frozenFrame) {
        if (!isRebinding &&
            streamWasIdle &&
            streamState == PreviewView.StreamState.STREAMING &&
            frozenFrame != null
        ) {
            delay(100)
            animate(
                initialValue = frozenAlpha,
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 320,
                    easing = FastOutSlowInEasing,
                ),
            ) { value, _ ->
                frozenAlpha = value
            }
            frozenFrame = null
        }
    }

    LaunchedEffect(isRebinding, frozenFrame) {
        if (!isRebinding && frozenFrame != null) {
            delay(2_200)
            if (frozenFrame != null) {
                animate(
                    initialValue = frozenAlpha,
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 240),
                ) { value, _ ->
                    frozenAlpha = value
                }
                frozenFrame = null
            }
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        onDispose { viewModel.unbindPreview() }
    }
}

@Composable
private fun TapIndicator(
    point: Offset?,
    autoFocus: Boolean,
    onFinished: () -> Unit,
) {
    if (point == null) return

    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    val size = if (autoFocus) 64.dp else 48.dp

    LaunchedEffect(point) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = LinearOutSlowInEasing),
        )
        onFinished()
    }

    val x = with(density) { point.x.toDp() } - size / 2f
    val y = with(density) { point.y.toDp() } - size / 2f
    val alpha = (1f - progress.value).coerceIn(0f, 1f)
    if (autoFocus) {
        Box(
            modifier = Modifier
                .offset(x = x, y = y)
                .size(size)
                .scale(1.25f - 0.25f * progress.value)
                .border(
                    width = 4.dp,
                    color = Ink.copy(alpha = 0.45f * alpha),
                    shape = CircleShape,
                )
                .border(
                    width = 1.5.dp,
                    color = Paper.copy(alpha = alpha),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(Paper.copy(alpha = alpha)),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .offset(x = x, y = y)
                .size(size)
                .scale(1f - 0.08f * progress.value)
                .clip(CircleShape)
                .background(Ink.copy(alpha = 0.42f * alpha))
                .border(
                    width = 1.dp,
                    color = Paper.copy(alpha = 0.35f * alpha),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_exposure),
                contentDescription = null,
                tint = Paper.copy(alpha = alpha),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TimerCountdown(
    countdown: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = countdown.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 96.sp,
                        lineHeight = 100.sp,
                    ),
                    color = Paper,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.timer_cancel_hint),
                style = MaterialTheme.typography.labelMedium,
                color = Paper.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Ink.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun GridOverlay(style: GridStyle, modifier: Modifier = Modifier) {
    val fractions = style.lineFractions
    if (fractions.isEmpty()) return
    val color = Paper.copy(alpha = 0.34f)
    Canvas(modifier = modifier) {
        val stroke = 1.dp.toPx()
        fractions.forEach { fraction ->
            val x = size.width * fraction
            val y = size.height * fraction
            drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
            drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
        }
    }
}

@Composable
private fun ZoomFeedback(zoom: Float) {
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = String.format(locale, "%.1f×", zoom),
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = Paper,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Ink.copy(alpha = 0.82f))
            .border(
                width = 1.dp,
                color = Paper.copy(alpha = 0.12f),
                shape = RoundedCornerShape(percent = 50),
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
private fun CameraStatus(
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = Paper.copy(alpha = 0.82f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onRetry,
            colors = ButtonDefaults.textButtonColors(contentColor = Paper),
        ) {
            Text(
                text = stringResource(R.string.camera_retry),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
