package gay.fatty.skmedia.data

import java.io.File

sealed interface AlbumNameResult {
    data class Valid(val name: String, val segments: List<String>) : AlbumNameResult
    data class Invalid(val reason: String) : AlbumNameResult
}

/**
 * An album name like "ABCD" maps to nested directories "<root>/A/B/C/D": every code point of the
 * name becomes one directory level. Each segment is therefore a single character, which must not
 * be a path separator, a forbidden Windows/Android character, a control character, or ".".
 */
object AlbumNames {
    const val MAX_LENGTH = 48
    private const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"

    fun validate(raw: String): AlbumNameResult {
        val name = raw.trim()
        if (name.isEmpty()) return AlbumNameResult.Invalid("相册名不能为空")
        if (name.length > MAX_LENGTH) return AlbumNameResult.Invalid("相册名最多 $MAX_LENGTH 个字符")

        val segments = ArrayList<String>(name.length)
        var index = 0
        while (index < name.length) {
            val codePoint = name.codePointAt(index)
            index += Character.charCount(codePoint)
            if (codePoint == '.'.code) return AlbumNameResult.Invalid("相册名不能包含 .")
            if (Character.isISOControl(codePoint)) {
                return AlbumNameResult.Invalid("相册名不能包含控制字符")
            }
            val segment = String(Character.toChars(codePoint))
            if (FORBIDDEN_CHARACTERS.contains(segment)) {
                return AlbumNameResult.Invalid("相册名不能包含 / \\ : * ? \" < > |")
            }
            segments += segment
        }
        return AlbumNameResult.Valid(name, segments)
    }

    fun dirFor(root: File, segments: List<String>): File {
        var current = root
        for (segment in segments) {
            current = File(current, segment)
        }
        return current
    }

    fun dirFor(root: File, rawName: String): File? {
        val valid = validate(rawName) as? AlbumNameResult.Valid ?: return null
        return dirFor(root, valid.segments)
    }

    fun relativePath(segments: List<String>): String = segments.joinToString("/")
}
