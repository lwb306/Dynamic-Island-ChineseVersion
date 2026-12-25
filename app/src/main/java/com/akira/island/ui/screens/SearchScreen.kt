package com.akira.island.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.IslandMaterial
import com.akira.island.data.PlayerStyle
import com.akira.island.data.VinylStyle
import com.akira.island.data.matchesSettingsSearch
import com.akira.island.ui.*

@Composable
fun SettingsSearchAction(open: (Screen) -> Unit) {
    IconButton(onClick = { open(Screen.SEARCH) }) {
        Icon(Icons.Rounded.Search, "搜索设置", tint = Ui.Primary)
    }
}

private data class SearchItem(val title: String, val section: String, val screen: Screen, val words: String)

@Composable
fun SearchScreen(query: String, onQuery: (String) -> Unit, onBack: () -> Unit, open: (Screen) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val items = remember { searchCatalog() }
    val found = remember(query, items) { items.filter { matchesSettingsSearch(query, "${it.title} ${it.section} ${it.words}") } }
    Page("搜索设置", onBack, preview = {
        OutlinedTextField(query, { onQuery(it.take(80)) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("应用名称或功能") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, "清除搜索")
                }
            })
    }) {
        SettingsHint("点按结果可打开对应的设置页面。")
        if (found.isEmpty()) Text("无搜索结果", color = Ui.Sub, modifier = Modifier.padding(12.dp))
        else Group {
            found.forEachIndexed { index, item ->
                GroupItem(posOf(index, found.size), Icons.Rounded.Search, item.title, item.section,
                    color = Tile.Indigo, onClick = { keyboard?.hide(); open(item.screen) }) { Arrow() }
            }
        }
    }
}

