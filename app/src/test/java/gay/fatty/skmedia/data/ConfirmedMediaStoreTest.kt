package gay.fatty.skmedia.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ConfirmedMediaStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun collectsEveryConfirmedFileAndCountsPerAlbum() = runBlocking {
        val file = File(tempFolder.root, ConfirmedMediaStore.FILE_NAME)
        val store = ConfirmedMediaStore(file)

        assertTrue(store.load().isEmpty())
        assertEquals(0, store.count())

        store.append(
            listOf(
                ConfirmedMediaRecord(1000L, "胖熊🐻", "/src/a.jpg", "/album/胖熊🐻/a.jpg"),
                ConfirmedMediaRecord(1000L, "胖熊🐻", "/src/b.mp4", "/album/胖熊🐻/b.mp4"),
                ConfirmedMediaRecord(
                    2000L,
                    "AI",
                    "/src/tab\tline\nback\\slash.jpg",
                    "/album/AI/tab\tline\nback\\slash.jpg",
                ),
            ),
        )

        val loaded = store.load()
        assertEquals(3, loaded.size)
        assertEquals(3, store.count())
        assertEquals(mapOf("胖熊🐻" to 2, "AI" to 1), store.countsByAlbum())
        assertEquals("/src/a.jpg", loaded[0].sourcePath)
        assertEquals("/album/胖熊🐻/a.jpg", loaded[0].destinationPath)
        assertEquals(1000L, loaded[0].confirmedAtMillis)
        assertEquals("/src/tab\tline\nback\\slash.jpg", loaded[2].sourcePath)
        assertEquals("/album/AI/tab\tline\nback\\slash.jpg", loaded[2].destinationPath)
    }

    @Test
    fun appendsWithoutOverwritingPreviousDataAndSkipsMalformedLines() = runBlocking {
        val file = File(tempFolder.root, ConfirmedMediaStore.FILE_NAME)
        file.writeText("garbage\n")
        val store = ConfirmedMediaStore(file)

        store.append(listOf(ConfirmedMediaRecord(1L, "AI", "/src/1.jpg", "/album/AI/1.jpg")))
        store.append(listOf(ConfirmedMediaRecord(2L, "AI", "/src/2.jpg", "/album/AI/2.jpg")))

        assertEquals(2, store.count())
        assertEquals(mapOf("AI" to 2), store.countsByAlbum())
        assertEquals(
            listOf("/src/1.jpg", "/src/2.jpg"),
            store.load().map { it.sourcePath },
        )
    }
}
