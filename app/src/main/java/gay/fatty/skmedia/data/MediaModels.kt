package gay.fatty.skmedia.data

data class MediaItem(
    val path: String,
    val name: String,
    val kind: MediaKind,
    val sizeBytes: Long,
    val lastModified: Long,
    val sourceRoot: String,
)

data class Album(
    val name: String,
    val relativePath: String,
    val dirPath: String,
    val itemCount: Int,
    val coverPath: String?,
    val coverKind: MediaKind?,
    val lastModified: Long,
)
