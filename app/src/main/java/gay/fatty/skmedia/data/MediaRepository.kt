package gay.fatty.skmedia.data

import android.content.Context
import android.media.MediaScannerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(private val context: Context) {
    suspend fun scanSources(
        sources: List<String>,
        albumRoot: String = "",
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val scanned = MediaScanner.excludeUnderAlbumRoot(MediaScanner.scanSources(sources), albumRoot)
        MediaScanner.excludeFiledInAlbums(scanned, albumRoot)
    }

    suspend fun scanAlbums(albumRoot: String): List<Album> = withContext(Dispatchers.IO) {
        MediaScanner.listAlbums(File(albumRoot))
    }

    suspend fun scanAlbum(albumRoot: String, albumName: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            MediaScanner.scanAlbum(File(albumRoot), albumName)
        }

    suspend fun deleteMedia(files: List<File>): DeleteOutcome = withContext(Dispatchers.IO) {
        FileDeleter.deleteMedia(files)
    }

    suspend fun moveToAlbum(files: List<File>, albumRoot: String, albumName: String): MoveOutcome {
        val (outcome, oldPaths) = withContext(Dispatchers.IO) {
            val previousPaths = files.map { it.absolutePath }
            FileMover.moveToAlbum(files, File(albumRoot), albumName) to previousPaths
        }
        scanWithMediaStore(outcome.movedMediaPaths + oldPaths)
        return outcome
    }

    private fun scanWithMediaStore(paths: List<String>) {
        val existing = paths.filter { File(it).exists() }
        if (existing.isEmpty()) return
        runCatching {
            MediaScannerConnection.scanFile(
                context.applicationContext,
                existing.toTypedArray(),
                null,
                null,
            )
        }
    }
}
