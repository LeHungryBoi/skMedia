package gay.fatty.skmedia.ui

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import gay.fatty.skmedia.data.AlbumPresets
import gay.fatty.skmedia.data.AudioFlagsSettings
import gay.fatty.skmedia.data.DEFAULT_THUMBNAIL_CACHE_MB
import gay.fatty.skmedia.data.MediaItem
import gay.fatty.skmedia.data.MediaKind
import gay.fatty.skmedia.data.MediaScanner
import gay.fatty.skmedia.data.normalizeThumbnailCacheMb
import gay.fatty.skmedia.ui.theme.RecessedDivider
import gay.fatty.skmedia.ui.theme.skeuoFrame
import gay.fatty.skmedia.ui.theme.skeuoPanel
import gay.fatty.skmedia.ui.theme.skeuoRaised
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil

data class ViewerRequest(val items: List<MediaItem>, val startIndex: Int)

private const val THUMB_FONT_SIZE_SP = 14f
private const val THUMB_LINE_HEIGHT_SP = 15f

/**
 * True when a touch at ([localX], [localY]) inside a thumbnail cell falls in the bottom-left
 * preview corner of the square image ([thumbSize] wide/tall, [hitSize] corner square).
 */
internal fun isPreviewCornerTap(
    localX: Float,
    localY: Float,
    thumbSize: Float,
    hitSize: Float,
): Boolean {
    if (localX < 0f || localX > hitSize) return false
    return localY >= thumbSize - hitSize && localY <= thumbSize
}

