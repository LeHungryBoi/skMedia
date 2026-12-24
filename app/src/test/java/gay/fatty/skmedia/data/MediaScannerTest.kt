package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MediaScannerTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun writeFile(dir: File, name: String, bytes: String = "x", modified: Long? = null): File {
        dir.mkdirs()
        val file = File(dir, name)
        file.writeText(bytes)
        if (modified != null) file.setLastModified(modified)
        return file
    }

    @Test
    fun `scans media recursively skipping hidden files and folders`() {
        val source = tempFolder.newFolder("source")
        writeFile(source, "a.jpg", modified = 1_000L)
        writeFile(source, "b.MP4", modified = 2_000L)
        writeFile(source, "note.txt", modified = 3_000L)
        writeFile(source, ".hidden.jpg", modified = 4_000L)
        writeFile(File(source, "nested"), "c.png", modified = 5_000L)
        writeFile(File(source, ".thumbnails"), "thumb.jpg", modified = 6_000L)

        val items = MediaScanner.scanFolder(source, source.absolutePath)

        assertEquals(listOf("c.png", "b.MP4", "a.jpg"), items.map { it.name })
        assertEquals(setOf(MediaKind.IMAGE, MediaKind.VIDEO), items.map { it.kind }.toSet())
        assertTrue(items.all { it.sourceRoot == source.absolutePath })
        assertEquals(MediaKind.VIDEO, items.first { it.name == "b.MP4" }.kind)
    }

    @Test
    fun `scanSources merges and deduplicates overlapping sources`() {
        val base = tempFolder.newFolder("base")
        val parent = File(base, "Pictures")
        val child = File(parent, "x")
        writeFile(parent, "top.jpg")
        writeFile(child, "inner.mp4")
        writeFile(File(child, "deep"), "deeper.png")

        val items = MediaScanner.scanSources(listOf(parent.absolutePath, child.absolutePath))

        assertEquals(setOf("top.jpg", "inner.mp4", "deeper.png"), items.map { it.name }.toSet())
        assertEquals(3, items.size)
        assertEquals(1, items.count { it.name == "inner.mp4" })
    }

    @Test
    fun `scanSources ignores missing directories`() {
        val existing = tempFolder.newFolder("existing")
        writeFile(existing, "a.jpg")
        val missing = File(tempFolder.root, "missing")
        assertEquals(listOf("a.jpg"), MediaScanner.scanSources(listOf(missing.absolutePath, existing.absolutePath)).map { it.name })
    }

    @Test
    fun `lists albums from single-folder album directories`() {
        val root = tempFolder.newFolder("skMedia")
        val abcd = File(root, "ABCD")
        writeFile(abcd, "old.jpg", modified = 1_000L)
        writeFile(abcd, "new.mp4", modified = 2_000L)
        writeFile(abcd, "notes.txt", modified = 3_000L)
        writeFile(File(root, "XY"), "clip.mp4", modified = 4_000L)
        File(root, "Empty").mkdirs()
        // Old-style nested folders are not albums any more.
        writeFile(File(File(root, "🤏"), "🐣"), "old-nested.jpg", modified = 5_000L)

        val albums = MediaScanner.listAlbums(root)

        assertEquals(listOf("ABCD", "XY"), albums.map { it.name })
        val album = albums.first { it.name == "ABCD" }
        assertEquals("ABCD", album.relativePath)
        assertEquals(2, album.itemCount)
        assertEquals(File(abcd, "new.mp4").absolutePath, album.coverPath)
        assertEquals(MediaKind.VIDEO, album.coverKind)
        val xyAlbum = albums.first { it.name == "XY" }
        assertEquals("XY", xyAlbum.relativePath)
        assertEquals(1, xyAlbum.itemCount)
    }

    @Test
    fun `ignores nested folders inside an album or album root`() {
        val root = tempFolder.newFolder("skMedia")
        val album = File(root, "Album")
        writeFile(album, "a.jpg")
        writeFile(File(album, "Sub"), "inner.jpg")
        writeFile(File(File(root, "Prefix"), "Child"), "only.jpg")

        val albums = MediaScanner.listAlbums(root)

        assertEquals(listOf("Album"), albums.map { it.name })
        assertEquals(1, albums.single().itemCount)
        assertEquals(listOf("a.jpg"), MediaScanner.scanAlbum(root, "Album").map { it.name })
    }

    @Test
    fun `lists only direct media of one album sorted newest first`() {
        val root = tempFolder.newFolder("skMedia")
        val dir = File(root, "ABCD")
        writeFile(dir, "old.jpg", modified = 1_000L)
        writeFile(dir, "new.mp4", modified = 2_000L)
        writeFile(dir, "skip.description", modified = 3_000L)
        writeFile(File(dir, "sub"), "nested.jpg", modified = 4_000L)

        val items = MediaScanner.scanAlbum(root, "ABCD")

        assertEquals(listOf("new.mp4", "old.jpg"), items.map { it.name })
    }

    @Test
    fun `scanAlbum returns empty for invalid or missing albums`() {
        val root = tempFolder.newFolder("skMedia")
        assertTrue(MediaScanner.scanAlbum(root, "A/B").isEmpty())
        assertTrue(MediaScanner.scanAlbum(root, "NOPE").isEmpty())
        val oldNested = File(File(root, "A"), "B")
        writeFile(oldNested, "old.jpg")
        assertTrue(MediaScanner.scanAlbum(root, "AB").isEmpty())
    }

    @Test
    fun `excludes media that lives under the album root`() {
        val base = tempFolder.newFolder("overlap")
        val source = File(base, "source")
        val albumRoot = File(source, "album")
        val galleryFile = writeFile(source, "keep.jpg")
        val albumFile = writeFile(File(albumRoot, "Album"), "hidden.jpg")

        val scanned = MediaScanner.scanSources(listOf(source.absolutePath))
        val visible = MediaScanner.excludeUnderAlbumRoot(scanned, albumRoot.absolutePath)

        assertEquals(listOf(galleryFile.name), visible.map { it.name })
        assertTrue(scanned.any { it.path == albumFile.absolutePath })
    }

    @Test
    fun `excludes gallery items whose normalized name and size already exist in an album`() {
        val base = tempFolder.newFolder("filed")
        val source = File(base, "source")
        val albumRoot = File(base, "skMedia")
        val albumDir = File(albumRoot, "🤏🐣")
        writeFile(source, "photo.jpg", bytes = "1234")
        writeFile(source, "different-size.jpg", bytes = "12")
        writeFile(source, "fresh.jpg", bytes = "new")
        writeFile(albumDir, "photo (1).jpg", bytes = "1234")
        writeFile(albumDir, "different-size.jpg", bytes = "123456")

        val scanned = MediaScanner.scanSources(listOf(source.absolutePath))
        val visible = MediaScanner.excludeFiledInAlbums(scanned, albumRoot.absolutePath)

        assertEquals(setOf("different-size.jpg", "fresh.jpg"), visible.map { it.name }.toSet())
    }

    @Test
    fun `sourceLabel strips primary storage prefix`() {
        assertEquals("Download/X", MediaScanner.sourceLabel("/storage/emulated/0/Download/X/"))
        assertEquals("Pictures/x", MediaScanner.sourceLabel("/storage/emulated/0/Pictures/x"))
        assertEquals("/other/path", MediaScanner.sourceLabel("/other/path"))
    }
}
