package gay.fatty.skmedia.data

import java.io.File
import java.nio.file.Files

object MediaScanner {
    private val NEWEST_FIRST =
        compareByDescending<MediaItem> { it.lastModified }.thenBy { it.name.lowercase() }

    fun scanSources(sources: List<String>): List<MediaItem> {
        val seenPaths = HashSet<String>()
        val items = ArrayList<MediaItem>()
        for (source in sources) {
            val root = File(source.trimEnd('/'))
            if (!root.isDirectory) continue
            for (item in scanFolder(root, root.absolutePath)) {
                if (seenPaths.add(item.path)) items += item
            }
        }
        return items.sortedWith(NEWEST_FIRST)
    }

    /**
     * Removes items located inside the album root, so media already filed into an album
     * never appears in the gallery even if a source directory overlaps the album root.
     */
    fun excludeUnderAlbumRoot(items: List<MediaItem>, albumRoot: String): List<MediaItem> {
        if (albumRoot.isBlank()) return items
        val rootPath = runCatching { File(albumRoot).canonicalFile.toPath() }.getOrNull()
            ?: return items
        return items.filterNot { item ->
            val itemPath = runCatching { File(item.path).canonicalFile.toPath() }.getOrNull()
            itemPath != null && itemPath.startsWith(rootPath)
        }
    }

    /**
     * Removes gallery items that match a file already filed in an album (same normalized
     * name and byte size, ignoring FileMover's " (n)" conflict suffix). Covers regenerated
     * simulated files or copies that still exist in a source directory.
     */
    fun excludeFiledInAlbums(items: List<MediaItem>, albumRoot: String): List<MediaItem> {
        if (albumRoot.isBlank() || items.isEmpty()) return items
        val root = File(albumRoot)
        if (!root.isDirectory) return items
        val filed = HashSet<Pair<String, Long>>()
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val dir = stack.removeLast()
            for (child in dir.listFiles().orEmpty()) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (!isSymlink(child)) stack.addLast(child)
                } else if (child.isFile && MediaTypes.kindOf(child.name) != null) {
                    filed += albumKey(child.name) to child.length()
                }
            }
        }
        if (filed.isEmpty()) return items
        return items.filterNot { item ->
            albumKey(File(item.path).name) to item.sizeBytes in filed
        }
    }

    private val CONFLICT_SUFFIX = Regex(""" \(\d+\)$""")

    private fun albumKey(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        return CONFLICT_SUFFIX.replace(stem, "") + ext
    }

    fun scanFolder(dir: File, sourceRoot: String): List<MediaItem> {
        val result = ArrayList<MediaItem>()
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (!isSymlink(child)) stack.addLast(child)
                } else if (child.isFile) {
                    result += toMediaItem(child, sourceRoot) ?: continue
                }
            }
        }
        return result.sortedWith(NEWEST_FIRST)
    }

    fun scanAlbum(root: File, albumName: String): List<MediaItem> {
        val valid = AlbumNames.validate(albumName) as? AlbumNameResult.Valid ?: return emptyList()
        val dir = AlbumNames.dirFor(root, valid.segments)
        if (!dir.isDirectory) return emptyList()
        val result = ArrayList<MediaItem>()
        for (child in dir.listFiles().orEmpty()) {
            if (child.name.startsWith(".") || !child.isFile) continue
            result += toMediaItem(child, dir.absolutePath) ?: continue
        }
        return result.sortedWith(NEWEST_FIRST)
    }

    fun listAlbums(root: File): List<Album> {
        if (!root.isDirectory) return emptyList()
        val albums = ArrayList<Album>()
        val stack = ArrayDeque<Pair<File, List<String>>>()
        stack.addLast(root to emptyList())
        while (stack.isNotEmpty()) {
            val (dir, segments) = stack.removeLast()
            val children = dir.listFiles() ?: continue
            var count = 0
            var cover: File? = null
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (!isSymlink(child)) stack.addLast(child to segments + child.name)
                } else if (child.isFile && MediaTypes.kindOf(child.name) != null) {
                    count++
                    if (cover == null || child.lastModified() > cover.lastModified()) cover = child
                }
            }
            if (segments.isNotEmpty() && count > 0) {
                val relative = AlbumNames.relativePath(segments)
                albums += Album(
                    name = segments.joinToString(""),
                    relativePath = relative,
                    dirPath = dir.absolutePath,
                    itemCount = count,
                    coverPath = cover?.absolutePath,
                    coverKind = cover?.let { MediaTypes.kindOf(it.name) },
                    lastModified = cover?.lastModified() ?: 0L,
                )
            }
        }
        return albums.sortedBy { it.name.lowercase() }
    }

    fun sourceLabel(path: String): String {
        val normalized = path.trimEnd('/')
        val prefix = "/storage/emulated/0/"
        return if (normalized.startsWith(prefix)) normalized.removePrefix(prefix) else normalized
    }

    private fun toMediaItem(file: File, sourceRoot: String): MediaItem? {
        val kind = MediaTypes.kindOf(file.name) ?: return null
        return MediaItem(
            path = file.absolutePath,
            name = file.name,
            kind = kind,
            sizeBytes = file.length(),
            lastModified = file.lastModified(),
            sourceRoot = sourceRoot,
        )
    }

    private fun isSymlink(file: File): Boolean =
        runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(false)
}
