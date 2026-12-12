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
    Page("三星 One UI", onBack) {
        SectionHeader("${Build.MODEL}   ·   Android ${Build.VERSION.RELEASE}", topSpace = 0.dp)
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Dashboard, "设备面板",
                "展开灵动岛查看电池、网络和设备工具",
                s.galaxyPanel, color = Tile.Blue) { on -> SettingsRepo.update { copy(galaxyPanel = on) } }
            if (GalaxyDevice.hasPen(context)) {
                GroupToggle(Pos.Middle, Icons.Rounded.Edit, "S Pen",
                    "拔出或插回触控笔时提示",
                    s.galaxyPenEvents, color = Tile.Indigo) { on -> SettingsRepo.update { copy(galaxyPenEvents = on) } }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                GroupToggle(Pos.Middle, Icons.Rounded.Warning, "发热提醒",
                    "系统报告严重发热时提醒",
                    s.galaxyThermalEvents, color = Tile.Orange) { on -> SettingsRepo.update { copy(galaxyThermalEvents = on) } }
            }
            GroupToggle(Pos.Last, Icons.Rounded.Tune, "音量和亮度",
                "在「常用功能」里显示调节滑块",
                extras.controls, color = Tile.Teal) { on -> ExtrasRepo.update { copy(controls = on) } }
        }
        SectionHeader("移动网络")
        Group {
            GroupToggle(Pos.Single, Icons.Rounded.DataUsage, "移动流量统计",
                "在「设备」中查看今日和本月移动流量",
                s.galaxyMobileUsage, color = Tile.Blue) { on -> SettingsRepo.update { copy(galaxyMobileUsage = on) } }
        }
        if (s.galaxyMobileUsage) {
            SettingsHint("使用情况访问权限范围较广。此功能只查询所有 SIM 卡的移动流量总和，不查询单个应用的使用记录。")
            if (!allowed) TextButton(onClick = {
                val action = Settings.ACTION_USAGE_ACCESS_SETTINGS
                settingsFailed = runCatching { context.startActivity(Intent(action, Uri.parse("package:${context.packageName}"))) }
                    .recoverCatching { context.startActivity(Intent(action)) }.isFailure
            }) { Text("打开使用情况访问设置") }
            if (settingsFailed && !allowed) SettingsHint("无法打开使用情况访问设置")
        }
        SectionHeader("Shizuku")
        SettingsHint(when (access) {
            FaceAvailability.CONNECTING -> "已通过 ADB 连接并授权"
            FaceAvailability.PERMISSION_NEEDED -> "需要 Shizuku 权限"
            else -> "需要 Shizuku 13 或更高版本，且通过 ADB 模式运行"
        })
        Group {
            GroupItem(Pos.First, Icons.Rounded.WifiTethering, "热点设备数 · Shizuku",
                if (s.evHotspot && s.samsungHotspotCount) "开启" else "关闭",
                color = Tile.Blue, onClick = { open(Screen.EVENTS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Lock, "人脸解锁动效",
                if (s.faceUnlockOnly) "开启" else "关闭",
                color = Tile.Indigo, onClick = { open(Screen.EVENTS) }) { Arrow() }
        }
    }
}
