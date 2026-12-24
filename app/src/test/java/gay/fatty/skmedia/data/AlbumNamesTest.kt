package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AlbumNamesTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `maps album name to one folder`() {
        val result = AlbumNames.validate("ABCD") as AlbumNameResult.Valid
        assertEquals("ABCD", result.name)

        val root = tempFolder.newFolder("root")
        assertEquals(File(root, "ABCD"), AlbumNames.dirFor(root, "ABCD"))
    }

    @Test
    fun `trims surrounding whitespace and keeps inner spaces in one folder name`() {
        val result = AlbumNames.validate("  A B  ") as AlbumNameResult.Valid
        assertEquals("A B", result.name)
        val root = tempFolder.newFolder("root")
        assertEquals(File(root, "A B"), AlbumNames.dirFor(root, "A B"))
        assertFalse(File(root, "A").exists())
    }

    @Test
    fun `keeps multi-codepoint emoji album names as one folder`() {
        val name = "🤏🐣"
        val result = AlbumNames.validate(name) as AlbumNameResult.Valid
        assertEquals(name, result.name)

        val root = tempFolder.newFolder("root")
        assertEquals(File(root, "🤏🐣"), AlbumNames.dirFor(root, name))
        assertFalse(File(File(root, "🤏"), "🐣").exists())
    }

    @Test
    fun `accepts unicode code points including emoji`() {
        val result = AlbumNames.validate("猫A😀") as AlbumNameResult.Valid
        assertEquals("猫A😀", result.name)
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
        assertEquals(File(root, "AB"), AlbumNames.dirFor(root, "AB"))
    }
}
