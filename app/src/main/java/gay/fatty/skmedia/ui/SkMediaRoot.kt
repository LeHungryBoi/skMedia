package gay.fatty.skmedia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkMediaRoot(viewModel: SkMediaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showMoveDialog by remember { mutableStateOf(false) }
    var viewerRequest by remember { mutableStateOf<ViewerRequest?>(null) }

    val selectionMode = state.selectedPaths.isNotEmpty()
    val displayed = state.displayedItems()

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    BackHandler(enabled = state.screen !is Screen.Gallery || selectionMode) {
        viewModel.goBack()
    }

    Scaffold(
        topBar = {
            when (val screen = state.screen) {
                Screen.Gallery, is Screen.AlbumDetail -> {
                    val detail = screen as? Screen.AlbumDetail
                    if (selectionMode) {
                        val allSelected = displayed.isNotEmpty() &&
                            state.selectedPaths.containsAll(displayed.map { it.path })
                        TopAppBar(
                            title = { Text("已选 ${state.selectedPaths.size} 项") },
                            navigationIcon = {
                                IconButton(onClick = viewModel::clearSelection) {
                                    Icon(Icons.Default.Close, contentDescription = "取消选择")
                                }
                            },
                            actions = {
                                TextButton(onClick = viewModel::toggleSelectAll) {
                                    Text(if (allSelected) "取消全选" else "全选")
                                }
                            },
                        )
                    } else {
                        TopAppBar(
                            title = {
                                if (detail != null) {
                                    Text(
                                        text = detail.albumName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                } else {
                                    Text("图库")
                                }
                            },
                            navigationIcon = {
                                if (detail != null) {
                                    IconButton(onClick = viewModel::goBack) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "返回",
                                        )
                                    }
                                }
                            },
                            actions = { RefreshAction(state.loading, viewModel::refresh) },
                        )
                    }
                }
                Screen.Albums -> TopAppBar(
                    title = { Text("相册") },
                    actions = { RefreshAction(state.loading, viewModel::refresh) },
                )
                Screen.Settings -> TopAppBar(title = { Text("设置") })
            }
        },
        bottomBar = {
            when {
                selectionMode && state.screen !is Screen.Settings -> SelectionBar(
                    count = state.selectedPaths.size,
                    enabled = !state.moving,
                    onClick = { showMoveDialog = true },
                )
                state.screen !is Screen.AlbumDetail -> MainNavigationBar(
                    current = state.screen,
                    onSelect = viewModel::navigate,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state.screen) {
                Screen.Gallery -> GalleryScreen(
                    state = state,
                    items = displayed,
                    onSelectSource = viewModel::setSelectedSource,
                    onRefresh = viewModel::refresh,
                    onToggleSelect = viewModel::toggleSelection,
                    onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                )
                is Screen.AlbumDetail -> AlbumDetailScreen(
                    state = state,
                    items = displayed,
                    onRefresh = viewModel::refresh,
                    onToggleSelect = viewModel::toggleSelection,
                    onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                )
                Screen.Albums -> AlbumsScreen(
                    albums = state.albums,
                    loading = state.loading,
                    onOpen = { album -> viewModel.navigate(Screen.AlbumDetail(album.name)) },
                    onRefresh = viewModel::refresh,
                )
                Screen.Settings -> SettingsScreen(
                    state = state,
                    onAddSource = viewModel::addSource,
                    onRemoveSource = viewModel::removeSource,
                    onSaveAlbumRoot = viewModel::updateAlbumRoot,
                )
            }
            if (state.moving) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                )
            }
        }
    }

    if (showMoveDialog) {
        MoveToAlbumDialog(
            selectedCount = state.selectedPaths.size,
            albumRoot = state.albumRoot,
            albums = state.albums,
            currentAlbum = (state.screen as? Screen.AlbumDetail)?.albumName,
            onDismiss = { showMoveDialog = false },
            onConfirm = { albumName ->
                showMoveDialog = false
                viewModel.moveSelectionToAlbum(albumName)
            },
        )
    }

    viewerRequest?.let { request ->
        MediaViewerDialog(request = request, onDismiss = { viewerRequest = null })
    }
}

@Composable
private fun RefreshAction(loading: Boolean, onRefresh: () -> Unit) {
    IconButton(onClick = onRefresh, enabled = !loading) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.Refresh, contentDescription = "刷新")
        }
    }
}

@Composable
private fun SelectionBar(count: Int, enabled: Boolean, onClick: () -> Unit) {
    Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已选 $count 项",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onClick, enabled = enabled) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("移动到相册")
            }
        }
    }
}

@Composable
private fun MainNavigationBar(current: Screen, onSelect: (Screen) -> Unit) {
    val tab: Screen = when (current) {
        is Screen.AlbumDetail -> Screen.Albums
        else -> current
    }
    NavigationBar {
        NavigationBarItem(
            selected = tab == Screen.Gallery,
            onClick = { onSelect(Screen.Gallery) },
            icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
            label = { Text("图库") },
        )
        NavigationBarItem(
            selected = tab == Screen.Albums,
            onClick = { onSelect(Screen.Albums) },
            icon = { Icon(Icons.Default.PhotoAlbum, contentDescription = null) },
            label = { Text("相册") },
        )
        NavigationBarItem(
            selected = tab == Screen.Settings,
            onClick = { onSelect(Screen.Settings) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("设置") },
        )
    }
}
