package io.github.tomio2480.voicememo

import org.junit.Assert.assertEquals
import org.junit.Test

class MicLabelsTest {

    private fun mic(kind: MicKind, productName: String = "", address: String = "") =
        InputMic(id = 1, kind = kind, productName = productName, address = address)

    @Test
    fun labelFor_本体マイクは取り付け位置を日本語で添える() {
        assertEquals("本体マイク（下）", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "bottom")))
        assertEquals("本体マイク（背面）", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "back")))
        assertEquals("本体マイク（上）", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "top")))
        assertEquals("本体マイク（前面）", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "front")))
        assertEquals("本体マイク（side）", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "side")))
        assertEquals("本体マイク", MicLabels.labelFor(mic(MicKind.BUILT_IN, address = "")))
    }

    @Test
    fun labelFor_外付けマイクは接続方式と製品名を表示する() {
        assertEquals(
            "有線ヘッドセット",
            MicLabels.labelFor(mic(MicKind.WIRED_HEADSET, productName = "Pixel 8"))
        )
        assertEquals("USB：Yeti", MicLabels.labelFor(mic(MicKind.USB, productName = "Yeti")))
        assertEquals(
            "Bluetooth：WH-1000XM5",
            MicLabels.labelFor(mic(MicKind.BLUETOOTH, productName = "WH-1000XM5"))
        )
        assertEquals(
            "Bluetooth LE：Buds",
            MicLabels.labelFor(mic(MicKind.BLUETOOTH_LE, productName = "Buds"))
        )
    }

    @Test
    fun labelFor_製品名が空なら接続方式だけを表示する() {
        assertEquals("USB マイク", MicLabels.labelFor(mic(MicKind.USB, productName = " ")))
        assertEquals("Bluetooth マイク", MicLabels.labelFor(mic(MicKind.BLUETOOTH, productName = "")))
        assertEquals(
            "Bluetooth LE マイク",
            MicLabels.labelFor(mic(MicKind.BLUETOOTH_LE, productName = ""))
        )
    }

    @Test
    fun labelsFor_同じ表示名が並ぶときは2台目以降に番号を付ける() {
        val mics = listOf(
            mic(MicKind.BUILT_IN),
            mic(MicKind.WIRED_HEADSET),
            mic(MicKind.BUILT_IN),
            mic(MicKind.BUILT_IN)
        )
        assertEquals(
            listOf("本体マイク", "有線ヘッドセット", "本体マイク 2", "本体マイク 3"),
            MicLabels.labelsFor(mics)
        )
    }
}
