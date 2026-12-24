package gay.fatty.skmedia.ui

import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import gay.fatty.skmedia.data.AlbumPresets
import gay.fatty.skmedia.data.MediaItem
import gay.fatty.skmedia.data.MediaKind
import gay.fatty.skmedia.data.MediaScanner
import java.io.File
import kotlin.math.ceil

data class ViewerRequest(val items: List<MediaItem>, val startIndex: Int)

private const val THUMB_FONT_SIZE_SP = 14f
private const val THUMB_LINE_HEIGHT_SP = 16f

@Composable
fun GalleryScreen(
    state: SkMediaUiState,
    items: List<MediaItem>,
    onSelectSource: (String?) -> Unit,
    onRefresh: () -> Unit,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onCustomAlbum: () -> Unit,
) {
    val activeSources = state.activeSources()
    MediaPagerContent(
        items = items,
        selectedPaths = state.selectedPaths,
        selectionMode = state.selectionMode,
        moving = state.moving,
        blurMedia = state.blurMedia,
        resetKey = state.selectedSource,
        header = {
            if (activeSources.isNotEmpty()) {
                SourceFilterBar(
                    sources = activeSources,
                    media = state.media,
                    selectedSource = state.selectedSource,
                    loading = state.loading,
                    onSelect = onSelectSource,
                    onRefresh = onRefresh,
                    selectionMode = state.selectionMode,
                    onToggleSelectionMode = onToggleSelectionMode,
                    selectionModeEnabled = items.isNotEmpty(),
                )
            }
        },
        emptyContent = {
            when {
                items.isEmpty() && state.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> EmptyState(
                    icon = Icons.Default.PhotoLibrary,
                    title = if (activeSources.isEmpty()) "还没有来源目录" else "没有找到媒体文件",
                    subtitle = if (activeSources.isEmpty()) {
                        "到设置里添加存放下载媒体的目录"
                    } else {
                        "检查来源目录是否正确，或者点击刷新"
                    },
                    actionLabel = "刷新",
                    onAction = onRefresh,
                )
            }
        },
        onSelectPaths = onSelectPaths,
        onToggleSelect = onToggleSelect,
        onToggleSelectAll = onToggleSelectAll,
        onOpen = onOpen,
        onAssignAlbum = onAssignAlbum,
        onCustomAlbum = onCustomAlbum,
    )
}

@Composable
fun AlbumDetailScreen(
    state: SkMediaUiState,
    items: List<MediaItem>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onCustomAlbum: () -> Unit,
) {
    val albumName = (state.screen as? Screen.AlbumDetail)?.albumName.orEmpty()
    MediaPagerContent(
        items = items,
        selectedPaths = state.selectedPaths,
        selectionMode = state.selectionMode,
        moving = state.moving,
        blurMedia = state.blurMedia,
        resetKey = albumName,
        header = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactIconButton(onClick = onBack, enabled = true) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = albumName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 2.dp, end = 4.dp),
                )
                ModeToggleButton(
                    selectionMode = state.selectionMode,
                    enabled = items.isNotEmpty(),
                    onClick = onToggleSelectionMode,
                )
                CompactIconButton(onClick = onRefresh, enabled = !state.loading) {
                    if (state.loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "刷新",
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        },
        emptyContent = {
            when {
                items.isEmpty() && state.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> EmptyState(
                    icon = Icons.Default.PhotoAlbum,
                    title = "这个相册是空的",
                    subtitle = "相册里的文件被移走后，空文件夹会自动清理",
                    actionLabel = "刷新",
                    onAction = onRefresh,
                )
            }
        },
        onSelectPaths = onSelectPaths,
        onToggleSelect = onToggleSelect,
        onToggleSelectAll = onToggleSelectAll,
        onOpen = onOpen,
        onAssignAlbum = onAssignAlbum,
        onCustomAlbum = onCustomAlbum,
    )
}

