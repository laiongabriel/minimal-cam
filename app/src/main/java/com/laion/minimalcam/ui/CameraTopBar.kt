package com.laion.minimalcam.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.laion.minimalcam.CaptureAspectRatio
import com.laion.minimalcam.FlashMode
import com.laion.minimalcam.R
import com.laion.minimalcam.ui.theme.Hairline
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Muted
import com.laion.minimalcam.ui.theme.Paper

@Composable
fun CameraTopBar(
    flashMode: FlashMode,
    hasFlash: Boolean,
    timerSeconds: Int,
    exposureEnabled: Boolean,
    exposurePanelOpen: Boolean,
    selectedAspectRatio: CaptureAspectRatio,
    availableAspectRatios: List<CaptureAspectRatio>,
    timerEnabled: Boolean,
    enabled: Boolean,
    nightModeSupported: Boolean,
    nightModeEnabled: Boolean,
    isDark: Boolean,
    onFlashClick: () -> Unit,
    onTimerClick: () -> Unit,
    onExposureClick: () -> Unit,
    onNightClick: () -> Unit,
    onAspectRatioSelected: (CaptureAspectRatio) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
) {
    val flashPulse = remember { Animatable(1f) }
    var previousFlashMode by remember { mutableStateOf(flashMode) }
    LaunchedEffect(flashMode) {
        if (flashMode != previousFlashMode) {
            previousFlashMode = flashMode
            flashPulse.snapTo(1.18f)
            flashPulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160),
            )
        }
    }

    val flashButton: @Composable () -> Unit = {
        TopIconButton(
            painter = painterResource(
                when (flashMode) {
                    FlashMode.OFF -> R.drawable.ic_flash_off
                    FlashMode.ON -> R.drawable.ic_flash
                    FlashMode.AUTO -> R.drawable.ic_flash_auto
                },
            ),
            description = stringResource(
                when (flashMode) {
                    FlashMode.OFF -> R.string.flash_off
                    FlashMode.ON -> R.string.flash_on
                    FlashMode.AUTO -> R.string.flash_auto
                },
            ),
            enabled = enabled && hasFlash,
            active = flashMode != FlashMode.OFF,
            scale = flashPulse.value,
            iconRotation = iconRotation,
            onClick = onFlashClick,
        )
    }
    val timerButton: @Composable () -> Unit = {
        TopIconButton(
            painter = painterResource(R.drawable.ic_timer),
            description = stringResource(
                when (timerSeconds) {
                    3 -> R.string.timer_3s
                    5 -> R.string.timer_5s
                    10 -> R.string.timer_10s
                    else -> R.string.timer_off
                },
            ),
            enabled = enabled && timerEnabled,
            glyph = { tint -> TimerGlyph(timerSeconds, tint) },
            active = timerSeconds > 0,
            iconSize = 24.dp,
            iconRotation = iconRotation,
            onClick = onTimerClick,
        )
    }
    val exposureButton: @Composable () -> Unit = {
        TopIconButton(
            painter = painterResource(R.drawable.ic_exposure),
            description = stringResource(R.string.exposure_adjust),
            enabled = enabled && exposureEnabled,
            active = exposurePanelOpen,
            iconRotation = iconRotation,
            onClick = onExposureClick,
        )
    }
    val nightButton: @Composable () -> Unit = {
        if (nightModeSupported) {
            TopIconButton(
                painter = painterResource(R.drawable.ic_night),
                description = stringResource(R.string.night_mode),
                enabled = enabled,
                active = nightModeEnabled,
                blink = isDark && !nightModeEnabled,
                iconRotation = iconRotation,
                onClick = onNightClick,
            )
        }
    }
    val ratioButton: @Composable () -> Unit = {
        AspectRatioMenuButton(
            selected = selectedAspectRatio,
            ratios = availableAspectRatios,
            enabled = enabled,
            onSelect = onAspectRatioSelected,
        )
    }
    val settingsButton: @Composable () -> Unit = {
        TopIconButton(
            painter = painterResource(R.drawable.ic_settings),
            description = stringResource(R.string.settings_open),
            enabled = enabled,
            iconRotation = iconRotation,
            onClick = onSettingsClick,
        )
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        flashButton()
        timerButton()
        exposureButton()
        nightButton()
        Spacer(modifier = Modifier.weight(1f))
        ratioButton()
        settingsButton()
    }
}