@Composable
fun GalleryScreen(
    state: SkMediaUiState,
    items: List<MediaItem>,
    onSelectSource: (String?) -> Unit,
    onRefresh: () -> Unit,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onExitSelection: () -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onConfirmAssignments: () -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleWorkspace: () -> Unit = {},
    onClearAllPending: () -> Unit = {},
    onClearSelectedPending: () -> Unit = {},
    thumbnailCacheMb: Int = DEFAULT_THUMBNAIL_CACHE_MB,
) {
    val activeSources = state.activeSources()
    MediaPagerContent(
        items = items,
        selectedPaths = state.selectedPaths,
        pendingAssignments = state.pendingAssignments,
        selectionMode = state.selectionMode,
        moving = state.moving,
        blurMedia = state.blurMedia,
        thumbnailCacheMb = thumbnailCacheMb,
        resetKey = Pair(state.selectedSource, state.workspaceFilterActive),
        workspaceFilterActive = state.workspaceFilterActive,
        workspaceCount = state.workspacePaths.size,
        onToggleWorkspace = onToggleWorkspace,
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
                    onExitSelection = onExitSelection,
                    workspaceFilterActive = state.workspaceFilterActive,
                    workspaceCount = state.workspacePaths.size,
                    hasPending = state.pendingAssignments.isNotEmpty(),
                    onToggleWorkspace = onToggleWorkspace,
                )
            }
        },
        emptyContent = {
            when {
                state.workspaceFilterActive -> EmptyState(
                    icon = Icons.Default.FolderSpecial,
                    title = "临时工作区是空的",
                    subtitle = "给图片打上目标相册后，它们会先集中到这里（只存在内存，点「✓」才会真正移动文件）。",
                    actionLabel = "退出临时工作区",
                    onAction = onToggleWorkspace,
                )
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
        onOpen = onOpen,
        onAssignAlbum = onAssignAlbum,
        onConfirmAssignments = onConfirmAssignments,
        onDeleteSelected = onDeleteSelected,
        onClearAllPending = onClearAllPending,
        onClearSelectedPending = onClearSelectedPending,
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
    onExitSelection: () -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onConfirmAssignments: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearAllPending: () -> Unit = {},
    onClearSelectedPending: () -> Unit = {},
) {
    val albumName = (state.screen as? Screen.AlbumDetail)?.albumName.orEmpty()
    MediaPagerContent(
        items = items,
        selectedPaths = state.selectedPaths,
        pendingAssignments = state.pendingAssignments,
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
                if (state.selectionMode) {
                    ExitSelectionButton(onClick = onExitSelection)
                }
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
        onOpen = onOpen,
        onAssignAlbum = onAssignAlbum,
        onConfirmAssignments = onConfirmAssignments,
        onDeleteSelected = onDeleteSelected,
        onClearAllPending = onClearAllPending,
        onClearSelectedPending = onClearSelectedPending,
    )
}

@Composable
private fun MediaPagerContent(
    items: List<MediaItem>,
    selectedPaths: Set<String>,
    pendingAssignments: Map<String, String>,
    selectionMode: Boolean,
    moving: Boolean,
    blurMedia: Boolean,
    resetKey: Any?,
    header: (@Composable () -> Unit)? = null,
    emptyContent: @Composable () -> Unit,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
    onAssignAlbum: (String) -> Unit,
    onConfirmAssignments: () -> Unit,
    onDeleteSelected: () -> Unit,
    workspaceFilterActive: Boolean = false,
    workspaceCount: Int = 0,
    onToggleWorkspace: (() -> Unit)? = null,
    onClearAllPending: () -> Unit = {},
    onClearSelectedPending: () -> Unit = {},
    thumbnailCacheMb: Int = DEFAULT_THUMBNAIL_CACHE_MB,
) {
    val pendingAlbums = remember(pendingAssignments) { pendingAssignments.values.toSet() }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    LaunchedEffect(resetKey) { page = 0 }

    Column(Modifier.fillMaxSize()) {
        header?.invoke()
        BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth()) {
            // HARD CAP: the whole bottom tag panel (divider + paddings + preset chips) may
            // never take more than half of the height available below the header. Excess
            // chips scroll vertically inside the panel, so the grid + PageBar keep at least
            // the other half instead of being squeezed into a sliver.
            val maxTagPanelHeight = maxHeight * 0.5f
            Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    val density = LocalDensity.current
                    val pageBarHeight = 56.dp
                    val hPad = 6.dp
                    val vPad = 2.dp
                    val hSpacing = 8.dp
                    val vSpacing = 3.dp
                    val minCellWidth = 80.dp
                    val labelLineHeight = with(density) { THUMB_LINE_HEIGHT_SP.sp.toDp() }
                    val labelHeight = labelLineHeight * 3f
                    val showStrip =
                        selectionMode || selectedPaths.isNotEmpty() || pendingAssignments.isNotEmpty()
                    val gridMax = (maxHeight - pageBarHeight).coerceAtLeast(0.dp)
                    val contentWidth = (maxWidth - hPad - hPad).coerceAtLeast(1.dp)
                    val contentHeight = (gridMax - vPad - vPad).coerceAtLeast(0.dp)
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
                    LaunchedEffect(pageSize, pageCount, currentPage) {
                        if (page != currentPage) page = currentPage
                    }

                    // Eager forward lookahead: as soon as the page settles (and immediately
                    // on open), decode the NEXT pages into ThumbnailBitmapCache one page at
                    // a time — loading begins on its own, the user never has to flip first.
                    // Debounced so scrubbing restarts the effect without enqueueing stale
                    // work, cancellable (LaunchedEffect cancellation aborts in-flight
                    // loads), sequential per page (queue depth stays ~one page, never
                    // starves the visible page), and bounded by a share of the thumbnail
                    // cache budget so even a 100k-photo library only ever decodes what the
                    // cache can actually hold.
                    val context = LocalContext.current
                    val thumbPx = with(density) { cellWidth.roundToPx() }
                    LaunchedEffect(thumbnailCacheMb) {
                        applyThumbnailCacheBudgetMb(thumbnailCacheMb)
                    }
                    LaunchedEffect(
                        currentPage,
                        pageCount,
                        items,
                        pageSize,
                        thumbPx,
                        thumbnailCacheMb,
                    ) {
                        delay(220)
                        val loader = context.imageLoader
                        val bytesPerThumb = 4L * thumbPx * thumbPx
                        val cacheBudgetBytes =
                            normalizeThumbnailCacheMb(thumbnailCacheMb) * 1024L * 1024L
                        val aheadBudgetBytes = (cacheBudgetBytes * 3L) / 5L
                        val aheadPages = (aheadBudgetBytes / (bytesPerThumb * pageSize))
                            .toInt()
                            .coerceIn(1, LookaheadMaxPages)
                        val pages = buildList {
                            for (p in (currentPage + 1) until minOf(pageCount, currentPage + 1 + aheadPages)) {
                                add(p)
                            }
                            if (currentPage > 0) add(currentPage - 1)
                        }
                        coroutineScope {
                            for (p in pages) {
                                val start = p * pageSize
                                val slice = items.subList(start, minOf(items.size, start + pageSize))
                                slice.map { item ->
                                    async {
                                        val key = thumbCacheKey(item.path, thumbPx)
                                        if (ThumbnailBitmapCache.get(key) != null) return@async
                                        val request = ImageRequest.Builder(context)
                                            .data(File(item.path))
                                            .size(thumbPx, thumbPx)
                                            .crossfade(false)
                                            .allowHardware(false)
                                            .build()
                                        val result = loader.execute(request)
                                        if (result is SuccessResult) {
                                            (result.drawable as? BitmapDrawable)?.bitmap?.let {
                                                ThumbnailBitmapCache.put(key, it)
                                            }
                                        }
                                    }
                                }.awaitAll()
                            }
                        }
                    }

                    // Hug math: the grid box only takes the height the rendered rows actually
                    // need (never more than gridMax), so the PageBar moves up right under the
                    // last grid row instead of leaving a dead strip between them.
                    val gridHug = if (items.isEmpty()) {
                        gridMax
                    } else {
                        (vPad * 2 + cellHeight * rows + vSpacing * (rows - 1)).coerceAtMost(gridMax)
                    }
                    Column(Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(gridHug)
                                .clipToBounds(),
                        ) {
                            if (items.isEmpty()) {
                                Box(Modifier.fillMaxSize()) { emptyContent() }
                            } else {
                                val pageStart = currentPage * pageSize
                                val pageItems = items.subList(
                                    pageStart,
                                    minOf(items.size, pageStart + pageSize),
                                )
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
                                    pendingAssignments = pendingAssignments,
                                    selectionMode = selectionMode,
                                    blurMedia = blurMedia,
                                    onSelectPaths = onSelectPaths,
                                    onToggleSelect = onToggleSelect,
                                    onOpen = onOpen,
                                )
                            }
                            // Overlay: the strip floats in the label-whitespace zone under the
                            // last grid row instead of consuming its own layout height, so the
                            // row/column math above is unaffected.
                            if (showStrip) {
                                SelectionStatusStrip(
                                    selectedCount = selectedPaths.size,
                                    selectionMode = selectionMode,
                                    pendingCount = pendingAssignments.size,
                                    workspaceFilterActive = workspaceFilterActive,
                                    onToggleWorkspace = { onToggleWorkspace?.invoke() },
                                    modifier = Modifier.align(Alignment.BottomStart),
                                )
                            }
                        }
                        PageBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pageBarHeight),
                            page = currentPage,
                            pageCount = pageCount,
                            confirmEnabled = !moving && pendingAssignments.isNotEmpty(),
                            pendingCount = pendingAssignments.size,
                            selectedPendingCount = selectedPaths.count { it in pendingAssignments },
                            deleteEnabled = !moving && selectedPaths.isNotEmpty(),
                            selectedCount = selectedPaths.size,
                            hasPending = pendingAssignments.isNotEmpty(),
                            onDelete = { showDeleteConfirm = true },
                            onClearAllPending = onClearAllPending,
                            onClearSelectedPending = onClearSelectedPending,
                            onConfirm = onConfirmAssignments,
                            onPage = { page = it.coerceIn(0, pageCount - 1) },
                            workspaceFilterActive = workspaceFilterActive,
                            onToggleWorkspace = onToggleWorkspace,
                        )
                    }
                }
                AlbumAssignment(
                    modifier = Modifier.fillMaxWidth(),
                    selectedCount = selectedPaths.size,
                    pendingCount = pendingAssignments.size,
                    pendingAlbums = pendingAlbums,
                    enabled = !moving,
                    maxPanelHeight = maxTagPanelHeight,
                    onAssignAlbum = onAssignAlbum,
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除选中的 ${selectedPaths.size} 个文件？") },
            text = { Text("这些文件会从设备上永久删除，无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSelected()
                    },
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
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
    onExitSelection: () -> Unit,
    workspaceFilterActive: Boolean = false,
    workspaceCount: Int = 0,
    hasPending: Boolean = false,
    onToggleWorkspace: (() -> Unit)? = null,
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
                selected = !workspaceFilterActive && selectedSource == null,
                onClick = { onSelect(null) },
            )
            if (onToggleWorkspace != null) {
                SourceChip(
                    label = "工作区 $workspaceCount",
                    selected = workspaceFilterActive || hasPending,
                    onClick = onToggleWorkspace,
                    modifier = Modifier.testTag("top_workspace_chip"),
                )
            }
            sources.forEach { source ->
                val count = media.count { it.sourceRoot == source }
                SourceChip(
                    label = "${shortSourceLabel(source)} $count",
                    selected = !workspaceFilterActive && selectedSource == source,
                    onClick = { onSelect(source) },
                )
            }
        }
        if (selectionMode) {
            ExitSelectionButton(onClick = onExitSelection)
        }
    }
}

