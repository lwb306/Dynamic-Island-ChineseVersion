package com.akira.island.ui.screens

import com.akira.island.island.PreviewScene
import androidx.compose.runtime.saveable.rememberSaveable

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.WidthNormal
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.akira.island.data.IslandFont
import com.akira.island.island.IslandType
import com.akira.island.island.island
import com.akira.island.ui.posOf
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.Tints
import com.akira.island.core.formatText
import com.akira.island.data.Elasticity
import com.akira.island.data.ExpandStyle
import com.akira.island.data.FxRate
import com.akira.island.data.IslandSettings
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
import com.akira.island.ui.SettingsTabs
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui
import com.akira.island.ui.readableAccent

/**
 * «Оформление»: где стоит остров и как он выглядит — положение и размер, цвет и стекло, анимации и эффекты.
 * Что остров показывает и как себя ведёт — во вкладке «Функции».
 */
@Composable
fun CapsuleScreen(open: (Screen) -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    Page("外观", action = { SettingsSearchAction(open) }) {
        IslandPreview()

        SectionHeader("位置和大小")
        Group {
            GroupItem(Pos.First, Icons.Rounded.OpenWith, "位置和大小",
                formatText("胶囊 {0} × {1} dp，请调整至与摄像头对齐", com.akira.island.ui.formatDp(s.widthDp), com.akira.island.ui.formatDp(s.heightDp)),
                color = Tile.Indigo, newFeatures = NewFeature.placement, onClick = { open(Screen.SIZE) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.SwapHoriz, "大小和形状",
                formatText("进行中的活动、展开的灵动岛和通知：宽度 {0}%，文本大小 {1}%", s.expandedWidthPercent, s.contentScale,
                ),
                color = Tile.Purple, onClick = { open(Screen.LOOK) }) { Arrow() }
        }

        SectionHeader("颜色和材质")
        Group {
            GroupItem(Pos.First, Icons.Rounded.FormatColorFill, "颜色和边框",
                "胶囊与卡片的填充、边框、玻璃效果和控件",
                color = Tile.Orange, onClick = { open(Screen.COLORS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.LibraryMusic, "播放器",
                "自定义胶囊样式、封面和歌曲信息",
                color = Tile.Pink, newFeatures = setOf(NewFeature.PLAYER_GRADIENT), onClick = { open(Screen.PLAYER_LOOK) }) { Arrow() }
        }

        SectionHeader("字体")
        GroupItem(Pos.Single, Icons.Rounded.FontDownload, "灵动岛字体",
            "${fontTitle(s)} · ${weightTitle(s.fontWeightShift)}", color = Tile.Pink, onClick = { open(Screen.FONT) }) { Arrow() }

        SectionHeader("动画")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Animation, "灵动岛展开动画",
                "${s.expandStyle.title} · ${s.durationPercent}%",
                color = Tile.Blue, newFeatures = NewFeature.expansion, onClick = { open(Screen.ANIM) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.AutoAwesome, "效果", effectsSummary(s),
                color = Tile.Purple, newFeatures = setOf(NewFeature.TRACK_RHYTHM), onClick = { open(Screen.EFFECTS) }) { Arrow() }
        }
    }
}

/** Пункт «Упругость» с выбором — прямо в «Оформлении», рядом с «Раскрытием острова». */
@Composable
private fun ElasticityItem(pos: Pos, s: IslandSettings, color: Color) {
    var dialog by remember { mutableStateOf(false) }
    GroupItem(pos, Icons.Rounded.Waves, "弹性", s.elasticity.title, color = color, onClick = { dialog = true })
    if (dialog) {
        ChoiceDialog("动画弹性", Elasticity.entries, s.elasticity, { it.title },
            { v -> SettingsRepo.update { copy(elasticity = v) } }) { dialog = false }
    }
}

/** «Размер с активностью»: насколько капсула с навигатором, фонариком или музыкой толще и шире спокойной. */
@Composable
fun LookScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var card by rememberSaveable { mutableStateOf(false) }
    var scene by rememberSaveable { mutableStateOf(PreviewScene.MUSIC) }
    Page("大小和形状", onBack, preview = {
        SettingsPreview(card, scene, onScene = { scene = it }, onCardChange = { card = it })
    }) {
        if (!card) {
            SectionHeader("活动胶囊")
            SettingsHint("有活动时增加胶囊尺寸。基础尺寸和摆放位置可在“位置和大小”中调整。")
            Group {
                GroupSlider(Pos.First, Icons.Rounded.LineWeight, "额外高度", s.activeExtra.toFloat(), 0f..14f, "+${s.activeExtra} dp", color = Tile.Purple) {
                    v -> SettingsRepo.update { copy(activeExtra = v.toInt()) }
                }
                GroupSlider(Pos.Last, Icons.Rounded.SwapHoriz, "额外宽度", s.activeWidth.toFloat(), 0f..200f, "+${s.activeWidth} dp", color = Tile.Blue) {
                    v -> SettingsRepo.update { copy(activeWidth = (v / 5).toInt() * 5) }
                }
            }
        } else {
            SectionHeader("展开的卡片和通知")
            Group {
                GroupSlider(Pos.First, Icons.Rounded.WidthNormal, "卡片宽度", s.expandedWidthPercent.toFloat(), 60f..100f, "${s.expandedWidthPercent}%", color = Tile.Blue) {
                    v -> SettingsRepo.update { copy(expandedWidthPercent = (v / 5).toInt() * 5) }
                }
                GroupSlider(Pos.Middle, Icons.Rounded.TextIncrease, "文本和图标大小", s.contentScale.toFloat(), 70f..130f, "${s.contentScale}%", color = Tile.Pink) {
                    v -> SettingsRepo.update { copy(contentScale = (v / 5).toInt() * 5) }
                }
                GroupSlider(Pos.Last, Icons.Rounded.Height, "最大高度", s.expandedMaxHeight.toFloat(), 180f..480f, "${s.expandedMaxHeight} dp", color = Tile.Blue) {
                    v -> SettingsRepo.update { copy(expandedMaxHeight = (v / 30).roundToInt() * 30) }
                }
            }
            SettingsHint("限制长卡片的高度，超出部分可滚动查看。较短的卡片维持原高度。")
        }
        SectionHeader("圆角")
        val radius = if (card) s.expandedCornerRadius else s.cornerRadius
        SettingsTabs(listOf(true, false), radius < 0, { if (it) "自动" else "自定义圆角" }) { auto ->
            SettingsRepo.update { if (card) copy(expandedCornerRadius = if (auto) -1 else 32) else copy(cornerRadius = if (auto) -1 else height / 2) }
        }
        if (radius >= 0) GroupSlider(Pos.Single, Icons.Rounded.RoundedCorner, "圆角半径", radius.toFloat(), if (card) 0f..60f else 0f..45f, "$radius dp", color = Tile.Purple) {
            v -> SettingsRepo.update { if (card) copy(expandedCornerRadius = v.roundToInt()) else copy(cornerRadius = v.roundToInt()) }
        }
        if (s.notch) {
            GroupSlider(Pos.Single, Icons.Rounded.RoundedCorner, "异形屏顶部圆角", s.notchTopRadius.toFloat(), 0f..30f, "${s.notchTopRadius} dp", color = Tile.Teal) {
                v -> SettingsRepo.update { copy(notchTopRadius = v.roundToInt()) }
            }
        }
    }
}

/** «Раскрытие острова»: как остров раскрывается, насколько пружинит и сколько видно события. */
@Composable
fun AnimScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    val workInProgress = "开发中"
    var styleDialog by remember { mutableStateOf(false) }
    var previewOpen by remember { mutableStateOf(false) }
    LaunchedEffect(s.expandStyle, s.durationPercent, s.elasticity, s.liquidExpand, s.reduceEffects) {
        previewOpen = false
        kotlinx.coroutines.delay(500)
        previewOpen = true
    }

    Page("灵动岛展开动画", onBack, action = {
        Text("重置", color = Ui.Sub, fontSize = 16.sp, modifier = Modifier.clickable { SettingsRepo.resetAnimations() })
    }, preview = {
        SettingsPreview(previewOpen, onExpand = { previewOpen = !previewOpen }, previewPlacement = true)
    }) {
        SectionHeader("位置")
        GroupToggle(Pos.Single, Icons.Rounded.Height, "在状态栏下方显示卡片",
            "竖屏时将展开卡片移至状态栏下方。消息横幅的位置可在“功能 → 通知”中单独调整。",
            s.expandBelowStatusBar, color = Tile.Blue) { SettingsRepo.update { copy(expandBelowStatusBar = it) } }
        SectionHeader("动态效果")
        Group {
            GroupItem(Pos.First, Icons.Rounded.Animation, "展开样式", s.expandStyle.title, color = Tile.Purple,
                badge = workInProgress.takeIf { s.expandStyle == ExpandStyle.SOFT }, newFeatures = NewFeature.expansion,
                onClick = { styleDialog = true })
            GroupSlider(
                Pos.Middle, Icons.Rounded.Speed, "时长",
                value = s.durationPercent.toFloat(), range = 0f..100f, label = "${s.durationPercent}%", color = Tile.Indigo,
            ) { v -> SettingsRepo.update { copy(durationPercent = v.toInt()) } }
            ElasticityItem(Pos.Middle, s, Tile.Teal)
            GroupToggle(Pos.Middle, Icons.Rounded.BubbleChart, "流体展开动画",
                "内容随灵动岛一起展开", s.liquidExpand, color = Tile.Indigo) {
                v -> SettingsRepo.update { copy(liquidExpand = v) }
            }
            GroupToggle(Pos.Last, Icons.Rounded.BlurOn, "减少视觉效果",
                "有助于改善性能较低设备的流畅度",
                s.reduceEffects, color = Tile.Gray) { v -> SettingsRepo.update { copy(reduceEffects = v) } }
        }
    }

    if (styleDialog) {
        ChoiceDialog("展开样式", ExpandStyle.entries, s.expandStyle, { it.title },
            { v -> SettingsRepo.update { copy(expandStyle = v) } },
            optionFeature = { style ->
                when (style) {
                    ExpandStyle.SOFT -> NewFeature.SOFT_EXPANSION
                    ExpandStyle.HYPEROS -> NewFeature.HYPEROS_EXPANSION
                    else -> null
                }
            },
            optionBadge = { style -> workInProgress.takeIf { style == ExpandStyle.SOFT } },
        ) { styleDialog = false }
    }
}

