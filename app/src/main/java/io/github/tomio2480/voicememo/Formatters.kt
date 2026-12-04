package io.github.tomio2480.voicememo

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    private val fileNameTimestamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    /** 録音ファイル名．並べたときに日時順になるよう年から秒までを数字で並べる． */
    fun recordingFileName(startedAt: LocalDateTime): String =
        "memo_${startedAt.format(fileNameTimestamp)}.m4a"

    /** 経過時間を「分:秒」，1 時間以上なら「時:分:秒」で表す． */
    fun elapsed(millis: Long): String {
        require(millis >= 0) { "経過時間が負の値です: $millis" }
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = totalSeconds % 3600 / 60
        val seconds = totalSeconds % 60
        if (hours == 0L) {
            return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
        return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    }

    /** 再生中の位置を「位置 / 全体の長さ」で表す． */
    fun playbackPosition(positionMillis: Long, durationMillis: Long): String =
        "${elapsed(positionMillis)} / ${elapsed(durationMillis)}"
}