@Composable
private fun MediaPagerContent(
    items: List<MediaItem>,
    selectedPaths: Set<String>,
    selectionMode: Boolean,
    moving: Boolean,
    blurMedia: Boolean,
    resetKey: Any?,
    header: (@Composable () -> Unit)? = null,
    emptyContent: @Composable () -> Unit,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onCustomAlbum: () -> Unit,
) {
    val allSelected = items.isNotEmpty() && selectedPaths.containsAll(items.map { it.path })
    var page by rememberSaveable { mutableIntStateOf(0) }
    var targetAlbum by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(resetKey) { page = 0 }
    LaunchedEffect(selectionMode) {
        if (!selectionMode) targetAlbum = null
    }

    Column(Modifier.fillMaxSize()) {
        header?.invoke()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize()) { emptyContent() }
            } else {
                val density = LocalDensity.current
                val pageBarHeight = 56.dp
                val hPad = 6.dp
                val vPad = 2.dp
                val hSpacing = 6.dp
                val vSpacing = 3.dp
                val minCellWidth = 80.dp
                val labelLineHeight = with(density) { THUMB_LINE_HEIGHT_SP.sp.toDp() }
                val labelHeight = labelLineHeight * 3f
                val gridHeight = (maxHeight - pageBarHeight).coerceAtLeast(0.dp)
                val contentWidth = (maxWidth - hPad - hPad).coerceAtLeast(1.dp)
                val contentHeight = (gridHeight - vPad - vPad).coerceAtLeast(0.dp)
                val columns = maxOf(
                    1,
                    ((contentWidth + hSpacing) / (minCellWidth + hSpacing)).toInt(),
                )
                val cellWidth = (
                    contentWidth - hSpacing * (columns - 1).toFloat()
                    ) / columns.toFloat()
                val cellHeight = cellWidth + 2.dp + labelHeight
                val rows = maxOf(
                    1,
                    ((contentHeight + vSpacing) / (cellHeight + vSpacing)).toInt(),
                )
                val pageSize = columns * rows
                val pageCount = maxOf(1, (items.size + pageSize - 1) / pageSize)
                val currentPage = page.coerceIn(0, pageCount - 1)
                val pageStart = currentPage * pageSize
                val pageItems = items.subList(
                    pageStart,
                    minOf(items.size, pageStart + pageSize),
                )
                LaunchedEffect(pageSize, pageCount) {
                    if (page != currentPage) page = currentPage
                }

                Column(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gridHeight),
                    ) {
                        MediaPageGrid(
                            pageItems = pageItems,
                            pageStart = pageStart,
                            columns = columns,
                            rows = rows,
                            cellWidth = cellWidth,
                            cellHeight = cellHeight,
                            hSpacing = hSpacing,
                            vSpacing = vSpacing,
                            hPad = hPad,
                            vPad = vPad,
                            selectedPaths = selectedPaths,
                            selectionMode = selectionMode,
                            targetAlbum = targetAlbum,
                            blurMedia = blurMedia,
                            onSelectPaths = onSelectPaths,
                            onToggleSelect = onToggleSelect,
                            onOpen = onOpen,
                        )
                    }
                    PageBar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pageBarHeight),
                        page = currentPage,
                        pageCount = pageCount,
                        confirmEnabled = !moving &&
                            targetAlbum != null &&
                            selectedPaths.isNotEmpty(),
                        targetAlbum = targetAlbum,
                        onConfirm = { targetAlbum?.let(onAssignAlbum) },
                        onPage = { page = it },
                    )
                }
            }
        }
        AlbumAssignment(
            selectedCount = selectedPaths.size,
            selectionMode = selectionMode,
            allSelected = allSelected,
            enabled = !moving,
            targetAlbum = targetAlbum,
            onToggleSelectAll = onToggleSelectAll,
            onSelectTarget = { album ->
                targetAlbum = if (targetAlbum == album) null else album
            },
            onCustomAlbum = onCustomAlbum,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceFilterBar(
    sources: List<String>,
    media: List<MediaItem>,
    selectedSource: String?,
    loading: Boolean,
    onSelect: (String?) -> Unit,
    onRefresh: () -> Unit,
    selectionMode: Boolean,
    onToggleSelectionMode: () -> Unit,
    selectionModeEnabled: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactIconButton(onClick = onRefresh, enabled = !loading) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "刷新",
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        FlowRow(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            SourceChip(
                label = "全部",
                selected = selectedSource == null,
                onClick = { onSelect(null) },
            )
            sources.forEach { source ->
                val count = media.count { it.sourceRoot == source }
                SourceChip(
                    label = "${shortSourceLabel(source)} $count",
                    selected = selectedSource == source,
                    onClick = { onSelect(source) },
                )
            }
        }
        ModeToggleButton(
            selectionMode = selectionMode,
            enabled = selectionModeEnabled,
            onClick = onToggleSelectionMode,
        )
    }
}