/** Что включено в «Эффектах» — подпись пункта. */
private fun effectsSummary(s: IslandSettings): String {
    if (s.reduceEffects) return "已关闭，因为已启用“减少视觉效果”"
    val on = listOfNotNull(
        "模糊".takeIf { s.fxBlur },
        "均衡器".takeIf { s.fxEqualizer },
        "光晕".takeIf { s.fxGlow },
        "支付波纹".takeIf { s.fxPay },
        "抖动".takeIf { s.fxShake },
    )
    return if (on.isEmpty()) "全部关闭" else on.joinToString(", ").replaceFirstChar { it.uppercase() }
}

/** «Эффекты»: каждый живой эффект острова включается и выключается отдельно. */
@Composable
fun EffectsScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var rateDialog by remember { mutableStateOf(false) }
    Page("效果", onBack, action = {
        Text("重置", color = Ui.Sub, fontSize = 16.sp, modifier = Modifier.clickable { SettingsRepo.resetEffects() })
    }, preview = { SettingsPreview(scene = PreviewScene.MUSIC) }) {
        if (s.reduceEffects) {
            Text(
                "“灵动岛展开动画”中的“减少视觉效果”已启用，动态效果已暂停。",
                color = readableAccent(Tints.Orange), fontSize = 14.sp, modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        SectionHeader("动态效果")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.BlurCircular, "切换时模糊",
                "灵动岛内容切换时带有模糊过渡（Android 12 及以上版本）",
                s.fxBlur, color = Tile.Blue) { v -> SettingsRepo.update { copy(fxBlur = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.GraphicEq, "动态均衡器",
                "音乐和通话的音波会动态变化。关闭后改为静态显示，以节省电量。",
                s.fxEqualizer, color = Tile.Pink) { v -> SettingsRepo.update { copy(fxEqualizer = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.GraphicEq, "使用曲目目录中的节拍数据",
                "MusicBrainz 根据歌名、歌手、专辑和时长匹配歌曲。AcousticBrainz 为目录内的歌曲提供节拍时间。",
                s.trackRhythmEqualizer, color = Tile.Teal, badge = "实验功能", newFeature = NewFeature.TRACK_RHYTHM) { enabled ->
                SettingsRepo.update { copy(trackRhythmEqualizer = enabled) }
            }
            // Раскрытие и смена содержимого всегда идут с частотой экрана — это только для того, что движется постоянно
            GroupItem(Pos.Middle, Icons.Rounded.Speed, "均衡器帧率",
                formatText("{0}，以及手电筒和导航的亮点提示", s.fxRate.title,
                ),
                color = Tile.Indigo, onClick = { rateDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.NotificationsActive, "抖动",
                "响铃模式变化时胶囊会抖动，计时结束时铃铛会摇晃",
                s.fxShake, color = Tile.Orange) { v -> SettingsRepo.update { copy(fxShake = v) } }
        }

        ArtworkGlowSettings(s)

        SectionHeader("系统效果")
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Contactless, "支付波纹",
                "显示 NFC 波纹，支付成功时闪烁",
                s.fxPay, color = Tile.Teal) { v -> SettingsRepo.update { copy(fxPay = v) } }
            GroupToggle(Pos.Last, Icons.Rounded.BatterySaver, "省电模式",
                "Android 启用省电模式时关闭动态效果",
                s.batterySaver, color = Tile.Green) { v -> SettingsRepo.update { copy(batterySaver = v) } }
        }
    }

    if (rateDialog) {
        ChoiceDialog("均衡器帧率", FxRate.entries, s.fxRate, { it.title },
            { v -> SettingsRepo.update { copy(fxRate = v) } }) { rateDialog = false }
    }
}

private enum class GlowColorMode {
    ARTWORK, AMBIENT, CUSTOM;

    val title: String get() = when (this) {
        ARTWORK -> "封面颜色"
        AMBIENT -> "环境光晕"
        CUSTOM -> "自定义颜色"
    }
}

@Composable
private fun ArtworkGlowSettings(s: IslandSettings) {
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var pickColorMode by rememberSaveable { mutableStateOf(false) }
    val chevron by animateFloatAsState(
        if (showDetails) 180f else 0f, if (s.reduceEffects) snap() else tween(220), label = "glow details",
    )
    val colorTitle = "光晕颜色"
    val colorMode = when {
        s.glowCustomColor -> GlowColorMode.CUSTOM
        s.glowAmbient -> GlowColorMode.AMBIENT
        else -> GlowColorMode.ARTWORK
    }
    SectionHeader("光晕")
    Group {
        GroupToggle(if (s.fxGlow) Pos.First else Pos.Single, Icons.Rounded.Flare,
            "封面光晕", "播放时在胶囊周围显示光晕",
            s.fxGlow, color = Tile.Purple) { value -> SettingsRepo.update { copy(fxGlow = value) } }
        SettingsDisclosure(s.fxGlow, s.reduceEffects) {
            GroupItem(Pos.Middle, Icons.Rounded.Palette, colorTitle, colorMode.title, color = Tile.Purple,
                onClick = { pickColorMode = true }) { Arrow() }
            SettingsDisclosure(colorMode == GlowColorMode.CUSTOM, s.reduceEffects) {
                Swatches(listOf(0xFFBF5AF2, 0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF375F, 0xFFFFFFFF), s.glowColor) { value ->
                    SettingsRepo.update { copy(glowColor = value) }
                }
            }
            GroupSlider(Pos.Middle, Icons.Rounded.Opacity, "强度", s.glowStrength.toFloat(), 0f..100f,
                "${s.glowStrength}%", color = Tile.Purple) { SettingsRepo.update { copy(glowStrength = it.toInt()) } }
            GroupItem(if (showDetails) Pos.Middle else Pos.Last, Icons.Rounded.AutoAwesome,
                "高级设置", color = Tile.Indigo, onClick = { showDetails = !showDetails }) {
                Icon(Icons.Rounded.ExpandMore,
                    contentDescription = if (showDetails) "收起" else "展开",
                    tint = Ui.Sub, modifier = Modifier.graphicsLayer { rotationZ = chevron })
            }
            SettingsDisclosure(showDetails, s.reduceEffects) {
                GroupSlider(Pos.Middle, Icons.Rounded.WidthNormal, "扩散范围", s.glowSpread.toFloat(), 0f..32f,
                    "${s.glowSpread} dp", color = Tile.Purple) { SettingsRepo.update { copy(glowSpread = it.toInt()) } }
                GroupSlider(Pos.Middle, Icons.Rounded.BlurOn, "柔和度", s.glowSoftness.toFloat(), 0f..100f,
                    "${s.glowSoftness}%", color = Tile.Purple) { SettingsRepo.update { copy(glowSoftness = it.toInt()) } }
                GroupToggle(Pos.Middle, Icons.Rounded.Waves, "脉冲",
                    null, s.glowPulse, color = Tile.Purple) { SettingsRepo.update { copy(glowPulse = it) } }
                GroupToggle(Pos.Last, Icons.Rounded.Flare, "亮度平衡",
                    "降低光晕和边框颜色的亮度",
                    s.glowBalance, color = Tile.Purple) { SettingsRepo.update { copy(glowBalance = it) } }
            }
        }
    }
    if (pickColorMode && s.fxGlow) ChoiceDialog(colorTitle, GlowColorMode.entries, colorMode, { it.title }, { mode ->
        SettingsRepo.update { copy(glowCustomColor = mode == GlowColorMode.CUSTOM, glowAmbient = mode == GlowColorMode.AMBIENT) }
    }) { pickColorMode = false }
}

/** Название шрифта острова для подписи: у своего — имя файла. */
private fun fontTitle(s: IslandSettings): String =
    if (s.islandFont == IslandFont.CUSTOM && s.customFontName.isNotEmpty()) s.customFontName else s.islandFont.title

/** Толщина текста острова: −1 тоньше, 0 обычная, 1 и 2 — жирнее. */
private fun weightTitle(shift: Int): String = when (shift) {
    -1 -> "较细"
    1 -> "较粗"
    2 -> "最粗"
    else -> "常规字重"
}

/**
 * «Шрифт острова»: Inter (как на iPhone), шрифт телефона или свой файл .ttf/.otf, и толщина текста.
 * Свой шрифт копируется в личную папку приложения; если файл не читается как шрифт, остаётся прежний.
 */
@Composable
fun FontScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s by SettingsRepo.state.collectAsState()
    LaunchedEffect(s) { IslandType.apply(context, s) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val picked = withContext(Dispatchers.IO) { copyFont(context, uri) }
            if (picked == null) {
                Toast.makeText(context, "无法将此文件读取为字体", Toast.LENGTH_LONG).show()
            } else {
                val old = SettingsRepo.current.customFontFile
                SettingsRepo.update { copy(islandFont = IslandFont.CUSTOM, customFontName = picked.first, customFontFile = picked.second) }
                // Прежний свой шрифт больше не нужен
                if (old.isNotEmpty() && old != picked.second) withContext(Dispatchers.IO) { File(IslandType.fontsDir(context), old).delete() }
            }
        }
    }

    Page("灵动岛字体", onBack, preview = { SettingsPreview(card = true, scene = PreviewScene.MESSAGE) }) {
        SectionHeader("字体")
        Group {
            IslandFont.entries.forEachIndexed { i, f ->
                val chosen = s.islandFont == f
                GroupItem(
                    posOf(i, IslandFont.entries.size), Icons.Rounded.FontDownload,
                    if (f == IslandFont.CUSTOM && s.customFontName.isNotEmpty()) "${f.title}: ${s.customFontName}" else f.title,
                    when (f) {
                        IslandFont.INTER -> "接近 iPhone 的字体风格"
                        IslandFont.SYSTEM -> "使用手机系统设置中的字体"
                        IslandFont.CUSTOM -> "选择手机上的 .ttf 或 .otf 字体文件"
                    },
                    color = if (chosen) Tile.Pink else Tile.Gray,
                    onClick = {
                        when {
                            f != IslandFont.CUSTOM -> SettingsRepo.update { copy(islandFont = f) }
                            // Свой шрифт уже выбирали — нажатие ещё раз даёт выбрать другой файл
                            s.customFontFile.isEmpty() || chosen -> picker.launch(arrayOf("font/*", "application/*"))
                            else -> SettingsRepo.update { copy(islandFont = f) }
                        }
                    },
                ) { if (chosen) Icon(Icons.Rounded.Check, null, tint = Ui.Primary) }
            }
        }
        SectionHeader("字重")
        Group {
            listOf(-1, 0, 1, 2).forEachIndexed { i, w ->
                GroupItem(posOf(i, 4), Icons.Rounded.FormatBold, weightTitle(w),
                    color = if (s.fontWeightShift == w) Tile.Indigo else Tile.Gray,
                    onClick = { SettingsRepo.update { copy(fontWeightShift = w) } },
                ) { if (s.fontWeightShift == w) Icon(Icons.Rounded.Check, null, tint = Ui.Primary) }
            }
        }
    }
}

/**
 * Копия выбранного файла шрифта в личной папке: (название для настроек, имя файла) или null, если это не шрифт.
 * Больше 30 МБ не копируем — шрифтов такого размера не бывает.
 */
private fun copyFont(context: Context, uri: Uri): Pair<String, String>? {
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.substringBeforeLast('.')?.take(40)?.ifBlank { null } ?: "自定义字体"
    val dir = IslandType.fontsDir(context).apply { mkdirs() }
    val file = File(dir, "font_${System.currentTimeMillis()}")
    val ok = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 30L * 1024 * 1024) return@runCatching false
                    out.write(buf, 0, n)
                }
            }
            true
        } ?: false
    }.getOrDefault(false)
    if (!ok || !IslandType.isFont(file)) {
        file.delete()
        return null
    }
    return name to file.name
}
