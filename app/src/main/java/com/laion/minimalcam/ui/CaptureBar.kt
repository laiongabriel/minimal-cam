package com.laion.minimalcam.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.laion.minimalcam.CameraLens
import com.laion.minimalcam.CaptureMode
import com.laion.minimalcam.R
import com.laion.minimalcam.formatZoomFactor
import com.laion.minimalcam.ui.theme.ControlSurface
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Muted
import com.laion.minimalcam.ui.theme.Paper

private val ThumbnailShape = CircleShape
private val SideControlTouchSize = 72.dp
private val SideControlVisualSize = 56.dp

@Composable
private fun AnimatedModeRow(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                initialOffsetY = { -it / 2 },
            ),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            slideOutVertically(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                targetOffsetY = { -it / 2 },
            ),
    ) {
        content()
    }
}

@Composable
fun CaptureBar(
    isReady: Boolean,
    isBusy: Boolean,
    isCountingDown: Boolean,
    isFrontCamera: Boolean,
    selectedLens: CameraLens,
    hasUltrawide: Boolean,
    ultrawideZoomFactor: Float,
    canSwitchLens: Boolean,
    captureMode: CaptureMode,
    hasVideo: Boolean,
    brightPreview: Boolean,
    isRecording: Boolean,
    isPaused: Boolean,
    isStopping: Boolean,
    isProcessingPhoto: Boolean = false,
    lastMediaUri: Uri?,
    lastMediaIsVideo: Boolean,
    onPrimaryAction: () -> Unit,
    onSwitchCamera: () -> Unit,
    onSelectLens: (CameraLens) -> Unit,
    onModeSelected: (CaptureMode) -> Unit,
    onOpenGallery: () -> Unit,
    onPauseToggle: () -> Unit,
    canTakePhotoDuringVideo: Boolean = false,
    onTakePhotoDuringVideo: () -> Unit = {},
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
) {
    val controlsEnabled = isReady && !isBusy
    val shutterEnabled = isReady &&
        !isStopping &&
        !isProcessingPhoto &&
        (!isBusy || isRecording || isCountingDown)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.height(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedModeRow(visible = !isRecording) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (brightPreview) {
                                Ink.copy(alpha = 0.55f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CaptureModeSelector(
                        selected = captureMode,
                        enabled = controlsEnabled,
                        videoEnabled = hasVideo,
                        brightPreview = brightPreview,
                        onSelect = onModeSelected,
                    )
                    if (hasUltrawide && !isFrontCamera) {
                        LensSelector(
                            selectedLens = selectedLens,
                            ultrawideZoomFactor = ultrawideZoomFactor,
                            enabled = controlsEnabled,
                            brightPreview = brightPreview,
                            onSelect = onSelectLens,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                AnimatedContent(
                    targetState = isRecording,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                tween(260, easing = FastOutSlowInEasing),
                                initialScale = 0.9f,
                            ))
                            .togetherWith(
                                fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                    scaleOut(
                                        tween(220, easing = FastOutSlowInEasing),
                                        targetScale = 0.9f,
                                    ),
                            )
                    },
                    label = "left-capture-control",
                ) { recording ->
                    if (recording && canTakePhotoDuringVideo) {
                        VideoPhotoButton(
                            enabled = isReady && !isStopping,
                            onClick = onTakePhotoDuringVideo,
                        )
                    } else {
                        GalleryThumbnail(
                            uri = lastMediaUri,
                            isVideo = lastMediaIsVideo,
                            enabled = !isBusy,
                            iconRotation = iconRotation,
                            onClick = onOpenGallery,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(100.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isRecording,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                tween(260, easing = FastOutSlowInEasing),
                                initialScale = 0.9f,
                            ))
                            .togetherWith(
                                fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                    scaleOut(
                                        tween(220, easing = FastOutSlowInEasing),
                                        targetScale = 0.9f,
                                    ),
                            )
                    },
                    label = "capture-control",
                ) { recording ->
                    if (recording) {
                        RecordingControlPill(
                            isPaused = isPaused,
                            enabled = isReady && !isStopping,
                            iconRotation = iconRotation,
                            onPauseToggle = onPauseToggle,
                            onStop = onPrimaryAction,
                        )
                    } else {
                        ShutterButton(
                            isVideoMode = captureMode == CaptureMode.VIDEO,
                            isRecording = isRecording,
                            enabled = shutterEnabled,
                            dimmed = !isReady,
                            onClick = onPrimaryAction,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd,
            ) {
                SwitchCameraButton(
                    isFrontCamera = isFrontCamera,
                    enabled = controlsEnabled && canSwitchLens,
                    iconRotation = iconRotation,
                    onClick = onSwitchCamera,
                )
            }
        }
    }
}

@Composable
private fun LensSelector(
    selectedLens: CameraLens,
    ultrawideZoomFactor: Float,
    enabled: Boolean,
    brightPreview: Boolean,
    onSelect: (CameraLens) -> Unit,
) {
    val ultrawideLabel = if (ultrawideZoomFactor < 0.95f) {
        formatZoomFactor(ultrawideZoomFactor)
    } else {
        stringResource(R.string.lens_ultrawide)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LensChip(
            label = ultrawideLabel,
            selected = selectedLens == CameraLens.ULTRAWIDE,
            enabled = enabled,
            brightPreview = brightPreview,
            onClick = { onSelect(CameraLens.ULTRAWIDE) },
        )
        LensChip(
            label = "1×",
            selected = selectedLens == CameraLens.BACK,
            enabled = enabled,
            brightPreview = brightPreview,
            onClick = { onSelect(CameraLens.BACK) },
        )
    }
}

@Composable
private fun LensChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    brightPreview: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "lens-chip-press",
    )
    Box(
        modifier = Modifier
            .height(40.dp)
            .scale(scale)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    when {
                        selected -> Paper.copy(alpha = 0.12f)
                        else -> Color.Transparent
                    },
                )
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                ),
                color = when {
                    !enabled -> Muted.copy(alpha = 0.35f)
                    selected -> Paper
                    brightPreview -> Paper.copy(alpha = 0.9f)
                    else -> Paper.copy(alpha = 0.65f)
                },
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun GalleryThumbnail(
    uri: Uri?,
    isVideo: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    iconRotation: Float = 0f,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "gallery-thumb-scale",
    )
    val description = stringResource(R.string.gallery_open)
    val clickModifier = if (enabled) {
        Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            }
    } else {
        Modifier.semantics { contentDescription = description }
    }

    Box(
        modifier = Modifier
            .size(SideControlTouchSize)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (uri == null) {
            Box(
                modifier = Modifier
                    .size(SideControlVisualSize)
                    .clip(CircleShape)
                    .background(ControlSurface)
                    .border(1.dp, Paper.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gallery),
                    contentDescription = null,
                    tint = if (enabled) {
                        Paper.copy(alpha = 0.9f)
                    } else {
                        Muted.copy(alpha = 0.35f)
                    },
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(iconRotation),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(SideControlVisualSize)
                    .scale(scale)
                    .alpha(if (enabled) 1f else 0.4f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(iconRotation)
                        .clip(ThumbnailShape),
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isVideo) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Ink.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play),
                                contentDescription = null,
                                tint = Paper,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(0.5.dp, Paper.copy(alpha = 0.18f), ThumbnailShape),
                )
            }
        }
    }
}

