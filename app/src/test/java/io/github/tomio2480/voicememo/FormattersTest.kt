package io.github.tomio2480.voicememo

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun recordingFileName_録音開始日時を秒まで含めたm4aファイル名にする() {
        val startedAt = LocalDateTime.of(2026, 12, 4, 9, 5, 7)
        assertEquals("memo_20261204_090507.m4a", Formatters.recordingFileName(startedAt))
    }

    @Test
    fun elapsed_1時間未満は分と秒で1時間以上は時も表示する() {
        assertEquals("0:00", Formatters.elapsed(0))
        assertEquals("0:05", Formatters.elapsed(5_999))
        assertEquals("12:34", Formatters.elapsed((12 * 60 + 34) * 1000L))
        assertEquals("59:59", Formatters.elapsed((59 * 60 + 59) * 1000L))
        assertEquals("1:00:00", Formatters.elapsed(60 * 60 * 1000L))
        assertEquals("10:02:03", Formatters.elapsed(((10 * 60 + 2) * 60 + 3) * 1000L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun elapsed_負の時間は不正な値として扱う() {
        Formatters.elapsed(-1)
    }

    @Test
    fun playbackPosition_再生位置と全体の長さを並べて表示する() {
        assertEquals("0:12 / 3:45", Formatters.playbackPosition(12_000, (3 * 60 + 45) * 1000L))
        assertEquals(
            "59:59 / 1:02:03",
            Formatters.playbackPosition(
                (59 * 60 + 59) * 1000L,
                ((60 + 2) * 60 + 3) * 1000L
            )
        )
    }
}