@Composable
private fun ExitSelectionButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .skeuoRaised(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "退出选择",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun SourceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
        modifier = modifier
            .skeuoRaised(container, RoundedCornerShape(5.dp))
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

// Raised capsule in the status strip between the grid and the PageBar: shows the global
// selected count (bold hero number, "primaryContainer" when > 0, muted when 0).
@Composable
private fun SelectionCountPill(count: Int, modifier: Modifier = Modifier) {
    val active = count > 0
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    }
    val shape = RoundedCornerShape(50)
    val unitStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    )
    Row(
        modifier = modifier
            .testTag("selection_count_pill")
            .semantics(mergeDescendants = true) { contentDescription = "已选 $count 项" }
            .height(22.dp)
            .skeuoRaised(container, shape, if (active) 0.85f else 0.5f)
            .skeuoFrame(shape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(13.dp),
        )
        Text(text = "已选", style = unitStyle, color = contentColor, maxLines = 1)
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = contentColor,
            maxLines = 1,
        )
        Text(text = "项", style = unitStyle, color = contentColor, maxLines = 1)
    }
}

// Compact status strip in the leftover gap between the last grid row and the PageBar:
// selected-count pill + `待确认 N 项` chip (which also enters/exits the workspace view).
// Pure status indicators — no instructional text.
@Composable
private fun SelectionStatusStrip(
    selectedCount: Int,
    selectionMode: Boolean,
    pendingCount: Int,
    workspaceFilterActive: Boolean,
    onToggleWorkspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selectionMode || selectedCount > 0) {
            SelectionCountPill(selectedCount)
        }
        if (pendingCount > 0) {
            PendingStatusChip(
                count = pendingCount,
                active = workspaceFilterActive,
                onClick = onToggleWorkspace,
            )
        }
    }
}

