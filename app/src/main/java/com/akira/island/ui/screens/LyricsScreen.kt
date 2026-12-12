package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.Group
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile

@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    Page("歌词", onBack) {
        Group {
            GroupToggle(if (s.lyricsEnabled) Pos.First else Pos.Single, Icons.Rounded.LibraryMusic, "歌词",
                "在展开的播放器中，当前歌词会随演唱进度逐渐变白",
                s.lyricsEnabled, color = Tile.Pink) { v -> SettingsRepo.update { copy(lyricsEnabled = v) } }
            if (s.lyricsEnabled) GroupToggle(Pos.Last, Icons.Rounded.LibraryMusic,
                "滚动显示较长的文本",
                "将较长的卡拉 OK 歌词保持在同一行滚动显示",
                s.lyricsScroll, color = Tile.Pink) { value -> SettingsRepo.update { copy(lyricsScroll = value) } }
        }
        SettingsHint(
            "应用先在 LRCLIB 查找歌词，再查找网易云音乐。查询会发送歌名、歌手、专辑和歌曲时长。卡拉 OK 效果仅使用真实时间戳，普通歌词可手动滚动阅读。纯音乐前奏期间不会高亮任何一行。需要支持系统媒体会话的播放器，并授予通知访问权限。",
        )
    }
}
