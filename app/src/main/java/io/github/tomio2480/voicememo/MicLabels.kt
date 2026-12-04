package io.github.tomio2480.voicememo

object MicLabels {

    private const val BUILT_IN = "本体マイク"

    /** 本体マイクの address 値と，画面に出す位置名の対応． */
    private val builtInPositions = mapOf(
        "bottom" to "下",
        "back" to "背面",
        "top" to "上",
        "front" to "前面",
    )

    /** マイク 1 台分の表示名を返す． */
    fun labelFor(mic: InputMic): String = when (mic.kind) {
        MicKind.BUILT_IN -> builtInLabel(mic.address)
        MicKind.WIRED_HEADSET -> "有線ヘッドセット"
        MicKind.USB -> externalLabel("USB", mic.productName)
        MicKind.BLUETOOTH -> externalLabel("Bluetooth", mic.productName)
        MicKind.BLUETOOTH_LE -> externalLabel("Bluetooth LE", mic.productName)
    }

    private fun externalLabel(connection: String, productName: String): String {
        if (productName.isBlank()) {
            return "$connection マイク"
        }
        return "$connection：$productName"
    }

    /** 一覧用の表示名を返す．同名が続く場合は 2 台目以降に番号を付ける． */
    fun labelsFor(mics: List<InputMic>): List<String> {
        val seenCounts = mutableMapOf<String, Int>()
        return mics.map { mic ->
            val label = labelFor(mic)
            val count = seenCounts.getOrDefault(label, 0) + 1
            seenCounts[label] = count
            if (count == 1) label else "$label $count"
        }
    }

    private fun builtInLabel(address: String): String {
        if (address.isBlank()) {
            return BUILT_IN
        }
        val position = builtInPositions[address] ?: address
        return "$BUILT_IN（$position）"
    }
}
