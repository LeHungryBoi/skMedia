package gay.fatty.skmedia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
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
                        onExitSelection = viewModel::clearSelection,
                        onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                        onAssignAlbum = viewModel::assignSelectionToAlbum,
                        onConfirmAssignments = viewModel::confirmPendingAssignments,
                        onDeleteSelected = viewModel::deleteSelectedMedia,
                        onToggleWorkspace = viewModel::toggleWorkspaceFilter,
                        onClearAllPending = viewModel::clearAllPending,
                        onClearSelectedPending = viewModel::clearPendingForSelection,
                        thumbnailCacheMb = state.galleryFlags.thumbnailCacheMb,
                    )
                    is Screen.AlbumDetail -> AlbumDetailScreen(
                        state = state,
                        items = displayed,
                        onBack = viewModel::goBack,
                        onRefresh = viewModel::refresh,
                        onSelectPaths = viewModel::addSelection,
                        onToggleSelect = viewModel::toggleSelection,
                        onExitSelection = viewModel::clearSelection,
                        onOpen = { index -> viewerRequest = ViewerRequest(displayed, index) },
                        onAssignAlbum = viewModel::assignSelectionToAlbum,
                        onConfirmAssignments = viewModel::confirmPendingAssignments,
                        onDeleteSelected = viewModel::deleteSelectedMedia,
                        onClearAllPending = viewModel::clearAllPending,
                        onClearSelectedPending = viewModel::clearPendingForSelection,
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
                initialGalleryFlags = state.galleryFlags,
                onDismiss = { showFlagsScreen = false },
                onConfirm = { audioFlags, galleryFlags ->
                    viewModel.saveAudioFlags(audioFlags)
                    viewModel.saveGalleryFlags(galleryFlags)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(52.dp),
        ) {
            NavTab(
                selected = tab == Screen.Gallery,
                label = "图库",
                icon = Icons.Default.PhotoLibrary,
                labelStyle = navLabelStyle,
                onClick = { onSelect(Screen.Gallery) },
                modifier = Modifier.weight(1f),
            )
            NavTab(
                selected = tab == Screen.Albums,
                label = "相册",
                icon = Icons.Default.PhotoAlbum,
                labelStyle = navLabelStyle,
                onClick = { onSelect(Screen.Albums) },
                modifier = Modifier.weight(1f),
            )
            NavTab(
                selected = tab == Screen.Settings,
                label = "设置",
                icon = Icons.Default.Settings,
                labelStyle = navLabelStyle,
                onClick = { onSelect(Screen.Settings) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Compact bottom-nav tab. Icon and label are packed with a 1dp gap inside a fixed-height row,
 * so shortening the bar compresses the actual content instead of cropping it (the Material3
 * NavigationBar has an internal 80dp min height and large built-in spacings that cannot shrink).
 */
@Composable
private fun NavTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    labelStyle: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .clipToBounds(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(50)),
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = contentColor,
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(label, style = labelStyle, color = contentColor, maxLines = 1)
    }
}
