package com.akira.island.face

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.*
import com.akira.island.ui.screens.SettingsHint
import kotlinx.coroutines.delay
import rikka.shizuku.Shizuku

/** Permission requests are explicit user actions, never a side-effect of opening settings. */
@Composable
fun FaceSettings(enabled: Boolean, onEnabled: (Boolean) -> Unit) {
    val context=LocalContext.current
    val runtime by FaceUnlockState.availability.collectAsState()
    val service by IslandBus.serviceRunning.collectAsState()
    val revision by FaceUnlockState.revision.collectAsState()
    val settings by SettingsRepo.state.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    var requestFailed by remember { mutableStateOf(false) }
    var example by remember { mutableIntStateOf(0) }
    var demo by remember { mutableStateOf(FacePhase.HIDDEN) }
    DisposableEffect(Unit) {
        val received=Shizuku.OnBinderReceivedListener { FaceUnlockState.refresh() }
        val dead=Shizuku.OnBinderDeadListener { FaceUnlockState.refresh() }
        val result=Shizuku.OnRequestPermissionResultListener { _, _ -> FaceUnlockState.refresh() }
        Shizuku.addBinderReceivedListenerSticky(received); Shizuku.addBinderDeadListener(dead)
        Shizuku.addRequestPermissionResultListener(result)
        onDispose { Shizuku.removeBinderReceivedListener(received); Shizuku.removeBinderDeadListener(dead); Shizuku.removeRequestPermissionResultListener(result) }
    }
    val access=remember(revision,runtime,service,enabled) { if(enabled) FaceUnlockState.access() else FaceAvailability.OFF }
    val status=when {
        !enabled -> "关闭"
        !service -> "在首页开启灵动岛"
        access == FaceAvailability.SHIZUKU_STOPPED -> "安装并启动 Shizuku"
        access == FaceAvailability.PERMISSION_NEEDED -> "需要 Shizuku 权限"
        access == FaceAvailability.BACKEND_UNSUPPORTED -> "需要 Shizuku 13 或更高版本，且通过 ADB 模式运行"
        runtime == FaceAvailability.PAUSED -> "熄屏时暂停"
        runtime == FaceAvailability.EVENTS_SEEN -> "已检测到人脸解锁事件。可分别测试人脸、PIN 码和指纹解锁。"
        runtime == FaceAvailability.CONNECTION_FAILED -> "Shizuku 连接失败。请重启 Shizuku，然后点按“检查”。"
        runtime == FaceAvailability.SOURCE_UNAVAILABLE -> "Shizuku 已连接，暂时无法获取系统事件。"
        runtime == FaceAvailability.WAITING_FOR_EVENTS -> "事件来源已连接。请熄屏后使用人脸解锁，检查设备兼容性。"
        else -> "正在连接事件来源…"
    }
    SectionHeader("面部识别")
    GroupToggle(Pos.Single,Icons.Rounded.Face,"面容识别 · 仅使用面部",
        "仅在确认通过人脸解锁后播放动画，需要 Shizuku", enabled,color=Tile.Indigo) { onEnabled(it) }
    SettingsHint(status)
    if (enabled) {
        SettingsHint("请单独设置 Shizuku。设备重启后通常需重新启动 Shizuku。该模式下仅在确认人脸解锁后显示动画，并隐藏通用设备解锁横幅。")
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            TextButton(onClick={
                requestFailed=false
                if (access == FaceAvailability.PERMISSION_NEEDED) {
                    runCatching { Shizuku.requestPermission(7461) }.onFailure { requestFailed=true }
                } else FaceUnlockState.reconnect()
            }) { Text(if(access == FaceAvailability.PERMISSION_NEEDED) "允许访问" else "检查") }
            TextButton(onClick={ runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/guide/setup/"))) } }) {
                Text("设置指引")
            }
        }
        if(requestFailed) SettingsHint("无法请求权限，请检查 Shizuku 是否正在运行。")
    }
    TextButton(onClick={example++},modifier=Modifier.testTag("face-preview")) { Text("预览动画") }
    LaunchedEffect(example) {
        if(example==0) return@LaunchedEffect
        demo=FacePhase.SCANNING; delay(1_400); demo=FacePhase.SUCCESS; delay(1_200); demo=FacePhase.HIDDEN
    }
    fun closeExample() { example=0; demo=FacePhase.HIDDEN }
    if(demo!=FacePhase.HIDDEN) AlertDialog(
        onDismissRequest=::closeExample,
        title={ Text("预览动画") },
        text={ Row(Modifier.fillMaxWidth().testTag("face-demo"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            FaceUnlockCard(demo,settings.forPowerSave(powerSave).reduceEffects)
            Text("面部识别动画预览",color=Ui.Sub,modifier=Modifier.weight(1f))
        } },
        confirmButton={ TextButton(onClick=::closeExample) { Text("关闭") } },
    )
}