@Composable
private fun PendingStatusChip(
    count: Int,
    active: Boolean,
    onClick: () -> Unit,
) {
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .testTag("pending_status_chip")
            .semantics(mergeDescendants = true) { contentDescription = "待确认 $count 项" }
            .height(22.dp)
            .skeuoRaised(container, shape, 0.8f)
            .skeuoFrame(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "待确认 $count 项",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumAssignment(
    modifier: Modifier = Modifier,
    selectedCount: Int,
    pendingCount: Int,
    pendingAlbums: Set<String>,
    enabled: Boolean,
    maxPanelHeight: Dp = Dp.Infinity,
    onAssignAlbum: (String) -> Unit,
) {
    // Hard cap for the whole panel (divider + paddings + chips viewport).
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxPanelHeight),
    ) {
        RecessedDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            // Only the preset chips scroll: the viewport takes the remaining capped height
            // (weight with fill = false so it wraps content when all chips fit) and scrolls
            // vertically once the FlowRow is taller than that remainder.
            val chipScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(chipScrollState),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AlbumPresets.albums.forEach { album ->
                        AlbumChip(
                            name = album,
                            enabled = enabled && selectedCount > 0,
                            selected = album in pendingAlbums,
                            onClick = { onAssignAlbum(album) },
                        )
                    }
                }
            }
        }
    }
}

