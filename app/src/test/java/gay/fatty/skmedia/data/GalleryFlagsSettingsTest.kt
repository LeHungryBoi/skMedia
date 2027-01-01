package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryFlagsSettingsTest {

    @Test
    fun defaultsAre48Mb() {
        assertEquals(48, DEFAULT_THUMBNAIL_CACHE_MB)
        assertEquals(48, GalleryFlagsSettings().thumbnailCacheMb)
    }

    @Test
    fun normalizeClampsToSupportedRange() {
        assertEquals(MIN_THUMBNAIL_CACHE_MB, normalizeThumbnailCacheMb(0))
        assertEquals(MIN_THUMBNAIL_CACHE_MB, normalizeThumbnailCacheMb(-64))
        assertEquals(MIN_THUMBNAIL_CACHE_MB, normalizeThumbnailCacheMb(16))
        assertEquals(48, normalizeThumbnailCacheMb(48))
        assertEquals(128, normalizeThumbnailCacheMb(128))
        assertEquals(MAX_THUMBNAIL_CACHE_MB, normalizeThumbnailCacheMb(256))
        assertEquals(MAX_THUMBNAIL_CACHE_MB, normalizeThumbnailCacheMb(10_000))
    }
}
