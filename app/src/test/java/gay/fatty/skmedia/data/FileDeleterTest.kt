package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileDeleterTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun writeFile(dir: File, name: String, content: String = "data"): File {
        dir.mkdirs()
        return File(dir, name).apply { writeText(content) }
    }

    @Test
    fun deletesSelectedMediaAndMatchingSidecarsOnly() {
        val dir = tempFolder.newFolder("media")
        val clip = writeFile(dir, "clip.jpg")
        val description = writeFile(dir, "clip.description")
        val info = writeFile(dir, "clip.info.json")
        val other = writeFile(dir, "other.jpg")
        val otherDescription = writeFile(dir, "other.description")

        val outcome = FileDeleter.deleteMedia(listOf(clip))

        assertEquals(1, outcome.deleted)
        assertEquals(2, outcome.sidecarsDeleted)
        assertTrue(outcome.failures.isEmpty())
        assertFalse(clip.exists())
        assertFalse(description.exists())
        assertFalse(info.exists())
        assertTrue(other.exists())
        assertTrue(otherDescription.exists())
    }

    @Test
    fun reportsMissingFilesAsFailures() {
        val dir = tempFolder.newFolder("media")
        val missing = File(dir, "gone.jpg")

        val outcome = FileDeleter.deleteMedia(listOf(missing))

        assertEquals(0, outcome.deleted)
        assertEquals(0, outcome.sidecarsDeleted)
        assertEquals(1, outcome.failures.size)
        assertTrue(outcome.failures.single().startsWith("gone.jpg"))
    }
}
