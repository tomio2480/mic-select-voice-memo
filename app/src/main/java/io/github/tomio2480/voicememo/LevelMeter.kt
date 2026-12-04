package io.github.tomio2480.voicememo

import kotlin.math.log10
import kotlin.math.roundToInt

/** MediaRecorder.getMaxAmplitude() の値を入力レベル表示用の割合に変換する． */
object LevelMeter {

    /** 16 bit PCM の最大振幅． */
    private const val FULL_SCALE = 32767.0

    /** これより小さい音は 0% として扱う下限（dBFS）． */
    private const val FLOOR_DB = -60.0

    fun percent(maxAmplitude: Int): Int {
        require(maxAmplitude >= 0) { "振幅が負の値です: $maxAmplitude" }
        if (maxAmplitude == 0) {
            return 0
        }
        val db = 20 * log10(maxAmplitude / FULL_SCALE)
        return ((db - FLOOR_DB) / -FLOOR_DB * 100).roundToInt().coerceIn(0, 100)
    }
}
