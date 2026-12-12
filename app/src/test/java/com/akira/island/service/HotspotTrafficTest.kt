package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test

class HotspotTrafficTest {
    private val counter = HotspotCounter()
    private fun read(rx: Long, tx: Long, ms: Long, name: String = "swlan0") =
        counter.sample(mapOf(name to TrafficSnapshot(rx, tx, ms)))

    @Test fun directionsAreFromTheConnectedDevicesPerspective() {
        val first = read(100, 500, 1_000)!!
        assertEquals(600L, first.total)
        assertNull(first.downloadRate)
        val next = read(300, 2_500, 1_500)!!
        assertEquals(2_500L, next.download)
        assertEquals(300L, next.upload)
        assertEquals(4000.0, next.downloadRate!!, 0.001)
        assertEquals(400.0, next.uploadRate!!, 0.001)
        assertEquals(0.0, read(300, 2_500, 2_500)!!.downloadRate!!, 0.0)
    }

    @Test fun resetReplacementAndSleepNeverProduceSpikes() {
        read(1000, 3000, 2000)
        assertNull(read(1200, 0, 3000)!!.downloadRate)
        assertNull(read(1300, 100, 4000, "swlan1")!!.uploadRate)
        assertNull(read(1400, 200, 12000, "swlan1")!!.downloadRate)
        assertNull(read(1500, 300, 12000, "swlan1")!!.uploadRate)
    }

    @Test fun missingOrUnsupportedStatisticsAreUnknown() {
        assertNull(counter.sample(emptyMap()))
        assertNull(read(-1, 0, 10))
        assertNull(read(3, -1, 20))
        assertNull(read(0, 1, 30, ""))
        assertNull(read(Long.MAX_VALUE, 1, 50))
        assertNull(read(0, 0, 100)!!.uploadRate)
    }

    @Test fun moreThanOneWifiInterfaceIsSummed() {
        val usage = counter.sample(mapOf("swlan0" to TrafficSnapshot(25, 15, 10),
            "swlan1" to TrafficSnapshot(20, 30, 10)))!!
        assertEquals(90L, usage.total)
        assertEquals(45L, usage.download)
    }
}
