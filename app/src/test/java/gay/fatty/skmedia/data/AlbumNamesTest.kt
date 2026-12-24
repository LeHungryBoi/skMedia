package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AlbumNamesTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `maps each character to one nested directory`() {
        val result = AlbumNames.validate("ABCD") as AlbumNameResult.Valid
        assertEquals("ABCD", result.name)
        assertEquals(listOf("A", "B", "C", "D"), result.segments)

        val root = tempFolder.newFolder("root")
        val expected = File(File(File(File(root, "A"), "B"), "C"), "D")
        assertEquals(expected, AlbumNames.dirFor(root, result.segments))
    }

    @Test
    fun `trims surrounding whitespace and keeps inner spaces`() {
        val result = AlbumNames.validate("  A B  ") as AlbumNameResult.Valid
        assertEquals("A B", result.name)
        assertEquals(listOf("A", " ", "B"), result.segments)
    }

    @Test
    fun `accepts unicode code points including emoji as single segments`() {
        val result = AlbumNames.validate("猫A😀") as AlbumNameResult.Valid
        assertEquals("猫A😀", result.name)
        assertEquals(listOf("猫", "A", "😀"), result.segments)
        assertEquals(3, result.segments.size)
    }

    @Test
    fun `rejects empty and blank names`() {
        assertTrue(AlbumNames.validate("") is AlbumNameResult.Invalid)
        assertTrue(AlbumNames.validate("   ") is AlbumNameResult.Invalid)
    }

    @Test
    fun `rejects path separators and forbidden characters`() {
        for (name in listOf("A/B", "A\\B", "A:B", "A*B", "A?B", "A\"B", "A<B", "A>B", "A|B")) {
            assertTrue(name, AlbumNames.validate(name) is AlbumNameResult.Invalid)
        }
    }

    @Test
    fun `rejects dots and traversal attempts`() {
        for (name in listOf(".", "..", "A.B", "../x")) {
            assertTrue(name, AlbumNames.validate(name) is AlbumNameResult.Invalid)
        }
    }

    @Test
    fun `rejects control characters`() {
        assertTrue(AlbumNames.validate("A\nB") is AlbumNameResult.Invalid)
        assertTrue(AlbumNames.validate("A\tB") is AlbumNameResult.Invalid)
    }

    @Test
    fun `rejects names longer than the limit`() {
        assertTrue(AlbumNames.validate("A".repeat(AlbumNames.MAX_LENGTH)) is AlbumNameResult.Valid)
        assertTrue(AlbumNames.validate("A".repeat(AlbumNames.MAX_LENGTH + 1)) is AlbumNameResult.Invalid)
    }

    @Test
    fun `dirFor returns null for invalid names`() {
        val root = tempFolder.newFolder("root")
        assertEquals(null, AlbumNames.dirFor(root, "A/B"))
        assertTrue(AlbumNames.dirFor(root, "AB")!!.endsWith(File("A/B")))
    }
}
