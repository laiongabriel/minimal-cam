package com.laion.minimalcam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.laion.minimalcam.R
import com.laion.minimalcam.ui.theme.Hairline
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Paper
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ExposureControl(
    range: IntRange,
    stepEv: Float,
    index: Int,
    onIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (range.first == range.last) return

    val locale = LocalConfiguration.current.locales[0]
    val ev = index * stepEv
    val label = if (abs(ev) < 0.05f) {
        "0"
    } else {
        String.format(locale, "%+.1f", ev)
    }

    Column(
        modifier = modifier
            .width(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Ink)
            .border(1.dp, Hairline, RoundedCornerShape(26.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.height(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_exposure),
                contentDescription = null,
                tint = Paper.copy(alpha = 0.78f),
                modifier = Modifier.size(18.dp),
            )
        }
        ExposureTrack(
            range = range,
            index = index,
            onIndexChange = onIndexChange,
            modifier = Modifier
                .width(40.dp)
                .height(180.dp)
                .padding(vertical = 4.dp),
        )
        Box(
            modifier = Modifier.height(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = Paper,
            )
        }
    }
}

@Composable
private fun ExposureTrack(
    range: IntRange,
    index: Int,
    onIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var dragFraction by remember { mutableFloatStateOf(Float.NaN) }
    var lastHapticIndex by remember { mutableIntStateOf(index) }
    val span = (range.last - range.first).toFloat()

    fun indexAt(fraction: Float): Int {
        val clamped = fraction.coerceIn(0f, 1f)
        return (range.first + clamped * span)
            .roundToInt()
            .coerceIn(range.first, range.last)
    }

    fun updateFromY(y: Float, height: Int) {
        if (height <= 0) return
        val fraction = (1f - y / height).coerceIn(0f, 1f)
        dragFraction = fraction
        val next = indexAt(fraction)
        if (next != lastHapticIndex) {
            lastHapticIndex = next
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onIndexChange(next)
    }

    BoxWithConstraints(
        modifier = modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    index.toFloat(),
                    range.first.toFloat()..range.last.toFloat(),
                )
                setProgress { target ->
                    onIndexChange(
                        target.roundToInt().coerceIn(range.first, range.last),
                    )
                    true
                }
            }
            .pointerInput(range) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    updateFromY(down.position.y, size.height)
                    drag(down.id) { change ->
                        change.consume()
                        updateFromY(change.position.y, size.height)
                    }
                    dragFraction = Float.NaN
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val fraction = if (dragFraction.isNaN()) {
            ((index - range.first) / span).coerceIn(0f, 1f)
        } else {
            dragFraction
        }
        val thumbSize = 14.dp
        val thumbOffset = (maxHeight - thumbSize) * (1f - fraction)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(4.dp)
                .clip(CircleShape)
                .background(Paper.copy(alpha = 0.2f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxHeight(fraction)
                .width(4.dp)
                .clip(CircleShape)
                .background(Paper),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = thumbOffset)
                .size(thumbSize)
                .background(Paper, CircleShape),
        )
    }
}
