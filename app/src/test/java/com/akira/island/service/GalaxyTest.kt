package com.akira.island.service

import android.telephony.TelephonyManager
import com.akira.island.core.BatteryInfo
import com.akira.island.data.SideSwipe
import com.akira.island.island.*
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class GalaxyTest {
    @Test fun penReadsStickyWithoutToastThenOnlyRealChanges() {
        val state = PenState()
        assertFalse(state.changed(null, false))
        assertFalse(state.changed(true, true))
        assertFalse(state.changed(true, false))
        assertTrue(state.changed(false, false))
        assertFalse(state.changed(null, false))
        assertFalse(state.changed(false, false))
        assertTrue(state.changed(true, false))
    }

    @Test fun batteryAndRadioValidation() {
        assertNull(BatteryReadings.temperatureC(Int.MIN_VALUE))
        assertNull(BatteryReadings.temperatureC(5000))
        assertEquals(27.5f, BatteryReadings.temperatureC(275))
        assertEquals("2.4 GHz", GalaxyTelemetry.wifiBand(2437))
        assertEquals("5 GHz", GalaxyTelemetry.wifiBand(5180))
        assertEquals("6 GHz", GalaxyTelemetry.wifiBand(6115))
        assertNull(GalaxyTelemetry.wifiBand(-1))
        assertEquals("5G", GalaxyTelemetry.radio(TelephonyManager.NETWORK_TYPE_NR))
        assertEquals("LTE", GalaxyTelemetry.radio(TelephonyManager.NETWORK_TYPE_LTE))
        assertNull(GalaxyTelemetry.radio(0))
    }

    @Test fun usageWindowsUseLocalCalendarBoundaries() {
        val now = ZonedDateTime.parse("2026-12-12T08:00:00+08:00[Asia/Shanghai]")
        val starts = GalaxyTelemetry.starts(now)
        assertEquals(now.minusHours(8).toInstant().toEpochMilli(), starts.first)
        assertEquals(now.minusDays(11).minusHours(8).toInstant().toEpochMilli(), starts.second)
    }

    @Test fun idleSpeedDiffersFromAnUnknownReading() {
        val rate = NetworkRateCounter(hideQuiet = false)
        assertNull(rate.sample(-1, 12, 1000))
        assertNull(rate.sample(12, 10, 2000))
        assertEquals(0.0, rate.sample(12, 10, 3000)!!.incoming, 0.01)
        assertEquals(90.0, rate.sample(12, 100, 4000)!!.outgoing, 0.01)
        assertNull(rate.sample(11, 110, 5000))
    }

    @Test fun nowBarFieldsAreLimitedAndProgressCannotOverflow() {
        val labels = OneUiActivity.texts {
            when (it.substringAfterLast('.')) {
                "chipExpandedText" -> " 00:23 "
                "nowbarPrimaryInfo" -> "00:23"
                "primaryInfo" -> "300米后右转"
                "secondaryInfo" -> "x".repeat(257)
                else -> error("Unexpected field")
            }
        }
        assertEquals(listOf("00:23", "300米后右转"), labels)
        assertEquals(23 to 100, OneUiActivity.progress(23, 100))
        assertNull(OneUiActivity.progress(100, 100))
        assertNull(OneUiActivity.progress(-1, 100))
        assertNull(OneUiActivity.progress(0, 0))
    }

    @Test fun headsetDoesNotGuessWhenSeveralDevicesAreConnected() {
        val tracker = HeadsetBatteryTracker()
        tracker.battery("a", 80)
        assertNull(tracker.singleConnectedLevel())
        tracker.connect("a", 1)
        assertEquals(80, tracker.singleConnectedLevel())
        tracker.connect("b", 2)
        assertNull(tracker.singleConnectedLevel())
        tracker.disconnect("b")
        assertEquals(80, tracker.singleConnectedLevel())
        tracker.invalidateAll()
        assertNull(tracker.singleConnectedLevel())
    }

    @Test fun observationStartsWithoutCountingPreviousInterfaceTraffic() {
        val start = HotspotBaseline(100, mapOf("swlan0" to TrafficSnapshot(5000, 6000, 100)))
        fun sample(rx: Long, tx: Long, key: String = "swlan0") =
            start.transferred(mapOf(key to TrafficSnapshot(rx, tx, 200)))
        assertEquals(0L, sample(5000, 6000))
        assertEquals(600L, sample(5100, 6500))
        assertNull(sample(0, 6500))
        assertNull(sample(6000, 7000, "wlan0"))
        assertNull(sample(Long.MAX_VALUE, Long.MAX_VALUE))
    }

    @Test fun deviceTabIsReachableWithOrWithoutHotspot() {
        val device = Act.Galaxy
        val hotspot = Act.HotspotA(HotspotStatus(true, 1))
        assertEquals(listOf(Act.Idle, device), listOf(device).hotspotPages())
        val cards = listOf(Act.ChargingA(BatteryInfo(80)), hotspot, device)
        assertEquals(listOf(hotspot, Act.Idle, device), cards.hotspotPages())
        assertEquals(CardDestination("galaxy", true), cardSwipe(hotspot, cards, true, SideSwipe.ACTIVITIES, false))
        assertEquals(device, primaryWithPendingAlarm(cards.withSelectedCard(device.id), true, device.id))
    }
}
