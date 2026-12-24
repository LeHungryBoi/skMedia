package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileMoverTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun writeFile(dir: File, name: String, content: String = "data"): File {
        dir.mkdirs()
        return File(dir, name).apply { writeText(content) }
    }

    @Test
    fun `moves selected files into a single folder named after the album`() {
        val root = File(tempFolder.root, "skMedia")
        val source = File(tempFolder.root, "Download/X")
        val a = writeFile(source, "a.jpg", "AAA")
        val b = writeFile(source, "b.mp4", "BBB")

        val outcome = FileMover.moveToAlbum(listOf(a, b), root, "🤏🐣")

        assertEquals(2, outcome.moved)
        assertEquals(0, outcome.skipped)
        assertTrue(outcome.failures.isEmpty())
        assertFalse(a.exists())
        assertFalse(b.exists())
        assertTrue(source.isDirectory)

        val album = File(root, "🤏🐣")
        assertEquals("AAA", File(album, "a.jpg").readText())
        assertEquals("BBB", File(album, "b.mp4").readText())
        assertFalse(File(File(root, "🤏"), "🐣").exists())
        assertEquals(2, outcome.movedMediaPaths.size)
        assertTrue(outcome.movedMediaPaths.all { it.startsWith(album.absolutePath) })
    }

    @Test
    fun `renames conflicting file names instead of overwriting`() {
        val root = File(tempFolder.root, "skMedia")
        val album = File(root, "ABCD")
        writeFile(album, "a.jpg", "old")
        val source = File(tempFolder.root, "src")
        val incoming = writeFile(source, "a.jpg", "new")

        val outcome = FileMover.moveToAlbum(listOf(incoming), root, "ABCD")

        assertEquals(1, outcome.moved)
        assertEquals("old", File(album, "a.jpg").readText())
        assertEquals("new", File(album, "a (1).jpg").readText())
        assertFalse(incoming.exists())
    }

    @Test
    fun `moves sidecar files with their media and renames them on conflict`() {
        val root = File(tempFolder.root, "skMedia")
        val first = File(tempFolder.root, "ytdlnis-1")
        val video = writeFile(first, "clip.mp4", "video")
        val description = writeFile(first, "clip.description", "desc")
        val info = writeFile(first, "clip.info.json", "info")
        val unrelated = writeFile(first, "other.description", "other")

        val outcome = FileMover.moveToAlbum(listOf(video), root, "YT")

        assertEquals(1, outcome.moved)
        assertEquals(2, outcome.sidecarsMoved)
        val album = File(root, "YT")
        assertEquals("video", File(album, "clip.mp4").readText())
        assertEquals("desc", File(album, "clip.description").readText())
        assertEquals("info", File(album, "clip.info.json").readText())
        assertFalse(description.exists())
        assertFalse(info.exists())
        assertTrue(unrelated.exists())

        val second = File(tempFolder.root, "ytdlnis-2")
        val video2 = writeFile(second, "clip.mp4", "video2")
        writeFile(second, "clip.description", "desc2")
        val outcome2 = FileMover.moveToAlbum(listOf(video2), root, "YT")

        assertEquals(1, outcome2.moved)
        assertEquals(1, outcome2.sidecarsMoved)
        assertEquals("video2", File(album, "clip (1).mp4").readText())
        assertEquals("desc2", File(album, "clip (1).description").readText())
        assertEquals("desc", File(album, "clip.description").readText())
    }

    @Test
    fun `skips files already in the target album`() {
        val root = File(tempFolder.root, "skMedia")
        val album = File(root, "A")
        val existing = writeFile(album, "a.jpg")

        val outcome = FileMover.moveToAlbum(listOf(existing), root, "A")

        assertEquals(0, outcome.moved)
        assertEquals(1, outcome.skipped)
        assertTrue(outcome.failures.isEmpty())
        assertTrue(existing.exists())
    }

    @Test
    fun `prunes empty album directory when moving files out`() {
        val root = File(tempFolder.root, "skMedia")
        val oldAlbum = File(root, "ABCD")
        val file = writeFile(oldAlbum, "a.jpg", "A")

        val outcome = FileMover.moveToAlbum(listOf(file), root, "Z")

        assertEquals(1, outcome.moved)
        val newAlbum = File(root, "Z")
        assertEquals("A", File(newAlbum, "a.jpg").readText())
        assertFalse(oldAlbum.exists())
        assertTrue(root.isDirectory)
    }

    @Test
    fun `pruning keeps other album directories`() {
        val root = File(tempFolder.root, "skMedia")
        val oldAlbum = File(root, "ABCD")
        val file = writeFile(oldAlbum, "a.jpg", "A")
        val sibling = writeFile(File(root, "ABCE"), "e.jpg", "E")

        val outcome = FileMover.moveToAlbum(listOf(file), root, "Z")

        assertEquals(1, outcome.moved)
        assertFalse(oldAlbum.exists())
        assertTrue(sibling.exists())
        assertTrue(File(root, "Z/a.jpg").exists())
    }

    @Test
    fun `reports missing files and removes newly created empty album directory`() {
        val root = File(tempFolder.root, "skMedia")
        val missing = File(tempFolder.root, "src/gone.jpg")

        val outcome = FileMover.moveToAlbum(listOf(missing), root, "NEW")

        assertEquals(0, outcome.moved)
        assertEquals(1, outcome.failures.size)
        assertFalse(File(root, "NEW").exists())
        assertTrue(!root.exists() || root.list().isNullOrEmpty())
    }

    @Test
    fun `rejects invalid album names without touching files`() {
        val root = File(tempFolder.root, "skMedia")
        val source = File(tempFolder.root, "src")
        val file = writeFile(source, "a.jpg")

        val outcome = FileMover.moveToAlbum(listOf(file), root, "A/B")

        assertEquals(0, outcome.moved)
        assertEquals(1, outcome.failures.size)
        assertTrue(file.exists())
        assertFalse(root.exists())
    }

    @Test
    fun `does not delete source directories outside the album root`() {
        val root = File(tempFolder.root, "skMedia")
        val source = File(tempFolder.root, "Download/X")
        val file = writeFile(source, "a.jpg")

        FileMover.moveToAlbum(listOf(file), root, "AB")

        assertTrue(source.isDirectory)
        assertTrue(File(File(root, "AB"), "a.jpg").exists())
    }

    @Test
    fun `reports source and destination for each moved file`() {
        val root = File(tempFolder.root, "skMedia")
        val source = File(tempFolder.root, "Download/X")
        val file = writeFile(source, "a.jpg")
        val originalPath = file.absolutePath

        val outcome = FileMover.moveToAlbum(listOf(file), root, "身材")

        assertEquals(
            listOf(MovedMediaFile(originalPath, File(root, "身材/a.jpg").absolutePath)),
            outcome.movedMedia,
        )
    }

    @Test
    fun `uniqueFile handles missing and multiple extensions`() {
        val dir = tempFolder.newFolder("unique")
        writeFile(dir, "a.jpg")
        writeFile(dir, "a (1).jpg")
        writeFile(dir, "noext")

        assertEquals(File(dir, "a (2).jpg"), FileMover.uniqueFile(dir, "a.jpg"))
        assertEquals(File(dir, "noext (1)"), FileMover.uniqueFile(dir, "noext"))
        assertEquals(File(dir, "fresh.txt"), FileMover.uniqueFile(dir, "fresh.txt"))
    }
}
