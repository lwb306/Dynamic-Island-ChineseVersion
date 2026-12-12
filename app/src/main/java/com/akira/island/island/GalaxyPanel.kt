package com.akira.island.island

import android.media.AudioDeviceInfo
import android.os.BatteryManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
internal fun GalaxyPanel(s: IslandSettings, battery: BatteryInfo) {
    val context = LocalContext.current.applicationContext
    val locked by IslandBus.locked.collectAsState()
    val screen by IslandBus.screenOn.collectAsState()
    val visible by IslandBus.overlayVisible.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val page by IslandBus.focus.collectAsState()
    if (!s.galaxyPanel || locked || !screen || !visible || !expanded || page != Act.Galaxy.id ||
        LocalIslandPreview.current || !GalaxyDevice.samsung) return
    val state by remember(context) { GalaxyTelemetry.readings(context) }.collectAsState(initial = null)
    val heat by GalaxyDevice.thermal.collectAsState()
    val pen by GalaxyDevice.inserted.collectAsState()
    val level by GalaxyDevice.headsetLevel.collectAsState()
    val link = state?.link
    val output = state?.audioType
    val batteryColor = Color(0xFF78E5B0)
    val linkColor = Color(0xFF89C7FF)
    val hasPen = remember(context) { GalaxyDevice.hasPen(context) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HotspotTabs(Act.Galaxy.id)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GalaxySection(tr("Батарея", "Battery and charging"), batteryColor) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(if (battery.level in 0..100) "${battery.level}%" else "—", color = Color.White,
                        fontWeight = FontWeight.SemiBold.island, fontSize = 25.sp)
                    val source = when (battery.plugged) {
                        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                        BatteryManager.BATTERY_PLUGGED_AC -> tr("Кабель", "Wired")
                        BatteryManager.BATTERY_PLUGGED_WIRELESS -> tr("Беспроводная", "Wireless")
                        BatteryManager.BATTERY_PLUGGED_DOCK -> tr("Док", "Dock")
                        else -> null
                    }
                    val status = when {
                        battery.plugged == 0 -> tr("От батареи", "On battery")
                        battery.full -> tr("Заряжено", "Fully charged")
                        battery.charging -> tr("Зарядка", "Charging")
                        else -> tr("Без зарядки", "Not charging")
                    }
                    Text(listOfNotNull(source, status).joinToString(" · "), color = batteryColor, fontSize = 14.sp)
                }
                val readings = listOfNotNull(
                    battery.temperatureC?.let { String.format(Locale.ROOT, "%.1f °C", it) },
                    battery.voltageV?.let { String.format(Locale.ROOT, "%.2f V", it) },
                    battery.currentMa?.takeUnless { battery.full }?.let { String.format(Locale.ROOT, "%.0f mA", it) })
                if (readings.isNotEmpty()) Text(readings.joinToString("   ·   "), color = Color.White, fontSize = 14.sp)
                battery.powerWatts?.takeUnless { battery.full }?.let {
                    Metric(tr("На батарее", "Battery input"), String.format(Locale.ROOT, "%.1f W", it))
                }
                battery.remainingMs?.takeUnless { battery.full }?.let {
                    Metric(tr("До полной зарядки", "Time to full"), (if (battery.remainingApproximate) "≈ " else "") + formatDuration(it))
                }
                state?.protection?.let { Metric(tr("Защита батареи", "Battery protection"),
                    if (it) tr("Вкл", "On") else tr("Выкл", "Off")) }
                heat?.let { Metric(tr("Нагрев системы", "Thermal status"), when (it) {
                    0 -> tr("Норма", "Normal")
                    1 -> tr("Низкий", "Light")
                    2 -> tr("Умеренный", "Moderate")
                    3 -> tr("Высокий", "Severe")
                    in 4..6 -> tr("Критический", "Critical")
                    else -> "—"
                }) }
            }
            GalaxySection(tr("Сеть устройства", "Device network"), linkColor) {
                val connection = if (link?.kind == "Mobile") tr("Мобильная сеть", "Mobile network") else link?.kind
                val radio = listOfNotNull(connection, link?.frequency?.let(GalaxyTelemetry::wifiBand),
                    link?.signal?.let { "$it dBm" }, link?.signalBars?.let { trf("Сигнал {0}/4", "Signal {0}/4", it) })
                Text(radio.joinToString(" · ").ifEmpty { "—" }, color = Color.White, fontSize = 15.sp)
                link?.linkMbps?.let { Metric(tr("Канал Wi-Fi", "Wi-Fi link"), "$it Mbps") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("↓ " + (state?.rate?.incoming?.let(::hotspotSpeed) ?: "—"),
                        color = linkColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("↑ " + (state?.rate?.outgoing?.let(::hotspotSpeed) ?: "—"),
                        color = batteryColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
                }
                if (s.galaxyMobileUsage) {
                    val totals by remember(context) { GalaxyTelemetry.mobileTotals(context) }.collectAsState(initial = null)
                    Metric(tr("Сегодня · мобильная", "Mobile today"), totals?.today?.let(::hotspotBytes) ?: "—")
                    Metric(tr("Месяц · мобильная", "Mobile this month"), totals?.month?.let(::hotspotBytes) ?: "—")
                }
            }
            GalaxySection(tr("Устройства", "Connections"), Color(0xFFCBB3FF)) {
                Metric(tr("Модель", "Model"), Build.MODEL)
                if (hasPen) Metric("S Pen", when (pen) {
                    true -> tr("Вставлено", "Pen inserted")
                    false -> tr("Извлечено", "Pen removed")
                    null -> tr("Ожидание", "Awaiting pen event")
                })
                val bluetooth = output == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || output == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    output == AudioDeviceInfo.TYPE_BLE_SPEAKER || output == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                val route = when {
                    bluetooth -> listOfNotNull("Bluetooth", level?.let { "$it%" }).joinToString(" · ")
                    output == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> tr("Динамик", "Speaker")
                    output == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || output == AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                        tr("Наушники", "Headphones")
                    output == AudioDeviceInfo.TYPE_USB_HEADSET || output == AudioDeviceInfo.TYPE_USB_DEVICE -> "USB"
                    else -> null
                }
                if (route != null) Metric(tr("Аудиовыход", "Audio output"), route)
            }
        }
    }
}
