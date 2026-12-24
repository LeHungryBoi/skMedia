package gay.fatty.skmedia.data

import java.io.File

data class DeleteOutcome(
    val deleted: Int,
    val sidecarsDeleted: Int,
    val failures: List<String>,
)

object FileDeleter {
    /**
     * Permanently deletes the given media files and any matching sidecars (same stem) in their
     * folder. Missing or failed files are reported in [DeleteOutcome.failures].
     */
    fun deleteMedia(files: List<File>): DeleteOutcome {
        var deleted = 0
        var sidecarsDeleted = 0
        val failures = ArrayList<String>()

        for (file in files) {
            if (!file.exists() || !file.isFile) {
                failures += "${file.name}：文件不存在"
                continue
            }
            val parentDir = file.parentFile
            val sidecars = parentDir?.listFiles().orEmpty()
                .filter { it.isFile && MediaTypes.sidecarSuffix(file.name, it.name) != null }
            if (!file.delete()) {
                failures += "${file.name}：删除失败"
                continue
            }
            deleted++
            for (sidecar in sidecars) {
                if (sidecar.exists() && sidecar.delete()) {
                    sidecarsDeleted++
                } else if (sidecar.exists()) {
                    failures += "${sidecar.name}：附属文件删除失败"
                }
            }
        }

        return DeleteOutcome(deleted, sidecarsDeleted, failures)
    }
}