private fun compactChipTextStyle() = androidx.compose.ui.text.TextStyle(
    fontSize = 15.sp,
    lineHeight = 18.sp,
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
            .skeuoRaised(container, RoundedCornerShape(6.dp), if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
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
private fun CompactTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .skeuoRaised(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                RoundedCornerShape(5.dp),
                0.7f,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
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
    pendingCount: Int,
    selectedPendingCount: Int,
    deleteEnabled: Boolean,
    selectedCount: Int,
    hasPending: Boolean,
    onDelete: () -> Unit,
    onClearAllPending: () -> Unit = {},
    onClearSelectedPending: () -> Unit = {},
    onConfirm: () -> Unit,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    workspaceFilterActive: Boolean = false,
    onToggleWorkspace: (() -> Unit)? = null,
) {
    val tokens = remember(page, pageCount) { pageTokens(page, pageCount) }
    val latestOnPage by rememberUpdatedState(onPage)
    val scrub = remember { PageBarScrubState() }
    val tokenPages = remember(tokens) { tokens.filterNotNull().toSet() }
    val latestTokenPages by rememberUpdatedState(tokenPages)
    val tokensScroll = rememberScrollState()
    Row(
        modifier = modifier
            .skeuoPanel(color = MaterialTheme.colorScheme.surface, intensity = 0.55f)
            .padding(horizontal = 4.dp)
            .onGloballyPositioned { coords -> scrub.inputOriginX = coords.positionInRoot().x }
            .pageBarScrubToToken(
                state = { scrub },
                validPages = { latestTokenPages },
                scrollStrip = { tokensScroll.dispatchRawDelta(it) },
                onPage = { latestOnPage(it) },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactIconButton(onClick = onDelete, enabled = deleteEnabled) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = if (selectedCount > 0) "删除选中的 $selectedCount 项" else "删除",
                modifier = Modifier.size(26.dp),
            )
        }
        if (pendingCount > 0) {
            CompactTextAction(
                text = "取消全部",
                onClick = onClearAllPending,
                modifier = Modifier.testTag("page_bar_clear_all_pending"),
            )
            Spacer(Modifier.width(4.dp))
        }
        if (selectedPendingCount > 0) {
            CompactTextAction(
                text = "取消",
                onClick = onClearSelectedPending,
                modifier = Modifier.testTag("page_bar_clear_selected_pending"),
            )
            Spacer(Modifier.width(4.dp))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(tokensScroll)
                .onGloballyPositioned { coords ->
                    scrub.stripLeft = coords.positionInRoot().x
                    scrub.stripWidth = coords.size.width.toFloat()
                },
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
                        onCenterX = { center -> scrub.centers[token] = center },
                    )
                }
            }
        }
        if (onToggleWorkspace != null) {
            CompactIconButton(
                onClick = onToggleWorkspace,
                enabled = true,
                selected = workspaceFilterActive || hasPending,
                modifier = Modifier
                    .testTag("page_bar_workspace_button")
                    .semantics {
                        stateDescription = if (workspaceFilterActive) "已开启" else "已关闭"
                    },
            ) {
                Icon(
                    imageVector = Icons.Default.FolderSpecial,
                    contentDescription = "临时工作区",
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        CompactIconButton(onClick = { onPage(page - 1) }, enabled = page > 0) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "上一页",
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        CompactIconButton(onClick = { onPage(page + 1) }, enabled = page < pageCount - 1) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "下一页",
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        ConfirmButton(
            enabled = confirmEnabled,
            pendingCount = pendingCount,
            onClick = onConfirm,
        )
    }
}

@Composable
private fun ConfirmButton(
    enabled: Boolean,
    pendingCount: Int,
    onClick: () -> Unit,
) {
    val background = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
    }
    val tint = if (enabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .skeuoRaised(background, CircleShape, if (enabled) 1f else 0.5f)
            .skeuoFrame(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = if (pendingCount > 0) "确认移动 $pendingCount 项" else "确认",
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun CompactIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val container = when {
        selected && enabled -> MaterialTheme.colorScheme.primaryContainer
        enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        else -> {
            // Keep a visible muted disc so disabled paging buttons never melt into the background.
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
        }
    }
    val contentTint = when {
        selected && enabled -> MaterialTheme.colorScheme.onPrimaryContainer
        enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
    }
    Box(
        modifier = modifier
            .size(42.dp)
            .skeuoRaised(container, CircleShape, if (enabled) 0.75f else 0.5f)
            .skeuoFrame(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentTint) {
            content()
        }
    }
}

/** Strip zone (from each strip edge) inside which dragging auto-scrolls the page-number
 *  strip to reveal more tokens. */
private val PageScrubEdgeZone = 24.dp

/** Live geometry for [pageBarScrubToToken], refreshed via onGloballyPositioned callbacks.
 *  Plain fields (not Compose state) on purpose: the gesture reads them on pointer events
 *  without needing recomposition. */
private class PageBarScrubState {
    /** Left edge of the pointer-input area (same space as gesture positions + origin). */
    var inputOriginX: Float = 0f
    /** Left edge and width of the page-number strip, in root coordinates. */
    var stripLeft: Float = 0f
    var stripWidth: Float = 0f
    /** 0-based page -> center X of its page-number button, in root coordinates. */
    val centers = mutableMapOf<Int, Float>()
}

/**
 * Finger-following page scrub for the bottom PageBar: while dragging, the page whose number
 * token sits nearest the finger's X position becomes current immediately — the finger is ON
 * a number, the pager IS that page (position-mapped, no accumulated-distance threshold and
 * no desync). Sliding past either strip edge auto-scrolls the strip so pages beyond the
 * currently visible tokens can be reached. Runs on [PointerEventPass.Initial] and consumes
 * movement once it activates, which outranks the strip's own horizontal scroll and cancels
 * accidental token clicks. Taps are unaffected: nothing is consumed until the pointer
 * travels past the system touch slop, so a plain tap still lands on the pressed
 * page-number/button.
 */
private fun Modifier.pageBarScrubToToken(
    state: () -> PageBarScrubState,
    validPages: () -> Set<Int>,
    scrollStrip: (Float) -> Float,
    onPage: (Int) -> Unit,
): Modifier = pointerInput(Unit) {
    val edgePx = PageScrubEdgeZone.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
        var dragging = false
        var lastTarget = -1
        val slop = viewConfiguration.touchSlop

        fun scrub(fingerRootX: Float) {
            val s = state()
            val valid = validPages()
            if (valid.isEmpty()) return
            var pendingShift = 0f
            if (s.stripWidth > 0f) {
                val rel = fingerRootX - s.stripLeft
                pendingShift = when {
                    rel > s.stripWidth - edgePx -> scrollStrip(rel - (s.stripWidth - edgePx))
                    rel < edgePx -> scrollStrip(rel - edgePx)
                    else -> 0f
                }
            }
            if (s.centers.isEmpty()) return
            var bestPage = -1
            var bestDist = Float.MAX_VALUE
            for ((page, center) in s.centers) {
                if (page !in valid) continue
                val dist = abs(center - pendingShift - fingerRootX)
                if (dist < bestDist) {
                    bestDist = dist
                    bestPage = page
                }
            }
            if (bestPage >= 0 && bestPage != lastTarget) {
                lastTarget = bestPage
                onPage(bestPage)
            }
        }

        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!dragging) {
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (abs(dx) > slop && abs(dx) >= abs(dy)) {
                    dragging = true
                    scrub(change.position.x + state().inputOriginX)
                    change.consume()
                }
            } else {
                scrub(change.position.x + state().inputOriginX)
                change.consume()
            }
            if (!change.pressed) break
        }
    }
}

