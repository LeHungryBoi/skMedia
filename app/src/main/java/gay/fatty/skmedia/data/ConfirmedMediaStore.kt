package gay.fatty.skmedia.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class ConfirmedMediaRecord(
    val confirmedAtMillis: Long,
    val albumName: String,
    val sourcePath: String,
    val destinationPath: String,
)

/**
 * Append-only local ledger of media files successfully confirmed into an album folder.
 *
 * The data is collected for later use only; no UI or behavior reads it yet.
 * One tab-separated record per line:
 * confirmedAtMillis, albumName, sourcePath, destinationPath
 * Fields use backslash escaping for backslash, tab, newline and carriage return.
 */
class ConfirmedMediaStore internal constructor(private val file: File) {
    constructor(context: Context) : this(
        File(context.getExternalFilesDir(null) ?: context.filesDir, FILE_NAME),
    )

    private val mutex = Mutex()

    suspend fun append(records: List<ConfirmedMediaRecord>) {
        if (records.isEmpty()) return
        withContext(Dispatchers.IO) {
            mutex.withLock {
                file.parentFile?.mkdirs()
                val text = records.joinToString(separator = "") { encodeConfirmedRecord(it) + "\n" }
                file.appendText(text, Charsets.UTF_8)
            }
        }
    }

    suspend fun load(): List<ConfirmedMediaRecord> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.isFile) return@withLock emptyList()
            file.readLines(Charsets.UTF_8).mapNotNull(::decodeConfirmedRecord)
        }
    }

    /** Total number of media files confirmed into albums. */
    suspend fun count(): Int = load().size

    /** Confirmed media file counts grouped by album folder name. */
    suspend fun countsByAlbum(): Map<String, Int> {
        val counts = LinkedHashMap<String, Int>()
        for (record in load()) {
            counts.merge(record.albumName, 1, Int::plus)
        }
        return counts
    }

    companion object {
        const val FILE_NAME = "confirmed_media.tsv"
    }
}

internal fun encodeConfirmedRecord(record: ConfirmedMediaRecord): String =
    listOf(
        record.confirmedAtMillis.toString(),
        record.albumName,
        record.sourcePath,
        record.destinationPath,
    ).joinToString("\t") { escapeConfirmedField(it) }

internal fun decodeConfirmedRecord(line: String): ConfirmedMediaRecord? {
    if (line.isBlank()) return null
    val fields = splitConfirmedFields(line)
    if (fields.size != 4) return null
    val timestamp = fields[0].toLongOrNull() ?: return null
    return ConfirmedMediaRecord(
        confirmedAtMillis = timestamp,
        albumName = fields[1],
        sourcePath = fields[2],
        destinationPath = fields[3],
    )
}

private fun escapeConfirmedField(value: String): String = buildString {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '\t' -> append("\\t")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            else -> append(ch)
        }
    }
}

private fun splitConfirmedFields(line: String): List<String> {
    val fields = ArrayList<String>(4)
    val current = StringBuilder()
    var index = 0
    while (index < line.length) {
        val ch = line[index]
        when {
            ch == '\\' && index + 1 < line.length -> {
                when (line[index + 1]) {
                    '\\' -> current.append('\\')
                    't' -> current.append('\t')
                    'n' -> current.append('\n')
                    'r' -> current.append('\r')
                    else -> current.append(line[index + 1])
                }
                index += 2
            }
            ch == '\t' -> {
                fields.add(current.toString())
                current.setLength(0)
                index++
            }
            else -> {
                current.append(ch)
                index++
            }
        }
    }
    fields.add(current.toString())
    return fields
}
