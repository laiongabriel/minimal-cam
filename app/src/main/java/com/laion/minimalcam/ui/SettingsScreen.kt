package com.laion.minimalcam.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.laion.minimalcam.CameraLens
import com.laion.minimalcam.CameraUiState
import com.laion.minimalcam.CameraViewModel
import com.laion.minimalcam.CaptureAspectRatio
import com.laion.minimalcam.GridStyle
import com.laion.minimalcam.PHOTO_QUALITY_OPTIONS
import com.laion.minimalcam.PhotoFormat
import com.laion.minimalcam.PhotoSizeOption
import com.laion.minimalcam.R
import com.laion.minimalcam.VideoSizeOption
import com.laion.minimalcam.ui.theme.ControlSurface
import com.laion.minimalcam.ui.theme.Hairline
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Muted
import com.laion.minimalcam.ui.theme.Paper

@Composable
fun SettingsScreen(
    state: CameraUiState,
    viewModel: CameraViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        ModalScrim(modifier = Modifier.matchParentSize())
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsHeader(onClose = onClose)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                CameraSections(state, viewModel)
                GlobalPhotoSettings(state, viewModel)
                GlobalVideoSettings(state, viewModel)
                GeneralSettings(state, viewModel)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Ink.copy(alpha = 0.94f),
                    ),
                ),
        )
    }
}

@Composable
private fun CameraSections(
    state: CameraUiState,
    viewModel: CameraViewModel,
) {
    if (state.backPhotoSizeOptions.isNotEmpty() ||
        state.backVideoSizeOptions.isNotEmpty()
    ) {
        SettingsSection(stringResource(R.string.settings_camera_back))
        if (state.backPhotoSizeOptions.isNotEmpty()) {
            PhotoSizeSetting(
                title = stringResource(R.string.settings_photo_size),
                options = state.backPhotoSizeOptions,
                selectedKey = state.backPhotoSizeKey,
                onSelected = { viewModel.setPhotoSize(CameraLens.BACK, it) },
            )
        }
        if (state.backVideoSizeOptions.isNotEmpty()) {
            if (state.backPhotoSizeOptions.isNotEmpty()) SettingsDivider()
            VideoSizeSetting(
                title = stringResource(R.string.settings_video_size),
                options = state.backVideoSizeOptions,
                selectedKey = state.backVideoSizeKey,
                onSelected = { viewModel.setVideoSize(CameraLens.BACK, it) },
            )
        }
    }
    if (state.frontPhotoSizeOptions.isNotEmpty() ||
        state.frontVideoSizeOptions.isNotEmpty()
    ) {
        SettingsSection(stringResource(R.string.settings_camera_front))
        if (state.frontPhotoSizeOptions.isNotEmpty()) {
            PhotoSizeSetting(
                title = stringResource(R.string.settings_photo_size),
                options = state.frontPhotoSizeOptions,
                selectedKey = state.frontPhotoSizeKey,
                onSelected = { viewModel.setPhotoSize(CameraLens.FRONT, it) },
            )
        }
        if (state.frontVideoSizeOptions.isNotEmpty()) {
            if (state.frontPhotoSizeOptions.isNotEmpty()) SettingsDivider()
            VideoSizeSetting(
                title = stringResource(R.string.settings_video_size),
                options = state.frontVideoSizeOptions,
                selectedKey = state.frontVideoSizeKey,
                onSelected = { viewModel.setVideoSize(CameraLens.FRONT, it) },
            )
        }
    }
    if (state.ultrawidePhotoSizeOptions.isNotEmpty() ||
        state.ultrawideVideoSizeOptions.isNotEmpty()
    ) {
        SettingsSection(stringResource(R.string.settings_camera_ultra))
        if (state.ultrawidePhotoSizeOptions.isNotEmpty()) {
            PhotoSizeSetting(
                title = stringResource(R.string.settings_photo_size),
                options = state.ultrawidePhotoSizeOptions,
                selectedKey = state.ultrawidePhotoSizeKey,
                onSelected = { viewModel.setPhotoSize(CameraLens.ULTRAWIDE, it) },
            )
        }
        if (state.ultrawideVideoSizeOptions.isNotEmpty()) {
            if (state.ultrawidePhotoSizeOptions.isNotEmpty()) SettingsDivider()
            VideoSizeSetting(
                title = stringResource(R.string.settings_video_size),
                options = state.ultrawideVideoSizeOptions,
                selectedKey = state.ultrawideVideoSizeKey,
                onSelected = { viewModel.setVideoSize(CameraLens.ULTRAWIDE, it) },
            )
        }
    }
}

