package io.github.tomio2480.voicememo

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicCatalogTest {

    @Test
    fun kindOf_録音に使える入力デバイスを種類ごとに分類する() {
        assertEquals(MicKind.BUILT_IN, MicCatalog.kindOf(AudioDeviceInfo.TYPE_BUILTIN_MIC))
        assertEquals(MicKind.WIRED_HEADSET, MicCatalog.kindOf(AudioDeviceInfo.TYPE_WIRED_HEADSET))
        assertEquals(MicKind.USB, MicCatalog.kindOf(AudioDeviceInfo.TYPE_USB_HEADSET))
        assertEquals(MicKind.USB, MicCatalog.kindOf(AudioDeviceInfo.TYPE_USB_DEVICE))
        assertEquals(MicKind.USB, MicCatalog.kindOf(AudioDeviceInfo.TYPE_USB_ACCESSORY))
        assertEquals(MicKind.BLUETOOTH, MicCatalog.kindOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO))
        assertEquals(MicKind.BLUETOOTH_LE, MicCatalog.kindOf(AudioDeviceInfo.TYPE_BLE_HEADSET))
    }

    @Test
    fun kindOf_通話回線やシステム内部の入力は対象外にする() {
        assertNull(MicCatalog.kindOf(AudioDeviceInfo.TYPE_TELEPHONY))
        assertNull(MicCatalog.kindOf(AudioDeviceInfo.TYPE_REMOTE_SUBMIX))
        assertNull(MicCatalog.kindOf(AudioDeviceInfo.TYPE_FM_TUNER))
        assertNull(MicCatalog.kindOf(AudioDeviceInfo.TYPE_HDMI))
    }

    @Test
    fun needsCommunicationRoute_Bluetooth系だけが通話用経路の確立を必要とする() {
        assertTrue(MicKind.BLUETOOTH.needsCommunicationRoute)
        assertTrue(MicKind.BLUETOOTH_LE.needsCommunicationRoute)
        assertFalse(MicKind.BUILT_IN.needsCommunicationRoute)
        assertFalse(MicKind.WIRED_HEADSET.needsCommunicationRoute)
        assertFalse(MicKind.USB.needsCommunicationRoute)
    }
}
