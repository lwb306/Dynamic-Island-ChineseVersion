package com.akira.island.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.akira.island.R
import com.akira.island.data.LauncherVisibility
import com.akira.island.service.IslandTile
import com.akira.island.ui.Page
import com.akira.island.ui.PillAction
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Ui

/** Launcher visibility is deliberately separate from the island's enabled/accessibility state. */
@Composable
fun LauncherScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val state by LauncherVisibility.state.collectAsState()
    rememberOnResume { LauncherVisibility.refresh(context) }
    var requestingTile by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    Page("应用图标", onBack) {
        InfoText("可在主屏幕和应用列表中隐藏应用图标。灵动岛会继续运行，设置和更新状态会保留。")
        SectionHeader("请先测试能否重新打开设置")
        InfoText("将灵动岛磁贴添加到 Android 快捷设置。长按磁贴，确认能打开此页面。每次隐藏应用图标之前，请重新测试磁贴。")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!requestingTile) {
                PillAction("添加或测试磁贴") {
                    requestingTile = true
                    error = false
                    val manager = context.getSystemService(StatusBarManager::class.java)
                    val requested = runCatching {
                        checkNotNull(manager).requestAddTileService(
                            ComponentName(context, IslandTile::class.java), context.getString(R.string.tile_label),
                            Icon.createWithResource(context, R.drawable.ic_tab_island), context.mainExecutor,
                        ) { result ->
                            requestingTile = false
                            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                            ) {
                                LauncherVisibility.onTileAdded(context)
                            } else error = true
                        }
                    }.isSuccess
                    if (!requested) {
                        requestingTile = false
                        error = true
                    }
                }
            } else {
                Text("正在等待 Android 响应…", color = Ui.Sub)
            }
        } else {
            InfoText("完全展开快捷设置，点按“编辑”，将灵动岛磁贴拖到当前磁贴区域。若已在更新前添加，请移除后重新添加。")
        }
        Text(
            when {
                state.recoveryTested -> "已通过磁贴打开应用"
                state.tileAdded -> "磁贴已添加。请在快捷设置中长按该磁贴。"
                else -> "Android 尚未确认磁贴已添加"
            },
            color = Ui.Sub,
        )
        if (error) {
            Text("未能完成操作。应用图标仍可使用，请重试。", color = Ui.Sub)
        }

        TextButton(
            enabled = state.hidden || state.canHide,
            onClick = { error = !LauncherVisibility.setHidden(context, !state.hidden) },
        ) {
            Text(if (state.hidden) "显示图标" else "隐藏图标")
        }
        InfoText("要恢复图标，长按灵动岛磁贴并点按“显示图标”。移除磁贴也会恢复图标。你还可以打开“Android 设置 → 无障碍 → 灵动岛 → 服务设置（齿轮图标）”。")
        InfoText("部分桌面启动器会延迟刷新图标。更新后如果仍有旧的固定快捷方式，可手动移除。Android 可能仍会显示系统“应用信息”入口。菜单名称和设置图标因设备而异。快捷设置磁贴能打开此页面后，才可隐藏应用图标。")
    }
}
