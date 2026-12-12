package com.akira.island.island

import android.media.AudioDeviceInfo
import com.akira.island.core.AlarmInfo
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GalaxyToolsTest {
    @Test fun bluetoothLevelOnlyAppearsWhenValidAndApplicable() {
        for (type in listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER)) {
            assertEquals("蓝牙 · 0%", galaxyAudioText(type, 0))
            assertEquals("蓝牙 · 100%", galaxyAudioText(type, 100))
            for (missing in listOf(null, -1, 101)) assertEquals("蓝牙", galaxyAudioText(type, missing))
        }
    }

    @Test fun routesNeverReuseBatteryFromAnOldHeadset() {
        assertEquals("USB", galaxyAudioText(AudioDeviceInfo.TYPE_USB_HEADSET, 92))
        assertEquals("HDMI", galaxyAudioText(AudioDeviceInfo.TYPE_HDMI_EARC, 88))
        assertEquals("扬声器", galaxyAudioText(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, 92))
        assertEquals("耳机", galaxyAudioText(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, 88))
        assertEquals("音量面板", galaxyAudioText(null, 21))
    }

    @Test fun unavailableOrExpiredAlarmUsesClockShortcut() {
        val alarm = AlarmInfo(2000L, null, null)
        assertNull(upcomingAlarm(null, 1000L))
        assertNull(upcomingAlarm(alarm, 2000L))
        assertNull(upcomingAlarm(alarm, 2001L))
        assertSame(alarm, upcomingAlarm(alarm, 1999L))
    }

    @Test fun nextAlarmUsesLocalDayAcrossMidnight() {
        val midnight = LocalDate.of(2026, 12, 12).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("明天", alarmDay(midnight, midnight - 60000))
        assertEquals("今天", alarmDay(midnight + 60000, midnight))
    }
}
