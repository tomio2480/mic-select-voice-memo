package io.github.tomio2480.voicememo

import android.media.AudioDeviceInfo
import android.media.AudioManager

/** 画面表示用の InputMic に変換する．録音に使えない入力なら null を返す． */
fun AudioDeviceInfo.toInputMic(): InputMic? {
    val kind = MicCatalog.kindOf(type) ?: return null
    return InputMic(id = id, kind = kind, productName = productName.toString(), address = address)
}

/** いま接続されている，録音に使えるマイクの一覧． */
fun AudioManager.inputMics(): List<InputMic> =
    getDevices(AudioManager.GET_DEVICES_INPUTS).mapNotNull { it.toInputMic() }