@Composable
private fun GlobalPhotoSettings(
    state: CameraUiState,
    viewModel: CameraViewModel,
) {
    SettingsSection(stringResource(R.string.settings_section_photo))
    PhotoQualitySetting(
        selected = state.photoQuality,
        onSelected = viewModel::setPhotoQuality,
    )
    if (state.photoFormatOptions.size > 1) {
        SettingsDivider()
        ChoiceSetting(
            title = stringResource(R.string.settings_photo_format),
            options = state.photoFormatOptions,
            selected = state.photoFormat
                .takeIf { it in state.photoFormatOptions }
                ?: PhotoFormat.JPEG,
            label = { it.label },
            onSelected = viewModel::setPhotoFormat,
        )
    }
    if (state.hdrSupported) {
        SettingsDivider()
        ToggleSetting(
            title = stringResource(R.string.settings_hdr),
            checked = state.hdrAutoEnabled,
            onCheckedChange = viewModel::setHdrAuto,
        )
    }
}

@Composable
private fun GlobalVideoSettings(
    state: CameraUiState,
    viewModel: CameraViewModel,
) {
    val showFps = state.fpsOptions.size > 1
    if (showFps || state.stabilizationSupported) {
        SettingsSection(stringResource(R.string.settings_section_video))
        if (showFps) {
            ChoiceSetting(
                title = stringResource(R.string.settings_video_fps),
                options = state.fpsOptions,
                selected = state.selectedVideoFps
                    .takeIf { it in state.fpsOptions }
                    ?: state.fpsOptions.first(),
                label = { "$it fps" },
                onSelected = viewModel::setVideoFps,
            )
        }
        if (state.stabilizationSupported) {
            if (showFps) SettingsDivider()
            ToggleSetting(
                title = stringResource(R.string.settings_stabilization),
                checked = state.stabilizationEnabled,
                onCheckedChange = viewModel::setStabilization,
            )
        }
    }
}

@Composable
private fun GeneralSettings(
    state: CameraUiState,
    viewModel: CameraViewModel,
) {
    SettingsSection(stringResource(R.string.settings_section_general))
    ToggleSetting(
        title = stringResource(R.string.settings_capture_sounds),
        checked = state.captureSounds,
        onCheckedChange = viewModel::setCaptureSounds,
    )
    SettingsDivider()
    ChoiceSetting(
        title = stringResource(R.string.settings_grid),
        options = GridStyle.entries,
        selected = state.gridStyle,
        label = { gridStyleLabel(it) },
        onSelected = viewModel::setGridStyle,
    )
}

@Composable
private fun gridStyleLabel(style: GridStyle): String = when (style) {
    GridStyle.OFF -> stringResource(R.string.grid_off)
    GridStyle.THIRDS -> "3×3"
    GridStyle.QUARTERS -> "4×4"
    GridStyle.GOLDEN -> stringResource(R.string.grid_golden)
}

@Composable
private fun SettingsHeader(onClose: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClose()
            },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.gallery_close),
                tint = Paper,
            )
        }
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
            color = Paper,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = Muted,
        modifier = Modifier.padding(top = 24.dp, bottom = 6.dp),
    )
}

@Composable
private fun PhotoQualitySetting(
    selected: Int,
    onSelected: (Int) -> Unit,
) {
    ChoiceSetting(
        title = stringResource(R.string.settings_photo_quality),
        options = PHOTO_QUALITY_OPTIONS,
        selected = selected.takeIf { it in PHOTO_QUALITY_OPTIONS } ?: PHOTO_QUALITY_OPTIONS.first(),
        label = { "$it%" },
        onSelected = onSelected,
    )
}

@Composable
private fun <T> ChoiceSetting(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Paper,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                SettingsPill(
                    label = label(option),
                    selected = option == selected,
                    onClick = { onSelected(option) },
                )
            }
        }
    }
}

@Composable
private fun SettingsPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "settings-pill-press",
    )
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(38.dp)
                .scale(scale)
                .clip(shape)
                .background(if (selected) Paper else ControlSurface)
                .border(
                    width = 1.dp,
                    color = if (selected) Paper else Paper.copy(alpha = 0.12f),
                    shape = shape,
                )
                .padding(horizontal = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Ink else Paper,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun ToggleSetting(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Paper,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = Paper,
                uncheckedThumbColor = Paper.copy(alpha = 0.75f),
                uncheckedTrackColor = ControlSurface,
                uncheckedBorderColor = Paper.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Hairline),
    )
}

