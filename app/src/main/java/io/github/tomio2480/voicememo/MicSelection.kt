package io.github.tomio2480.voicememo

object MicSelection {

    /**
     * 保存しておいた key に一致するマイクを返す．
     * 保存が無い，または今は接続されていない場合は null（自動選択）を返す．
     */
    fun restore(savedKey: String?, available: List<InputMic>): InputMic? {
        if (savedKey == null) {
            return null
        }
        return available.firstOrNull { it.key == savedKey }
    }
}
