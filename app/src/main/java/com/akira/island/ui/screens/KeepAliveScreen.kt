package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.akira.island.data.SettingsRepo
import com.akira.island.service.KeepAliveService
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Perms
import com.akira.island.ui.Perms.Vendor
import com.akira.island.ui.Pos
import com.akira.island.ui.Screen
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile

/**
 * «Чтобы остров не закрывался»: Xiaomi (HyperOS), Oppo, realme, OnePlus (ColorOS), Samsung и другие сами
 * выгружают приложения в фоне — особенно если смахнуть их из недавних. Здесь кнопки прямо в нужные
 * настройки этой прошивки и подсказка, как закрепить остров в недавних.
 */
@Composable
fun KeepAliveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vendor = Perms.vendor()
    val (battery, _) = rememberOnResume { Perms.batteryUnrestricted(context) }
    val s by SettingsRepo.state.collectAsState()

    Page("保持灵动岛运行", onBack,
        subtitle = "手机系统可能会停止后台的灵动岛服务，服务关闭时需重新开启才能显示胶囊") {
        // Процесс со службой на переднем плане Android не закрывает, когда приложение смахивают из недавних
        GroupToggle(
            Pos.Single, Icons.Rounded.PushPin, "让灵动岛保持后台运行",
            "即使从最近任务划走应用，灵动岛也继续运行。Android 可能会显示静默通知。",
            s.keepAlive, color = Tile.Purple,
        ) { v ->
            SettingsRepo.update { copy(keepAlive = v) }
            KeepAliveService.sync(context)
        }

        Group {
            GroupItem(
                if (Perms.hasAutostart()) Pos.First else Pos.Single, Icons.Rounded.BatteryChargingFull,
                "电池使用不受限制",
                batteryHint(vendor), onClick = { Perms.openBattery(context) }, color = Tile.Green,
            ) { Status(battery) }
            if (Perms.hasAutostart()) {
                GroupItem(
                    Pos.Last, Icons.Rounded.RocketLaunch, "自启动",
                    "为灵动岛启用自启动，使其在设备重启或应用关闭后自动启动",
                    onClick = { Perms.openAutostart(context) }, color = Tile.Orange,
                ) { Arrow() }
            }
        }

        SectionHeader("在最近任务中锁定应用")
        InfoText(lockHint(vendor))

        SectionHeader("灵动岛仍会消失")
        Group {
            GroupItem(
                Pos.First, Icons.Rounded.Lock, "无障碍",
                "关闭灵动岛服务，然后重新开启",
                onClick = { Perms.openAccessibility(context) }, color = Tile.Blue,
            ) { Arrow() }
            AppDetailsItem(Pos.Last)
        }
    }
}

/** Пункт «Чтобы остров не закрывался» — в «Разрешениях» и «О приложении». */
@Composable
internal fun KeepAliveItem(pos: Pos, open: (Screen) -> Unit) {
    GroupItem(pos, Icons.Rounded.BatteryChargingFull, "保持灵动岛运行",
        "电池、自启动和最近任务锁定",
        onClick = { open(Screen.KEEPALIVE) }, color = Tile.Green) { Arrow() }
}

/** «О приложении» в настройках Android: ограниченные настройки, разрешения, батарея. */
@Composable
internal fun AppDetailsItem(pos: Pos) {
    val context = LocalContext.current
    GroupItem(pos, Icons.Rounded.Security, "Android 应用信息",
        "受限设置、权限与电池",
        onClick = { Perms.openAppDetails(context) }, color = Tile.Gray)
}

private fun batteryHint(v: Vendor): String = when (v) {
    Vendor.XIAOMI -> "在“省电策略”或“活动控制”中选择“无限制”"
    Vendor.SAMSUNG -> "将电池使用设为“无限制”，并从休眠应用列表中移除灵动岛"
    Vendor.OPPO -> "耗电管理 → 允许后台活动"
    else -> "找到灵动岛，选择“不优化”或“无限制”"
}

private fun lockHint(v: Vendor): String = when (v) {
    Vendor.XIAOMI -> "打开最近任务，长按灵动岛卡片并点按锁定图标。HyperOS 和 MIUI 在清除最近任务时会保留锁定的应用。"
    Vendor.OPPO -> "打开最近任务，点按灵动岛卡片上方的“⋮”或下拉卡片，再选择“锁定”。"
    Vendor.SAMSUNG -> "打开最近任务，点按灵动岛卡片上方的应用图标，选择“保持打开”。"
    else -> "打开最近任务，下拉或长按灵动岛卡片以显示锁定选项。锁定后，清除最近任务时可以保留此应用。"
}
