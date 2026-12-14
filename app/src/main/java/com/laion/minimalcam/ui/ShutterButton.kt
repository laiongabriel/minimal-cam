package com.laion.minimalcam.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.laion.minimalcam.R
import com.laion.minimalcam.ui.theme.Muted
import com.laion.minimalcam.ui.theme.Paper
import com.laion.minimalcam.ui.theme.Record

@Composable
fun ShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val description = stringResource(
        when {
            isVideoMode && isRecording -> R.string.shutter_stop_recording
            isVideoMode -> R.string.shutter_record_video
            else -> R.string.shutter_take_photo
        },
    )
    val pressedScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = 0.8f),
        label = "shutter-scale",
    )
    val discScale = pressedScale
    val indicatorCorner by animateDpAsState(
        targetValue = if (isRecording) 6.dp else 12.dp,
        animationSpec = tween(durationMillis = 140),
        label = "shutter-indicator-corner",
    )
    val contentAlpha = if (dimmed) 0.4f else 1f

    Box(
        modifier = modifier
            .size(100.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .alpha(contentAlpha)
                .scale(discScale)
                .background(Paper, CircleShape)
                .border(2.dp, Muted.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = isVideoMode,
                enter = fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.6f),
                exit = fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.6f),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Record, RoundedCornerShape(indicatorCorner)),
                )
            }
        }
    }
}
