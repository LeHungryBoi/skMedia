package gay.fatty.skmedia.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import gay.fatty.skmedia.data.Album
import gay.fatty.skmedia.data.AlbumNameResult
import gay.fatty.skmedia.data.AlbumNames
import gay.fatty.skmedia.data.MediaItem
import gay.fatty.skmedia.data.MediaRepository
import gay.fatty.skmedia.data.MediaScanner
import gay.fatty.skmedia.data.MoveOutcome
import gay.fatty.skmedia.data.SettingsStore
import gay.fatty.skmedia.data.SimulatedMedia
import gay.fatty.skmedia.util.StoragePermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed interface Screen {
    data object Gallery : Screen
    data object Albums : Screen
    data object Settings : Screen
    data class AlbumDetail(val albumName: String) : Screen
}

data class SkMediaUiState(
    val permissionGranted: Boolean = false,
    val loading: Boolean = false,
    val moving: Boolean = false,
    val initialized: Boolean = false,
    val sources: List<String> = emptyList(),
    val albumRoot: String = "",
    val media: List<MediaItem> = emptyList(),
    val albums: List<Album> = emptyList(),
    val albumItems: List<MediaItem> = emptyList(),
    val selectedSource: String? = null,
    val selectedPaths: Set<String> = emptySet(),
    val selectionMode: Boolean = false,
    val screen: Screen = Screen.Gallery,
    val message: String? = null,
    val blurMedia: Boolean = false,
    val simulatedMediaEnabled: Boolean = false,
    val simulatedMediaPath: String = "",
)

fun SkMediaUiState.activeSources(): List<String> =
    if (simulatedMediaEnabled && simulatedMediaPath.isNotEmpty()) {
        listOf(simulatedMediaPath)
    } else {
        sources
    }

fun SkMediaUiState.displayedItems(): List<MediaItem> {
    return when (screen) {
        is Screen.AlbumDetail -> albumItems
        else -> {
            val source = selectedSource
            if (source == null) media else media.filter { it.sourceRoot == source }
        }
    }
}

class SkMediaViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = MediaRepository(application)
    private val settingsStore = SettingsStore(application)
    private val refreshMutex = Mutex()
    private var initializationJob: Job? = null
    private val simulatedMediaDir: File = SimulatedMedia.directory(application)

    private val _uiState = MutableStateFlow(
        SkMediaUiState(simulatedMediaPath = simulatedMediaDir.absolutePath),
    )
    val uiState: StateFlow<SkMediaUiState> = _uiState.asStateFlow()

    init {
        onResume()
    }

    fun onResume() {
        val granted = StoragePermission.isGranted(getApplication())
        val previous = _uiState.value
        _uiState.update { it.copy(permissionGranted = granted) }
        if (!granted) return
        if (!previous.initialized) {
            if (initializationJob?.isActive == true) return
            initializationJob = viewModelScope.launch {
                val settings = settingsStore.load()
                if (settings.simulatedMediaEnabled) {
                    withContext(Dispatchers.IO) { SimulatedMedia.ensure(appContext) }
                }
                _uiState.update {
                    it.copy(
                        sources = settings.sources,
                        albumRoot = settings.albumRoot,
                        blurMedia = settings.blurMedia,
                        simulatedMediaEnabled = settings.simulatedMediaEnabled,
                        simulatedMediaPath = simulatedMediaDir.absolutePath,
                    )
                }
                refreshNow()
            }
        } else {
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() = refreshMutex.withLock {
        val snapshot = _uiState.value
        if (snapshot.moving) return@withLock
        _uiState.update { it.copy(loading = true) }

        val media = repository.scanSources(snapshot.activeSources())
        val albums = repository.scanAlbums(snapshot.albumRoot)
        val detailAlbum = (snapshot.screen as? Screen.AlbumDetail)?.albumName
        val albumItems =
            if (detailAlbum != null) repository.scanAlbum(snapshot.albumRoot, detailAlbum) else emptyList()

        _uiState.update { state ->
            val currentDetail = (state.screen as? Screen.AlbumDetail)?.albumName
            val items = if (currentDetail == detailAlbum) albumItems else state.albumItems
            val displayed = if (state.screen is Screen.AlbumDetail) items else media
            val available = displayed.map { it.path }.toSet()
            val activeSources = state.activeSources()
            state.copy(
                media = media,
                albums = albums,
                albumItems = items,
                loading = false,
                initialized = true,
                selectedPaths = state.selectedPaths intersect available,
                selectedSource = state.selectedSource?.takeIf { it in activeSources },
            )
        }
    }

    fun navigate(screen: Screen) {
        _uiState.update { state ->
            val keepAlbumItems =
                screen is Screen.AlbumDetail &&
                    (state.screen as? Screen.AlbumDetail)?.albumName == screen.albumName
            state.copy(
                screen = screen,
                selectedPaths = emptySet(),
                selectionMode = false,
                albumItems = if (screen is Screen.AlbumDetail) {
                    if (keepAlbumItems) state.albumItems else emptyList()
                } else {
                    emptyList()
                },
            )
        }
        if (screen is Screen.AlbumDetail || screen is Screen.Albums) refresh()
    }

    fun goBack() {
        val state = _uiState.value
        if (state.selectionMode) {
            clearSelection()
            return
        }
        when (state.screen) {
            is Screen.AlbumDetail -> navigate(Screen.Albums)
            Screen.Gallery -> Unit
            Screen.Albums, Screen.Settings -> navigate(Screen.Gallery)
        }
    }

    fun toggleSelection(path: String) {
        _uiState.update { state ->
            val selected = state.selectedPaths
            state.copy(
                selectionMode = true,
                selectedPaths = if (path in selected) selected - path else selected + path,
            )
        }
    }

    fun addSelection(paths: Collection<String>) {
        if (paths.isEmpty()) return
        _uiState.update { state ->
            val available = state.displayedItems().map { it.path }.toSet()
            val additions = paths.filter { it in available }
            if (additions.isEmpty()) {
                state
            } else {
                state.copy(
                    selectionMode = true,
                    selectedPaths = state.selectedPaths + additions,
                )
            }
        }
    }

    fun toggleSelectionMode() {
        _uiState.update { state ->
            if (state.selectionMode) {
                state.copy(selectionMode = false, selectedPaths = emptySet())
            } else {
                state.copy(selectionMode = true, selectedPaths = emptySet())
            }
        }
    }

    fun setBlurMedia(enabled: Boolean) {
        if (_uiState.value.blurMedia == enabled) return
        _uiState.update { it.copy(blurMedia = enabled) }
        viewModelScope.launch { settingsStore.saveBlurMedia(enabled) }
    }

    fun setSimulatedMediaEnabled(enabled: Boolean) {
        if (_uiState.value.simulatedMediaEnabled == enabled) return
        viewModelScope.launch {
            if (enabled) {
                val count = withContext(Dispatchers.IO) { SimulatedMedia.ensure(appContext) }
                settingsStore.saveSimulatedMediaEnabled(true)
                _uiState.update { state ->
                    state.copy(
                        simulatedMediaEnabled = true,
                        simulatedMediaPath = simulatedMediaDir.absolutePath,
                        selectedSource = null,
                        selectedPaths = emptySet(),
                        selectionMode = false,
                    )
                }
                refreshNow()
                postMessage("已启用模拟文件模式（$count 个）")
            } else {
                settingsStore.saveSimulatedMediaEnabled(false)
                _uiState.update { state ->
                    state.copy(
                        simulatedMediaEnabled = false,
                        selectedSource = null,
                        selectedPaths = emptySet(),
                        selectionMode = false,
                    )
                }
                refreshNow()
                postMessage("已关闭模拟文件模式")
            }
        }
    }

    fun resetSimulatedMedia() {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { SimulatedMedia.reset(appContext) }
            settingsStore.saveSimulatedMediaEnabled(true)
            _uiState.update { state ->
                state.copy(
                    simulatedMediaEnabled = true,
                    simulatedMediaPath = simulatedMediaDir.absolutePath,
                    selectedSource = null,
                    selectedPaths = emptySet(),
                    selectionMode = false,
                )
            }
            refreshNow()
            postMessage("已重置 $count 个模拟文件")
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet(), selectionMode = false) }
    }

    fun setSelectedSource(source: String?) {
        _uiState.update {
            it.copy(selectedSource = source, selectedPaths = emptySet(), selectionMode = false)
        }
    }

    fun toggleSelectAll() {
        _uiState.update { state ->
            val paths = state.displayedItems().map { it.path }.toSet()
            val allSelected = paths.isNotEmpty() && state.selectedPaths.containsAll(paths)
            state.copy(
                selectionMode = true,
                selectedPaths = if (allSelected) emptySet() else paths,
            )
        }
    }

    fun moveSelectionToAlbum(rawAlbumName: String) {
        val current = _uiState.value
        if (current.moving || current.selectedPaths.isEmpty()) return
        val validated = AlbumNames.validate(rawAlbumName)
        if (validated is AlbumNameResult.Invalid) {
            postMessage(validated.reason)
            return
        }
        val valid = validated as AlbumNameResult.Valid
        val files = current.selectedPaths.map(::File)

        viewModelScope.launch {
            _uiState.update { it.copy(moving = true) }
            val outcome = repository.moveToAlbum(files, current.albumRoot, valid.name)
            val keepSelection = outcome.moved == 0 && outcome.failures.isNotEmpty()
            _uiState.update { state ->
                state.copy(
                    moving = false,
                    selectedPaths = if (keepSelection) state.selectedPaths else emptySet(),
                    selectionMode = if (keepSelection) state.selectionMode else false,
                    message = outcomeMessage(outcome, valid.name),
                )
            }
            refreshNow()
        }
    }

    fun addSource(rawPath: String) {
        val trimmed = rawPath.trim()
        viewModelScope.launch {
            val error = sourcePathError(trimmed, _uiState.value.sources)
            if (error != null) {
                postMessage(error)
                return@launch
            }
            val canonical = runCatching { File(trimmed).canonicalPath }.getOrNull() ?: trimmed
            val newSources = _uiState.value.sources + canonical
            settingsStore.saveSources(newSources)
            _uiState.update { it.copy(sources = newSources) }
            refreshNow()
            postMessage("已添加来源：${MediaScanner.sourceLabel(canonical)}")
        }
    }

    fun removeSource(path: String) {
        viewModelScope.launch {
            val current = _uiState.value
            if (path !in current.sources) return@launch
            val newSources = current.sources - path
            settingsStore.saveSources(newSources)
            _uiState.update { state ->
                state.copy(
                    sources = newSources,
                    selectedSource = state.selectedSource?.takeIf { it in newSources },
                    selectedPaths = emptySet(),
                    selectionMode = false,
                )
            }
            refreshNow()
            postMessage("已移除来源：${MediaScanner.sourceLabel(path)}（文件未删除）")
        }
    }

    fun updateAlbumRoot(rawPath: String) {
        val trimmed = rawPath.trim()
        viewModelScope.launch {
            if (trimmed.isEmpty() || !trimmed.startsWith("/")) {
                postMessage("相册根目录必须是以 / 开头的绝对路径")
                return@launch
            }
            val canonical = runCatching { File(trimmed).canonicalPath }.getOrNull()
            if (canonical == null) {
                postMessage("无效路径：$trimmed")
                return@launch
            }
            if (canonical == _uiState.value.albumRoot) {
                postMessage("相册根目录未变化")
                return@launch
            }
            settingsStore.saveAlbumRoot(canonical)
            _uiState.update { state ->
                state.copy(
                    albumRoot = canonical,
                    albumItems = emptyList(),
                    selectedPaths = emptySet(),
                    selectionMode = false,
                    screen = if (state.screen is Screen.AlbumDetail) Screen.Albums else state.screen,
                )
            }
            refreshNow()
            postMessage("相册根目录已更新为 ${MediaScanner.sourceLabel(canonical)}")
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun postMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    private fun sourcePathError(trimmed: String, existing: List<String>): String? {
        if (trimmed.isEmpty()) return "路径不能为空"
        if (!trimmed.startsWith("/")) return "请输入以 / 开头的绝对路径"
        val file = File(trimmed)
        if (!file.isDirectory) return "目录不存在：$trimmed"
        val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return "无效路径"
        val duplicate = existing.any { source ->
            runCatching { File(source).canonicalPath }.getOrNull() == canonical
        }
        return if (duplicate) "该目录已在来源列表中" else null
    }

    private fun outcomeMessage(outcome: MoveOutcome, albumName: String): String = buildString {
        if (outcome.moved > 0) {
            append("已移动 ${outcome.moved} 个文件")
            if (outcome.sidecarsMoved > 0) append("（附带 ${outcome.sidecarsMoved} 个附属文件）")
            append("到相册 $albumName")
        }
        if (outcome.skipped > 0) {
            if (isNotEmpty()) append("；")
            append("${outcome.skipped} 个文件已在该相册中")
        }
        if (outcome.failures.isNotEmpty()) {
            if (isNotEmpty()) append("；")
            append("失败 ${outcome.failures.size} 个：")
            append(outcome.failures.take(2).joinToString("，"))
            if (outcome.failures.size > 2) append(" 等")
        }
        if (isEmpty()) append("没有可移动的文件")
    }
}
