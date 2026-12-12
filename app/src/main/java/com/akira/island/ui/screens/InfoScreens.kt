package com.akira.island.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.R
import com.akira.island.core.Tints
import com.akira.island.core.formatText
import com.akira.island.data.SettingsRepo
import com.akira.island.service.LiveDebug
import com.akira.island.service.NotifDebug
import com.akira.island.service.PayDebug
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.NotesDialog
import com.akira.island.ui.Page
import com.akira.island.ui.Perms
import com.akira.island.ui.PillAction
import com.akira.island.ui.Pos
import com.akira.island.ui.Screen
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui
import com.akira.island.ui.readableAccent
import com.akira.island.ui.UpdateSection
import com.akira.island.ui.updateStatusText
import com.akira.island.update.UpdateChecker
import com.akira.island.update.UpdateState
import kotlinx.coroutines.launch

@Composable
fun InstructionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Page("使用说明", onBack) {
        Step(1, "无障碍",
            "打开“设置 → 无障碍 → 已安装的应用 → 灵动岛”，并开启服务。开启后，灵动岛即可在状态栏上方的摄像头附近显示。")
        Step(2, "开关显示为灰色时（Android 13 及以上版本）", restrictedHelp())
        Row { PillAction("打开应用信息") { Perms.openAppDetails(context) } }
        Step(3, "通知访问权限",
            "用于显示音乐、下载进度和 Google 时钟的计时器及秒表。灵动岛不会存储或传送系统通知。")
        Row { PillAction("打开通知访问设置") { Perms.openNotifications(context) } }
        Step(4, "来电",
            "在首页打开“权限 → 来电”，授予电话、通话记录和联系人权限。灵动岛即可显示拨号应用的来电和联系人姓名，并提供接听和拒接按钮。")
        Step(5, "将胶囊对准摄像头",
            "打开“外观 → 位置和大小”。调整时，胶囊会变为红色。将它移到摄像头正上方，设置合适的宽度和高度，再点按“保存”。")
        Step(6, "电池设置（小米、华为、三星等）",
            "灵动岛消失时，可检查系统是否允许应用自启动和不受电池限制地在后台运行。")
        Row {
            PillAction("电量") { Perms.openBattery(context) }
            if (Perms.hasAutostart()) {
                Spacer(Modifier.width(8.dp))
                PillAction("自启动") { Perms.openAutostart(context) }
            }
        }
        Step(7, "回复和支付",
            "聊天通知下方会显示应用提供的操作按钮。点按“回复”可直接在灵动岛输入消息。支付应用显示付款页面时会提示“请靠近读卡器”，付款完成后会显示对勾和金额。可前往“首页 → 试用预览”体验。")
        Step(8, "导航",
            "打开 2GIS、Yandex 导航或地图等导航应用时，灵动岛会从其屏幕提取下个转弯的距离、街道和预计到达时间，并从图像识别转向箭头。此功能只读取受支持的导航页面。如果更新后灵动岛消失，请在无障碍设置中关闭服务再重新开启。")
        Step(9, "手势",
            "点按或下滑展开，上滑或点按胶囊外部收起，左右滑动切歌。点按旁边的气泡可展开第二项活动。")
    }
}

@Composable
private fun Step(n: Int, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 9.dp)) {
        Text("$n", color = Ui.Primary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ui.Text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(text, color = Ui.Sub, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val GithubPurple = Color(0xFF8250DF)

/** Главная страница проекта на GitHub — в браузере или приложении GitHub. */
private fun openGithub(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${UpdateChecker.REPO}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** «О приложении»: версия и обновления, помощь и ссылки — отдельно от настроек. */
@Composable
fun AppInfoScreen(open: (Screen) -> Unit) {
    val context = LocalContext.current
    val s by SettingsRepo.state.collectAsState()
    val update by UpdateChecker.state.collectAsState()
    val scope = rememberCoroutineScope()
    val version = remember { UpdateChecker.currentVersion(context) }
    var notes by remember { mutableStateOf(false) }

    Page("关于") {
        AppHeader(version, update)
        UpdateSection()

        SectionHeader("更新")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.SystemUpdate, "检查更新",
                "每 3 小时在 GitHub 检查一次新版本",
                s.autoUpdateCheck, color = Tile.Green) { v ->
                SettingsRepo.update { copy(autoUpdateCheck = v) }
            }
            GroupItem(Pos.Middle, Icons.Rounded.Refresh, "立即检查", updateStatusText(update, version),
                onClick = { scope.launch { UpdateChecker.check(context.applicationContext, force = true) } }, color = Tile.Blue)
            GroupItem(Pos.Last, Icons.Rounded.NewReleases, "更新内容", formatText("版本 {0} 的更改", version,
            ),
                onClick = { notes = true }, color = Tile.Purple) { Arrow() }
        }

        SectionHeader("帮助")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Lightbulb, "使用说明",
                "如何在 Android 13 及以上版本开启灵动岛",
                onClick = { open(Screen.INSTRUCTION) }, color = Tile.Yellow) { Arrow() }
            KeepAliveItem(Pos.Middle, open)
            GroupItem(Pos.Middle, Icons.Rounded.Navigation, "导航诊断",
                "距离未显示时，查看导航、打车或配送应用发送的数据",
                onClick = { open(Screen.DIAG) }, color = Tile.Teal) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.CreditCard, "支付诊断",
                "未显示“支付成功”时，查看灵动岛读取到的支付信息",
                onClick = { open(Screen.PAYDIAG) }, color = Tile.Green) { Arrow() }
            AppDetailsItem(Pos.Last)
        }

        SectionHeader("应用图标")
        GroupItem(Pos.Single, Icons.Rounded.Apps, "桌面图标",
            "确认可以通过快捷设置磁贴打开应用后，再隐藏应用图标",
            onClick = { open(Screen.LAUNCHER) }, color = Tile.Purple) { Arrow() }

        SupportAuthorItem { open(Screen.SUPPORT) }

        SectionHeader("项目")
        Group {
            GroupItem(Pos.First, ImageVector.vectorResource(R.drawable.ic_github), "GitHub 仓库",
                "项目说明、新版本和源代码",
                onClick = { openGithub(context) }, color = GithubPurple) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Info, "关于灵动岛",
                "功能简介和设计灵感",
                onClick = { open(Screen.ABOUT) }, color = Tile.Indigo) { Arrow() }
        }
    }

    if (notes) NotesDialog { notes = false }
}

