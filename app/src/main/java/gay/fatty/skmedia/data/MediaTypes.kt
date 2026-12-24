package gay.fatty.skmedia.data

enum class MediaKind { IMAGE, VIDEO }

object MediaTypes {
    private val IMAGE_EXTENSIONS =
        setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")

    private val VIDEO_EXTENSIONS =
        setOf("mp4", "mkv", "webm", "mov", "m4v", "avi", "3gp", "ts", "flv", "wmv", "mts", "m2ts")

    private val SIDECAR_EXTENSIONS = setOf("description", "srt", "vtt", "ass", "nfo")

    private val SIDECAR_SUFFIXES = listOf(".info.json")

    fun kindOf(fileName: String): MediaKind? {
        return when (extensionOf(fileName).lowercase()) {
            in IMAGE_EXTENSIONS -> MediaKind.IMAGE
            in VIDEO_EXTENSIONS -> MediaKind.VIDEO
            else -> null
        }
    }

    fun isMedia(fileName: String): Boolean = kindOf(fileName) != null

    fun extensionOf(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot <= 0 || dot == fileName.length - 1) "" else fileName.substring(dot + 1)
    }

    fun stemOf(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot <= 0) fileName else fileName.substring(0, dot)
    }

    fun isSidecar(fileName: String): Boolean {
        if (fileName.startsWith(".")) return false
        if (SIDECAR_SUFFIXES.any { fileName.endsWith(it, ignoreCase = true) }) return true
        return extensionOf(fileName).lowercase() in SIDECAR_EXTENSIONS
    }

    /**
     * When [siblingName] is a sidecar belonging to [mediaName] (same stem), returns the suffix
     * including the leading dot, e.g. ".description" or ".info.json". Otherwise returns null.
     */
    fun sidecarSuffix(mediaName: String, siblingName: String): String? {
        if (!isSidecar(siblingName)) return null
        val stem = stemOf(mediaName)
        val prefix = "$stem."
        if (!siblingName.startsWith(prefix)) return null
        return siblingName.substring(stem.length)
    }
}
