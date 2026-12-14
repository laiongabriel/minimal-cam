package com.laion.minimalcam.ui

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.laion.minimalcam.DeleteOutcome
import com.laion.minimalcam.GalleryItem
import com.laion.minimalcam.R
import com.laion.minimalcam.deleteItems
import com.laion.minimalcam.key
import com.laion.minimalcam.loadGalleryItems
import com.laion.minimalcam.shareItems
import com.laion.minimalcam.ui.theme.Hairline
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Muted
import com.laion.minimalcam.ui.theme.Paper
import com.laion.minimalcam.ui.theme.Record
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun GalleryScreen(
    pendingPhotos: Int,
    onClose: () -> Unit,
    onMediaDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    openMediaUri: Uri? = null,
    refreshKey: Int = 0,
) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteFailedMessage = stringResource(R.string.gallery_delete_failed)
    val shareMissingMessage = stringResource(R.string.gallery_share_missing)
    val galleryErrorMessage = stringResource(R.string.gallery_error)

    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var selectedKeys by rememberSaveable(
        stateSaver = listSaver(
            save = { it.toList() },
            restore = { it.toSet() },
        ),
    ) { mutableStateOf(emptySet<String>()) }
    var viewerIndex by rememberSaveable { mutableIntStateOf(0) }
    var viewerVisible by rememberSaveable { mutableStateOf(false) }
    var viewerFromThumbnail by remember { mutableStateOf(false) }
    var initialMediaHandled by remember { mutableStateOf(false) }
    var initialMediaRetries by remember { mutableIntStateOf(0) }
    var viewerDeleteTarget by remember { mutableStateOf<GalleryItem?>(null) }
    var deleteDialogOpen by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var pendingSender by remember { mutableStateOf<IntentSender?>(null) }
    var deleteBatch by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var deleteNonce by remember { mutableIntStateOf(0) }

    val selectedItems = items.filter { it.key in selectedKeys }
    val selectionMode = selectedItems.isNotEmpty()
    val allSelected = items.isNotEmpty() && selectedItems.size == items.size
    val viewerOpen = viewerVisible && viewerIndex in items.indices
    val awaitingInitialMedia = openMediaUri != null && !initialMediaHandled
    val directViewerShowing = viewerFromThumbnail && viewerOpen

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                selectedKeys = emptySet()
                isDeleting = false
                reloadKey++
                onMediaDeleted()
            } else {
                deleteBatch = items.filter { it.key in selectedKeys }
                deleteNonce++
            }
        } else {
            isDeleting = false
            selectedKeys = selectedKeys.intersect(
                items.mapTo(HashSet()) { it.key },
            )
            reloadKey++
            onMediaDeleted()
        }
        pendingSender = null
    }

    LaunchedEffect(pendingSender) {
        val sender = pendingSender ?: return@LaunchedEffect
        pendingSender = null
        permissionLauncher.launch(
            IntentSenderRequest.Builder(sender).build(),
        )
    }

    LaunchedEffect(deleteNonce) {
        if (deleteNonce == 0) return@LaunchedEffect
        val batch = deleteBatch
        deleteBatch = emptyList()
        if (batch.isEmpty()) {
            isDeleting = false
            return@LaunchedEffect
        }
        when (val outcome = deleteItems(resolver, batch)) {
            is DeleteOutcome.Done -> {
                selectedKeys = emptySet()
                isDeleting = false
                reloadKey++
                onMediaDeleted()
            }

            is DeleteOutcome.NeedsPermission -> {
                selectedKeys = outcome.remaining.mapTo(HashSet()) { it.key }
                pendingSender = outcome.sender
            }

            is DeleteOutcome.Failed -> {
                selectedKeys = outcome.remaining.mapTo(HashSet()) { it.key }
                isDeleting = false
                reloadKey++
                onMediaDeleted()
                scope.launch {
                    snackbarHostState.showSnackbar(deleteFailedMessage)
                }
            }
        }
    }

    LaunchedEffect(pendingPhotos, reloadKey, refreshKey) {
        if (pendingPhotos > 0) {
            loading = items.isEmpty()
            failed = false
            return@LaunchedEffect
        }
        loading = items.isEmpty()
        failed = false
        val result = withContext(Dispatchers.IO) {
            runCatching { loadGalleryItems(resolver) }
        }
        result.onSuccess {
            items = it
            failed = false
        }
        result.onFailure {
            if (items.isEmpty()) {
                failed = true
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(galleryErrorMessage)
                }
            }
        }
        loading = false
    }

    LaunchedEffect(items, loading) {
        if (!loading) {
            val keys = items.mapTo(HashSet()) { it.key }
            selectedKeys = selectedKeys.intersect(keys)
            if (items.isNotEmpty()) {
                viewerIndex = viewerIndex.coerceIn(0, items.lastIndex)
            } else {
                viewerVisible = false
            }
        }
    }

    LaunchedEffect(items, loading, openMediaUri, pendingPhotos) {
        if (loading || openMediaUri == null || initialMediaHandled) return@LaunchedEffect
        val targetId = runCatching { ContentUris.parseId(openMediaUri) }.getOrNull()
        val index = if (targetId != null) {
            items.indexOfFirst { it.id == targetId }
        } else {
            items.indexOfFirst { it.uri == openMediaUri }
        }
        if (index >= 0) {
            initialMediaHandled = true
            viewerFromThumbnail = true
            viewerIndex = index
            viewerVisible = true
        } else if (pendingPhotos == 0) {
            if (initialMediaRetries < 2) {
                initialMediaRetries++
                delay(250)
                reloadKey++
            } else {
                // A mídia não apareceu; cai na grade em vez de prender o usuário.
                initialMediaHandled = true
            }
        }
    }

    LaunchedEffect(openMediaUri) {
        if (openMediaUri == null) return@LaunchedEffect
        delay(1_800)
        if (!initialMediaHandled) {
            initialMediaHandled = true
            viewerFromThumbnail = false
            viewerVisible = false
        }
    }

    BackHandler(enabled = !viewerOpen) {
        if (selectionMode) {
            selectedKeys = emptySet()
        } else {
            onClose()
        }
    }

    val toggleSelection: (GalleryItem) -> Unit = { item ->
        selectedKeys = if (item.key in selectedKeys) {
            selectedKeys - item.key
        } else {
            selectedKeys + item.key
        }
    }
    val selectItem: (GalleryItem) -> Unit = { item ->
        selectedKeys = selectedKeys + item.key
    }

    if (awaitingInitialMedia) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Ink),
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        ModalScrim(modifier = Modifier.matchParentSize())
        if (!directViewerShowing) {
            Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            GalleryHeader(
                selectionCount = selectedItems.size,
                allSelected = allSelected,
                isDeleting = isDeleting,
                onBack = {
                    if (selectionMode) selectedKeys = emptySet() else onClose()
                },
                onSelectAll = {
                    selectedKeys = if (allSelected) {
                        emptySet()
                    } else {
                        items.mapTo(HashSet()) { it.key }
                    }
                },
                onShare = {
                    if (!shareItems(context, selectedItems)) {
                        scope.launch {
                            snackbarHostState.showSnackbar(shareMissingMessage)
                        }
                    }
                },
                onDelete = { deleteDialogOpen = true },
            )

            when {
                loading || awaitingInitialMedia -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                failed -> GalleryMessage(
                    title = stringResource(R.string.gallery_error),
                    action = stringResource(R.string.gallery_retry),
                    onAction = { reloadKey++ },
                    modifier = Modifier.weight(1f),
                )

                items.isEmpty() -> GalleryMessage(
                    title = stringResource(R.string.gallery_empty),
                    body = stringResource(R.string.gallery_empty_hint),
                    modifier = Modifier.weight(1f),
                )

                else -> GalleryGrid(
                    items = items,
                    selectedKeys = selectedKeys,
                    selectionMode = selectionMode,
                    isDeleting = isDeleting,
                    onOpen = {
                        viewerFromThumbnail = false
                        viewerIndex = it
                        viewerVisible = true
                    },
                    onToggle = toggleSelection,
                    onLongPress = { item ->
                        if (selectionMode) {
                            toggleSelection(item)
                        } else {
                            selectItem(item)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
            )
        }

        AnimatedVisibility(
            visible = viewerOpen,
            enter = fadeIn(
                tween(200, easing = FastOutSlowInEasing),
            ) + scaleIn(
                tween(240, easing = FastOutSlowInEasing),
                initialScale = 0.985f,
            ),
            exit = fadeOut(tween(150)) + scaleOut(
                tween(180, easing = FastOutSlowInEasing),
                targetScale = 0.985f,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (items.isNotEmpty()) {
                GalleryViewer(
                    items = items,
                    initialIndex = viewerIndex.coerceIn(0, items.lastIndex),
                    isDeleting = isDeleting,
                onClose = {
                    if (viewerFromThumbnail) {
                        onClose()
                    } else {
                        viewerVisible = false
                    }
                },
                onOpenGrid = if (viewerFromThumbnail) {
                    {
                        viewerFromThumbnail = false
                        viewerVisible = false
                    }
                } else {
                    null
                },
                onPageChanged = { viewerIndex = it },
                onShare = { item ->
                    if (!shareItems(context, listOf(item))) {
                        Toast.makeText(
                            context,
                            shareMissingMessage,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onDelete = { item ->
                    viewerDeleteTarget = item
                    deleteDialogOpen = true
                },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (deleteDialogOpen) {
        val deletingViewerItem = viewerDeleteTarget != null
        GalleryDeleteDialog(
            count = if (deletingViewerItem) 1 else selectedItems.size,
            isDeleting = isDeleting,
            onConfirm = {
                val target = viewerDeleteTarget
                deleteDialogOpen = false
                isDeleting = true
                deleteBatch = if (target != null) listOf(target) else selectedItems
                viewerDeleteTarget = null
                deleteNonce++
            },
            onDismiss = {
                deleteDialogOpen = false
                viewerDeleteTarget = null
            },
        )
    }
}

@Composable
private fun GalleryDeleteDialog(
    count: Int,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        revealed = true
    }
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.94f,
        animationSpec = tween(190, easing = FastOutSlowInEasing),
        label = "delete-dialog-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(160),
        label = "delete-dialog-alpha",
    )

    Dialog(
        onDismissRequest = {
            if (!isDeleting) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .scale(scale)
                .alpha(alpha),
            shape = RoundedCornerShape(28.dp),
            color = Ink,
            border = BorderStroke(1.dp, Hairline),
            shadowElevation = 24.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Record.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        tint = Record,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.gallery_delete_title,
                        count,
                        count,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.gallery_delete_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DialogActionButton(
                        label = stringResource(R.string.gallery_cancel),
                        containerColor = Paper.copy(alpha = 0.07f),
                        contentColor = Paper,
                        enabled = !isDeleting,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    DialogActionButton(
                        label = stringResource(R.string.gallery_delete),
                        containerColor = Record.copy(alpha = 0.16f),
                        contentColor = Record,
                        enabled = !isDeleting,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryHeader(
    selectionCount: Int,
    allSelected: Boolean,
    isDeleting: Boolean,
    onBack: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val selectionMode = selectionCount > 0
    val haptics = LocalHapticFeedback.current
    fun hapticThen(action: () -> Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { hapticThen(onBack) },
            enabled = !isDeleting,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(
                    if (selectionMode) {
                        R.string.gallery_selection_exit
                    } else {
                        R.string.gallery_close
                    },
                ),
                tint = Paper,
            )
        }

        if (selectionMode) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectAllCircle(
                    selected = allSelected,
                    enabled = !isDeleting,
                    onClick = onSelectAll,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.gallery_selected_count,
                        selectionCount,
                        selectionCount,
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                    ),
                    color = Paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                )
            }
            if (isDeleting) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Paper,
                        strokeWidth = 1.5.dp,
                    )
                }
            } else {
                IconButton(onClick = { hapticThen(onShare) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = stringResource(R.string.gallery_share),
                        tint = Paper,
                    )
                }
                IconButton(onClick = { hapticThen(onDelete) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.gallery_delete),
                        tint = Paper,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SelectAllCircle(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.9f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "select-all-scale",
    )
    val fill by animateColorAsState(
        targetValue = if (selected) Paper else Color.Transparent,
        animationSpec = tween(160),
        label = "select-all-fill",
    )
    val border by animateColorAsState(
        targetValue = if (selected) Paper else Paper.copy(alpha = 0.45f),
        animationSpec = tween(160),
        label = "select-all-border",
    )
    val description = stringResource(
        if (selected) R.string.gallery_deselect else R.string.gallery_select_all,
    )

    Box(
        modifier = Modifier
            .size(44.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                contentDescription = description
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.7f),
                exit = fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.7f),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun GalleryGrid(
    items: List<GalleryItem>,
    selectedKeys: Set<String>,
    selectionMode: Boolean,
    isDeleting: Boolean,
    onOpen: (Int) -> Unit,
    onToggle: (GalleryItem) -> Unit,
    onLongPress: (GalleryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
    val context = LocalContext.current

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> "${item.isVideo}-${item.id}" },
        ) { index, item ->
            GalleryCell(
                item = item,
                description = galleryDescription(context, item),
                isSelected = item.key in selectedKeys,
                selectionMode = selectionMode,
                enabled = !isDeleting,
                onOpen = { onOpen(index) },
                onToggle = { onToggle(item) },
                onLongPress = { onLongPress(item) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryCell(
    item: GalleryItem,
    description: String,
    isSelected: Boolean,
    selectionMode: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val clickLabel = stringResource(
        when {
            !selectionMode -> R.string.gallery_open_item
            isSelected -> R.string.gallery_deselect
            else -> R.string.gallery_select
        },
    )
    val longClickLabel = stringResource(R.string.gallery_select)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(Color(0xFF101010))
            .semantics {
                contentDescription = description
                if (selectionMode) {
                    selected = isSelected
                }
            }
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (selectionMode) onToggle() else onOpen()
                },
                onLongClick = {
                    if (!selectionMode) {
                        haptics.performHapticFeedback(
                            HapticFeedbackType.LongPress,
                        )
                    }
                    onLongPress()
                },
            ),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (item.isVideo) {
            VideoDurationBadge(
                durationMs = item.durationMs,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
            )
        }
        if (selectionMode) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Ink.copy(alpha = 0.35f)),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(22.dp)
                    .background(
                        if (isSelected) Paper else Color.Transparent,
                        CircleShape,
                    )
                    .border(
                        1.5.dp,
                        Paper.copy(alpha = if (isSelected) 1f else 0.8f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryViewer(
    items: List<GalleryItem>,
    initialIndex: Int,
    isDeleting: Boolean,
    onClose: () -> Unit,
    onOpenGrid: (() -> Unit)?,
    onPageChanged: (Int) -> Unit,
    onShare: (GalleryItem) -> Unit,
    onDelete: (GalleryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val videoPlayDescription = stringResource(R.string.gallery_video_play)
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialIndex) { items.size }
    val currentItem = items.getOrNull(pagerState.currentPage)
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var pagerEnabled by remember { mutableStateOf(true) }
    var doubleTapToken by remember { mutableIntStateOf(0) }
    var doubleTapPoint by remember { mutableStateOf(Offset.Zero) }

    val activity = LocalActivity.current
    val view = LocalView.current
    val insetsController = remember(activity, view) {
        activity?.window?.let { WindowCompat.getInsetsController(it, view) }
    }

    LaunchedEffect(controlsVisible) {
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controlsVisible) {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(insetsController) {
        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        pagerEnabled = true
        onPageChanged(pagerState.currentPage)
    }

    BackHandler { onClose() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { point ->
                        doubleTapPoint = point
                        doubleTapToken++
                    },
                    onTap = { controlsVisible = !controlsVisible },
                )
            },
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            userScrollEnabled = pagerEnabled,
        ) { page ->
            val item = items[page]
            if (item.isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Ink),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = videoPlayDescription
                                role = Role.Button
                            }
                            .background(Ink.copy(alpha = 0.45f), CircleShape)
                            .border(1.dp, Paper.copy(alpha = 0.7f), CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(
                                    HapticFeedbackType.TextHandleMove,
                                )
                                openVideoPlayer(context, item.uri)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = null,
                            tint = Paper,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            } else {
                ZoomablePhoto(
                    uri = item.uri,
                    contentDescription = stringResource(R.string.gallery_photo),
                    active = page == pagerState.currentPage,
                    doubleTapToken = doubleTapToken,
                    doubleTapPoint = doubleTapPoint,
                    onZoomChanged = { zoomed ->
                        if (page == pagerState.currentPage) pagerEnabled = !zoomed
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(80, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(60)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ViewerActionButton(
                        iconRes = R.drawable.ic_back,
                        description = stringResource(R.string.gallery_close),
                        enabled = true,
                        onClick = onClose,
                    )
                    if (currentItem?.isVideo == true) {
                        ViewerDurationPill(durationMs = currentItem.durationMs)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (currentItem != null) {
                        if (onOpenGrid != null) {
                            ViewerActionButton(
                                iconRes = R.drawable.ic_gallery,
                                description = stringResource(R.string.gallery_open),
                                enabled = !isDeleting,
                                onClick = onOpenGrid,
                            )
                        }
                        ViewerActionButton(
                            iconRes = R.drawable.ic_share,
                            description = stringResource(R.string.gallery_share),
                            enabled = !isDeleting,
                            onClick = { onShare(currentItem) },
                        )
                        ViewerActionButton(
                            iconRes = R.drawable.ic_delete,
                            description = stringResource(R.string.gallery_delete),
                            enabled = !isDeleting,
                            onClick = { onDelete(currentItem) },
                        )
                    }
                }

                GalleryFilmstrip(
                    items = items,
                    currentIndex = pagerState.currentPage,
                    onSelect = { index ->
                        pagerEnabled = true
                        scope.launch {
                            pagerState.scrollToPage(index)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(
    uri: Uri,
    contentDescription: String,
    active: Boolean,
    doubleTapToken: Int,
    doubleTapPoint: Offset,
    onZoomChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var handledDoubleTapToken by remember(uri) { mutableIntStateOf(doubleTapToken) }

    LaunchedEffect(active) {
        if (!active) {
            scale = 1f
            offsetX = 0f
            offsetY = 0f
            onZoomChanged(false)
        }
    }

    LaunchedEffect(doubleTapToken) {
        if (doubleTapToken == 0 || !active) return@LaunchedEffect
        if (doubleTapToken == handledDoubleTapToken) return@LaunchedEffect
        handledDoubleTapToken = doubleTapToken
        val zoomingOut = scale > 1.01f
        val targetScale = if (zoomingOut) 1f else 2.5f
        val centerX = viewport.width / 2f
        val centerY = viewport.height / 2f
        val focusX = doubleTapPoint.x - centerX
        val focusY = doubleTapPoint.y - centerY
        val maxX = (viewport.width * (targetScale - 1f)) / 2f
        val maxY = (viewport.height * (targetScale - 1f)) / 2f
        val targetX = if (zoomingOut) {
            0f
        } else {
            (-focusX * (targetScale - 1f)).coerceIn(-maxX, maxX)
        }
        val targetY = if (zoomingOut) {
            0f
        } else {
            (-focusY * (targetScale - 1f)).coerceIn(-maxY, maxY)
        }

        val startScale = scale
        val startX = offsetX
        val startY = offsetY
        onZoomChanged(true)
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(240),
        ) { progress, _ ->
            scale = startScale + (targetScale - startScale) * progress
            offsetX = startX + (targetX - startX) * progress
            offsetY = startY + (targetY - startY) * progress
        }
        scale = targetScale
        offsetX = targetX
        offsetY = targetY
        onZoomChanged(targetScale > 1.01f)
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewport = it }
            .clipToBounds()
            .pointerInput(uri) {
                awaitEachGesture {
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2) {
                            onZoomChanged(true)
                        }
                        val zoomChange = event.calculateZoom()
                        val pan = event.calculatePan()
                        val isMoving = zoomChange != 1f || pan.getDistance() > 0.5f
                        val transforming = isMoving &&
                            (pointerCount >= 2 || scale > 1.01f)
                        if (transforming) {
                            val oldScale = scale
                            val newScale = (oldScale * zoomChange).coerceIn(1f, 5f)
                            val centerX = viewport.width / 2f
                            val centerY = viewport.height / 2f
                            val centroid = event.calculateCentroid(useCurrent = true)
                            val focusX = centroid.x - centerX
                            val focusY = centroid.y - centerY
                            val factor = newScale / oldScale
                            val maxX = (viewport.width * (newScale - 1f)) / 2f
                            val maxY = (viewport.height * (newScale - 1f)) / 2f
                            offsetX = ((offsetX - focusX) * factor + focusX + pan.x * factor)
                                .coerceIn(-maxX, maxX)
                            offsetY = ((offsetY - focusY) * factor + focusY + pan.y * factor)
                                .coerceIn(-maxY, maxY)
                            scale = newScale
                            if (newScale <= 1.01f) {
                                offsetX = 0f
                                offsetY = 0f
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    onZoomChanged(scale > 1.01f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = uri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
        )
    }
}

@Composable
private fun DialogActionButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.75f),
        label = "dialog-action-press",
    )

    Box(
        modifier = modifier
            .height(46.dp)
            .scale(scale)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (enabled) containerColor else containerColor.copy(alpha = 0.35f),
            )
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.4f),
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ViewerDurationPill(durationMs: Long) {
    val label = formatMediaDuration(durationMs) ?: return

    Row(
        modifier = Modifier
            .height(44.dp)
            .background(Ink.copy(alpha = 0.55f), RoundedCornerShape(percent = 50))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_play),
            contentDescription = null,
            tint = Paper,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                lineHeight = 17.sp,
            ),
            color = Paper,
        )
    }
}

private fun openVideoPlayer(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "video/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(
                context,
                context.getString(R.string.gallery_video_missing),
                Toast.LENGTH_SHORT,
            ).show()
        }
}

@Composable
private fun ViewerActionButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Ink.copy(alpha = 0.55f), CircleShape)
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = if (enabled) Paper else Muted.copy(alpha = 0.6f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun GalleryMessage(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Paper.copy(alpha = 0.06f))
                    .border(1.dp, Paper.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gallery),
                    contentDescription = null,
                    tint = Paper.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Paper,
                textAlign = TextAlign.Center,
            )
            if (body != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) {
                Spacer(modifier = Modifier.height(20.dp))
                DialogActionButton(
                    label = action,
                    containerColor = Paper.copy(alpha = 0.08f),
                    contentColor = Paper,
                    enabled = true,
                    onClick = onAction,
                    modifier = Modifier.widthIn(min = 140.dp),
                )
            }
        }
    }
}

private fun galleryDescription(context: Context, item: GalleryItem): String {
    val type = context.getString(
        if (item.isVideo) R.string.gallery_video else R.string.gallery_photo,
    )
    val date = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.SHORT,
    ).format(Date(item.dateAdded * 1_000L))
    val duration = if (item.isVideo) formatMediaDuration(item.durationMs) else null
    return listOfNotNull(type, date, duration).joinToString(", ")
}
