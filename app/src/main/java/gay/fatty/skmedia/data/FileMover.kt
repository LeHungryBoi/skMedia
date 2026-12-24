package gay.fatty.skmedia.data

import java.io.File
import java.io.IOException

data class MovedMediaFile(
    val sourcePath: String,
    val destinationPath: String,
)

data class MoveOutcome(
    val moved: Int,
    val sidecarsMoved: Int,
    val skipped: Int,
    val failures: List<String>,
    val movedMediaPaths: List<String> = emptyList(),
    val movedMedia: List<MovedMediaFile> = emptyList(),
)

object FileMover {
    fun moveToAlbum(files: List<File>, root: File, albumName: String): MoveOutcome {
        val validated = AlbumNames.validate(albumName)
        if (validated is AlbumNameResult.Invalid) {
            return MoveOutcome(0, 0, 0, listOf(validated.reason))
        }
        val valid = validated as AlbumNameResult.Valid
        val targetDir = AlbumNames.dirFor(root, valid.name)
            ?: return MoveOutcome(0, 0, 0, listOf("无效相册名"))
        if (!targetDir.isDirectory && !targetDir.mkdirs()) {
            return MoveOutcome(0, 0, 0, listOf("无法创建相册目录：${targetDir.absolutePath}"))
        }

        val rootCanonical = runCatching { root.canonicalFile }.getOrNull()
        val targetCanonical = runCatching { targetDir.canonicalFile }.getOrNull()
        var moved = 0
        var sidecarsMoved = 0
        var skipped = 0
        val failures = ArrayList<String>()
        val movedMediaPaths = ArrayList<String>()
        val movedMedia = ArrayList<MovedMediaFile>()
        val touchedSourceDirs = LinkedHashSet<File>()

        for (file in files) {
            if (!file.exists() || !file.isFile) {
                failures += "${file.name}：文件不存在"
                continue
            }
            val parentDir = file.parentFile
            val parentCanonical = runCatching { parentDir?.canonicalFile }.getOrNull()
            if (targetCanonical != null && parentCanonical == targetCanonical) {
                skipped++
                continue
            }

            val sidecars = parentDir?.listFiles().orEmpty()
                .filter { it.isFile && MediaTypes.sidecarSuffix(file.name, it.name) != null }

            val destination = uniqueFile(targetDir, file.name)
            if (!tryMove(file, destination)) {
                failures += "${file.name}：移动失败"
                continue
            }
            moved++
            movedMediaPaths += destination.absolutePath
            movedMedia += MovedMediaFile(file.absolutePath, destination.absolutePath)
            if (parentDir != null) touchedSourceDirs += parentDir

            val destinationStem = MediaTypes.stemOf(destination.name)
            for (sidecar in sidecars) {
                val suffix = MediaTypes.sidecarSuffix(file.name, sidecar.name) ?: continue
                val sidecarDestination = uniqueFileWithSuffix(targetDir, destinationStem, suffix)
                if (tryMove(sidecar, sidecarDestination)) {
                    sidecarsMoved++
                } else {
                    failures += "${sidecar.name}：附属文件移动失败"
                }
            }
        }

        if (rootCanonical != null) {
            for (sourceDir in touchedSourceDirs) pruneEmptyDirs(sourceDir, rootCanonical)
            if (moved == 0) pruneEmptyDirs(targetCanonical ?: targetDir, rootCanonical)
        }

        return MoveOutcome(moved, sidecarsMoved, skipped, failures, movedMediaPaths, movedMedia)
    }

    fun uniqueFile(dir: File, fileName: String): File {
        val dot = fileName.lastIndexOf('.')
        return if (dot > 0) {
            uniqueFileWithSuffix(dir, fileName.substring(0, dot), fileName.substring(dot))
        } else {
            uniqueFileWithSuffix(dir, fileName, "")
        }
    }

    fun uniqueFileWithSuffix(dir: File, base: String, suffix: String): File {
        var candidate = File(dir, "$base$suffix")
        var index = 0
        while (candidate.exists()) {
            index++
            candidate = File(dir, "$base ($index)$suffix")
        }
        return candidate
    }

    /**
     * Deletes empty directories from [start] upwards, stopping before [root] (never deletes the
     * root) and stopping at the first non-empty directory or anything outside [root].
     */
    fun pruneEmptyDirs(start: File, root: File) {
        val rootCanonical = runCatching { root.canonicalFile }.getOrNull() ?: return
        var current: File? = start
        while (current != null) {
            val canonical = runCatching { current.canonicalFile }.getOrNull() ?: return
            if (canonical == rootCanonical) return
            if (!canonical.toPath().startsWith(rootCanonical.toPath())) return
            val children = canonical.listFiles()
            if (children == null || children.isNotEmpty()) return
            if (!canonical.delete()) return
            current = canonical.parentFile
        }
    }

    private fun tryMove(source: File, destination: File): Boolean {
        if (destination.exists()) return false
        if (source.renameTo(destination)) return true
        return try {
            source.inputStream().use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
            if (source.delete()) {
                true
            } else {
                destination.delete()
                false
            }
        } catch (_: IOException) {
            destination.delete()
            false
        }
    }
}
