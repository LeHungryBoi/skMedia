package gay.fatty.skmedia.data

/** Default memory budget (MB) for the decoded-thumbnail cache. */
const val DEFAULT_THUMBNAIL_CACHE_MB = 48

/** Supported range for the thumbnail cache budget flag (MB). */
const val MIN_THUMBNAIL_CACHE_MB = 16
const val MAX_THUMBNAIL_CACHE_MB = 256

/** Clamps a persisted/requested thumbnail cache budget into the supported range. */
fun normalizeThumbnailCacheMb(mb: Int): Int = mb.coerceIn(MIN_THUMBNAIL_CACHE_MB, MAX_THUMBNAIL_CACHE_MB)

/** Separator style between items on the Flags screen. */
enum class FlagSeparatorStyle { SOLID, FADE }

/** Default Flags separator style: inset from the edges and fading out to transparent. */
val DEFAULT_FLAG_SEPARATOR_STYLE: FlagSeparatorStyle = FlagSeparatorStyle.FADE

/** Gallery/Flags UI and loading flags (editable in the Flags screen). */
data class GalleryFlagsSettings(
    val thumbnailCacheMb: Int = DEFAULT_THUMBNAIL_CACHE_MB,
    val separatorStyle: FlagSeparatorStyle = DEFAULT_FLAG_SEPARATOR_STYLE,
)
