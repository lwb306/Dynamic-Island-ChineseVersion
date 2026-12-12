package com.akira.island.island

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.provider.AlarmClock
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.AlarmInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.service.GalaxyDevice

internal fun galaxyAudioText(type: Int?, level: Int?): String = when (type) {
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER ->
        if (level != null && level in 0..100) "Bluetooth · $level%" else "Bluetooth"
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> tr("Динамик", "Speaker")
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> tr("Наушники", "Headphones")
    AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"
    AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI"
    else -> tr("Громкость", "Volume panel")
}

internal fun upcomingAlarm(alarm: AlarmInfo?, now: Long) = alarm?.takeIf { it.triggerAt > now }

private fun deviceSettings(action: String) = Intent(action).setPackage("com.android.settings")

private fun openTool(context: Context, vararg intents: Intent) {
    val opened = intents.any { intent ->
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
    if (opened) Controls.collapse()
    else Toast.makeText(context, tr("Экран недоступен", "Screen unavailable"), Toast.LENGTH_SHORT).show()
}

private data class DeviceTool(
    val title: String, val value: String, val icon: ImageVector, val tint: Color, val open: () -> Unit,
)

@Composable
internal fun GalaxyTools(audioType: Int?, storageAvailable: Long?) {
    val context = LocalContext.current
    val hasPen = remember(context) { GalaxyDevice.hasPen(context) }
    val pen by GalaxyDevice.inserted.collectAsState()
    val level by GalaxyDevice.headsetLevel.collectAsState()
    val dnd by IslandBus.dnd.collectAsState()
    val saving by IslandBus.powerSave.collectAsState()
    val alarm by IslandBus.nextAlarm.collectAsState()
    val now = rememberClockMinute()
    val next = upcomingAlarm(alarm, now)
    val haptic = rememberHaptic()
    val on = tr("Вкл", "On")
    val off = tr("Выкл", "Off")
    val tools = listOfNotNull(
        if (hasPen) DeviceTool("S Pen", when (pen) {
            true -> tr("Вставлено", "Pen inserted")
            false -> tr("Извлечено", "Pen removed")
            null -> tr("Ожидание", "Awaiting pen event")
        }, Icons.Rounded.Edit, Color(0xFFCBB3FF)) {
            openTool(context, Intent("com.samsung.android.service.aircommand.action.SPEN_SETTINGS")
                .setPackage("com.samsung.android.service.aircommand"))
        } else null,
        DeviceTool(tr("Аудиовыход", "Audio output"), galaxyAudioText(audioType, level),
            Icons.AutoMirrored.Rounded.VolumeUp, Color(0xFF89C7FF)) { Controls.openOutput(context) },
        DeviceTool(tr("Свободно", "Available storage"),
            storageAvailable?.let { Formatter.formatFileSize(context, it) } ?: tr("Хранилище", "Manage storage"),
            Icons.Rounded.Storage, Color(0xFF75DFDB)) {
            // On One UI the generic storage dashboard can show a second app chooser.
            openTool(context, Intent("com.sec.android.app.myfiles.RUN_STORAGE_ANALYSIS")
                .setPackage("com.sec.android.app.myfiles"), deviceSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        },
        DeviceTool(tr("Ближайший будильник", "Next alarm"),
            next?.let { alarmDay(it.triggerAt, now) + " " + wakeTime(context, it.triggerAt) }
                ?: tr("Будильники", "Show alarms"),
            Icons.Rounded.Alarm, Color(0xFFFFC47F)) {
            if (next != null) openAlarm(context, next) else openTool(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
        },
        DeviceTool(tr("Не беспокоить", "Do Not Disturb"), if (dnd) on else off,
            Icons.Rounded.DoNotDisturbOn, Color(0xFFFFAFC5)) { openTool(context, deviceSettings("android.settings.ZEN_MODE_SETTINGS")) },
        DeviceTool(tr("Энергосбережение", "Power saving"), if (saving) on else off,
            Icons.Rounded.BatterySaver, Color(0xFF78E5B0)) { openTool(context, deviceSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 242.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in tools.chunked(columns)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (tool in row) {
                        ToolTile(tool, Modifier.weight(1f).fillMaxHeight()) {
                            if (!IslandBus.locked.value && IslandBus.screenOn.value && IslandBus.overlayVisible.value &&
                                IslandBus.expanded.value && IslandBus.focus.value == Act.Galaxy.id) {
                                haptic()
                                tool.open()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolTile(tool: DeviceTool, modifier: Modifier, click: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .075f))
        .clickable(role = Role.Button, onClick = click).heightIn(min = 52.dp).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(tool.icon, null, Modifier.size(20.dp), tint = tool.tint)
        Column(Modifier.weight(1f)) {
            Text(tool.title, fontSize = 12.sp, color = Color.White.copy(alpha = .7f),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(tool.value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold.island, color = Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.OpenInNew, null, Modifier.size(12.dp), tint = Color.White.copy(alpha = .45f))
    }
}
