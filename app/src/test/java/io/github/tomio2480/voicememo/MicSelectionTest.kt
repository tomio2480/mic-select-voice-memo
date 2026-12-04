package io.github.tomio2480.voicememo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MicSelectionTest {

    private val bottom =
        InputMic(id = 10, kind = MicKind.BUILT_IN, productName = "", address = "bottom")
    private val back =
        InputMic(id = 11, kind = MicKind.BUILT_IN, productName = "", address = "back")
    private val headset =
        InputMic(id = 12, kind = MicKind.WIRED_HEADSET, productName = "", address = "")

    @Test
    fun restore_接続し直してidが変わっても同じマイクを選び直す() {
        val savedKey = headset.copy(id = 99).key
        assertEquals(headset, MicSelection.restore(savedKey, listOf(bottom, back, headset)))
    }

    @Test
    fun restore_保存が無いか接続されていなければnullで自動選択を表す() {
        assertNull(MicSelection.restore(null, listOf(bottom, headset)))
        assertNull(MicSelection.restore(back.key, listOf(bottom, headset)))
        assertNull(MicSelection.restore(back.key, emptyList()))
    }
}
