package io.github.tomio2480.voicememo

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStateTest {

    @Test
    fun toggled_再生中なら一時停止に一時停止中なら再生に切り替える() {
        assertEquals(PlaybackState.PAUSED, PlaybackState.PLAYING.toggled())
        assertEquals(PlaybackState.PLAYING, PlaybackState.PAUSED.toggled())
    }
}
