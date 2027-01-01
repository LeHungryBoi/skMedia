package gay.fatty.skmedia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gay.fatty.skmedia.ui.theme.RecessedDivider
import gay.fatty.skmedia.ui.theme.skeuoAppSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkMediaRoot(viewModel: SkMediaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var viewerRequest by remember { mutableStateOf<ViewerRequest?>(null) }
    var showCustomAlbumDialog by remember { mutableStateOf(false) }
    var showFlagsScreen by remember { mutableStateOf(false) }

    val selectionMode = state.selectionMode
    val displayed = state.displayedItems()

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    BackHandler(
        enabled = !showFlagsScreen && viewerRequest == null &&
            (state.screen !is Screen.Gallery || selectionMode || state.workspaceFilterActive),
    ) {
        viewModel.goBack()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize().skeuoAppSurface(),
            containerColor = Color.Transparent,
            topBar = {
                val transparentBar = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                when (state.screen) {
                    Screen.Albums -> TopAppBar(
                        title = { Text("相册") },
                        actions = { RefreshAction(state.loading, viewModel::refresh) },
                        colors = transparentBar,
                    )
                    Screen.Settings -> TopAppBar(
                        title = { Text("设置") },
                        colors = transparentBar,
                    )
                    Screen.Gallery, is Screen.AlbumDetail -> Unit
                }
            },
            bottomBar = {
                if (state.screen !is Screen.AlbumDetail) {
                    MainNavigationBar(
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
                        onSelectPaths = viewModel::addSelection,
                        onToggleSelect = viewModel::toggleSelection,
                        onToggleSelectAll = viewModel::toggleSelectAll,
                        onExitSelection = viewModel::clearSelection,
                        onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                        onAssignAlbum = viewModel::assignSelectionToAlbum,
                        onCustomAlbum = { showCustomAlbumDialog = true },
                        onConfirmAssignments = viewModel::confirmPendingAssignments,
                        onDeleteSelected = viewModel::deleteSelectedMedia,
                        onToggleWorkspace = viewModel::toggleWorkspaceFilter,
                    )
                    is Screen.AlbumDetail -> AlbumDetailScreen(
                        state = state,
                        items = displayed,
                        onBack = viewModel::goBack,
                        onRefresh = viewModel::refresh,
                        onSelectPaths = viewModel::addSelection,
                        onToggleSelect = viewModel::toggleSelection,
                        onToggleSelectAll = viewModel::toggleSelectAll,
                        onExitSelection = viewModel::clearSelection,
                        onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                        onAssignAlbum = viewModel::assignSelectionToAlbum,
                        onCustomAlbum = { showCustomAlbumDialog = true },
                        onConfirmAssignments = viewModel::confirmPendingAssignments,
                        onDeleteSelected = viewModel::deleteSelectedMedia,
                    )
                    Screen.Albums -> AlbumsScreen(
                        albums = state.albums,
                        loading = state.loading,
                        blurMedia = state.blurMedia,
                        onOpen = { album -> viewModel.navigate(Screen.AlbumDetail(album.name)) },
                        onRefresh = viewModel::refresh,
                    )
                    Screen.Settings -> SettingsScreen(
                        state = state,
                        onAddSource = viewModel::addSource,
                        onRemoveSource = viewModel::removeSource,
                        onSaveAlbumRoot = viewModel::updateAlbumRoot,
                        onToggleBlur = viewModel::setBlurMedia,
                        onToggleSimulatedMedia = viewModel::setSimulatedMediaEnabled,
                        onResetSimulatedMedia = viewModel::resetSimulatedMedia,
                        onOpenFlags = { showFlagsScreen = true },
                    )
                }
                if (state.moving) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    )
                }
            }
        }

        if (showCustomAlbumDialog) {
            MoveToAlbumDialog(
                selectedCount = state.selectedPaths.size,
                albumRoot = state.albumRoot,
                albums = state.albums,
                currentAlbum = (state.screen as? Screen.AlbumDetail)?.albumName,
                onDismiss = { showCustomAlbumDialog = false },
                onConfirm = { albumName ->
                    showCustomAlbumDialog = false
                    viewModel.assignSelectionToAlbum(albumName)
                },
            )
        }

        viewerRequest?.let { request ->
            MediaViewerOverlay(
                request = request,
                blurMedia = state.blurMedia,
                audioFlags = state.audioFlags,
                onDismiss = { viewerRequest = null },
            )
        }

        if (showFlagsScreen) {
            FlagsScreen(
                initialFlags = state.audioFlags,
                onDismiss = { showFlagsScreen = false },
                onConfirm = { audioFlags ->
                    viewModel.saveAudioFlags(audioFlags)
                    showFlagsScreen = false
                },
            )
        }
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
private fun MainNavigationBar(current: Screen, onSelect: (Screen) -> Unit) {
    val tab: Screen = when (current) {
        is Screen.AlbumDetail -> Screen.Albums
        else -> current
    }
    val navLabelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 13.sp,
        lineHeight = 16.sp,
    )
    Column {
        RecessedDivider()
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
        ) {
            NavigationBarItem(
                selected = tab == Screen.Gallery,
                onClick = { onSelect(Screen.Gallery) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = { Text("图库", style = navLabelStyle) },
            )
            NavigationBarItem(
                selected = tab == Screen.Albums,
                onClick = { onSelect(Screen.Albums) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.PhotoAlbum,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = { Text("相册", style = navLabelStyle) },
            )
            NavigationBarItem(
                selected = tab == Screen.Settings,
                onClick = { onSelect(Screen.Settings) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                },
                label = { Text("设置", style = navLabelStyle) },
            )
        }
    }
}
