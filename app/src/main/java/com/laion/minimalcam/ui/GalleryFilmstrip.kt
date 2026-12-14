package com.laion.minimalcam.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.laion.minimalcam.GalleryItem
import com.laion.minimalcam.R
import com.laion.minimalcam.key
import com.laion.minimalcam.ui.theme.ControlSurface
import com.laion.minimalcam.ui.theme.Ink
import com.laion.minimalcam.ui.theme.Paper
import kotlin.math.roundToInt

private val StripItemWidth = 48.dp
private val StripItemHeight = 64.dp
private val StripSpacing = 4.dp
private val StripSlotWidth = StripItemWidth + StripSpacing

@Composable
fun GalleryFilmstrip(
    items: List<GalleryItem>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val initialIndex = currentIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0))
    val initialOffsetPx = with(density) {
        (StripSlotWidth / 2).toPx()
    }.roundToInt()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex,
        initialFirstVisibleItemScrollOffset = initialOffsetPx,
    )
    var centeredIndex by remember { mutableIntStateOf(initialIndex) }

    BoxWithConstraints(modifier = modifier) {
        LaunchedEffect(currentIndex, items.size) {
            if (items.isEmpty()) return@LaunchedEffect
            val index = currentIndex.coerceIn(0, items.lastIndex)
            if (index == centeredIndex) return@LaunchedEffect
            centeredIndex = index
            val offsetPx = with(density) {
                (StripSlotWidth / 2).toPx()
            }.roundToInt()
            listState.animateScrollToItem(index, offsetPx)
        }

        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = maxWidth / 2),
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.key },
            ) { index, item ->
                val selected = index == currentIndex
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.78f,
                    animationSpec = tween(180),
                    label = "filmstrip-scale",
                )
                val alpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.55f,
                    animationSpec = tween(180),
                    label = "filmstrip-alpha",
                )
                FilmstripThumbnail(
                    item = item,
                    selected = selected,
                    scale = scale,
                    alpha = alpha,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun FilmstripThumbnail(
    item: GalleryItem,
    selected: Boolean,
    scale: Float,
    alpha: Float,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val description = stringResource(
        if (item.isVideo) R.string.gallery_video else R.string.gallery_photo,
    )
    val openLabel = stringResource(R.string.gallery_open_item)

    Box(
        modifier = Modifier
            .width(StripSlotWidth)
            .height(StripItemHeight)
            .clip(RoundedCornerShape(4.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = openLabel,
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
                .width(StripItemWidth)
                .height(StripItemHeight)
                .scale(scale)
                .alpha(alpha)
                .clip(RoundedCornerShape(4.dp))
                .background(ControlSurface),
        ) {
            AsyncImage(
                model = item.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (item.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp)
                        .background(Ink.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = null,
                        tint = Paper,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
    }
}