private fun searchCatalog(): List<SearchItem> {
    val appearance = "外观"
    val features = "功能"
    return listOfNotNull(
        if (com.akira.island.service.GalaxyDevice.samsung) SearchItem("三星 One UI",
            features, Screen.GALAXY, "三星 Galaxy S Pen Shizuku 温度 设备 移动流量 网络 充电 触控笔 设备与工具 音频输出 可用存储 勿扰 省电 下次闹钟") else null,
        SearchItem("位置和大小", appearance, Screen.SIZE, "摄像头 挖孔 刘海 水滴 边距 顶部 偏移 宽度 高度"),
        SearchItem("大小和形状", appearance, Screen.LOOK, "圆角 半径 胶囊 卡片 图标 缩放"),
        SearchItem("颜色和边框", appearance, Screen.COLORS, "填充 描边 透明度 阴影 渐变"),
        SearchItem("播放器样式", appearance, Screen.PLAYER_LOOK,
            PlayerStyle.entries.joinToString(" ") { it.title }),
        SearchItem("封面", appearance, Screen.PLAYER_LOOK,
            VinylStyle.entries.joinToString(" ") { it.title }),
        SearchItem("在胶囊中显示歌曲", appearance, Screen.PLAYER_CAPSULE,
            (CompactTrackInfo.entries.map { it.title } + listOf(
                "限制胶囊宽度",
                "播放音乐时的胶囊宽度",
            )).joinToString(" ")),
        SearchItem("播放器渐变", appearance, Screen.PLAYER_LOOK, "封面 背景 高光 音乐 触摸"),
        SearchItem("文本颜色", appearance, Screen.COLORS, "字体 文字 胶囊 卡片 概览"),
        SearchItem(IslandMaterial.GLASS.title, appearance, Screen.COLORS,
            "玻璃 材质 密度 反光 透明 模糊"),
        SearchItem("灵动岛字体", appearance, Screen.FONT, "系统 粗体 字体 文字 字重"),
        SearchItem("灵动岛展开动画", appearance, Screen.ANIM, "液态 动画 弹簧 弹性 速度 HyperOS"),
        SearchItem("在状态栏下方显示卡片", appearance, Screen.ANIM, "位置 状态栏 展开"),
        SearchItem("效果", appearance, Screen.EFFECTS, "均衡器 帧率 省电 发光 模糊"),
        SearchItem("动态卡片", features, Screen.CARDS, "音乐 播放器 通话 来电 计时器 倒计时 秒表 录音 录屏 导航 充电 下载 手电筒 闹钟"),
        SearchItem("媒体应用", features, Screen.CARDS, "筛选 白名单 音乐 播放器 选择"),
        SearchItem("在空闲胶囊中显示网速", features, Screen.CARDS, "网络速度 流量 带宽 下载"),
        SearchItem("通知", features, Screen.NOTIFICATIONS, "消息 回复 时长 重复 微信 QQ"),
        SearchItem("通知位置", features, Screen.NOTIFICATIONS, "消息位置 横幅 弹窗 上下 高度 顶部 偏移 对齐胶囊 状态栏下方 自定义"),
        SearchItem("图标位置", features, Screen.NOTIFICATIONS, "头像 摄像头 居中 左侧 右侧"),
        SearchItem("紧凑计数", features, Screen.NOTIFICATIONS, "通知数量 图标 消息"),
        SearchItem("静默通知", features, Screen.NOTIFICATIONS, "消息 收不到 静音 通知"),
        SearchItem("应用", features, Screen.NOTIF_APPS, "通知 始终 从不 例外 应用规则"),
        SearchItem("未显示的原因", features, Screen.NOTIF_DIAG, "诊断 日志 消息 未收到 漏掉"),
        SearchItem("系统事件", features, Screen.EVENTS, "电量 充电 无线网络 蓝牙 耳机 电池盒 VPN USB 调试 热点 连接数量 面容解锁 飞行模式"),
        SearchItem("事件显示", features, Screen.EVENTS, "持续时间 延迟 超时"),
        SearchItem("行为", features, Screen.BEHAVIOR, "隐藏 锁屏 计划 来源 游戏 横屏 息屏显示 AOD"),
        SearchItem("没有进行中的活动时", features, Screen.BEHAVIOR, "空闲 胶囊 时钟 电量"),
        SearchItem("自动隐藏空闲胶囊", features, Screen.BEHAVIOR, "计时器 隐藏 摄像头 超时"),
        SearchItem("在旁边显示第二项活动", features, Screen.BEHAVIOR, "气泡 左侧 右侧 位置"),
        if (android.os.Build.VERSION.SDK_INT >= 31) SearchItem("截图和录屏中隐藏",
            features, Screen.BEHAVIOR, "截屏 截图 录屏 录制 隐藏") else null,
        SearchItem("录屏时隐藏", features, Screen.BEHAVIOR, "屏幕录制 隐藏"),
        SearchItem("清除通知", features, Screen.GESTURES, "删除 手势 长按 消息 左滑 右滑"),
        SearchItem("手势", features, Screen.GESTURES, "点按 滑动 双击 振动 上滑 收起"),
        SearchItem("滚动到顶部", features, Screen.GESTURES, "滚动 页面 开头 列表 返回顶部"),
        SearchItem("歌词", features, Screen.LYRICS, "同步 滚动 音乐 偏移"),
        SearchItem("系统横幅", features, Screen.BANNERS, "重复 消息 通知 弹窗"),
        SearchItem("更多控件", features, Screen.EXTRAS, "快捷方式 联系人 应用 天气 步数 时钟 音量 亮度"),
        SearchItem("概览", features, Screen.EXTRAS, "时钟 日期 天气 计步 今日步数 页面"),
        SearchItem("应用图标", "关于", Screen.LAUNCHER, "隐藏 桌面 启动器 磁贴"),
        SearchItem("权限", features, Screen.PERMISSIONS, "访问 无障碍 受限设置 授权"),
        SearchItem("保持灵动岛运行", features, Screen.KEEPALIVE, "后台 重启 停止 电池 保活"),
        SearchItem("银行应用", features, Screen.BANKS, "无法打开 银行 限制 无障碍"),
        SearchItem("支付诊断", features, Screen.PAYDIAG, "支付 转账 交易 NFC"),
    )
}
