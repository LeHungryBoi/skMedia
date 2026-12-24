package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumPresetsTest {
    @Test
    fun allPresetAlbumsAreValidNames() {
        val all = AlbumPresets.albums
        assertTrue(all.isNotEmpty())
        for (name in all) {
            val result = AlbumNames.validate(name)
            assertTrue("Invalid preset album: $name -> $result", result is AlbumNameResult.Valid)
        }
    }

    @Test
    fun rawListsArePreservedForReference() {
        assertEquals(53, AlbumPresets.rawGooglePhoto.size)
        assertEquals(29, AlbumPresets.rawTelegram.size)
        assertTrue("k1" in AlbumPresets.rawGooglePhoto)
        assertTrue("tt" in AlbumPresets.rawGooglePhoto)
        assertTrue("tt" in AlbumPresets.rawTelegram)
    }

    @Test
    fun removedAlbumsAreExcludedFromPresetsAndRawKept() {
        assertFalse("tt" in AlbumPresets.albums)
        assertFalse("k1" in AlbumPresets.albums)
    }

    @Test
    fun albumsAreAFlatDeduplicatedTargetList() {
        val all = AlbumPresets.albums
        assertEquals(all.size, all.toSet().size)
        assertEquals(66, all.size)
        assertEquals(51, AlbumPresets.rawGooglePhoto.count { it !in AlbumPresets.removedFromPresets })
        assertTrue("胖熊🐻" in all)
        assertTrue("胖太" in all)
        assertTrue("AI" in all)
    }
}
