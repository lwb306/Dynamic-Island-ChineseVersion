package com.akira.island.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.akira.island.data.BriefClockStyle
import com.akira.island.data.ContactShortcut
import com.akira.island.data.ExtrasRepo
import com.akira.island.service.WeatherCity
import com.akira.island.service.WeatherRepo
import com.akira.island.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ExtrasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s by ExtrasRepo.state.collectAsState()
    val scope = rememberCoroutineScope()
    var pickApps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf<List<WeatherCity>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var clockStyle by remember { mutableStateOf(false) }
    val stepPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        ExtrasRepo.update { copy(steps = granted) }
    }
    val contact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null && uri.scheme == "content" && uri.authority == "com.android.contacts") {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf("display_name"), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: "联系人"
            ExtrasRepo.update { copy(contacts = (contacts.filter { it.uri != uri.toString() } + ContactShortcut(name, uri.toString())).takeLast(6)) }
        }
    }
    Page("更多控件", onBack) {
        GroupToggle(Pos.Single, Icons.Rounded.Dashboard, "概览",
            "在空闲灵动岛的展开面板中分三页显示时钟、步数和天气",
            s.briefEnabled, color = Tile.Purple) { ExtrasRepo.update { copy(briefEnabled = it) } }
        if (s.briefEnabled) {
            GroupItem(Pos.Single, Icons.Rounded.Schedule, "时钟样式", s.briefClockStyle.title,
                color = Tile.Purple, onClick = { clockStyle = true })
            SettingsHint("概览可显示已启用的步数统计和所选城市的天气。快捷方式和控件位于下方。解锁后才会显示步数、天气和快捷方式。")
        }
        GroupToggle(Pos.Single, Icons.Rounded.Tune, "控件",
            "在空闲灵动岛的展开面板中显示音量、亮度和通话记录", s.controls, color = Tile.Indigo) {
            ExtrasRepo.update { copy(controls = it) }
        }
        if (!s.briefEnabled) GroupToggle(Pos.Single, Icons.Rounded.Schedule, "指针时钟",
            "在空闲灵动岛的展开面板中显示时钟", s.analogClock, color = Tile.Purple) { ExtrasRepo.update { copy(analogClock = it) } }
        GroupToggle(Pos.Single, Icons.Rounded.DirectionsWalk, "计步器",
            "自启用起统计当天的步数，需要设备配有计步传感器", s.steps, color = Tile.Green) { enabled ->
            val sensor = context.getSystemService(android.hardware.SensorManager::class.java)?.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER)
            if (enabled && sensor == null) error = "此设备没有计步传感器"
            else if (enabled && android.os.Build.VERSION.SDK_INT >= 29) stepPermission.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
            else ExtrasRepo.update { copy(steps = enabled) }
        }
        SectionHeader("快捷方式")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Apps, "选择应用", "最多 6 个应用",
                color = Tile.Purple, onClick = { pickApps = true })
            s.apps.forEach { pkg ->
                val visual = com.akira.island.island.rememberAppShortcut(pkg)
                SelectedShortcutRow(visual.label, visual.icon, null) { ExtrasRepo.update { copy(apps = this.apps - pkg) } }
            }
            GroupItem(Pos.Middle, Icons.Rounded.PersonAdd, "添加联系人", "打开联系人卡片，最多添加 6 位", color = Tile.Green, onClick = { runCatching { contact.launch(null) }.onFailure { error = "无法打开联系人" } })
            s.contacts.forEach { c ->
                SelectedShortcutRow(c.name, null, c.name) { ExtrasRepo.update { copy(contacts = contacts - c) } }
            }
            GroupItem(Pos.Last, Icons.Rounded.Info, "你的快捷方式",
                "应用和联系人会显示在空闲灵动岛的展开面板中。锁屏时隐藏联系人。")
        }
        SectionHeader("天气")
        val forecast by WeatherRepo.state.collectAsState()
        val forecastLoading by WeatherRepo.loading.collectAsState()
        val forecastError by WeatherRepo.error.collectAsState()
        LaunchedEffect(s.weatherEnabled, s.weatherCity, s.latitude, s.longitude) {
            if (s.weatherEnabled && s.weatherCity.isNotBlank()) WeatherRepo.refresh(force = false)
        }
        GroupToggle(Pos.Single, Icons.Rounded.Cloud, if (s.briefEnabled) "概览中的天气" else "灵动岛菜单中的天气",
            s.weatherCity.ifBlank { "请先选择城市" }, s.weatherEnabled, color = Tile.Teal) {
            ExtrasRepo.update { copy(weatherEnabled = it && weatherCity.isNotBlank()) }
        }
        if (s.weatherEnabled && s.weatherCity.isNotBlank()) {
            forecast?.takeIf { it.city == s.weatherCity && System.currentTimeMillis() - it.updatedAt in 0..3_600_000L }?.let { weather ->
                Text(String.format(java.util.Locale.ROOT, "%.0f°C", weather.temperature) + " · " + weather.summary(), color = Ui.Text)
            }
            if (forecastLoading) Text("正在加载天气…", color = Ui.Sub)
            else forecastError?.let { Text(it, color = Ui.Sub) }
            TextButton(enabled = !forecastLoading, onClick = { scope.launch { WeatherRepo.refresh() } }) {
                Text("刷新天气")
            }
        }
        OutlinedTextField(query, { query = it.take(100) }, label = { Text("城市") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        TextButton(enabled = !busy && query.trim().length >= 2, onClick = {
            scope.launch {
                busy = true; error = null
                try {
                    cities = WeatherRepo.cities(query)
                    if (cities.isEmpty()) error = "找不到城市"
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { error = "城市搜索失败，请检查网络连接。" }
                finally { busy = false }
            }
        }) { Text(if (busy) "正在搜索…" else "搜索城市") }
        error?.let { Text(it, color = Ui.Sub) }
        cities.forEach { city ->
            TextButton(onClick = {
                ExtrasRepo.update { copy(weatherCity = city.name, latitude = city.latitude, longitude = city.longitude, weatherEnabled = true) }
                cities = emptyList()
            }) { Text(city.name) }
        }
        Text("天气预报由 Open-Meteo 提供（CC BY 4.0）。所选城市及其坐标会发送给 Open-Meteo。亮屏时每 15 分钟刷新一次，无需定位权限。", color = Ui.Sub, modifier = Modifier.padding(vertical = 12.dp))
    }
    if (clockStyle) ChoiceDialog("时钟样式", BriefClockStyle.entries.toList(), s.briefClockStyle,
        { it.title }, { style -> ExtrasRepo.update { copy(briefClockStyle = style) } }) { clockStyle = false }
    if (pickApps) AppPicker(
        "最多选择 6 个应用", s.apps.toSet(),
        onDismiss = { pickApps = false },
        onApply = { selected ->
            ExtrasRepo.update { copy(apps = selected.toList()) }
            pickApps = false
        },
        limit = 6,
    )
}
