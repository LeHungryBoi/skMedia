package gay.fatty.skmedia.ui

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import gay.fatty.skmedia.data.MediaItem
import gay.fatty.skmedia.data.MediaKind
import gay.fatty.skmedia.data.MediaScanner
import java.io.File

data class ViewerRequest(val items: List<MediaItem>, val startIndex: Int)

@Composable
fun GalleryScreen(
    state: SkMediaUiState,
    items: List<MediaItem>,
    onSelectSource: (String?) -> Unit,
    onRefresh: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        SourceChips(
            sources = state.sources,
            media = state.media,
            selectedSource = state.selectedSource,
            onSelect = onSelectSource,
        )
        Box(Modifier.fillMaxSize()) {
            when {
                items.isEmpty() && state.loading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                items.isEmpty() -> EmptyState(
                    icon = Icons.Default.PhotoLibrary,
                    title = if (state.sources.isEmpty()) "还没有来源目录" else "没有找到媒体文件",
                    subtitle = if (state.sources.isEmpty()) {
                        "到设置里添加存放下载媒体的目录"
                    } else {
                        "检查来源目录是否正确，或者点击刷新"
                    },
                    actionLabel = "刷新",
                    onAction = onRefresh,
                )
                else -> MediaGrid(
                    items = items,
                    selectedPaths = state.selectedPaths,
                    selectionMode = state.selectedPaths.isNotEmpty(),
                    onToggleSelect = onToggleSelect,
                    onOpen = onOpen,
                )
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    state: SkMediaUiState,
    items: List<MediaItem>,
    onRefresh: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when {
            items.isEmpty() && state.loading -> {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            items.isEmpty() -> EmptyState(
                icon = Icons.Default.PhotoAlbum,
                title = "这个相册是空的",
                subtitle = "相册里的文件被移走后，空文件夹会自动清理",
                actionLabel = "刷新",
                onAction = onRefresh,
            )
            else -> MediaGrid(
                items = items,
                selectedPaths = state.selectedPaths,
                selectionMode = state.selectedPaths.isNotEmpty(),
                onToggleSelect = onToggleSelect,
                onOpen = onOpen,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceChips(
    sources: List<String>,
    media: List<MediaItem>,
    selectedSource: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "__all__") {
            val selected = selectedSource == null
            FilterChip(
                selected = selected,
                onClick = { onSelect(null) },
                label = { Text("全部 ${media.size}") },
                leadingIcon = if (selected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
            )
        }
        items(sources, key = { it }) { source ->
            val selected = selectedSource == source
            val count = media.count { it.sourceRoot == source }
            FilterChip(
                selected = selected,
                onClick = { onSelect(source) },
                label = { Text("${MediaScanner.sourceLabel(source)} $count") },
                leadingIcon = if (selected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun MediaGrid(
    items: List<MediaItem>,
    selectedPaths: Set<String>,
    selectionMode: Boolean,
    onToggleSelect: (String) -> Unit,
    onOpen: (Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(items, key = { _, item -> item.path }) { index, item ->
            MediaThumbnail(
                item = item,
                selected = item.path in selectedPaths,
                selectionMode = selectionMode,
                onClick = { if (selectionMode) onToggleSelect(item.path) else onOpen(index) },
                onLongClick = { onToggleSelect(item.path) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaThumbnail(
    item: MediaItem,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(File(item.path))
                    .crossfade(true)
                    .build(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                )
            }
            if (item.kind == MediaKind.VIDEO) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "视频",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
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
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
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
fun MediaViewerDialog(request: ViewerRequest, onDismiss: () -> Unit) {
    if (request.items.isEmpty()) return
    val initialPage = request.startIndex.coerceIn(0, request.items.lastIndex)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { request.items.size })
    val currentItem = request.items.getOrNull(pagerState.currentPage)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = currentItem?.name.orEmpty(),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} / ${request.items.size}",
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    val item = request.items[page]
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        when (item.kind) {
                            MediaKind.IMAGE -> AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(File(item.path))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            MediaKind.VIDEO -> VideoPlayer(path = item.path)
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
