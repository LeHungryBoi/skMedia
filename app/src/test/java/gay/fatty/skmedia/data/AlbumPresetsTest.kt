package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumPresetsTest {
    @Test
    fun allPresetAlbumsAreValidNames() {
        val all = AlbumPresets.groups.flatMap { it.albums }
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
        val shown = AlbumPresets.groups.flatMap { it.albums }.toSet()
        assertFalse("tt" in shown)
        assertFalse("k1" in shown)
        assertFalse("tt" in AlbumPresets.googlePhoto)
        assertFalse("k1" in AlbumPresets.googlePhoto)
        assertFalse("tt" in AlbumPresets.telegram)
        assertEquals(51, AlbumPresets.googlePhoto.size)
        assertEquals(28, AlbumPresets.telegram.size)
    }

    @Test
    fun presetGroupsPartitionAlbumsWithoutDuplicates() {
        val all = AlbumPresets.groups.flatMap { it.albums }
        assertEquals(all.size, all.toSet().size)
        assertEquals(
            listOf("统一", "仅 Google Photo", "仅 Telegram"),
            AlbumPresets.groups.map { it.title },
        )
        assertEquals(57, all.size)
        assertEquals(22, AlbumPresets.unified.size)
        assertEquals(29, AlbumPresets.googleOnly.size)
        assertEquals(6, AlbumPresets.telegramOnly.size)
        assertTrue("胖熊🐻" in AlbumPresets.unified)
        assertFalse("胖熊🐻" in AlbumPresets.googleOnly)
        assertFalse("胖太" in AlbumPresets.telegramOnly)
    }

    @Test
    fun telegramAliasesResolveToCanonicalAlbums() {
        val googleSet = AlbumPresets.googlePhoto.toSet()
        for ((raw, canonical) in AlbumPresets.telegramAliases) {
            assertTrue("Alias source missing from raw telegram: $raw", raw in AlbumPresets.rawTelegram)
            assertTrue("Alias target missing from google: $canonical", canonical in googleSet)
            assertFalse("Unified should contain $canonical", canonical in AlbumPresets.googleOnly)
        }
        assertFalse("街拍" in AlbumPresets.telegramOnly)
        assertFalse("街拍🎞️" in AlbumPresets.googleOnly)
        assertEquals(AlbumPresets.unified.intersect(AlbumPresets.googleOnly.toSet()), emptySet<String>())
    }
}