@Composable
private fun ModeToggleButton(
    selectionMode: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selectionMode) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val contentColor = if (selectionMode) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (enabled) container else container.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = if (selectionMode) "退出选择" else "选择",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                lineHeight = 17.sp,
            ),
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
            maxLines = 1,
        )
    }
}

@Composable
private fun SourceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = compactChipTextStyle(),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun shortSourceLabel(path: String): String {
    val normalized = path.trimEnd('/')
    val parts = normalized.split('/')
    val last = parts.lastOrNull().orEmpty()
    return if (last.length <= 2 && parts.size >= 2) {
        "${parts[parts.size - 2]}/$last"
    } else {
        last.ifEmpty { normalized }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumAssignment(
    selectedCount: Int,
    selectionMode: Boolean,
    allSelected: Boolean,
    enabled: Boolean,
    targetAlbum: String?,
    onToggleSelectAll: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onCustomAlbum: () -> Unit,
) {
    HorizontalDivider()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (selectionMode) {
                    "已选 $selectedCount 项 · 选目标后点 ✓ 确认"
                } else {
                    "点图片预览 · 拖动或点「选择」多选"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selectionMode) {
                CompactTextAction(
                    text = if (allSelected) "取消全选" else "全选",
                    onClick = onToggleSelectAll,
                )
                CompactTextAction(text = "自定义", onClick = onCustomAlbum)
            }
        }
        AlbumPresets.groups.forEach { group ->
            Text(
                text = group.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp, bottom = 1.dp),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                group.albums.forEach { album ->
                    AlbumChip(
                        name = album,
                        enabled = enabled && selectionMode,
                        selected = targetAlbum == album,
                        onClick = { onSelectTarget(album) },
                    )
                }
            }
        }
    }
}

private fun compactChipTextStyle() = androidx.compose.ui.text.TextStyle(
    fontSize = 14.sp,
    lineHeight = 17.sp,
)

@Composable
private fun AlbumChip(
    name: String,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = when {
        selected -> MaterialTheme.colorScheme.primary
        enabled -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        enabled -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Text(
            text = name,
            style = compactChipTextStyle(),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactTextAction(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                lineHeight = 17.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

internal fun pageTokens(current: Int, total: Int): List<Int?> {
    if (total <= 0) return emptyList()
    if (total <= 7) return (0 until total).toList()
    val last = total - 1
    return when {
        current <= 3 -> listOf(0, 1, 2, 3, 4, null, last)
        current >= last - 3 -> listOf(0, null, last - 4, last - 3, last - 2, last - 1, last)
        else -> listOf(0, null, current - 1, current, current + 1, null, last)
    }
}

@Composable
private fun PageBar(
    page: Int,
    pageCount: Int,
    confirmEnabled: Boolean,
    targetAlbum: String?,
    onConfirm: () -> Unit,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = remember(page, pageCount) { pageTokens(page, pageCount) }
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactIconButton(onClick = { onPage(page - 1) }, enabled = page > 0) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "上一页",
                modifier = Modifier.size(28.dp),
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tokens.forEach { token ->
                if (token == null) {
                    Text(
                        text = "…",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(16.dp),
                    )
                } else {
                    PageNumberButton(
                        number = token + 1,
                        selected = token == page,
                        onClick = { onPage(token) },
                    )
                }
            }
        }
        CompactIconButton(onClick = { onPage(page + 1) }, enabled = page < pageCount - 1) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "下一页",
                modifier = Modifier.size(28.dp),
            )
        }
        ConfirmButton(
            enabled = confirmEnabled,
            targetAlbum = targetAlbum,
            onClick = onConfirm,
        )
    }
}