@Composable
private fun PageNumberButton(
    number: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onCenterX: (Float) -> Unit = {},
) {
    val background = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val shapeModifier = if (selected) {
        Modifier.skeuoRaised(background, CircleShape)
    } else {
        Modifier.clip(CircleShape)
    }
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 36.dp)
            .then(shapeModifier)
            .clickable(onClick = onClick)
            .onGloballyPositioned { coords ->
                onCenterX(coords.positionInRoot().x + coords.size.width / 2f)
            },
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
    pendingAssignments: Map<String, String>,
    selectionMode: Boolean,
    blurMedia: Boolean,
    onSelectPaths: (Collection<String>) -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
) {
    val tapHandler: (Int) -> Unit = { localIndex ->
        val item = pageItems.getOrNull(localIndex)
        if (item != null) onToggleSelect(item.path)
    }
    val openHandler: (Int) -> Unit = { localIndex ->
        if (localIndex in pageItems.indices) onOpen(pageStart + localIndex)
    }
    val currentTap = rememberUpdatedState(tapHandler)
    val currentOpen = rememberUpdatedState(openHandler)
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

                val cornerHitPx = minOf(32.dp.toPx(), cellWPx)
                fun previewCornerAt(position: Offset): Int? {
                    if (position.x < 0f || position.y < 0f) return null
                    val col = (position.x / (cellWPx + hGapPx)).toInt()
                    val row = (position.y / (cellHPx + vGapPx)).toInt()
                    if (col !in 0 until columns || row !in 0 until rows) return null
                    val localX = position.x - col * (cellWPx + hGapPx)
                    val localY = position.y - row * (cellHPx + vGapPx)
                    val index = row * columns + col
                    if (index >= pageItems.size) return null
                    return if (isPreviewCornerTap(localX, localY, cellWPx, cornerHitPx)) index else null
                }

                val touchSlop = viewConfiguration.touchSlop
                val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                fun collect(from: Offset, to: Offset, touched: MutableSet<Int>): List<Int> {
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

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cornerIndex = previewCornerAt(down.position)
                    val startIndex = cornerIndex ?: indexAt(down.position)
                    if (startIndex == null) return@awaitEachGesture
                    val openOnRelease = cornerIndex != null
                    var released = false
                    var moved = false
                    var movePosition: Offset? = null
                    val completedEarly = withTimeoutOrNull(longPressTimeout) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                released = true
                                break
                            }
                            if ((change.position - down.position).getDistance() > touchSlop) {
                                moved = true
                                movePosition = change.position
                                change.consume()
                                break
                            }
                        }
                        true
                    }
                    if (completedEarly == null) {
                        // Hold: open the single-item preview.
                        down.consume()
                        currentOpen.value(startIndex)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                        }
                        return@awaitEachGesture
                    }
                    if (released && !moved) {
                        // Tap: bottom-left corner opens the preview, anywhere else selects.
                        if (openOnRelease) {
                            currentOpen.value(startIndex)
                        } else {
                            currentTap.value(startIndex)
                        }
                        return@awaitEachGesture
                    }
                    if (!moved) return@awaitEachGesture

                    // Drag: select every thumbnail crossed and enter select mode.
                    val touched = HashSet<Int>()
                    touched.add(startIndex)
                    val newlySelected = ArrayList<String>()
                    newlySelected.add(pageItems[startIndex].path)
                    var lastPosition = movePosition ?: down.position
                    val initialCrossed = collect(down.position, lastPosition, touched)
                    for (index in initialCrossed) {
                        if (index != startIndex) newlySelected.add(pageItems[index].path)
                    }
                    currentSelect.value(newlySelected)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val position = change.position
                        val crossed = collect(lastPosition, position, touched)
                        lastPosition = position
                        if (crossed.isNotEmpty()) {
                            currentSelect.value(crossed.map { pageItems[it].path })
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
                                cellWidth = cellWidth,
                                selected = item.path in selectedPaths,
                                selectionMode = selectionMode,
                                pendingAlbum = pendingAssignments[item.path],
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
    cellWidth: Dp,
    selected: Boolean,
    selectionMode: Boolean,
    pendingAlbum: String?,
    blurMedia: Boolean,
    modifier: Modifier = Modifier,
) {
    val thumbPx = with(LocalDensity.current) { cellWidth.roundToPx() }
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)),
    ) {
        val thumbShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(thumbShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .skeuoFrame(thumbShape),
        ) {
            BlurredMediaImage(
                path = item.path,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                blur = blurMedia,
                // Explicit size + no crossfade: decodes are downscaled to the cell (fast,
                // stable cache keys) and cached hits render instantly instead of fading
                // back in from the gray placeholder on every page flip.
                requestSize = IntSize(thumbPx, thumbPx),
                crossfade = false,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                )
            }
            if (pendingAlbum != null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.62f)),
                )
                Text(
                    text = pendingAlbum,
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
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(28.dp)
                    .background(
                        color = Color.Black.copy(
                            alpha = if (item.kind == MediaKind.VIDEO) 0.55f else 0.38f,
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.kind == MediaKind.VIDEO) {
                        Icons.Default.PlayArrow
                    } else {
                        Icons.Default.ZoomIn
                    },
                    contentDescription = if (item.kind == MediaKind.VIDEO) "视频" else "预览",
                    tint = Color.White.copy(alpha = if (item.kind == MediaKind.VIDEO) 1f else 0.85f),
                    modifier = Modifier.size(18.dp),
                )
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

/** Upper bound on how many pages the eager lookahead may decode ahead of the current
 *  page (also capped by 60% of the thumbnail cache budget, see MediaPagerContent). */
private const val LookaheadMaxPages = 24

/** Process-wide LRU of decoded grid thumbnails. Capacity starts at the default budget
 *  and is resized from the Flags setting (see [applyThumbnailCacheBudgetMb]). A thumbnail
 *  decoded once (by a cell or the eager lookahead) is drawn synchronously on the very
 *  first frame when its page is shown — no gray placeholder, no async re-decode, immune
 *  to in-flight loads being cancelled by rapid page flips. */
private val ThumbnailBitmapCache = object : LruCache<String, Bitmap>(
    DEFAULT_THUMBNAIL_CACHE_MB * 1024 * 1024,
) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/** Applies the configured memory budget (MB) to [ThumbnailBitmapCache]. Called at startup
 *  and whenever the Flags setting is applied; resizing downward trims the cache in place. */
internal fun applyThumbnailCacheBudgetMb(mb: Int) {
    val bytes = normalizeThumbnailCacheMb(mb) * 1024 * 1024
    if (ThumbnailBitmapCache.maxSize() != bytes) {
        ThumbnailBitmapCache.resize(bytes)
    }
}

private fun thumbCacheKey(path: String, px: Int): String = "$path@$px"

@Composable
fun BlurredMediaImage(
    path: String,
    contentDescription: String?,
    contentScale: ContentScale,
    blur: Boolean,
    modifier: Modifier = Modifier,
    requestSize: IntSize? = null,
    crossfade: Boolean = true,
) {
    val context = LocalContext.current
    val cacheKey = requestSize?.let { thumbCacheKey(path, it.width) }
    val cached = cacheKey?.let { ThumbnailBitmapCache.get(it) }
    val imageModifier = Modifier
        .fillMaxSize()
        .then(if (blur) Modifier.blur(36.dp) else Modifier)
    Box(modifier = modifier) {
        if (cached != null) {
            // Synchronous cache hit: drawn immediately, no placeholder frame, no request.
            Image(
                bitmap = cached.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = imageModifier,
            )
        } else {
            // Remembered request: a stable ImageRequest instance keeps Coil from
            // restarting the load on every recomposition of the calling composable
            // (selection toggles, pending label changes, page flips).
            val request = remember(path, requestSize, crossfade) {
                val builder = ImageRequest.Builder(context)
                    .data(File(path))
                    .crossfade(crossfade)
                    // Thumbnails land in ThumbnailBitmapCache, which needs a software
                    // bitmap; the full-size viewer keeps hardware bitmaps.
                    .allowHardware(requestSize == null)
                if (requestSize != null) {
                    builder.size(requestSize.width, requestSize.height)
                }
                builder.build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onSuccess = { state ->
                    if (cacheKey != null) {
                        (state.result.drawable as? BitmapDrawable)?.bitmap?.let {
                            ThumbnailBitmapCache.put(cacheKey, it)
                        }
                    }
                },
                modifier = imageModifier,
            )
        }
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
fun MediaViewerOverlay(
    request: ViewerRequest,
    blurMedia: Boolean,
    audioFlags: AudioFlagsSettings = AudioFlagsSettings(),
    onDismiss: () -> Unit,
) {
    val index = request.startIndex.coerceIn(0, maxOf(0, request.items.lastIndex))
    val item = request.items.getOrNull(index) ?: return

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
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
                        VideoPlayer(path = item.path, audioFlags = audioFlags)
                    }
                }
            }
        }
    }
}

