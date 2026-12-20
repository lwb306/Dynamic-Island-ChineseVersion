package com.akira.island.island

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Tints
import com.akira.island.core.formatText
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.service.HotspotStatus
import com.akira.island.service.HotspotTraffic
import com.akira.island.service.SamsungHotspot
import com.akira.island.ui.PageRateEffect
import java.util.Locale

@Composable
internal fun HotspotDetails(status: HotspotStatus) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    Column(Modifier.semantics { contentDescription = "热点详情" }.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WifiTethering, null, tint = Tints.Blue, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text("热点", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold.island)
        }
        Text(status.clients?.let { formatText("已连接设备：{0}", it) }
            ?: "系统暂未报告设备数，可在热点设置中查看",
            color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        if (!locked && !LocalIslandPreview.current && Build.VERSION.SDK_INT >= 36) HotspotStatistics()
        if (!locked) PillButton(Icons.Rounded.Settings, "热点设置") {
            if (openHotspotSettings(context)) Controls.collapse()
            else Toast.makeText(context, "无法打开网络设置", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
internal fun TabbedPages(act: Act, s: IslandSettings, motion: TabMotion, body: @Composable (Act) -> Unit) {
    val locked by IslandBus.locked.collectAsState()
    val activities = LocalActivities.current
    val pages = remember(activities) { activities.hotspotPages() }
    if (locked || LocalIslandPreview.current || pages.isEmpty()) {
        body(act)
        return
    }
    val instant = s.expandStyle == ExpandStyle.INSTANT
    val reduced = s.reduceEffects || s.notch
    val duration = (245 * motionScale(s)).toInt().coerceIn(135, 380)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HotspotTabs(pages, act.id, motion, if (instant || reduced) 0 else duration)
        if (instant) {
            body(act)
            return@Column
        }
        val transition = updateTransition(act.id, label = "tab body")
        PageRateEffect(transition.currentState != transition.targetState || transition.isRunning)
        transition.AnimatedContent(
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                val direction = if (reduced) 0 else motion.direction(targetState)
                val change = if (direction == 0) {
                    fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
                } else {
                    // Move adjacent, equally wide pages together, leaving a small gutter between them.
                    slideInHorizontally(tween(duration, easing = SoftExpansionEasing)) { -tabTravel(it, direction) } togetherWith
                        slideOutHorizontally(tween(duration, easing = SoftExpansionEasing)) { tabTravel(it, direction) }
                }
                change.using(SizeTransform { _, _ -> tween(duration, easing = SoftExpansionEasing) })
            },
        ) { id ->
            // 只按页面切换，热点人数变化等内容更新不重新开启动画。
            val page = sceneActivity(id, act.id, act)
            Box(Modifier.fillMaxWidth()) { body(page) }
        }
    }
}

@Composable
private fun HotspotTabs(pages: List<Act>, selected: String, motion: TabMotion, duration: Int) {
    val haptic = rememberHaptic()
    val scroll = rememberScrollState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val style = LocalTextStyle.current.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium.island)
    val normal = effectiveTextColor(Color.White, style, customizable = true)
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val target = bounds[selected]
    val indicator = target?.let {
        animateRectAsState(it, tween(duration, easing = SoftExpansionEasing), label = "selected tab")
    }
    LaunchedEffect(target, scroll.viewportSize, scroll.maxValue, rtl) {
        if (target == null || scroll.viewportSize <= 0 || scroll.maxValue <= 0) return@LaunchedEffect
        val start = if (rtl) scroll.maxValue + scroll.viewportSize - target.right else target.left
        val end = start + target.width
        val destination = when {
            start < scroll.value -> start
            end > scroll.value + scroll.viewportSize -> end - scroll.viewportSize
            else -> return@LaunchedEffect
        }
        scroll.animateScrollTo(destination.toInt(), tween(duration))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll, enabled = scroll.maxValue > 0).selectableGroup()
        .drawBehind {
            val rect = indicator?.value ?: return@drawBehind
            drawRoundRect(Tints.Blue.copy(alpha = .25f), rect.topLeft, rect.size, CornerRadius(rect.height / 2))
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (page in pages) {
            val title = when (page) {
                is Act.HotspotA -> "热点"
                Act.Idle -> "常用功能"
                Act.Galaxy -> "设备"
                is Act.MediaA -> "音乐"
                is Act.TimerA -> "计时器"
                is Act.StopwatchA -> "秒表"
                is Act.ChronoA -> page.c.recordingKind?.title ?: if (page.c.countDown)
                    "系统倒计时" else "系统秒表"
                is Act.AlarmA -> "闹钟"
                is Act.InboxA -> "消息"
                is Act.ProgressA -> "文件传输"
                is Act.LiveA -> "实时活动"
                is Act.CallA -> "通话"
                is Act.TorchA -> "手电筒"
                is Act.ChargingA, is Act.PayA, is Act.NoticeA -> continue
            }
            val active = selected == page.id
            // 每帧只重绘文字和底色，避免标签栏重新排版。
            val color = animateColorAsState(if (active) Color(0xFF99CDFF) else normal,
                tween(duration / 2), label = "tab title")
            val fill = animateColorAsState(Color.White.copy(alpha = if (active) 0f else .12f),
                tween(duration, easing = SoftExpansionEasing), label = "tab background")
            Box(Modifier.onPlaced { bounds[page.id] = Rect(it.positionInParent(), it.size.toSize()) }
                .clip(CircleShape)
                .drawBehind { drawRect(fill.value) }
                .selectable(active, role = Role.Tab) {
                    if (!active) {
                        haptic()
                        motion.tap(pages, selected, page.id, rtl)
                        Controls.expand(page.id)
                    }
                }.heightIn(min = 38.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                BasicText(title, style = style, maxLines = 1, color = { color.value })
            }
        }
    }
}

@androidx.annotation.RequiresApi(36)
@Composable
private fun HotspotStatistics() {
    val names by HotspotTraffic.interfaces.collectAsState()
    val screen by IslandBus.screenOn.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val visible by IslandBus.overlayVisible.collectAsState()
    if (!screen || !expanded || !visible) return
    DisposableEffect(Unit) {
        SamsungHotspot.detailsVisible.value = true
        onDispose { SamsungHotspot.detailsVisible.value = false }
    }
    if (names.isEmpty()) return
    androidx.compose.runtime.key(names) {
        val stats by remember(names) { HotspotTraffic.observe(names) }.collectAsState(initial = null)
        val total = stats?.total?.let(::hotspotBytes) ?: "—"
        Text(formatText("热点累计流量　{0}", total),
            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold.island)
        val since = stats?.observedSince
        val transferred = stats?.observedBytes
        if (since != null && transferred != null) {
            val elapsed = com.akira.island.core.formatDuration(android.os.SystemClock.elapsedRealtime() - since)
            Text(formatText("本次监测 {0} · 已用 {1}", elapsed, hotspotBytes(transferred)),
                color = Color.LightGray, fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("↓ " + "下载", color = Tints.Blue, fontSize = 13.sp)
                Text(stats?.downloadRate?.let(::hotspotSpeed) ?: "—", color = Color.White, fontSize = 16.sp)
                Text(stats?.download?.let(::hotspotBytes) ?: "—", color = Color.LightGray, fontSize = 12.sp)
            }
            Column(Modifier.weight(1f)) {
                Text("↑ " + "上传", color = Tints.Green, fontSize = 13.sp)
                Text(stats?.uploadRate?.let(::hotspotSpeed) ?: "—", color = Color.White, fontSize = 16.sp)
                Text(stats?.upload?.let(::hotspotBytes) ?: "—", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}

internal fun hotspotSpeed(bytes: Double) = if (bytes < 1000) "${bytes.toLong()} B/s" else transferRateText(bytes)

internal fun hotspotBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> String.format(Locale.ROOT, "%.2f GB", bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_000_000.0)
    bytes >= 1000L -> String.format(Locale.ROOT, "%.1f KB", bytes / 1000.0)
    else -> "$bytes B"
}

private fun openHotspotSettings(context: Context): Boolean {
    // One UI routes TETHER_SETTINGS to a parent page, not the connected devices list.
    for (action in listOf("android.settings.WIFI_AP_SETTINGS", "android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val system = context.packageManager.resolveActivity(intent, PackageManager.MATCH_SYSTEM_ONLY) ?: continue
        intent.setClassName(system.activityInfo.packageName, system.activityInfo.name)
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
    }
    return false
}
