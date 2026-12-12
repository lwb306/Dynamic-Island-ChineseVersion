package com.akira.island.service

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.akira.island.core.NetworkRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.time.ZonedDateTime

internal data class GalaxyLink(
    val kind: String = "—", val frequency: Int? = null, val signal: Int? = null,
    val linkMbps: Int? = null, val signalBars: Int? = null,
)
internal data class GalaxySnapshot(
    val link: GalaxyLink?, val rate: NetworkRate?, val audioType: Int?, val protection: Boolean?,
    val storageAvailable: Long? = null,
)
internal data class MobileTotals(val today: Long?, val month: Long?)

internal object GalaxyTelemetry {
    fun wifiBand(mhz: Int): String? = when (mhz) {
        in 2400..2500 -> "2.4 GHz"
        in 4900..5924 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        else -> null
    }

    fun radio(type: Int): String? = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
        TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_HSPAP -> "3G"
        TelephonyManager.NETWORK_TYPE_GPRS, TelephonyManager.NETWORK_TYPE_EDGE -> "2G"
        else -> null
    }

    private fun network(context: Context): GalaxyLink? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return null) ?: return null
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> GalaxyLink("VPN")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                val wifi = if (Build.VERSION.SDK_INT >= 31) caps.transportInfo as? WifiInfo else null
                GalaxyLink("Wi-Fi", wifi?.frequency?.takeIf { it > 0 },
                    wifi?.rssi?.takeIf { it in -126..-1 }, wifi?.linkSpeed?.takeIf { it > 0 })
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val tel = context.getSystemService(TelephonyManager::class.java)
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                    PackageManager.PERMISSION_GRANTED
                val type = if (granted) runCatching { tel?.dataNetworkType?.let(::radio) }.getOrNull() else null
                val bars = if (granted && Build.VERSION.SDK_INT >= 28)
                    runCatching { tel?.signalStrength?.level?.takeIf { it in 0..4 } }.getOrNull() else null
                GalaxyLink(type ?: "Mobile", signalBars = bars)
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> GalaxyLink("Ethernet")
            else -> GalaxyLink()
        }
    }

    private fun output(context: Context): Int? {
        if (Build.VERSION.SDK_INT < 33) return null
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        val music = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        return audio.getAudioDevicesForAttributes(music).singleOrNull()?.type
    }

    // Collected only by the visible, unlocked device page. No IPs, SSIDs, device names or SIM IDs.
    fun readings(context: Context) = flow {
        val counter = NetworkRateCounter(hideQuiet = false)
        var snapshot = GalaxySnapshot(null, null, null, null)
        var pass = 0
        while (true) {
            if (pass++ % 4 == 0) {
                snapshot = GalaxySnapshot(runCatching { network(context) }.getOrNull(), null,
                    runCatching { output(context) }.getOrNull(), runCatching {
                        Settings.Global.getInt(context.contentResolver, "protect_battery", -1)
                            .takeIf { it in 0..4 }?.let { it != 0 }
                    }.getOrNull(), runCatching {
                        StatFs(Environment.getDataDirectory().path).availableBytes.takeIf { it >= 0 }
                    }.getOrNull())
            }
            val rate = runCatching { counter.sample(TrafficStats.getTotalRxBytes(), TrafficStats.getTotalTxBytes(),
                SystemClock.elapsedRealtime()) }.getOrNull()
            emit(snapshot.copy(rate = rate))
            delay(1000L)
        }
    }.flowOn(Dispatchers.IO)

    @Suppress("DEPRECATION")
    fun usageAllowed(context: Context) = runCatching {
        val ops = context.getSystemService(AppOpsManager::class.java)
        ops?.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
            AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun starts(now: ZonedDateTime): Pair<Long, Long> {
        val date = now.toLocalDate()
        return date.atStartOfDay(now.zone).toInstant().toEpochMilli() to
            date.withDayOfMonth(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
    }

    @Suppress("DEPRECATION")
    fun mobileTotals(context: Context) = flow {
        while (usageAllowed(context)) {
            val manager = runCatching { context.getSystemService(NetworkStatsManager::class.java) }.getOrNull() ?: break
            val now = ZonedDateTime.now()
            val (day, month) = starts(now)
            fun bytes(start: Long): Long? = runCatching {
                val total = manager.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null,
                    start, now.toInstant().toEpochMilli()) ?: return@runCatching null
                if (total.rxBytes < 0 || total.txBytes < 0) null else Math.addExact(total.rxBytes, total.txBytes)
            }.getOrNull()
            val today = bytes(day)
            emit(MobileTotals(today, if (day == month) today else bytes(month)))
            delay(60_000L)
        }
        emit(null)
    }.flowOn(Dispatchers.IO)
}
