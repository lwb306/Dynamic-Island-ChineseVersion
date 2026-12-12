package com.akira.island.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.akira.island.core.tr
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.SettingsRepo
import com.akira.island.face.FaceAvailability
import com.akira.island.face.FaceUnlockState
import com.akira.island.service.GalaxyDevice
import com.akira.island.service.GalaxyTelemetry
import com.akira.island.ui.*

@Composable
fun GalaxyScreen(onBack: () -> Unit, open: (Screen) -> Unit) {
    val context = LocalContext.current
    val s by SettingsRepo.state.collectAsState()
    val extras by ExtrasRepo.state.collectAsState()
    val revision by FaceUnlockState.revision.collectAsState()
    val access = remember(revision) { FaceUnlockState.access() }
    var allowed by remember { mutableStateOf(false) }
    var settingsFailed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        allowed = GalaxyTelemetry.usageAllowed(context)
        FaceUnlockState.refresh()
        onPauseOrDispose {}
    }
    Page(tr("Samsung One UI", "Samsung One UI"), onBack) {
        SectionHeader("${Build.MODEL}   ·   Android ${Build.VERSION.RELEASE}", topSpace = 0.dp)
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Dashboard, tr("Вкладка устройства", "Galaxy device tab"),
                tr("Заряд, сеть и инструменты в раскрытом острове", "Battery, network and device tools on the expanded island"),
                s.galaxyPanel, color = Tile.Blue) { on -> SettingsRepo.update { copy(galaxyPanel = on) } }
            if (GalaxyDevice.hasPen(context)) {
                GroupToggle(Pos.Middle, Icons.Rounded.Edit, "S Pen",
                    tr("Извлечение и возврат пера", "Notify when the pen is removed or inserted"),
                    s.galaxyPenEvents, color = Tile.Indigo) { on -> SettingsRepo.update { copy(galaxyPenEvents = on) } }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                GroupToggle(Pos.Middle, Icons.Rounded.Warning, tr("Предупреждение о нагреве", "Thermal alert"),
                    tr("Когда система сообщает о сильном нагреве", "When Android reports severe thermal throttling"),
                    s.galaxyThermalEvents, color = Tile.Orange) { on -> SettingsRepo.update { copy(galaxyThermalEvents = on) } }
            }
            GroupToggle(Pos.Last, Icons.Rounded.Tune, tr("Громкость и яркость", "Volume and brightness"),
                tr("Показать ползунки в инструментах", "Show sliders in Quick tools"),
                extras.controls, color = Tile.Teal) { on -> ExtrasRepo.update { copy(controls = on) } }
        }
        SectionHeader(tr("Мобильная сеть", "Mobile network"))
        Group {
            GroupToggle(Pos.Single, Icons.Rounded.DataUsage, tr("Мобильный трафик", "Mobile data totals"),
                tr("Сегодня и с начала месяца на вкладке устройства", "Today and this calendar month on the device tab"),
                s.galaxyMobileUsage, color = Tile.Blue) { on -> SettingsRepo.update { copy(galaxyMobileUsage = on) } }
        }
        if (s.galaxyMobileUsage) {
            SettingsHint(tr("Нужен доступ к статистике. Запрашиваются только общие данные мобильной сети.",
                "Usage access is broad. This feature only queries aggregate mobile totals for all SIMs."))
            if (!allowed) TextButton(onClick = {
                val action = Settings.ACTION_USAGE_ACCESS_SETTINGS
                settingsFailed = runCatching { context.startActivity(Intent(action, Uri.parse("package:${context.packageName}"))) }
                    .recoverCatching { context.startActivity(Intent(action)) }.isFailure
            }) { Text(tr("Открыть доступ к статистике", "Open usage access settings")) }
            if (settingsFailed && !allowed) SettingsHint(tr("Настройки недоступны", "Usage settings unavailable"))
        }
        SectionHeader("Shizuku")
        SettingsHint(when (access) {
            FaceAvailability.CONNECTING -> tr("Подключено через ADB", "Connected via ADB")
            FaceAvailability.PERMISSION_NEEDED -> tr("Нужно разрешение Shizuku", "Shizuku permission required")
            else -> tr("Нужен Shizuku 13+ в режиме ADB, без root", "Requires Shizuku 13+ with the ADB backend")
        })
        Group {
            GroupItem(Pos.First, Icons.Rounded.WifiTethering, tr("Устройства точки доступа · Shizuku", "Hotspot device count · Shizuku"),
                if (s.evHotspot && s.samsungHotspotCount) tr("Вкл", "On") else tr("Выкл", "Off"),
                color = Tile.Blue, onClick = { open(Screen.EVENTS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Lock, tr("Разблокировка лицом", "Face unlock effect"),
                if (s.faceUnlockOnly) tr("Вкл", "On") else tr("Выкл", "Off"),
                color = Tile.Indigo, onClick = { open(Screen.EVENTS) }) { Arrow() }
        }
    }
}