@Composable
private fun ConfirmButton(
    enabled: Boolean,
    targetAlbum: String?,
    onClick: () -> Unit,
) {
    val background = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val tint = if (enabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = targetAlbum?.let { "确认移动到 $it" } ?: "确认",
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun CompactIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PageNumberButton(
    number: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 36.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun MediaPageGrid(
    pageItems: List<MediaItem>,
    pageStart: Int,
    columns: Int,
    rows: Int,
    cellWidth: Dp,
    cellHeight: Dp,
    hSpacing: Dp,
    vSpacing: Dp,
    hPad: Dp,
    vPad: Dp,
    selectedPaths: Set<String>,
    selectionMode: Boolean,
    targetAlbum: String?,
    blurMedia: Boolean,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
) {
    val tapHandler: (Int) -> Unit = { localIndex ->
        val item = pageItems.getOrNull(localIndex)
        if (item != null) {
            if (selectionMode) onToggleSelect(item.path) else onOpen(pageStart + localIndex)
        }
    }
    val currentTap = rememberUpdatedState(tapHandler)
    val currentSelect = rememberUpdatedState(onSelectPaths)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = hPad, vertical = vPad)
            .pointerInput(
                columns,
                rows,
                cellWidth,
                cellHeight,
                hSpacing,
                vSpacing,
                pageStart,
                pageItems,
            ) {
                val cellWPx = cellWidth.toPx()
                val cellHPx = cellHeight.toPx()
                val hGapPx = hSpacing.toPx()
                val vGapPx = vSpacing.toPx()

                fun indexAt(position: Offset): Int? {
                    if (position.x < 0f || position.y < 0f) return null
                    val col = (position.x / (cellWPx + hGapPx)).toInt()
                    val row = (position.y / (cellHPx + vGapPx)).toInt()
                    if (col !in 0 until columns || row !in 0 until rows) return null
                    val localX = position.x - col * (cellWPx + hGapPx)
                    val localY = position.y - row * (cellHPx + vGapPx)
                    if (localX > cellWPx || localY > cellHPx) return null
                    val index = row * columns + col
                    return if (index < pageItems.size) index else null
                }

                val touchSlop = viewConfiguration.touchSlop

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startIndex = indexAt(down.position)
                    var dragStarted = false
                    var lastPosition = down.position
                    val touched = HashSet<Int>()

                    fun collect(from: Offset, to: Offset): List<Int> {
                        val distance = (to - from).getDistance()
                        val stepSize = minOf(cellWPx, cellHPx) * 0.35f
                        val steps = maxOf(1, ceil(distance / stepSize).toInt())
                        val result = ArrayList<Int>()
                        for (step in 1..steps) {
                            val fraction = step.toFloat() / steps.toFloat()
                            val sample = Offset(
                                from.x + (to.x - from.x) * fraction,
                                from.y + (to.y - from.y) * fraction,
                            )
                            val index = indexAt(sample) ?: continue
                            if (touched.add(index)) result.add(index)
                        }
                        return result
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!dragStarted && startIndex != null) {
                                currentTap.value(startIndex)
                            }
                            break
                        }
                        val position = change.position
                        if (!dragStarted) {
                            if ((position - down.position).getDistance() > touchSlop) {
                                if (startIndex == null) continue
                                dragStarted = true
                                change.consume()
                                touched.add(startIndex)
                                val newlySelected = ArrayList<String>()
                                newlySelected.add(pageItems[startIndex].path)
                                val crossed = collect(down.position, position)
                                for (index in crossed) {
                                    if (index != startIndex) {
                                        newlySelected.add(pageItems[index].path)
                                    }
                                }
                                currentSelect.value(newlySelected)
                                lastPosition = position
                            }
                        } else {
                            change.consume()
                            val crossed = collect(lastPosition, position)
                            lastPosition = position
                            if (crossed.isNotEmpty()) {
                                currentSelect.value(crossed.map { pageItems[it].path })
                            }
                        }
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(vSpacing),
        ) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(hSpacing),
                ) {
                    for (col in 0 until columns) {
                        val localIndex = row * columns + col
                        if (localIndex < pageItems.size) {
                            val item = pageItems[localIndex]
                            MediaThumbnail(
                                item = item,
                                selected = item.path in selectedPaths,
                                selectionMode = selectionMode,
                                targetAlbum = targetAlbum,
                                blurMedia = blurMedia,
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(cellHeight),
                            )
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(cellHeight),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnail(
    item: MediaItem,
    selected: Boolean,
    selectionMode: Boolean,
    targetAlbum: String?,
    blurMedia: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            BlurredMediaImage(
                path = item.path,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                blur = blurMedia,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                )
            }
            if (selected && targetAlbum != null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.62f)),
                )
                Text(
                    text = targetAlbum,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 4.dp),
                )
            }
            if (item.kind == MediaKind.VIDEO) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(28.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "视频",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .background(
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Black.copy(alpha = 0.35f)
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "已选中",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = THUMB_FONT_SIZE_SP.sp,
                lineHeight = THUMB_LINE_HEIGHT_SP.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
        )
    }
}

