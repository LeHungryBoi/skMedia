package gay.fatty.skmedia.data

/** Default memory budget (MB) for the decoded-thumbnail cache. */
const val DEFAULT_THUMBNAIL_CACHE_MB = 48

/** Supported range for the thumbnail cache budget flag (MB). */
const val MIN_THUMBNAIL_CACHE_MB = 16
const val MAX_THUMBNAIL_CACHE_MB = 256

/** Clamps a persisted/requested thumbnail cache budget into the supported range. */
fun normalizeThumbnailCacheMb(mb: Int): Int = mb.coerceIn(MIN_THUMBNAIL_CACHE_MB, MAX_THUMBNAIL_CACHE_MB)

/** Gallery loading/performance flags (editable in the Flags screen). */
data class GalleryFlagsSettings(
    val thumbnailCacheMb: Int = DEFAULT_THUMBNAIL_CACHE_MB,
)
