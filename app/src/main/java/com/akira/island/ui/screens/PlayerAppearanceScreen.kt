package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.WidthNormal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.NewFeature
import com.akira.island.data.PlayerStyle
import com.akira.island.data.SettingsRepo
import com.akira.island.data.VinylStyle
import com.akira.island.island.PreviewScene
import com.akira.island.ui.ChoiceDialog
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupSlider
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile
import kotlin.math.ceil

private enum class PlayerChoice { STYLE, ARTWORK, TRACK_INFO }

@Composable
fun PlayerAppearanceScreen(onBack: () -> Unit, initiallyExpanded: Boolean = true) {
    val s by SettingsRepo.state.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var choice by rememberSaveable { mutableStateOf<PlayerChoice?>(null) }
    val styleTitle = "播放器样式"
    val artworkTitle = "封面"
    val trackTitle = "在胶囊中显示歌曲"
    val artwork = s.vinylStyle.takeIf { s.vinylArt }
    fun artworkLabel(style: VinylStyle?) = style?.title ?: "普通封面"

    Page("播放器", onBack, preview = {
        SettingsPreview(card = expanded, scene = PreviewScene.MUSIC, onCardChange = { expanded = it })
    }) {
        if (expanded) {
            Group {
                GroupItem(Pos.First, Icons.Rounded.LibraryMusic, styleTitle, s.playerStyle.title,
                    color = Tile.Purple, onClick = { choice = PlayerChoice.STYLE }) { Arrow() }
                GroupToggle(Pos.Middle, Icons.Rounded.Gradient, "播放器渐变",
                    "以封面颜色生成光晕，光晕会随触点移动",
                    s.playerGradient, color = Tile.Purple, newFeature = NewFeature.PLAYER_GRADIENT) { enabled ->
                    SettingsRepo.update { copy(playerGradient = enabled) }
                }
                GroupItem(Pos.Last, Icons.Rounded.Album, artworkTitle, artworkLabel(artwork),
                    color = Tile.Pink, onClick = { choice = PlayerChoice.ARTWORK }) { Arrow() }
            }
        } else {
            val showInfo = s.compactTrackInfo != CompactTrackInfo.NONE
            val minimumWidth = maxOf(120, ceil(s.widthDp + s.activeWidth).toInt()).coerceAtMost(400)
            val limit = s.compactMediaMaxWidth > 0
            val showSlider = showInfo && limit && minimumWidth < 400
            Group {
                GroupItem(if (showInfo) Pos.First else Pos.Single, Icons.Rounded.LibraryMusic,
                    trackTitle, s.compactTrackInfo.title, color = Tile.Pink, onClick = { choice = PlayerChoice.TRACK_INFO }) { Arrow() }
                if (showInfo) GroupToggle(if (showSlider) Pos.Middle else Pos.Last, Icons.Rounded.WidthNormal,
                    "限制胶囊宽度",
                    "限制歌曲信息占用的额外宽度",
                    limit, color = Tile.Pink) { enabled ->
                    SettingsRepo.update { copy(compactMediaMaxWidth = if (enabled) maxOf(180, minimumWidth) else 0) }
                }
                if (showSlider) {
                    val width = s.compactMediaMaxWidth.coerceIn(minimumWidth, 400)
                    GroupSlider(Pos.Last, Icons.Rounded.WidthNormal, "播放音乐时的胶囊宽度",
                        width.toFloat(), minimumWidth.toFloat()..400f, "$width dp", color = Tile.Pink) { value ->
                        SettingsRepo.update { copy(compactMediaMaxWidth = value.toInt()) }
                    }
                }
            }
        }
    }

    when (choice) {
        PlayerChoice.STYLE -> ChoiceDialog(styleTitle, PlayerStyle.entries, s.playerStyle, { it.title },
            { value -> SettingsRepo.update { copy(playerStyle = value) } }) { choice = null }
        PlayerChoice.ARTWORK -> ChoiceDialog(artworkTitle, listOf(null) + VinylStyle.entries, artwork, ::artworkLabel,
            { value -> SettingsRepo.update { copy(vinylArt = value != null, vinylStyle = value ?: vinylStyle) } }) { choice = null }
        PlayerChoice.TRACK_INFO -> ChoiceDialog(trackTitle, CompactTrackInfo.entries, s.compactTrackInfo, { it.title },
            { value -> SettingsRepo.update { copy(compactTrackInfo = value) } }) { choice = null }
        null -> Unit
    }
}
