package io.github.tomio2480.voicememo

import android.media.AudioDeviceInfo

/**
 * 録音に使える入力デバイスの種類．
 *
 * @property needsCommunicationRoute Bluetooth のマイクは通話用の経路を
 *   確立しないと音が届かないため，その要否を表す．
 */
enum class MicKind(val needsCommunicationRoute: Boolean) {
    BUILT_IN(needsCommunicationRoute = false),
    WIRED_HEADSET(needsCommunicationRoute = false),
    USB(needsCommunicationRoute = false),
    BLUETOOTH(needsCommunicationRoute = true),
    BLUETOOTH_LE(needsCommunicationRoute = true)
}

object MicCatalog {

    /** AudioDeviceInfo の type 値をマイクの種類に変換する． */
    fun kindOf(deviceType: Int): MicKind? = when (deviceType) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> MicKind.BUILT_IN

        AudioDeviceInfo.TYPE_WIRED_HEADSET -> MicKind.WIRED_HEADSET

        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> MicKind.USB

        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> MicKind.BLUETOOTH

        AudioDeviceInfo.TYPE_BLE_HEADSET -> MicKind.BLUETOOTH_LE

        else -> null
    }
}