@Composable
fun BlurredMediaImage(
    path: String,
    contentDescription: String?,
    contentScale: ContentScale,
    blur: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(File(path))
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
                .then(if (blur) Modifier.blur(36.dp) else Modifier),
        )
        if (blur) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(
                            alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                0.5f
                            } else {
                                1f
                            },
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun ZoomableImage(
    path: String,
    contentDescription: String?,
    blur: Boolean,
    modifier: Modifier = Modifier,
) {
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offset by remember(path) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(path) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    if (newScale <= 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        val maxX = containerSize.width * (newScale - 1f) / 2f
                        val maxY = containerSize.height * (newScale - 1f) / 2f
                        offset = Offset(
                            (offset.x + pan.x).coerceIn(-maxX, maxX),
                            (offset.y + pan.y).coerceIn(-maxY, maxY),
                        )
                        scale = newScale
                    }
                }
            },
    ) {
        BlurredMediaImage(
            path = path,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            blur = blur,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        )
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun MediaViewerDialog(
    request: ViewerRequest,
    blurMedia: Boolean,
    onDismiss: () -> Unit,
) {
    val index = request.startIndex.coerceIn(0, maxOf(0, request.items.lastIndex))
    val item = request.items.getOrNull(index) ?: return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactIconButton(onClick = onDismiss, enabled = true) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = item.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    when (item.kind) {
                        MediaKind.IMAGE -> ZoomableImage(
                            path = item.path,
                            contentDescription = item.name,
                            blur = blurMedia,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MediaKind.VIDEO -> if (blurMedia) {
                            BlurredMediaImage(
                                path = item.path,
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                blur = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            VideoPlayer(path = item.path)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayer(path: String) {
    val context = LocalContext.current
    val videoView = remember(path) {
        VideoView(context).apply {
            keepScreenOn = true
            val controller = MediaController(context)
            controller.setAnchorView(this)
            setMediaController(controller)
            setOnPreparedListener { player ->
                player.isLooping = false
                start()
                controller.show(3000)
            }
            setVideoPath(path)
        }
    }
    DisposableEffect(videoView) {
        onDispose { runCatching { videoView.stopPlayback() } }
    }
    AndroidView(factory = { videoView }, modifier = Modifier.fillMaxSize())
}
