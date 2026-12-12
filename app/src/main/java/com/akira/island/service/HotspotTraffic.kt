package com.akira.island.service

import android.net.TrafficStats
import android.os.SystemClock
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

internal data class HotspotUsage(
    val download: Long, val upload: Long,
    val downloadRate: Double? = null, val uploadRate: Double? = null,
) {
    val total: Long get() = download + upload
}

/** Interface TX goes to hotspot clients (download). RX comes from clients (upload). */
internal class HotspotCounter {
    private var previous: Map<String, TrafficSnapshot>? = null

    fun sample(readings: Map<String, TrafficSnapshot>): HotspotUsage? {
        val last = previous
        previous = null
        if (readings.isEmpty()) return null
        var down = 0L
        var up = 0L
        var downRate = 0.0
        var upRate = 0.0
        var valid = last?.keys == readings.keys
        for ((name, now) in readings) {
            if (name.isBlank() || now.rx < 0 || now.tx < 0 || now.elapsed < 0) return null
            if (now.tx > Long.MAX_VALUE - down - up || now.rx > Long.MAX_VALUE - down - up - now.tx) return null
            down += now.tx
            up += now.rx
            val old = last?.get(name)
            if (old == null || now.elapsed - old.elapsed !in 1L..5_000L || now.rx < old.rx || now.tx < old.tx) {
                valid = false
            } else {
                downRate += (now.tx - old.tx) * 1000.0 / (now.elapsed - old.elapsed)
                upRate += (now.rx - old.rx) * 1000.0 / (now.elapsed - old.elapsed)
            }
        }
        previous = readings
        return HotspotUsage(down, up, downRate.takeIf { valid }, upRate.takeIf { valid })
    }
}

internal object HotspotTraffic {
    val interfaces = MutableStateFlow<Set<String>>(emptySet())

    // A cold flow: the expanded card is the only subscriber. Never use whole-phone totals.
    @RequiresApi(36)
    fun observe(names: Set<String>) = flow {
        val counter = HotspotCounter()
        while (names.isNotEmpty()) {
            val readings = runCatching {
                val time = SystemClock.elapsedRealtime()
                names.associateWith { TrafficSnapshot(TrafficStats.getRxBytes(it), TrafficStats.getTxBytes(it), time) }
            }.getOrDefault(emptyMap())
            emit(counter.sample(readings))
            delay(1_000L)
        }
    }.flowOn(Dispatchers.IO)
}