/** Шапка «О приложении»: значок, название, версия и есть ли обновление. */
@Composable
private fun AppHeader(version: String, update: UpdateState) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Ui.Card).padding(vertical = 26.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Как значок приложения на рабочем столе: капсула на сиреневом
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(colorResource(R.color.launcher_bg)), contentAlignment = Alignment.Center) {
            Image(ImageVector.vectorResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(126.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("灵动岛中文版", color = Ui.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(formatText("版本 {0}", version), color = Ui.Sub, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp))
        val (label, color) = when (update) {
            UpdateState.UpToDate -> "已是最新版本" to Tints.Green
            is UpdateState.Available -> formatText("版本 {0} 已发布", update.release.version) to Ui.Primary
            UpdateState.Checking -> "正在检查更新…" to Ui.Sub
            is UpdateState.Error -> "检查更新失败" to Tints.Orange
            UpdateState.Idle -> null to Ui.Sub
        }
        if (label != null) {
            Text(
                label, color = readableAccent(color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp).clip(CircleShape).background(color.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

/** «Об острове»: что он умеет, откуда идея и как устроен. */
@Composable
fun IdeaScreen(onBack: () -> Unit) {
    Page("关于灵动岛", onBack) {
        IslandPreview()
        SectionHeader("功能说明")
        InfoText(
            "在 Android 手机的前置摄像头上方显示胶囊。支持带封面、均衡器和同步歌词的音乐播放、环形计时器、秒表、下载进度、亮度可调的手电筒、消息回复、支付状态、导航、充电和系统事件。第二项活动会显示在胶囊旁的气泡中。",
        )
        SectionHeader("灵感来源")
        InfoText(
            "设计灵感和交互来自灵动岛的 Windows 版（github.com/mihailkotovski/DynamicIsland），包括弹簧动画、点击展开播放器、横滑切歌、带环形进度和铃声的 1 至 99 分钟计时器，以及 LRCLIB 歌词。",
        )
        SectionHeader("工作原理")
        InfoText(
            "无障碍服务负责显示胶囊。音乐数据来自系统媒体会话，进度和计时器数据来自通知。胶囊有内容时才会播放动画。启用“减少视觉效果”可关闭均衡器和果冻动画。",
        )
    }
}

@Composable
internal fun InfoText(text: String) {
    Text(
        text, color = Ui.Sub, style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
    )
}

/**
 * Что остров видит в уведомлениях навигаторов, такси и доставки: если расстояние или стрелка
 * не показываются, здесь видно, что именно присылает приложение.
 */
@Composable
fun DiagScreen(onBack: () -> Unit) {
    val dumps by LiveDebug.dumps.collectAsState()
    DumpScreen(
        "导航诊断",
        "打开导航、打车或配送应用后返回此页，可查看其通知内容。若灵动岛未显示距离或转向箭头，可点按“复制全部”获取诊断信息。",
        "暂无导航、打车或配送通知。",
        dumps.values.toList(), onBack,
    )
}

/**
 * Что остров увидел при оплате: экран оплаты, уведомления и СМС банков и как он их понял. Если «Оплачено»
 * не появилось, здесь видно почему.
 */
@Composable
fun PayDiagScreen(onBack: () -> Unit) {
    val log by PayDebug.log.collectAsState()
    DumpScreen(
        "支付诊断",
        "使用手机支付后，返回此处查看灵动岛识别到的支付页面、银行通知或短信，以及解析结果。若未显示“支付成功”，可点按“复制全部”获取诊断信息。记录仅保留在手机内存中，重启后清除。",
        "暂未检测到支付页面或银行通知。",
        log, onBack,
    )
}

/** «Почему не показано»: что остров решил о последних уведомлениях — только приложение и причина. */
@Composable
fun NotifDiagScreen(onBack: () -> Unit) {
    val log by NotifDebug.log.collectAsState()
    DumpScreen(
        "未显示的原因",
        "收到一条未出现在灵动岛的通知后，返回此处查看处理结果。记录只包含应用名称和原因，重启后会清除。",
        "暂无应用通知。",
        log, onBack,
    )
}

@Composable
private fun DumpScreen(title: String, intro: String, empty: String, items: List<String>, onBack: () -> Unit) {
    val context = LocalContext.current
    Page(title, onBack) {
        InfoText(intro)
        if (items.isEmpty()) {
            Text(empty, color = Ui.Sub, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp))
        } else {
            Row {
                PillAction("复制全部") {
                    // Суммы и тексты банков: Android 13+ не показывает такой буфер обмена во всплывающем превью
                    val clip = ClipData.newPlainText(title, items.joinToString("\n\n"))
                    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
                }
            }
            items.forEach { dump ->
                Text(
                    dump, color = Ui.Text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Ui.Card).padding(12.dp),
                )
            }
        }
    }
}
