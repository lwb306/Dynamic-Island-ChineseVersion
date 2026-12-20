@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.akira.island.island

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.akira.island.core.AlarmInfo
import com.akira.island.core.BatteryInfo
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.Tints
import com.akira.island.core.formatText
import com.akira.island.data.BriefClockStyle
import com.akira.island.data.ExtraSettings
import com.akira.island.data.IslandSettings
import com.akira.island.service.StepRepo
import com.akira.island.service.WeatherRepo
import com.akira.island.ui.PageRateEffect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

// 标题、页码、无障碍说明和页面内容共用此顺序。
internal enum class BriefPage(val title: String) {
    CLOCK("日期和时间"), WEATHER("天气"), STEPS("今日步数"),
}

/** A bounded horizontal pager; the expanded island remains the only vertical scroll container. */
@Composable
internal fun BriefPanel(
    s: IslandSettings,
    extras: ExtraSettings,
    battery: BatteryInfo,
    now: Long,
    time: String,
    date: String,
    alarm: AlarmInfo?,
) {
    val locked by IslandBus.locked.collectAsState()
    val steps by StepRepo.count.collectAsState()
    val weather by WeatherRepo.state.collectAsState()
    val weatherLoading by WeatherRepo.loading.collectAsState()
    val weatherError by WeatherRepo.error.collectAsState()
    // 数字时钟每分钟才走一次。新天气可能刚在这分钟内返回，应立即显示。
    val weatherNow = remember(now, weather?.updatedAt) { maxOf(now, System.currentTimeMillis()) }
    val details = briefDetails(extras, locked, steps, weather, weatherNow, weatherLoading, weatherError)
    val pages = BriefPage.entries
    val pager = rememberPagerState(pageCount = { pages.size })
    PageRateEffect(pager.isScrollInProgress && !LocalIslandPreview.current)
    val scope = rememberCoroutineScope()
    fun turnPage(delta: Int) {
        scope.launch {
            val target = (pager.currentPage + delta).coerceIn(pages.indices)
            if (s.reduceEffects) pager.scrollToPage(target) else pager.animateScrollToPage(target)
        }
    }
    val pageDescription = formatText("第 {0} 页，共 {1} 页：{2}", pager.currentPage + 1, pages.size, pages[pager.currentPage].title)
    // Pages wrap their content. A finite cross-axis cap also supports the outer vertical scroller.
    val maxPageHeight = (480f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    // Keep line height relative when FitText reduces a clock or grows the step count.
    ProvideTextStyle(LocalTextStyle.current.copy(lineHeight = 1.2.em)) {
        Column(Modifier.fillMaxWidth().testTag("brief-panel")) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { turnPage(-1) },
                    enabled = pager.currentPage > 0,
                    modifier = Modifier.size(48.dp).testTag("brief-previous"),
                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "上一页", tint = Color.White.copy(alpha = if (pager.currentPage > 0) 0.8f else 0.2f)) }
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { stateDescription = pageDescription }, horizontalAlignment = Alignment.CenterHorizontally) {
                    FitText("概览", Color.White, 14.sp, 8.sp, FontWeight.SemiBold.island)
                    Row(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(pages.size) { page ->
                            Box(Modifier.size(5.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = if (pager.currentPage == page) 0.9f else 0.25f)))
                        }
                    }
                }
                IconButton(
                    onClick = { turnPage(1) },
                    enabled = pager.currentPage < pages.lastIndex,
                    modifier = Modifier.size(48.dp).testTag("brief-next"),
                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "下一页", tint = Color.White.copy(alpha = if (pager.currentPage < pages.lastIndex) 0.8f else 0.2f)) }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth().heightIn(max = maxPageHeight).testTag("brief-pages"),
                key = { pages[it] },
            ) { page ->
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 1.dp)
                        .clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.06f))
                        .padding(8.dp).testTag("brief-page-$page"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val item = pages[page]
                    FitText(item.title, Tints.Lavender, 13.sp, 9.sp, FontWeight.Medium.island, Modifier.fillMaxWidth())
                    when (item) {
                        BriefPage.CLOCK -> BriefClockPage(s, extras.briefClockStyle, battery, now, time, date, alarm, locked)
                        BriefPage.WEATHER -> BriefWeatherPage(details) { scope.launch { WeatherRepo.refresh() } }
                        BriefPage.STEPS -> BriefStepsPage(details)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.BriefClockPage(
    s: IslandSettings,
    style: BriefClockStyle,
    battery: BatteryInfo,
    now: Long,
    time: String,
    date: String,
    alarm: AlarmInfo?,
    locked: Boolean,
) {
    val context = LocalContext.current
    when (style) {
        BriefClockStyle.DIGITAL -> FitText(time, Color.White, 38.sp, 10.sp, FontWeight.Normal.island,
            Modifier.fillMaxWidth().testTag("brief-clock"), Digits)
        BriefClockStyle.SPLIT -> {
            val hour = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "HH" else "h", Lang.locale).format(Date(now))
            val minute = SimpleDateFormat("mm", Lang.locale).format(Date(now))
            Row(Modifier.fillMaxWidth().testTag("brief-clock").clearAndSetSemantics { contentDescription = time },
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(hour, minute).forEach { part ->
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Tints.Lavender.copy(alpha = 0.15f)).padding(6.dp), contentAlignment = Alignment.Center) {
                        FitText(part, Color.White, 32.sp, 10.sp, FontWeight.Medium.island, style = Digits)
                    }
                }
            }
            if (!DateFormat.is24HourFormat(context)) {
                FitText(SimpleDateFormat("a", Lang.locale).format(Date(now)), Tints.Lavender, 12.sp, 9.sp, FontWeight.Normal.island, Modifier.fillMaxWidth())
            }
        }
        BriefClockStyle.ANALOG -> {
            AnalogClock(now, Modifier.fillMaxWidth().height(64.dp))
            FitText(time, Color.White, 20.sp, 10.sp, FontWeight.Normal.island,
                Modifier.fillMaxWidth().testTag("brief-clock"), Digits)
        }
    }
    Text(date, color = Color.LightGray, fontSize = 13.sp, lineHeight = 17.sp,
        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    PinnedShortcutRow()
    if (battery.level >= 0) Row(Modifier.testTag("brief-battery"), verticalAlignment = Alignment.CenterVertically) {
        BatteryGlyph(battery.level, when {
            battery.charging -> Tints.Green
            battery.level <= 15 -> Tints.Red
            else -> Color.White
        }, Modifier.size(26.dp, 13.dp).testTag("expanded-brief-battery-icon"))
        Spacer(Modifier.width(6.dp))
        Text("${battery.level}%", color = Color.White, fontSize = 14.sp, style = Digits, maxLines = 1, softWrap = false)
    }
    alarm?.takeIf { it.triggerAt - now in 1..86_400_000L }?.let { next ->
        val alarmTime = wakeTime(context, next.triggerAt)
        val remaining = durationWords(next.triggerAt - now)
        val description = formatText("{0} · {1} 后", alarmTime, remaining)
        Row(Modifier.fillMaxWidth().testTag("brief-alarm")
            .then(if (!locked) Modifier.clickable { openAlarm(context, next) } else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Ios.alarm, null, tint = AlarmTint, modifier = Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                FitText(alarmTime, AlarmTint, 14.sp, 9.sp, FontWeight.Medium.island, Modifier.fillMaxWidth(), Digits)
                FitText(remaining, AlarmTint.copy(alpha = 0.8f), 11.sp, 8.sp, FontWeight.Normal.island, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ColumnScope.BriefStepsPage(details: BriefDetails) {
    when (details.stepsStatus) {
        BriefDataStatus.HIDDEN -> BriefMessage("解锁手机后查看")
        BriefDataStatus.DISABLED -> BriefMessage("在“更多控件”中启用计步器")
        BriefDataStatus.UNAVAILABLE -> BriefMessage("正在等待计步传感器数据")
        BriefDataStatus.READY -> {
            FitText(NumberFormat.getIntegerInstance(Lang.locale).format(details.steps), Color.White, 44.sp, 12.sp,
                FontWeight.Medium.island, Modifier.fillMaxWidth().testTag("brief-step-count"), Digits)
            Text("从启用起记录当天步数", color = Color.LightGray,
                fontSize = 13.sp, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ColumnScope.BriefWeatherPage(details: BriefDetails, refresh: () -> Unit) {
    if (details.weatherStatus != BriefDataStatus.HIDDEN && details.weatherStatus != BriefDataStatus.DISABLED) {
        details.weatherCity?.let { city ->
            Text(city, color = Color.White, fontSize = 14.sp, lineHeight = 18.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("brief-weather-city"))
        }
    }
    when (details.weatherStatus) {
        BriefDataStatus.HIDDEN -> BriefMessage("解锁手机后查看")
        BriefDataStatus.DISABLED -> BriefMessage("在“更多控件”中选择城市并启用天气")
        BriefDataStatus.UNAVAILABLE -> BriefMessage(when {
            details.weatherLoading -> "正在加载天气…"
            details.weatherError != null -> details.weatherError
            else -> "暂时无法获取天气"
        })
        BriefDataStatus.READY -> details.weather?.let { weather ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherGlyph(weather, Modifier.size(24.dp), announce = false)
                FitText(String.format(Lang.locale, "%.0f°C", weather.temperature), Color.White, 38.sp, 12.sp,
                    FontWeight.Normal.island, Modifier.weight(1f), Digits)
            }
            Text(weather.summary(), color = Color.LightGray, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (details.weatherError != null) Text(details.weatherError, color = Color.LightGray,
                fontSize = 11.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    if (details.weatherStatus != BriefDataStatus.HIDDEN && details.weatherStatus != BriefDataStatus.DISABLED) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                details.weather?.let { weather ->
                    FitText(if (details.weatherLoading) "正在加载天气…" else "已更新",
                        Color.LightGray, 11.sp, 8.sp, FontWeight.Normal.island, Modifier.fillMaxWidth())
                    FitText(wakeTime(LocalContext.current, weather.updatedAt),
                        Color.LightGray, 11.sp, 8.sp, FontWeight.Normal.island, Modifier.fillMaxWidth(), Digits)
                }
            }
            IconButton(onClick = refresh, enabled = !details.weatherLoading,
                modifier = Modifier.size(40.dp).testTag("brief-weather-refresh")) {
                Icon(Icons.Rounded.Refresh, "刷新天气", tint = Color.White.copy(alpha = if (details.weatherLoading) 0.3f else 0.8f), modifier = Modifier.size(18.dp))
            }
        }
        FitText("Open-Meteo · CC BY 4.0", Color.Gray, 10.sp, 8.sp, FontWeight.Normal.island, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColumnScope.BriefMessage(message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
        Text(message, color = Color.LightGray, fontSize = 14.sp, lineHeight = 20.sp,
            maxLines = 6, overflow = TextOverflow.Ellipsis)
    }
}
