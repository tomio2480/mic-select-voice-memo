package io.github.tomio2480.voicememo

/**
 * 画面に並べる入力マイク 1 台分の情報．
 *
 * @property id AudioDeviceInfo の id．接続し直すと変わる．
 * @property address 本体マイクでは取り付け位置，Bluetooth では機器のアドレス．
 */
data class InputMic(
    val id: Int,
    val kind: MicKind,
    val productName: String,
    val address: String,
) {
    /** 接続し直しても変わらない識別子．選択の保存に使う． */
    val key: String
        get() = "${kind.name}@$address"
}
