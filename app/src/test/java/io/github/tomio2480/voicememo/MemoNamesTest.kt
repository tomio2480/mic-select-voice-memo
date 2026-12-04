package io.github.tomio2480.voicememo

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoNamesTest {

    @Test
    fun validate_入力した名前に拡張子m4aを付けたファイル名を返す() {
        assertEquals(RenameResult.Valid("会議メモ.m4a"), MemoNames.validate("会議メモ"))
    }

    @Test
    fun validate_前後の空白を除き拡張子を自分で書いた場合は重ねない() {
        assertEquals(RenameResult.Valid("会議メモ.m4a"), MemoNames.validate("  会議メモ  "))
        assertEquals(RenameResult.Valid("会議メモ.m4a"), MemoNames.validate("会議メモ.m4a"))
        assertEquals(RenameResult.Valid("会議メモ.M4A"), MemoNames.validate("会議メモ.M4A"))
    }

    @Test
    fun validate_空の名前は受け付けない() {
        assertEquals(RenameResult.Invalid(InvalidName.EMPTY), MemoNames.validate(""))
        assertEquals(RenameResult.Invalid(InvalidName.EMPTY), MemoNames.validate("   "))
        assertEquals(RenameResult.Invalid(InvalidName.EMPTY), MemoNames.validate(".m4a"))
    }

    @Test
    fun validate_PCで使えない記号や制御文字を含む名前は受け付けない() {
        val forbidden = RenameResult.Invalid(InvalidName.FORBIDDEN_CHARACTER)
        for (c in listOf("/", "\\", ":", "*", "?", "\"", "<", ">", "|", "\n", "\t")) {
            assertEquals("文字 [$c]", forbidden, MemoNames.validate("メモ${c}1"))
        }
        assertEquals(
            RenameResult.Valid("2026-12-04 打ち合わせ（1）.m4a"),
            MemoNames.validate("2026-12-04 打ち合わせ（1）")
        )
    }

    @Test
    fun validate_拡張子込みで255バイトを超える名前は受け付けない() {
        assertEquals(
            RenameResult.Valid("a".repeat(251) + ".m4a"),
            MemoNames.validate("a".repeat(251))
        )
        assertEquals(
            RenameResult.Invalid(InvalidName.TOO_LONG),
            MemoNames.validate("a".repeat(252))
        )
        // 日本語は UTF-8 で 1 文字 3 バイト．83 文字 + 拡張子で 253 バイト，84 文字で 256 バイト．
        assertEquals(
            RenameResult.Valid("あ".repeat(83) + ".m4a"),
            MemoNames.validate("あ".repeat(83))
        )
        assertEquals(RenameResult.Invalid(InvalidName.TOO_LONG), MemoNames.validate("あ".repeat(84)))
    }

    @Test
    fun editableName_入力欄に出す名前は拡張子m4aを除く() {
        assertEquals("memo_20261204_090507", MemoNames.editableName("memo_20261204_090507.m4a"))
        assertEquals("会議", MemoNames.editableName("会議.M4A"))
        assertEquals("会議.mp3", MemoNames.editableName("会議.mp3"))
    }
}