@Composable
private fun SwitchCameraButton(
    isFrontCamera: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    iconRotation: Float = 0f,
) {
    val haptics = LocalHapticFeedback.current
    var rotationTarget by remember { mutableFloatStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = rotationTarget,
        animationSpec = tween(
            durationMillis = 240,
            easing = FastOutSlowInEasing,
        ),
        label = "switch-camera-rotation",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val circleScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "switch-camera-scale",
    )
    val description = stringResource(
        if (isFrontCamera) {
            R.string.switch_to_back_camera
        } else {
            R.string.switch_to_front_camera
        },
    )

    Box(
        modifier = Modifier
            .size(SideControlTouchSize)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    rotationTarget += 180f
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(SideControlVisualSize)
                .alpha(if (enabled) 1f else 0.4f)
                .scale(circleScale)
                .background(ControlSurface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_switch_camera),
                contentDescription = null,
                tint = Paper,
                modifier = Modifier
                    .size(26.dp)
                    .rotate(rotation + iconRotation),
            )
        }
    }
}

@Composable
private fun VideoPhotoButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "video-photo-scale",
    )
    val description = stringResource(R.string.video_take_photo)

    Box(
        modifier = Modifier
            .size(SideControlTouchSize)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(SideControlVisualSize)
                .alpha(if (enabled) 1f else 0.4f)
                .scale(scale)
                .background(ControlSurface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_camera_outline),
                contentDescription = null,
                tint = Paper,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun RecordingControlPill(
    isPaused: Boolean,
    enabled: Boolean,
    onPauseToggle: () -> Unit,
    onStop: () -> Unit,
    iconRotation: Float = 0f,
) {
    Row(
        modifier = Modifier
            .width(148.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(ControlSurface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecordingHalf(
            description = stringResource(
                if (isPaused) R.string.resume_recording else R.string.pause_recording,
            ),
            enabled = enabled,
            onClick = onPauseToggle,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                painter = painterResource(
                    if (isPaused) R.drawable.ic_play else R.drawable.ic_pause,
                ),
                contentDescription = null,
                tint = if (enabled) Paper else Muted,
                modifier = Modifier
                    .size(28.dp)
                    .rotate(iconRotation),
            )
        }
        RecordingHalf(
            description = stringResource(R.string.shutter_stop_recording),
            enabled = enabled,
            onClick = onStop,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = if (enabled) Paper else Muted,
                        shape = RoundedCornerShape(10.dp),
                    ),
            )
        }
    }
}

