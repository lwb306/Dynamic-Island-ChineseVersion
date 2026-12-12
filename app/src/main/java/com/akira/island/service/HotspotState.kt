package com.akira.island.service

/** No client identifiers are retained. null is an unavailable reading, never a guessed zero. */
data class HotspotStatus(val enabled: Boolean? = null, val clients: Int? = null) {
    init { require(clients == null || enabled == true && clients in 0..999) }
}

internal data class HotspotEvidence(val enabled: Boolean, val clients: Int? = null)
internal data class HotspotSnapshot(val key: String, val evidence: HotspotEvidence, val postedAt: Long)

private val samsungCount = Regex("NumOfClientsConnected[: ]+([0-9]{1,3})", RegexOption.IGNORE_CASE)
internal fun parseSamsungCount(line: String?): Int? =
    line?.let { samsungCount.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

internal object HotspotBroadcast {
    const val ACTION = "android.net.wifi.WIFI_AP_STATE_CHANGED"
    const val STATE = "wifi_state"
    const val MODE = "android.net.wifi.extra.WIFI_AP_MODE"
    private const val TETHERED = 1
    private const val DISABLED = 11
    private const val ENABLED = 13

    fun enabled(state: Int, mode: Int?): Boolean? {
        // Older vendors omit the mode. When present, exclude local-only access points.
        if (mode != null && mode != TETHERED) return null
        return when (state) {
            DISABLED -> false
            ENABLED -> true
            else -> null
        }
    }
}

/** Event-driven reconciliation; removing an Android notification does not prove hotspot Off. */
internal class HotspotTracker {
    private var tetheredWifi: Boolean? = null
    private var stationCount: Int? = null
    private var queriedCount: Int? = null
    private var broadcast: Boolean? = null
    private var broadcastAt = Long.MIN_VALUE
    private var lastOffAt = Long.MIN_VALUE
    private val notifications = linkedMapOf<String, HotspotSnapshot>()

    // Android 16 reports the current set even if the hotspot predates the service.
    // Once available, it takes priority over delayed broadcasts and saved notifications.
    fun tethering(enabled: Boolean, at: Long): HotspotStatus {
        tetheredWifi = enabled
        return broadcast(enabled, at)
    }

    fun broadcast(enabled: Boolean, at: Long): HotspotStatus {
        if (!enabled) {
            queriedCount = null
            stationCount = null
            lastOffAt = at
            notifications.clear()
        }
        broadcast = enabled
        broadcastAt = at
        return status()
    }

    fun broadcastUnavailable(): HotspotStatus {
        queriedCount = null
        stationCount = null
        tetheredWifi = null
        broadcast = null
        return status()
    }

    fun notification(snapshot: HotspotSnapshot): HotspotStatus {
        // Do not resurrect an old ongoing notification when the listener reconnects after Off.
        if (snapshot.postedAt <= lastOffAt) return status()
        if (!snapshot.evidence.enabled) {
            lastOffAt = snapshot.postedAt
            notifications.entries.removeAll { it.value.postedAt <= lastOffAt }
            if (snapshot.postedAt >= broadcastAt) broadcast = null
        }
        notifications.remove(snapshot.key)
        notifications[snapshot.key] = snapshot
        return status()
    }

    fun remove(key: String): HotspotStatus {
        notifications.remove(key)
        return status()
    }

    fun replace(snapshots: List<HotspotSnapshot>): HotspotStatus {
        notifications.clear()
        snapshots.sortedBy { it.postedAt }.forEach { notification(it) }
        return status()
    }

    fun stations(count: Int?): HotspotStatus {
        queriedCount = null
        stationCount = count?.takeIf { it in 0..999 && status().enabled == true }
        return status()
    }

    fun queried(count: Int?): HotspotStatus {
        queriedCount = count?.takeIf { it in 0..999 && status().enabled == true }
        return status()
    }

    fun status(): HotspotStatus {
        val newestAt = notifications.values.maxOfOrNull { it.postedAt }
        val latest = notifications.values.lastOrNull { it.postedAt == newestAt }
        val enabled = tetheredWifi ?: if (latest != null && (broadcast == null || latest.postedAt > broadcastAt))
            latest.evidence.enabled else broadcast
        if (enabled != true) {
            stationCount = null
            queriedCount = null
        }
        val clients = queriedCount ?: stationCount ?: latest?.takeIf { enabled == true && it.evidence.enabled }?.evidence?.clients
        return HotspotStatus(enabled, clients)
    }
}
