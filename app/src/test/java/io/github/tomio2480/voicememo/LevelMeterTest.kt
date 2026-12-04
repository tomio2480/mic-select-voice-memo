package io.github.tomio2480.voicememo

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelMeterTest {

    @Test
    fun percent_振幅をマイナス60dBから0dBの範囲で0から100に割り当てる() {
        assertEquals(0, LevelMeter.percent(0))
        assertEquals(0, LevelMeter.percent(32))
        assertEquals(50, LevelMeter.percent(1036))
        assertEquals(100, LevelMeter.percent(32767))
    }

    @Test(expected = IllegalArgumentException::class)
    fun percent_負の振幅は不正な値として扱う() {
        LevelMeter.percent(-1)
    }
}
