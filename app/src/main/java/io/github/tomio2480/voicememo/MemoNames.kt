package io.github.tomio2480.voicememo

/** 名前として受け付けない理由． */
enum class InvalidName {
    EMPTY,
    FORBIDDEN_CHARACTER,
    TOO_LONG,
}

/** 名前変更ダイアログに入力された名前の検証結果． */
sealed interface RenameResult {
    data class Valid(val fileName: String) : RenameResult
    data class Invalid(val reason: InvalidName) : RenameResult
}

object MemoNames {

    private const val EXTENSION = ".m4a"

    /** 多くのファイルシステムで 1 つのファイル名に使える上限（UTF-8 のバイト数）． */
    private const val MAX_FILE_NAME_BYTES = 255

    /** Windows などのファイル名で使えない記号．PC へ移したときに困らないよう弾く． */
    const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"

    /** 入力された名前を検証し，保存に使うファイル名を返す． */
    fun validate(input: String): RenameResult {
        val trimmed = input.trim()
        val baseName = editableName(trimmed)
        if (baseName.isBlank()) {
            return RenameResult.Invalid(InvalidName.EMPTY)
        }
        if (trimmed.any { it in FORBIDDEN_CHARACTERS || it.isISOControl() }) {
            return RenameResult.Invalid(InvalidName.FORBIDDEN_CHARACTER)
        }
        val hasExtension = baseName != trimmed
        val fileName = if (hasExtension) trimmed else trimmed + EXTENSION
        if (fileName.toByteArray(Charsets.UTF_8).size > MAX_FILE_NAME_BYTES) {
            return RenameResult.Invalid(InvalidName.TOO_LONG)
        }
        return RenameResult.Valid(fileName)
    }

    /** 名前変更の入力欄に最初から入れておく名前．拡張子 .m4a は除く． */
    fun editableName(fileName: String): String {
        if (!fileName.endsWith(EXTENSION, ignoreCase = true)) {
            return fileName
        }
        return fileName.dropLast(EXTENSION.length)
    }
}