@Composable
private fun PhotoSizeSetting(
    title: String,
    options: List<PhotoSizeOption>,
    selectedKey: String,
    onSelected: (PhotoSizeOption) -> Unit,
) {
    val selected = options.firstOrNull { it.key == selectedKey } ?: options.firstOrNull()
    var showDialog by remember { mutableStateOf(false) }
    SettingsValueRow(
        title = title,
        value = selected?.label.orEmpty(),
        onClick = { showDialog = true },
    )
    if (showDialog && selected != null) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            SettingsDialogSurface {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                )
                Spacer(modifier = Modifier.height(14.dp))
                DialogOptionsList {
                    photoAspectGroups(options).forEach { (aspect, group) ->
                        DialogGroupHeader(aspect.label)
                        group.forEach { option ->
                            DialogOptionRow(
                                label = option.dialogLabel,
                                selected = option.key == selectedKey,
                                onClick = {
                                    onSelected(option)
                                    showDialog = false
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                DialogCloseRow { showDialog = false }
            }
        }
    }
}

@Composable
private fun VideoSizeSetting(
    title: String,
    options: List<VideoSizeOption>,
    selectedKey: String,
    onSelected: (VideoSizeOption) -> Unit,
) {
    val selected = options.firstOrNull { it.name == selectedKey } ?: options.firstOrNull()
    var showDialog by remember { mutableStateOf(false) }
    SettingsValueRow(
        title = title,
        value = selected?.shortLabel.orEmpty(),
        onClick = { showDialog = true },
    )
    if (showDialog && selected != null) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            SettingsDialogSurface {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                )
                Spacer(modifier = Modifier.height(14.dp))
                DialogOptionsList {
                    videoAspectGroups(options).forEach { (label, group) ->
                        DialogGroupHeader(label)
                        group.forEach { option ->
                            DialogOptionRow(
                                label = option.label,
                                selected = option.name == selectedKey,
                                onClick = {
                                    onSelected(option)
                                    showDialog = false
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                DialogCloseRow { showDialog = false }
            }
        }
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) Paper.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Paper,
            )
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = Muted,
            modifier = Modifier
                .size(18.dp)
                .rotate(-90f),
        )
    }
}

@Composable
private fun SettingsDialogSurface(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 28.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Ink,
        border = BorderStroke(1.dp, Hairline),
        shadowElevation = 24.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            content = content,
        )
    }
}

@Composable
private fun DialogOptionsList(content: @Composable ColumnScope.() -> Unit) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(end = 10.dp),
            content = content,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    if (scrollState.maxValue <= 0) return@drawBehind

                    val inset = 1.dp.toPx()
                    val trackWidth = 1.5.dp.toPx()
                    val thumbWidth = 3.dp.toPx()
                    val thumbHeight = (size.height * size.height /
                        (size.height + scrollState.maxValue))
                        .coerceAtLeast(24.dp.toPx())
                    val travel = size.height - thumbHeight
                    val thumbTop = travel * scrollState.value / scrollState.maxValue

                    drawRoundRect(
                        color = Paper.copy(alpha = 0.08f),
                        topLeft = Offset(size.width - inset - trackWidth, 0f),
                        size = Size(trackWidth, size.height),
                        cornerRadius = CornerRadius(trackWidth / 2),
                    )
                    drawRoundRect(
                        color = Paper.copy(alpha = 0.44f),
                        topLeft = Offset(size.width - inset - thumbWidth, thumbTop),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = CornerRadius(thumbWidth / 2),
                    )
                },
        )
    }
}

@Composable
private fun DialogGroupHeader(label: String) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 14.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = Muted,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun DialogOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    pressed -> Paper.copy(alpha = 0.16f)
                    selected -> Paper.copy(alpha = 0.1f)
                    else -> Color.Transparent
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Paper else Paper.copy(alpha = 0.86f),
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
private fun DialogCloseRow(onClose: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) Paper.copy(alpha = 0.1f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClose()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.settings_close),
            style = MaterialTheme.typography.labelLarge,
            color = Paper,
        )
    }
}

private val photoAspectDialogOrder = listOf(
    CaptureAspectRatio.FULL,
    CaptureAspectRatio.WIDE,
    CaptureAspectRatio.STANDARD,
    CaptureAspectRatio.SQUARE,
)

private fun photoAspectGroups(
    options: List<PhotoSizeOption>,
): List<Pair<CaptureAspectRatio, List<PhotoSizeOption>>> =
    photoAspectDialogOrder.mapNotNull { aspect ->
        val group = options.filter { it.aspect == aspect }
        if (group.isEmpty()) null else aspect to group
    }

private fun videoAspectGroups(
    options: List<VideoSizeOption>,
): List<Pair<String, List<VideoSizeOption>>> = listOf(
    "3:4" to options.filterNot { it.use16x9 },
    "9:16" to options.filter { it.use16x9 },
).filter { it.second.isNotEmpty() }
