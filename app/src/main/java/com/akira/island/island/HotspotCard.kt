package com.akira.island.island

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.service.HotspotStatus
import com.akira.island.service.HotspotTraffic
import com.akira.island.service.SamsungHotspot
import java.util.Locale

@Composable
internal fun HotspotDetails(status: HotspotStatus) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    Column(Modifier.semantics { contentDescription = "hotspot-card" }.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!locked && !LocalIslandPreview.current) HotspotTabs("hotspot")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WifiTethering, null, tint = Tints.Blue, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text(tr("Точка доступа", "Hotspot"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold.island)
        }
        Text(status.clients?.let { trf("Подключено устройств: {0}", "Connected devices: {0}", it) }
            ?: tr("Число подключённых устройств недоступно", "Connected device count is unavailable"),
            color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        if (!locked && !LocalIslandPreview.current && Build.VERSION.SDK_INT >= 36) HotspotStatistics()
        if (!locked) PillButton(Icons.Rounded.Settings, tr("Настройки точки доступа", "Hotspot settings")) {
            if (openHotspotSettings(context)) Controls.collapse()
            else Toast.makeText(context, tr("Не удалось открыть настройки сети", "Couldn't open network settings"), Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
internal fun HotspotTabs(selected: String, modifier: Modifier = Modifier) {
    val pages = LocalActivities.current.hotspotPages()
    if (pages.isEmpty()) return
    val haptic = rememberHaptic()
    val scroll = rememberScrollState()
    Row(modifier.fillMaxWidth().horizontalScroll(scroll, enabled = scroll.maxValue > 0).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (page in pages) {
            val title = when (page) {
                is Act.HotspotA -> tr("Точка доступа", "Hotspot")
                Act.Idle -> tr("Инструменты", "Quick tools")
                Act.Galaxy -> tr("Устройство", "Galaxy device")
                is Act.MediaA -> tr("Музыка", "Music")
                is Act.TimerA -> tr("Таймер", "Timer")
                is Act.StopwatchA -> tr("Секундомер", "Stopwatch")
                is Act.ChronoA -> page.c.recordingKind?.title ?: if (page.c.countDown)
                    tr("Системный таймер", "System timer") else tr("Системный секундомер", "System stopwatch")
                is Act.AlarmA -> tr("Будильник", "Alarm")
                is Act.InboxA -> tr("Сообщения", "Messages")
                is Act.ProgressA -> tr("Передача", "Transfers")
                is Act.LiveA -> tr("Активность", "Live activity")
                is Act.CallA -> tr("Звонок", "Call")
                is Act.TorchA -> tr("Фонарик", "Flashlight")
                is Act.ChargingA, is Act.PayA, is Act.NoticeA -> continue
            }
            val active = selected == page.id
            Box(Modifier.clip(CircleShape)
                .background(if (active) Tints.Blue.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f))
                .selectable(active, role = Role.Tab) {
                    if (!active) {
                        haptic()
                        Controls.expand(page.id)
                    }
                }.heightIn(min = 38.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(title, color = if (active) Color(0xFF99CDFF) else Color.White,
                    fontSize = 14.sp, fontWeight = FontWeight.Medium.island, maxLines = 1)
            }
        }
    }
}

@androidx.annotation.RequiresApi(36)
@Composable
private fun HotspotStatistics() {
    val names by HotspotTraffic.interfaces.collectAsState()
    val screen by IslandBus.screenOn.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val visible by IslandBus.overlayVisible.collectAsState()
    if (!screen || !expanded || !visible) return
    DisposableEffect(Unit) {
        SamsungHotspot.detailsVisible.value = true
        onDispose { SamsungHotspot.detailsVisible.value = false }
    }
    if (names.isEmpty()) return
    androidx.compose.runtime.key(names) {
        val stats by remember(names) { HotspotTraffic.observe(names) }.collectAsState(initial = null)
        val total = stats?.total?.let(::hotspotBytes) ?: "—"
        Text(trf("Трафик интерфейса: {0}", "Hotspot interface total: {0}", total),
            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold.island)
        val since = stats?.observedSince
        val transferred = stats?.observedBytes
        if (since != null && transferred != null) {
            val elapsed = com.akira.island.core.formatDuration(android.os.SystemClock.elapsedRealtime() - since)
            Text(trf("За {0} наблюдения · {1}", "Observed {0} · {1}", elapsed, hotspotBytes(transferred)),
                color = Color.LightGray, fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("↓ " + tr("Загрузка", "Download"), color = Tints.Blue, fontSize = 13.sp)
                Text(stats?.downloadRate?.let(::hotspotSpeed) ?: "—", color = Color.White, fontSize = 16.sp)
                Text(stats?.download?.let(::hotspotBytes) ?: "—", color = Color.LightGray, fontSize = 12.sp)
            }
            Column(Modifier.weight(1f)) {
                Text("↑ " + tr("Отправка", "Upload"), color = Tints.Green, fontSize = 13.sp)
                Text(stats?.uploadRate?.let(::hotspotSpeed) ?: "—", color = Color.White, fontSize = 16.sp)
                Text(stats?.upload?.let(::hotspotBytes) ?: "—", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}

internal fun hotspotSpeed(bytes: Double) = if (bytes < 1000) "${bytes.toLong()} B/s" else transferRateText(bytes)

internal fun hotspotBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> String.format(Locale.ROOT, "%.2f GB", bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_000_000.0)
    bytes >= 1000L -> String.format(Locale.ROOT, "%.1f KB", bytes / 1000.0)
    else -> "$bytes B"
}

private fun openHotspotSettings(context: Context): Boolean {
    // One UI routes TETHER_SETTINGS to a parent page, not the connected devices list.
    for (action in listOf("android.settings.WIFI_AP_SETTINGS", "android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val system = context.packageManager.resolveActivity(intent, PackageManager.MATCH_SYSTEM_ONLY) ?: continue
        intent.setClassName(system.activityInfo.packageName, system.activityInfo.name)
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
    }
    return false
}
