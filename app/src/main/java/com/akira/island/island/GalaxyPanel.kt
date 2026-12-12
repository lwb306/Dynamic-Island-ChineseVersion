package com.akira.island.island

import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.service.*
import java.util.Locale

private val muted = Color.White.copy(alpha = .68f)

@Composable
private fun GalaxySection(title: String, accent: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .085f), RoundedCornerShape(18.dp))
        .padding(horizontal = 15.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = accent, fontWeight = FontWeight.SemiBold.island, fontSize = 14.sp)
        content()
    }
}

@Composable
private fun Metric(label: String, reading: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        Text(reading, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f))
    }
}

@Composable
internal fun GalaxyPanel(s: IslandSettings, battery: BatteryInfo, scroll: ScrollState) {
    val context = LocalContext.current.applicationContext
    val locked by IslandBus.locked.collectAsState()
    val screen by IslandBus.screenOn.collectAsState()
    val visible by IslandBus.overlayVisible.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    // The outgoing page stays composed until its exit animation finishes.
    if (!s.galaxyPanel || locked || !screen || !visible || !expanded ||
        LocalIslandPreview.current || !GalaxyDevice.samsung) return
    val state by remember(context) { GalaxyTelemetry.readings(context) }.collectAsState(initial = null)
    val heat by GalaxyDevice.thermal.collectAsState()
    val link = state?.link
    val batteryColor = Color(0xFF78E5B0)
    val linkColor = Color(0xFF89C7FF)
    Column(Modifier.fillMaxWidth().verticalScroll(scroll, enabled = false),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GalaxySection("电量和充电", batteryColor) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(if (battery.level in 0..100) "${battery.level}%" else "—", color = Color.White,
                    fontWeight = FontWeight.SemiBold.island, fontSize = 25.sp)
                val source = when (battery.plugged) {
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_AC -> "有线供电"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "无线供电"
                    BatteryManager.BATTERY_PLUGGED_DOCK -> "充电底座"
                    else -> null
                }
                val status = when {
                    battery.plugged == 0 -> "电池供电"
                    battery.full -> "已充满"
                    battery.charging -> "充电"
                    else -> "未充电"
                }
                Text(listOfNotNull(source, status).joinToString(" · "), color = batteryColor, fontSize = 14.sp)
            }
            val readings = listOfNotNull(
                battery.temperatureC?.let { String.format(Locale.ROOT, "%.1f °C", it) },
                battery.voltageV?.let { String.format(Locale.ROOT, "%.2f V", it) },
                battery.currentMa?.takeUnless { battery.full }?.let { String.format(Locale.ROOT, "%.0f mA", it) })
            if (readings.isNotEmpty()) Text(readings.joinToString("   ·   "), color = Color.White, fontSize = 14.sp)
            battery.powerWatts?.takeUnless { battery.full }?.let {
                Metric("电池侧功率", String.format(Locale.ROOT, "%.1f W", it))
            }
            battery.remainingMs?.takeUnless { battery.full }?.let {
                Metric("预计充满还需", (if (battery.remainingApproximate) "≈ " else "") + formatDuration(it))
            }
            state?.protection?.let { Metric("电池保护",
                if (it) "开启" else "关闭") }
            heat?.let { Metric("系统发热状态", when (it) {
                0 -> "正常"
                1 -> "轻微"
                2 -> "中等"
                3 -> "严重"
                in 4..6 -> "临界"
                else -> "—"
            }) }
        }
        GalaxySection("全机网络", linkColor) {
            val connection = when (link?.kind) {
                "Mobile" -> "移动网络"
                "Ethernet" -> "有线网络"
                else -> link?.kind
            }
            val radio = listOfNotNull(connection, link?.frequency?.let(GalaxyTelemetry::wifiBand),
                link?.signal?.let { "$it dBm" }, link?.signalBars?.let { formatText("信号 {0}/4", it) })
            Text(radio.joinToString(" · ").ifEmpty { "—" }, color = Color.White, fontSize = 15.sp)
            link?.linkMbps?.let { Metric("Wi-Fi 协商速率", "$it Mbps") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("↓ " + (state?.rate?.incoming?.let(::hotspotSpeed) ?: "—"),
                    color = linkColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("↑ " + (state?.rate?.outgoing?.let(::hotspotSpeed) ?: "—"),
                    color = batteryColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
            }
            if (s.galaxyMobileUsage) {
                val totals by remember(context) { GalaxyTelemetry.mobileTotals(context) }.collectAsState(initial = null)
                Metric("今日移动流量", totals?.today?.let(::hotspotBytes) ?: "—")
                Metric("本月移动流量", totals?.month?.let(::hotspotBytes) ?: "—")
            }
        }
        GalaxySection("设备与工具", Color(0xFFCBB3FF)) {
            GalaxyTools(state?.audioType, state?.storageAvailable)
        }
    }
}