@Composable
private fun RecordingHalf(
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(
                if (pressed && enabled) Paper.copy(alpha = 0.08f) else Color.Transparent,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun CaptureModeSelector(
    selected: CaptureMode,
    enabled: Boolean,
    videoEnabled: Boolean,
    brightPreview: Boolean,
    onSelect: (CaptureMode) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val labelShadow = if (brightPreview) {
        Shadow(
            color = Color.Black.copy(alpha = 0.75f),
            offset = Offset(0f, 1f),
            blurRadius = 6f,
        )
    } else {
        null
    }
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaptureMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val modeEnabled = enabled &&
                (mode == CaptureMode.PHOTO || videoEnabled)
            val interactionSource = remember(mode) { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (pressed && modeEnabled) 0.94f else 1f,
                animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
                label = "mode-press",
            )
            val color by animateColorAsState(
                targetValue = when {
                    !modeEnabled -> Muted.copy(alpha = 0.4f)
                    isSelected -> Paper
                    brightPreview -> Paper.copy(alpha = 0.9f)
                    else -> Muted
                },
                animationSpec = tween(durationMillis = 180),
                label = "mode-color",
            )
            val background by animateColorAsState(
                targetValue = when {
                    !isSelected -> Color.Transparent
                    else -> Paper.copy(alpha = 0.12f)
                },
                animationSpec = tween(durationMillis = 180),
                label = "mode-background",
            )

            Box(
                modifier = Modifier
                    .height(40.dp)
                    .widthIn(min = 64.dp)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = modeEnabled,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.performHapticFeedback(
                                HapticFeedbackType.TextHandleMove,
                            )
                            onSelect(mode)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .scale(pressScale)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(background)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (mode == CaptureMode.PHOTO) {
                                R.string.mode_photo
                            } else {
                                R.string.mode_video
                            },
                        ).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            shadow = labelShadow,
                        ),
                        color = color,
                        fontWeight = if (isSelected) {
                            FontWeight.Medium
                        } else {
                            FontWeight.Normal
                        },
                    )
                }
            }
        }
    }
}
