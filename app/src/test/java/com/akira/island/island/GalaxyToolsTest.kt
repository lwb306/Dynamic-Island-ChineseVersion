package com.akira.island.island

import android.media.AudioDeviceInfo
import com.akira.island.core.AlarmInfo
import com.akira.island.core.tr
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GalaxyToolsTest {
    @Test fun bluetoothLevelOnlyAppearsWhenValidAndApplicable() {
        for (type in listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER)) {
            assertEquals("Bluetooth · 0%", galaxyAudioText(type, 0))
            assertEquals("Bluetooth · 100%", galaxyAudioText(type, 100))
            for (missing in listOf(null, -1, 101)) assertEquals("Bluetooth", galaxyAudioText(type, missing))
        }
    }

    @Test fun routesNeverReuseBatteryFromAnOldHeadset() {
        assertEquals("USB", galaxyAudioText(AudioDeviceInfo.TYPE_USB_HEADSET, 92))
        assertEquals("HDMI", galaxyAudioText(AudioDeviceInfo.TYPE_HDMI_EARC, 88))
        assertEquals(tr("Динамик", "Speaker"), galaxyAudioText(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, 92))
        assertEquals(tr("Наушники", "Headphones"), galaxyAudioText(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, 88))
        assertEquals(tr("Громкость", "Volume panel"), galaxyAudioText(null, 21))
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
        assertEquals(tr("завтра", "tomorrow"), alarmDay(midnight, midnight - 60000))
        assertEquals(tr("сегодня", "today"), alarmDay(midnight + 60000, midnight))
    }
}
