package gay.fatty.skmedia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryFlagsSettingsTest {

    @Test
    fun defaultsAre48Mb() {
        assertEquals(48, DEFAULT_THUMBNAIL_CACHE_MB)
        assertEquals(48, GalleryFlagsSettings().thumbnailCacheMb)
        assertEquals(FlagSeparatorStyle.FADE, GalleryFlagsSettings().separatorStyle)
        assertEquals(FlagSeparatorStyle.FADE, DEFAULT_FLAG_SEPARATOR_STYLE)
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


    @Test
    fun separatorStyleRoundTripsThroughDataStoreString() {
        assertEquals(FlagSeparatorStyle.SOLID, FlagSeparatorStyle.valueOf(FlagSeparatorStyle.SOLID.name))
        assertEquals(FlagSeparatorStyle.FADE, FlagSeparatorStyle.valueOf(FlagSeparatorStyle.FADE.name))
        assertEquals(
            FlagSeparatorStyle.SOLID,
            GalleryFlagsSettings(thumbnailCacheMb = 48, separatorStyle = FlagSeparatorStyle.SOLID).separatorStyle,
        )
    }

}
