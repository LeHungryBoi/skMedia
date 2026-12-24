package gay.fatty.skmedia.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchAssignmentTest {
    @Test
    fun tappingSameAlbumRemovesStagedFile() {
        val pending = mapOf("/a.jpg" to "胖熊🐻")
        val update = togglePendingAssignments(pending, setOf("/a.jpg"), "胖熊🐻")

        assertEquals(emptyMap<String, String>(), update.pending)
        assertEquals(1, update.removed)
        assertEquals(0, update.added)
    }

    @Test
    fun tappingDifferentAlbumReassignsStagedFile() {
        val pending = mapOf("/a.jpg" to "胖熊🐻")
        val update = togglePendingAssignments(pending, setOf("/a.jpg"), "身材")

        assertEquals(mapOf("/a.jpg" to "身材"), update.pending)
        assertEquals(0, update.removed)
        assertEquals(1, update.added)
    }

    @Test
    fun mixedSelectionTogglesMatchingAlbumOnly() {
        val pending = mapOf("/a.jpg" to "身材", "/b.jpg" to "AI")
        val update = togglePendingAssignments(pending, setOf("/a.jpg", "/c.jpg"), "身材")

        assertEquals(mapOf("/b.jpg" to "AI", "/c.jpg" to "身材"), update.pending)
        assertEquals(1, update.removed)
        assertEquals(1, update.added)
    }

    @Test
    fun unstagingOneKeepsOtherAlbumsIntact() {
        val pending = mapOf("/a.jpg" to "身材", "/b.jpg" to "胖熊🐻")
        val update = togglePendingAssignments(pending, setOf("/a.jpg"), "身材")

        assertEquals(mapOf("/b.jpg" to "胖熊🐻"), update.pending)
        assertEquals(1, update.removed)
        assertEquals(0, update.added)
    }
}
