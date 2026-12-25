package com.akira.island.ui.screens

import com.akira.island.data.*
import com.akira.island.island.PreviewScene

import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.akira.island.core.formatText
import com.akira.island.data.AccentMode
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.NotificationImportant
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.SwapVert
import com.akira.island.data.BubbleSide
import com.akira.island.data.LandscapeMode
import com.akira.island.data.LockScreenMode
import com.akira.island.data.MessageIconMode
import com.akira.island.data.MessageStyle
import com.akira.island.data.MessagePosition
import com.akira.island.data.MAX_MESSAGE_TOP_TENTHS
import com.akira.island.data.messageTopDp
import com.akira.island.data.withMessageTop
import com.akira.island.island.statusBarHeight
import com.akira.island.ui.GroupStepSlider
import com.akira.island.ui.SettingsTabs
import kotlin.math.roundToInt
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.ChoiceDialog
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupSlider
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.SettingsDisclosure
import com.akira.island.ui.Screen
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.akira.island.data.QuickAction

/**
 * «Функции»: что остров показывает и как с ним обращаться. Внешний вид — во вкладке «Оформление»,
 * версия, помощь и ссылки — в «О приложении».
 */
@Composable
fun FeaturesScreen(open: (Screen) -> Unit) {
    var confirmReset by remember { mutableStateOf(false) }

    Page("功能", action = { SettingsSearchAction(open) }) {
        SectionHeader("灵动岛显示内容")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Dashboard, "动态卡片",
                "音乐、来电、计时器、手电筒和导航",
                color = Tile.Purple, newFeatures = NewFeature.cards, onClick = { open(Screen.CARDS) }) { Arrow() }
            if (com.akira.island.service.GalaxyDevice.samsung) {
                GroupItem(Pos.Middle, Icons.Rounded.Tune, "三星 One UI",
                    "设备状态、网络、S Pen 与 Shizuku",
                    color = Tile.Blue, onClick = { open(Screen.GALAXY) }) { Arrow() }
            }
            GroupItem(Pos.Middle, Icons.Rounded.ChatBubble, "通知",
                "消息横幅的位置、样式和直接回复",
                color = Tile.Blue, onClick = { open(Screen.NOTIFICATIONS) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.NotificationsActive, "系统事件",
                "充电、Wi-Fi、耳机、支付和闹钟",
                color = Tile.Orange, newFeatures = NewFeature.events, onClick = { open(Screen.EVENTS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.LibraryMusic, "歌词",
                "在展开的播放器中显示同步歌词",
                color = Tile.Pink, onClick = { open(Screen.LYRICS) }) { Arrow() }
        }

        SectionHeader("控件")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Gesture, "手势", "胶囊上的点按和滑动手势",
                color = Tile.Teal, onClick = { open(Screen.GESTURES) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.Tune, "行为",
                "显示时机、收起方式和触觉反馈",
                color = Tile.Indigo, onClick = { open(Screen.BEHAVIOR) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.NotificationsOff, "系统横幅",
                "仅通过灵动岛显示来电、计时器和电量",
                color = Tile.Red, onClick = { open(Screen.BANNERS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Dashboard, "更多控件",
                "快捷方式、音量、亮度和天气",
                color = Tile.Teal, onClick = { open(Screen.EXTRAS) }) { Arrow() }
        }

        SectionHeader("通用")
        Group {
            GroupItem(Pos.Single, Icons.Rounded.Restore, "重置所有设置",
                "恢复刚安装时的设置",
                onClick = { confirmReset = true }, color = Tile.Gray)
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Ui.Card,
            title = { Text("要重置设置吗？") },
            text = {
                Text("尺寸、颜色、动画、卡片和事件将恢复为默认设置。")
            },
            confirmButton = {
                TextButton(onClick = {
                    SettingsRepo.reset()
                    confirmReset = false
                }) { Text("重置", color = Ui.Primary) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("取消", color = Ui.Sub) } },
        )
    }
}

/** «Поведение»: когда остров виден, как сворачивается и чем отзывается. */
@Composable
fun BehaviorScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var collapseDialog by remember { mutableStateOf(false) }
    var landscapeDialog by remember { mutableStateOf(false) }
    var lockDialog by remember { mutableStateOf(false) }
    var emptyDialog by remember { mutableStateOf(false) }
    var idleHideDialog by remember { mutableStateOf(false) }
    var sourceDialog by remember { mutableStateOf(false) }
    var sideDialog by remember { mutableStateOf(false) }

    if (sourceDialog) ChoiceDialog("来源应用处于前台时", SourceVisibility.entries, s.sourceVisibility, ::sourceLabel,
        { mode -> SettingsRepo.update { withSourceVisibility(mode) } }) { sourceDialog = false }
    var previewScene by remember { mutableStateOf(PreviewScene.IDLE) }
    var playerBatteryPreview by remember { mutableStateOf(false) }
    if (emptyDialog) ChoiceDialog("没有进行中的活动时", EmptyCapsule.entries, s.emptyCapsule, ::emptyLabel,
        { mode -> SettingsRepo.update { withEmptyCapsule(mode) } }) { emptyDialog = false }
    Page("行为", onBack, preview = {
        SettingsPreview(card = playerBatteryPreview && previewScene == PreviewScene.MUSIC, scene = previewScene, onScene = { previewScene = it }, twoActivities = true, respectVisibility = true)
    }) {
        SectionHeader("显示时机")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Schedule, "没有进行中的活动时",
                emptyLabel(s.emptyCapsule), color = Tile.Blue, onClick = { previewScene = PreviewScene.IDLE; emptyDialog = true })
            SettingsDisclosure(!s.hideIdle, s.reduceEffects) {
                GroupItem(Pos.Middle, Icons.Rounded.Timelapse, "自动隐藏空闲胶囊",
                    idleHideLabel(s.idleHideSec), color = Tile.Indigo, onClick = { idleHideDialog = true })
            }
            // В играх и видео: спрятать, оставить над камерой (как на iPhone) или посередине сверху
            GroupItem(Pos.Middle, Icons.Rounded.ScreenRotation, "横屏时",
                "${s.landscape.title} — ${s.landscape.hint}", color = Tile.Gray, onClick = { landscapeDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.ScreenLockPortrait, "锁屏时",
                s.lockScreen.title, color = Tile.Indigo, onClick = { lockDialog = true })
            GroupItem(Pos.Last, Icons.Rounded.Apps, "来源应用处于前台时",
                sourceLabel(s.sourceVisibility), color = Tile.Blue, onClick = { sourceDialog = true })
        }

        SectionHeader("其他功能")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.AlarmAdd, "新建闹钟",
                "在空闲灵动岛的展开面板中提供快捷入口，在时钟应用内确认",
                s.showAlarmCreator, color = Tile.Orange) { value -> SettingsRepo.update { copy(showAlarmCreator = value) } }
            GroupToggle(Pos.Middle, Icons.Rounded.TouchApp, "触碰胶囊外部时保持展开",
                "保持卡片展开，手势和定时收起仍然有效",
                s.keepExpandedOnOutsideTouch, color = Tile.Indigo) { value -> SettingsRepo.update { copy(keepExpandedOnOutsideTouch = value) } }
            GroupToggle(Pos.Last, Icons.Rounded.BatteryChargingFull, "预计充满时间",
                "如果 Android 未提供预计充满时间，则在测得两次电量上升后估算。",
                s.adaptiveChargeEta, color = Tile.Green) { value -> SettingsRepo.update { copy(adaptiveChargeEta = value) } }
        }

        SectionHeader("卡片和屏幕")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.LibraryMusic, "优先显示音乐",
                "播放中的音乐优先于后台计时器和系统事件，来电和闹钟仍拥有最高优先级",
                s.preferMusic, color = Tile.Pink) { v -> previewScene = PreviewScene.MUSIC; SettingsRepo.update { copy(preferMusic = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.BatteryFull, "在播放器中显示电量",
                "在展开播放器的均衡器旁显示电量百分比",
                s.showPlayerBattery, color = Tile.Green) { value ->
                previewScene = PreviewScene.MUSIC
                playerBatteryPreview = true
                SettingsRepo.update { copy(showPlayerBattery = value) }
            }
            GroupToggle(Pos.Middle, Icons.Rounded.VisibilityOff, "息屏显示时隐藏",
                "屏幕处于息屏显示模式时隐藏灵动岛",
                s.hideOnAod, color = Tile.Gray) { v -> SettingsRepo.update { copy(hideOnAod = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.NotificationsOff, "打开通知面板时收起",
                "打开通知面板或快捷设置时，保持胶囊为空",
                s.collapseOnShade, color = Tile.Indigo) { v -> SettingsRepo.update { copy(collapseOnShade = v) } }
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                GroupToggle(Pos.Middle, Icons.Rounded.Screenshot, "截图和录屏中隐藏",
                    "在支持的设备上，手机仍显示灵动岛，截图和录屏中隐藏。",
                    s.hideInCaptures, color = Tile.Indigo) { value -> SettingsRepo.update { copy(hideInCaptures = value) } }
            }
            GroupToggle(Pos.Last, Icons.Rounded.VideocamOff, "录屏时隐藏",
                "检测到录屏通知时，手机屏幕上也隐藏灵动岛，录屏结束后恢复。",
                s.hideWhileRecording, color = Tile.Red) { value -> SettingsRepo.update { copy(hideWhileRecording = value) } }

        }

        // Например, только днём: с 10:00 до 23:00; можно и через полночь — с 22:00 до 7:00
        SectionHeader("计划")
        Group {
            GroupToggle(if (s.scheduleOn) Pos.First else Pos.Single, Icons.Rounded.Schedule, "按计划显示",
                formatText("灵动岛仅在 {0} 至 {1} 时显示", hourLabel(s.scheduleFrom), hourLabel(s.scheduleTo),
                ),
                s.scheduleOn, color = Tile.Indigo) { v -> SettingsRepo.update { copy(scheduleOn = v) } }
            SettingsDisclosure(s.scheduleOn, s.reduceEffects) {
                GroupSlider(Pos.Middle, Icons.Rounded.WbSunny, "从", s.scheduleFrom.toFloat(), 0f..23f,
                    hourLabel(s.scheduleFrom), steps = 22, color = Tile.Orange) { v -> SettingsRepo.update { copy(scheduleFrom = v.toInt()) } }
                GroupSlider(Pos.Last, Icons.Rounded.Bedtime, "到", s.scheduleTo.toFloat(), 0f..23f,
                    hourLabel(s.scheduleTo), steps = 22, color = Tile.Purple) { v -> SettingsRepo.update { copy(scheduleTo = v.toInt()) } }
            }
        }

        SectionHeader("展开后的灵动岛")
        Group {
            GroupItem(Pos.First, Icons.Rounded.UnfoldLess, "收起已展开的灵动岛", collapseLabel(s.autoCollapseSec),
                color = Tile.Indigo, onClick = { collapseDialog = true })
            GroupToggle(if (s.bubble) Pos.Middle else Pos.Last, Icons.Rounded.Circle, "在旁边显示第二项活动",
                "同时有两项活动时，第二项活动显示在胶囊旁的小气泡中",
                s.bubble, color = Tile.Purple) { v ->
                previewScene = PreviewScene.MUSIC
                SettingsRepo.update { copy(bubble = v) }
            }
            SettingsDisclosure(s.bubble, s.reduceEffects) {
                GroupItem(Pos.Last, if (s.bubbleSide == BubbleSide.LEFT) Icons.Rounded.AlignHorizontalLeft else Icons.Rounded.AlignHorizontalRight,
                    "气泡所在侧", s.bubbleSide.title, color = Tile.Purple, onClick = { previewScene = PreviewScene.MUSIC; sideDialog = true })
            }
        }

        // Нажатие на пустой остров: лишние кнопки убираются, а можно не раскрывать его вовсе
        SectionHeader("点按空闲灵动岛")
        Group {
            GroupToggle(if (s.idleExpand) Pos.First else Pos.Single, Icons.Rounded.UnfoldMore, "展开",
                "显示时钟、电量和下方按钮。关闭后，点按空闲胶囊不会执行操作。",
                s.idleExpand, color = Tile.Blue) { v -> SettingsRepo.update { copy(idleExpand = v) } }
            SettingsDisclosure(s.idleExpand, s.reduceEffects) {
                QuickAction.entries.forEachIndexed { i, a ->
                    GroupToggle(if (i == QuickAction.entries.lastIndex) Pos.Last else Pos.Middle, a.settingsIcon, a.title,
                        a.hint, a in s.quickActions, color = Tile.Orange) { v ->
                        // Порядок кнопок — как в списке, что бы ни включали первым
                        SettingsRepo.update { copy(quickActions = QuickAction.entries.filter { if (it == a) v else it in quickActions }) }
                    }
                }
            }
        }

        SectionHeader("反馈")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Vibration, "触觉反馈",
                "展开、收起或点按胶囊时",
                s.haptics, color = Tile.Pink) { v -> SettingsRepo.update { copy(haptics = v) } }
            GroupToggle(Pos.Last, Icons.Rounded.LightMode, "点亮屏幕",
                "计时器、闹钟或来电响铃时点亮屏幕，并在响铃期间保持亮屏",
                s.wakeForAlerts, color = Tile.Yellow) { v -> SettingsRepo.update { copy(wakeForAlerts = v) } }
        }
    }

    if (collapseDialog) {
        ChoiceDialog("收起已展开的灵动岛", listOf(0, 5, 10, 20, 30), s.autoCollapseSec, ::collapseLabel,
            { v -> SettingsRepo.update { copy(autoCollapseSec = v) } }) { collapseDialog = false }
    }
    if (idleHideDialog) {
        ChoiceDialog("自动隐藏空闲胶囊", listOf(0, 5, 10, 20, 30, 60), s.idleHideSec, ::idleHideLabel,
            { v -> SettingsRepo.update { copy(idleHideSec = v) } }) { idleHideDialog = false }
    }
    if (landscapeDialog) {
        ChoiceDialog("横屏时", LandscapeMode.entries, s.landscape, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(landscape = v) } }) { landscapeDialog = false }
    }
    if (lockDialog) {
        ChoiceDialog("锁屏时", LockScreenMode.entries, s.lockScreen, { it.title },
            { v -> SettingsRepo.update { copy(lockScreen = v) } }) { lockDialog = false }
    }
    if (sideDialog) {
        ChoiceDialog("气泡所在侧", BubbleSide.entries, s.bubbleSide, { it.title },
            { v -> SettingsRepo.update { copy(bubbleSide = v) } }) { sideDialog = false }
    }
}

