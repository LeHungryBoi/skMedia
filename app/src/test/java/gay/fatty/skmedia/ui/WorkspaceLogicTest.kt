package gay.fatty.skmedia.ui

import gay.fatty.skmedia.data.MediaItem
import gay.fatty.skmedia.data.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceLogicTest {
    private val rootA = "/storage/emulated/0/Download/A"
    private val rootB = "/storage/emulated/0/Pictures/B"

    private fun item(name: String, sourceRoot: String = rootA) = MediaItem(
        path = "$sourceRoot/$name",
        name = name,
        kind = MediaKind.IMAGE,
        sizeBytes = 100L,
        lastModified = 1L,
        sourceRoot = sourceRoot,
    )

    private val media = listOf(
        item("a1.jpg"),
        item("a2.jpg"),
        item("b1.jpg", rootB),
        item("a3.jpg"),
        item("b2.jpg", rootB),
    )

    private val pA1 = "$rootA/a1.jpg"
    private val pA2 = "$rootA/a2.jpg"
    private val pB1 = "$rootB/b1.jpg"
    private val pA3 = "$rootA/a3.jpg"
    private val pB2 = "$rootB/b2.jpg"

    private fun galleryState(
        pending: Map<String, String> = emptyMap(),
        selectedPaths: Set<String> = emptySet(),
        selectionMode: Boolean = false,
        workspaceFilterActive: Boolean = false,
        workspacePaths: Set<String> = emptySet(),
        selectedSource: String? = null,
        screen: Screen = Screen.Gallery,
    ) = SkMediaUiState(
        permissionGranted = true,
        sources = listOf(rootA, rootB),
        media = media,
        albumItems = listOf(item("album.jpg", "/storage/emulated/0/skMedia/猫")),
        selectedSource = selectedSource,
        selectedPaths = selectedPaths,
        pendingAssignments = pending,
        selectionMode = selectionMode,
        workspaceFilterActive = workspaceFilterActive,
        workspacePaths = workspacePaths,
        screen = screen,
    )

    private fun paths(state: SkMediaUiState): List<String> = state.displayedItems().map { it.path }

    @Test
    fun normalGalleryExcludesPendingAssignmentsAndRespectsSource() {
        val state = galleryState(pending = mapOf(pA2 to "猫"))

        assertEquals(listOf(pA1, pB1, pA3, pB2), paths(state))

        val filtered = state.copy(selectedSource = rootB)
        assertEquals(listOf(pB1, pB2), paths(filtered))

        val filteredPending = filtered.copy(pendingAssignments = mapOf(pB1 to "猫"))
        assertEquals(listOf(pB2), paths(filteredPending))
    }

    @Test
    fun albumDetailIgnoresWorkspaceFilter() {
        val detail = galleryState(
            pending = mapOf(pA2 to "猫"),
            workspaceFilterActive = true,
            workspacePaths = setOf(pB1),
            screen = Screen.AlbumDetail("猫"),
        )
        assertEquals(detail.albumItems.map { it.path }, paths(detail))
    }

    @Test
    fun toggleEnteringWorkspaceSetsFlagAndMergesPendingAndClearsSelection() {
        val existing = setOf(pB2)
        val state = galleryState(
            pending = mapOf(pA1 to "猫", pB1 to "身材"),
            selectedPaths = setOf(pA3),
            selectionMode = true,
            workspacePaths = existing,
        )

        val entered = applyWorkspaceToggle(state)

        assertTrue(entered.workspaceFilterActive)
        assertEquals(setOf(pB2, pA1, pB1), entered.workspacePaths)
        assertTrue(entered.selectedPaths.isEmpty())
        assertFalse(entered.selectionMode)
        // workspaceFilterActive not set by assign itself
        assertFalse(state.copy().workspaceFilterActive)
    }

    @Test
    fun workspacePathsAfterAssignUnionsSelectedPaths() {
        assertEquals(setOf("a", "b", "c"), workspacePathsAfterAssign(setOf("a"), setOf("b", "c")))
    }

    @Test
    fun untaggedItemStaysInWorkspaceViewWhileTaggedItemsAlsoAppear() {
        val pending = mapOf(pA1 to "猫", pB1 to "身材")
        var state = galleryState(pending = pending)
        // Assign keeps workspacePaths unioned
        val afterAssignPaths = workspacePathsAfterAssign(emptySet(), setOf(pA1, pB1))
        state = applyWorkspaceToggle(state.copy(workspacePaths = afterAssignPaths))
        assertEquals(listOf(pA1, pB1), paths(state))

        // Untag pA1 via togglePendingAssignments while inside workspace view
        val update = togglePendingAssignments(state.pendingAssignments, setOf(pA1), "猫")
        val unstaged = state.copy(
            pendingAssignments = update.pending,
            workspacePaths = workspacePathsAfterAssign(state.workspacePaths, setOf(pA1)),
        )
        assertTrue(unstaged.workspaceFilterActive)
        assertEquals(listOf(pA1, pB1), paths(unstaged))
        assertFalse(pA1 in unstaged.pendingAssignments)
    }

    @Test
    fun changingTagInsideWorkspaceKeepsItemVisibleAndUpdatesAlbum() {
        var state = galleryState(pending = mapOf(pA1 to "猫", pB1 to "猫"))
        state = applyWorkspaceToggle(state)
        assertEquals(listOf(pA1, pB1), paths(state))

        val update = togglePendingAssignments(state.pendingAssignments, setOf(pA1), "身材")
        val changed = state.copy(pendingAssignments = update.pending)

        assertEquals(mapOf(pA1 to "身材", pB1 to "猫"), changed.pendingAssignments)
        assertEquals(listOf(pA1, pB1), paths(changed))
    }

    @Test
    fun exitingPrunesUntaggedAndRestoresThemInOriginalOrderAndReenterShowsOnlyTagged() {
        // Tag pA2 and pB1 from normal gallery, then untag pB1 inside workspace
        var state = galleryState(pending = mapOf(pA2 to "猫", pB1 to "身材"))
        state = applyWorkspaceToggle(state)
        // Pretend user selected untagged a3 inside workspace? Only workspace items selectable;
        // untag pB1 and also keep a previously retained untagged a3 in workspacePaths
        val untagged = togglePendingAssignments(state.pendingAssignments, setOf(pB1), "身材")
        state = state.copy(
            pendingAssignments = untagged.pending,
            workspacePaths = state.workspacePaths + pA3,
            selectedPaths = setOf(pA2),
            selectionMode = true,
        )
        assertEquals(listOf(pA2, pB1, pA3), paths(state))

        val exited = applyWorkspaceToggle(state)
        assertFalse(exited.workspaceFilterActive)
        assertEquals(setOf(pA2), exited.workspacePaths)
        assertTrue(exited.selectedPaths.isEmpty())
        assertFalse(exited.selectionMode)
        // Normal gallery shows untagged b1, a3 back in original positions; pA2 stays hidden
        assertEquals(listOf(pA1, pB1, pA3, pB2), paths(exited))

        val reentered = applyWorkspaceToggle(exited)
        assertTrue(reentered.workspaceFilterActive)
        assertEquals(setOf(pA2), reentered.workspacePaths)
        assertEquals(listOf(pA2), paths(reentered))
    }

    @Test
    fun workspaceIgnoresSelectedSourceAndSourceSelectionExitsAndPrunes() {
        val state = applyWorkspaceToggle(
            galleryState(
                pending = mapOf(pB1 to "猫"),
                selectedSource = rootA,
                workspacePaths = setOf(pA3),
            ),
        )
        // Even with selectedSource = rootA, workspace shows pB1 (from rootB) and retained pA3
        assertEquals(listOf(pB1, pA3), paths(state))

        val switched = applyGallerySourceSelection(state, rootB)
        assertFalse(switched.workspaceFilterActive)
        assertEquals(rootB, switched.selectedSource)
        assertEquals(setOf(pB1), switched.workspacePaths)
        assertEquals(listOf(pB2), paths(switched))

        val all = applyGallerySourceSelection(state, null)
        assertFalse(all.workspaceFilterActive)
        assertEquals(null, all.selectedSource)
        assertEquals(listOf(pA1, pA2, pA3, pB2), paths(all))
    }

    @Test
    fun backExitAndPruneHelpersMatchToggleExit() {
        val state = galleryState(
            pending = mapOf(pA1 to "猫"),
            workspaceFilterActive = true,
            workspacePaths = setOf(pA1, pA2),
        )
        val back = applyWorkspaceBackExit(state)
        assertEquals(applyWorkspaceToggle(state), back)
        assertFalse(back.workspaceFilterActive)
        assertEquals(setOf(pA1), back.workspacePaths)
        assertEquals(setOf(pA1), pruneWorkspacePaths(state.workspacePaths, state.pendingAssignments))
    }

    @Test
    fun emptyWorkspaceHasEmptyDisplayedItems() {
        val state = galleryState(workspaceFilterActive = true, workspacePaths = emptySet())
        assertTrue(state.workspaceFilterActive)
        assertTrue(state.displayedItems().isEmpty())
    }
}
