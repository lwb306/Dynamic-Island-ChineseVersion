package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.akira.island.data.*
import com.akira.island.data.TapAction
import com.akira.island.ui.ChoiceDialog
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile
import com.akira.island.ui.SectionHeader

private enum class Which { TAP, DOUBLE, LONG }

@Composable
fun GesturesScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var swipeDialog by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<Which?>(null) }

    Page("手势", onBack,
        subtitle = "点按灵动岛或它外面的区域即可收起") {
        SectionHeader("点按手势")
        Group {
            GroupItem(Pos.First, Icons.Rounded.TouchApp, "单击", s.tapAction.title,
                onClick = { dialog = Which.TAP }, color = Tile.Blue)
            GroupItem(Pos.Middle, Icons.Rounded.TouchApp, "双击", s.doubleTapAction.title,
                onClick = { dialog = Which.DOUBLE }, color = Tile.Indigo)
            GroupItem(Pos.Last, Icons.Rounded.PanTool, "长按", s.longPressAction.title,
                onClick = { dialog = Which.LONG }, color = Tile.Orange)
        }
        if (s.tapAction == TapAction.SCROLL_TOP || s.doubleTapAction == TapAction.SCROLL_TOP || s.longPressAction == TapAction.SCROLL_TOP) {
            SettingsHint("适用于支持垂直列表滚动的应用。列表较长时，可能需要再次使用手势。")
        }
        SectionHeader("滑动手势")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.KeyboardArrowDown, "向下滑动",
                "向下滑动展开胶囊，向上滑动收起",
                s.swipeExpand, color = Tile.Teal) { v ->
                SettingsRepo.update { copy(swipeExpand = v) }
            }
            GroupItem(Pos.Middle, Icons.Rounded.SwapHoriz, "横向滑动", swipeLabel(s.sideSwipe),
                color = Tile.Purple, onClick = { swipeDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.TouchApp, "活动气泡手势",
                "向内滑动可固定活动，向下滑动可展开",
                s.bubbleGestures, color = Tile.Blue) { value -> SettingsRepo.update { copy(bubbleGestures = value) } }
        }
        SettingsHint("上滑收起当前横幅和同一应用已排队的所有消息弹窗，保留系统通知和消息历史。新消息仍会正常弹出。左滑或右滑只清除当前通知，系统不允许清除时仅收起当前弹窗。")
    }

    if (swipeDialog) ChoiceDialog("横向滑动", SideSwipe.entries, s.sideSwipe, ::swipeLabel,
        { mode -> SettingsRepo.update { withSideSwipe(mode) } }) { swipeDialog = false }
    when (dialog) {
        Which.TAP -> ChoiceDialog("单击", TapAction.entries, s.tapAction, { it.title },
            { v -> SettingsRepo.update { copy(tapAction = v) } }) { dialog = null }
        Which.DOUBLE -> ChoiceDialog("双击", TapAction.entries, s.doubleTapAction, { it.title },
            { v -> SettingsRepo.update { copy(doubleTapAction = v) } }) { dialog = null }
        Which.LONG -> ChoiceDialog("长按", TapAction.entries, s.longPressAction, { it.title },
            { v -> SettingsRepo.update { copy(longPressAction = v) } }) { dialog = null }
        null -> Unit
    }
}

private fun swipeLabel(mode: SideSwipe): String = when (mode) {
    SideSwipe.OFF -> "关闭"
    SideSwipe.TRACKS -> "切换歌曲"
    SideSwipe.ACTIVITIES -> "切换卡片"
}
