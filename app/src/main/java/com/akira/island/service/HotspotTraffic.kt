package com.akira.island.service

import android.net.TrafficStats
import android.os.SystemClock
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo

internal data class HotspotUsage(
    val download: Long, val upload: Long,
    val downloadRate: Double? = null, val uploadRate: Double? = null,
    val observedBytes: Long? = null, val observedSince: Long? = null,
) {
    val total: Long get() = download + upload
}

/** Observation may begin after tethering started, so this is not the full hotspot session. */
internal data class HotspotBaseline(val since: Long, val values: Map<String, TrafficSnapshot>) {
    fun transferred(now: Map<String, TrafficSnapshot>): Long? {
        if (values.isEmpty() || values.keys != now.keys) return null
        var total = 0L
        for ((name, start) in values) {
            val end = now.getValue(name)
            if (start.rx < 0 || start.tx < 0 || end.rx < start.rx || end.tx < start.tx || end.elapsed < start.elapsed)
                return null
            for (delta in listOf(end.rx - start.rx, end.tx - start.tx)) {
                if (delta > Long.MAX_VALUE - total) return null
                total += delta
            }
        }
        return total
    }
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
    private val baseline = MutableStateFlow<HotspotBaseline?>(null)

    @RequiresApi(36)
    private fun read(names: Set<String>): Map<String, TrafficSnapshot> = runCatching {
        val time = SystemClock.elapsedRealtime()
        names.associateWith { TrafficSnapshot(TrafficStats.getRxBytes(it), TrafficStats.getTxBytes(it), time) }
    }.getOrDefault(emptyMap())

    // One initial sample per Wi-Fi interface set. No background interval or stored history.
    @RequiresApi(36)
    fun trackStart() = IslandBus.scope.launch {
        try {
            combine(interfaces, SettingsRepo.state) { names, s ->
                if (s.enabled && s.evHotspot) names else emptySet()
            }.distinctUntilChanged().collectLatest { names ->
                baseline.value = null
                if (names.isNotEmpty()) {
                    val initial = withContext(Dispatchers.IO) { read(names) }
                    initial.values.firstOrNull()?.let { baseline.value = HotspotBaseline(it.elapsed, initial) }
                }
            }
        } finally { baseline.value = null }
    }

    // A cold flow: the expanded card is the only subscriber. Never use whole-phone totals.
    @RequiresApi(36)
    fun observe(names: Set<String>) = flow {
        val counter = HotspotCounter()
        while (names.isNotEmpty()) {
            val start = baseline.value
            val readings = read(names)
            val usage = counter.sample(readings)
            val observed = start?.transferred(readings)
            if (start != null && observed == null && usage != null && start.values.keys == names) {
                baseline.compareAndSet(start, HotspotBaseline(readings.values.first().elapsed, readings))
            }
            emit(usage?.copy(observedBytes = observed, observedSince = start?.since))
            delay(1_000L)
        }
    }.flowOn(Dispatchers.IO)
}