@Composable
private fun TopIconButton(
    painter: Painter,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    glyph: (@Composable (Color) -> Unit)? = null,
    active: Boolean = false,
    blink: Boolean = false,
    iconRotation: Float = 0f,
    scale: Float = 1f,
    iconSize: Dp = 22.dp,
) {
    val haptics = LocalHapticFeedback.current
    val iconAlpha = if (blink) {
        val transition = rememberInfiniteTransition(label = "top-icon-pulse")
        val pulse by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "top-icon-pulse-alpha",
        )
        pulse
    } else {
        1f
    }
    val tint by animateColorAsState(
        targetValue = when {
            !enabled -> Muted.copy(alpha = 0.35f)
            active -> Paper
            else -> Paper
        },
        animationSpec = tween(durationMillis = 120),
        label = "top-icon-tint",
    )
    val activeAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "top-icon-active",
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .rotate(iconRotation),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .alpha(activeAlpha)
                .clip(CircleShape)
                .background(Paper.copy(alpha = 0.1f)),
        )
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled,
            modifier = Modifier.matchParentSize(),
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .scale(scale)
                    .alpha(iconAlpha)
                    .then(
                        if (glyph != null) {
                            Modifier.semantics {
                                contentDescription = description
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (glyph != null) {
                    glyph(tint)
                } else {
                    Icon(
                        painter = painter,
                        contentDescription = description,
                        tint = tint,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerGlyph(seconds: Int, tint: Color) {
    if (seconds == 0) {
        Icon(
            painter = painterResource(R.drawable.ic_timer),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.6.dp.toPx()
            drawCircle(
                color = tint,
                radius = size.minDimension / 2 - stroke / 2,
                style = Stroke(width = stroke),
            )
        }
        Text(
            text = seconds.toString(),
            color = tint,
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun AspectRatioMenuButton(
    selected: CaptureAspectRatio,
    ratios: List<CaptureAspectRatio>,
    enabled: Boolean,
    onSelect: (CaptureAspectRatio) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var menuVisible by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "ratio-trigger-press",
    )
    val menuScale by animateFloatAsState(
        targetValue = if (menuVisible) 1f else 0.92f,
        animationSpec = tween(160),
        label = "ratio-menu-scale",
    )
    val menuAlpha by animateFloatAsState(
        targetValue = if (menuVisible) 1f else 0f,
        animationSpec = tween(120),
        label = "ratio-menu-alpha",
    )
    LaunchedEffect(expanded) {
        menuVisible = expanded
    }

    Box {
        Row(
            modifier = Modifier
                .height(48.dp)
                .scale(pressScale)
                .clip(RoundedCornerShape(percent = 50))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    },
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                ),
                color = if (enabled) Paper else Muted.copy(alpha = 0.4f),
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = if (enabled) Paper.copy(alpha = 0.9f) else Muted.copy(alpha = 0.4f),
                modifier = Modifier.size(15.dp),
            )
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(
                    x = 0,
                    y = with(density) { 52.dp.roundToPx() },
                ),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    modifier = Modifier
                        .scale(menuScale)
                        .alpha(menuAlpha),
                    shape = RoundedCornerShape(16.dp),
                    color = Ink,
                    border = BorderStroke(1.dp, Hairline),
                    shadowElevation = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ratios.forEach { ratio ->
                            val isSelected = ratio == selected
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) {
                                            Paper.copy(alpha = 0.1f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove,
                                        )
                                        onSelect(ratio)
                                        expanded = false
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ratio.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                    ),
                                    color = if (isSelected) Paper else Muted,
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
        }
    }
}