private fun idleHideLabel(seconds: Int): String = if (seconds <= 0) "保持显示"
else formatText("{0} 秒后隐藏，轻点摄像头区域可恢复", seconds)

/** Час расписания: «10:00». */
private fun hourLabel(h: Int) = "%d:00".format(h)

/** Подпись для «Сворачивать раскрытый остров». */
private fun collapseLabel(sec: Int) = if (sec <= 0) "仅在点按外部或向上滑动时收起"
    else formatText("{0} 秒内无操作时收起", sec)

private val accentColors = listOf(
    0xFF0A84FF, 0xFFC6C3F7, 0xFF64D2FF, 0xFF34C759, 0xFFFFD60A, 0xFFFF9F0A,
    0xFFFF453A, 0xFFFF2D92, 0xFFBF5AF2, 0xFFFFFFFF,
)

/** «Уведомления»: сообщения приложений в острове — что показывать, сколько текста и каким цветом кнопки. */
@Composable
fun NotificationsScreen(onBack: () -> Unit, open: (Screen) -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var accentDialog by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var historyDialog by remember { mutableStateOf(false) }
    var iconDialog by remember { mutableStateOf(false) }
    var iconPositionDialog by remember { mutableStateOf(false) }

    Page("通知", onBack, preview = {
        SettingsPreview(card = s.messageStyle == MessageStyle.CARD, scene = PreviewScene.MESSAGE, notificationStyle = true)
    }) {
        Group {
            GroupToggle(Pos.First, Icons.Rounded.ChatBubble, "应用通知",
                "以灵动岛卡片显示 Telegram、WhatsApp、电子邮件等应用的消息",
                s.cardMessages, color = Tile.Blue) { v -> SettingsRepo.update { copy(cardMessages = v) } }
            GroupToggle(Pos.Middle, Icons.AutoMirrored.Rounded.Reply, "通知按钮",
                "在灵动岛输入回复，或将消息标为已读",
                s.msgActions, color = Tile.Indigo) { v -> SettingsRepo.update { copy(msgActions = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.Smartphone, "来自前台应用",
                "同时显示前台应用的通知",
                s.msgInApp, color = Tile.Teal) { v ->
                SettingsRepo.update { copy(msgInApp = v) }
            }
            GroupSlider(
                Pos.Last, Icons.Rounded.FormatLineSpacing, "文本行数",
                value = s.msgLines.toFloat(), range = 1f..6f, steps = 4, label = "${s.msgLines}", color = Tile.Green,
            ) { v -> SettingsRepo.update { copy(msgLines = Math.round(v)) } }
        }

        SectionHeader("通知位置")
        val bar = statusBarHeight().value
        val top = (s.messageTopDp(bar) * 10).roundToInt().coerceIn(0, MAX_MESSAGE_TOP_TENTHS)
        SettingsTabs(MessagePosition.entries, s.messagePosition, { it.title }) { position ->
            SettingsRepo.update {
                if (position == MessagePosition.CUSTOM) withMessageTop(messageTopTenths ?: top)
                else copy(messagePosition = position)
            }
        }
        GroupStepSlider(
            Pos.Single, Icons.Rounded.SwapVert, "距屏幕顶部", top, 0..MAX_MESSAGE_TOP_TENTHS, color = Tile.Blue,
        ) { value -> SettingsRepo.update { withMessageTop(value) } }
        SettingsHint("竖屏时，拖动滑块或点按加减号可单独调整消息位置。数值越小越靠上。点“对齐胶囊”恢复与收起时相同的高度。")

        SectionHeader("显示方式")
        Group {
            GroupItem(Pos.First, Icons.Rounded.ViewAgenda, "通知样式",
                "${s.messageStyle.title} — ${s.messageStyle.hint}", color = Tile.Blue, onClick = { styleDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.Timelapse, "显示时长",
                messageTimeLabel(s.messageSeconds), color = Tile.Orange, onClick = { timeDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.History, "通知历史",
                historyLabel(s.historyMinutes), color = Tile.Indigo, onClick = { historyDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.Repeat, "跳过重复事件",
                "同一条消息重复到达时只显示一次，例如来自第二个账号、转发或两个应用的消息",
                s.msgDedupe, color = Tile.Teal) { v -> SettingsRepo.update { copy(msgDedupe = v) } }
        }

        SectionHeader("通知图标")
        Group {
            GroupItem(Pos.First, Icons.Rounded.ChatBubble, "图标样式", s.messageIconMode.title,
                color = Tile.Blue, onClick = { iconDialog = true })
            GroupItem(Pos.Last, Icons.Rounded.AlignHorizontalRight, "图标位置",
                "${s.notificationIconPosition.title} · 在卡片和胶囊中",
                color = Tile.Purple, onClick = { iconPositionDialog = true })
        }

        SectionHeader("适用应用")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.NotificationImportant, "静默通知",
                "同时显示 Android 没有弹出的通知，例如 Snapchat、Instagram 等应用的静默通知",
                s.msgQuiet, color = Tile.Purple) { v -> SettingsRepo.update { copy(msgQuiet = v) } }
            GroupItem(Pos.Middle, Icons.Rounded.Apps, "应用",
                "按应用设置始终显示或从不显示",
                color = Tile.Blue, onClick = { open(Screen.NOTIF_APPS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.ManageSearch, "未显示的原因",
                "灵动岛对近期通知的处理结果",
                color = Tile.Gray, onClick = { open(Screen.NOTIF_DIAG) }) { Arrow() }
        }

        SectionHeader("按钮颜色")
        GroupItem(Pos.Single, Icons.Rounded.Palette, "按钮颜色", "${s.accentMode.title} — ${s.accentMode.hint}",
            onClick = { accentDialog = true }, color = Tile.Orange)
        if (s.accentMode == AccentMode.CUSTOM) {
            Swatches(accentColors, s.accentColor) { c -> SettingsRepo.update { copy(accentColor = c) } }
        }
    }

    if (iconDialog) {
        ChoiceDialog("图标样式", MessageIconMode.entries, s.messageIconMode, { it.title },
            { v -> SettingsRepo.update { copy(messageIconMode = v) } }) { iconDialog = false }
    }
    if (iconPositionDialog) {
        ChoiceDialog("图标位置", MessageIconPosition.entries, s.notificationIconPosition, { it.title },
            { v -> SettingsRepo.update { withMessageIconPosition(v) } }) { iconPositionDialog = false }
    }
    if (accentDialog) {
        ChoiceDialog("按钮颜色", AccentMode.entries, s.accentMode, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(accentMode = v) } }) { accentDialog = false }
    }
    if (styleDialog) {
        ChoiceDialog("通知样式", MessageStyle.entries, s.messageStyle, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(messageStyle = v) } }) { styleDialog = false }
    }
    if (timeDialog) {
        ChoiceDialog("显示时长", listOf(0, 5, 8, 10, 15, 30, -1), s.messageSeconds, ::messageTimeLabel,
            { v -> SettingsRepo.update { copy(messageSeconds = v) } }) { timeDialog = false }
    }
    if (historyDialog) {
        ChoiceDialog("通知历史", listOf(0, 5, 15, 60, -1), s.historyMinutes, ::historyLabel,
            { v -> SettingsRepo.update { copy(historyMinutes = v) } }) { historyDialog = false }
    }
}

/** «Сколько показывать» уведомление: как события, секунды или пока не смахнёте. */
private fun messageTimeLabel(sec: Int) = when {
    sec == 0 -> "与事件提示类似，并留出额外阅读时间"
    sec < 0 -> "保留至手动滑动清除"
    else -> formatText("{0} 秒", sec)
}

/** «История уведомлений»: выключена, минуты или пока не прочитаете. */
private fun historyLabel(min: Int) = when {
    min == 0 -> "关闭后，横幅消失时不会在灵动岛中保留该通知"
    min < 0 -> "在灵动岛中保留至阅读后"
    min >= 60 -> formatText("在灵动岛中保留 {0} 小时", min / 60)
    else -> formatText("在灵动岛中保留 {0} 分钟", min)
}

/** Как выглядят «Ответить», «Пометить прочитанным» и кнопка отправки с выбранным цветом. */
private val QuickAction.settingsIcon: ImageVector
    get() = when (this) {
        QuickAction.TIMER -> Icons.Rounded.HourglassBottom
        QuickAction.STOPWATCH -> Icons.Rounded.Timer
        QuickAction.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        QuickAction.SCREENSHOT -> Icons.Rounded.Screenshot
        QuickAction.CAMERA -> Icons.Rounded.PhotoCamera
        QuickAction.LOCK -> Icons.Rounded.Lock
        QuickAction.RINGER -> Icons.AutoMirrored.Rounded.VolumeUp
        QuickAction.DND -> Icons.Rounded.DoNotDisturbOn
    }

/** Подпись к кнопке — только там, где непонятно по названию */
private val QuickAction.hint: String?
    get() = when (this) {
        QuickAction.SCREENSHOT -> "截屏时暂时隐藏灵动岛（Android 9 及以上版本）"
        QuickAction.LOCK -> "像按电源键一样熄屏（Android 9 及以上版本）"
        QuickAction.RINGER -> "按“响铃 → 振动 → 静音”切换。静音需要 Android 的勿扰模式访问权限。"
        QuickAction.DND -> "开启或关闭勿扰模式。首次使用时，Android 会请求访问权限。"
        else -> null
    }

private fun sourceLabel(mode: SourceVisibility): String = when (mode) {
    SourceVisibility.SHOW -> "显示卡片"
    SourceVisibility.HIDE_MUSIC -> "仅隐藏播放器"
    SourceVisibility.HIDE_ALL -> "隐藏当前前台应用的卡片"
}

private fun emptyLabel(mode: EmptyCapsule): String = when (mode) {
    EmptyCapsule.HIDDEN -> "隐藏"
    EmptyCapsule.PLAIN -> "空闲胶囊"
    EmptyCapsule.CLOCK -> "时钟和电量"
}
