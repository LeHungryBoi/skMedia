package gay.fatty.skmedia.ui

import gay.fatty.skmedia.data.MediaItem

internal fun workspacePathsAfterAssign(
    workspacePaths: Set<String>,
    selectedPaths: Set<String>,
): Set<String> = workspacePaths + selectedPaths

internal fun pruneWorkspacePaths(
    workspacePaths: Set<String>,
    pendingAssignments: Map<String, String>,
): Set<String> = workspacePaths intersect pendingAssignments.keys

private fun exitWorkspaceFilter(state: SkMediaUiState): SkMediaUiState =
    state.copy(
        workspaceFilterActive = false,
        workspacePaths = pruneWorkspacePaths(state.workspacePaths, state.pendingAssignments),
        selectedPaths = emptySet(),
        selectionMode = false,
    )

internal fun applyWorkspaceToggle(state: SkMediaUiState): SkMediaUiState =
    if (state.workspaceFilterActive) {
        exitWorkspaceFilter(state)
    } else {
        state.copy(
            workspaceFilterActive = true,
            workspacePaths = state.workspacePaths + state.pendingAssignments.keys,
            selectedPaths = emptySet(),
            selectionMode = false,
        )
    }

internal fun applyGallerySourceSelection(
    state: SkMediaUiState,
    source: String?,
): SkMediaUiState = state.copy(
    selectedSource = source,
    workspaceFilterActive = false,
    workspacePaths = pruneWorkspacePaths(state.workspacePaths, state.pendingAssignments),
    selectedPaths = emptySet(),
    selectionMode = false,
)

internal fun applyWorkspaceBackExit(state: SkMediaUiState): SkMediaUiState =
    exitWorkspaceFilter(state)

internal fun filterGalleryItems(
    media: List<MediaItem>,
    selectedSource: String?,
    pendingAssignments: Map<String, String>,
    workspacePaths: Set<String>,
    workspaceFilterActive: Boolean,
): List<MediaItem> = if (workspaceFilterActive) {
    media.filter { it.path in workspacePaths }
} else {
    val base = if (selectedSource == null) media else media.filter { it.sourceRoot == selectedSource }
    base.filter { it.path !in pendingAssignments }
}
