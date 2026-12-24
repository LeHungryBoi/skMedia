package gay.fatty.skmedia.data

import java.io.File

sealed interface AlbumNameResult {
    data class Valid(val name: String) : AlbumNameResult
    data class Invalid(val reason: String) : AlbumNameResult
}

/**
 * An album is a single folder directly under the album root, named exactly after the album:
 * "<root>/<album name>". Emoji, spaces and other valid filename characters stay in that one name.
 */
object AlbumNames {
    const val MAX_LENGTH = 48
    private const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"

    fun validate(raw: String): AlbumNameResult {
        val name = raw.trim()
        if (name.isEmpty()) return AlbumNameResult.Invalid("相册名不能为空")
        if (name.length > MAX_LENGTH) return AlbumNameResult.Invalid("相册名最多 $MAX_LENGTH 个字符")

        var index = 0
        while (index < name.length) {
            val codePoint = name.codePointAt(index)
            index += Character.charCount(codePoint)
            if (codePoint == '.'.code) return AlbumNameResult.Invalid("相册名不能包含 .")
            if (Character.isISOControl(codePoint)) {
                return AlbumNameResult.Invalid("相册名不能包含控制字符")
            }
            val character = String(Character.toChars(codePoint))
            if (FORBIDDEN_CHARACTERS.contains(character)) {
                return AlbumNameResult.Invalid("相册名不能包含 / \\ : * ? \" < > |")
            }
        }
        return AlbumNameResult.Valid(name)
    }

    fun dirFor(root: File, rawName: String): File? {
        val valid = validate(rawName) as? AlbumNameResult.Valid ?: return null
        return File(root, valid.name)
    }
}
