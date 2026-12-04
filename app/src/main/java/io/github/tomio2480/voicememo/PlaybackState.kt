package io.github.tomio2480.voicememo

/** 再生パネルに表示している録音の再生状態．再生していないときは状態を持たない（null）． */
enum class PlaybackState {
    PLAYING,
    PAUSED,
    ;

    /** 一時停止ボタンを押したあとの状態． */
    fun toggled(): PlaybackState = when (this) {
        PLAYING -> PAUSED
        PAUSED -> PLAYING
    }
}
