package com.akira.island.island

import androidx.compose.ui.graphics.Color
import com.akira.island.core.MediaInfo
import com.akira.island.core.TimerState
import com.akira.island.service.HotspotStatus
import org.junit.Assert.*
import org.junit.Test

class MusicPresentationTest {
    private val music = Act.MediaA(MediaInfo("track", "test.player", "Title", "Artist", null, null,
        Color.White, 10000L, 0L, 0L, 1f, true, true))
    private val hotspot = Act.HotspotA(HotspotStatus(true, 1))

    @Test fun compactModeExcludesPlayerFromMainAndBubble() {
        for (order in listOf(listOf(music, hotspot), listOf(hotspot, music))) {
            val compact = order.visibleActivities(true, false)
            assertEquals(hotspot, primaryWithPendingAlarm(compact, false, null))
            assertNull(secondaryWithPendingAlarm(compact, hotspot))
        }
        assertTrue(listOf(music).visibleActivities(true, false).isEmpty())
    }

    @Test fun expandingRestoresPlayerAndDisablingRestoresBothModes() {
        val all = listOf(music, hotspot)
        assertSame(all, all.visibleActivities(true, true))
        assertSame(all, all.visibleActivities(false, false))
        assertSame(all, all.visibleActivities(false, true))
    }

    @Test fun tapKeepsHotspotAndSwipeOpensPlayer() {
        assertNull(musicGestureTarget(hotspot, true, false))
        assertEquals(music.id, musicGestureTarget(hotspot, true, true))
        assertEquals(music.id, musicGestureTarget(Act.Idle, true, false))
        assertNull(musicGestureTarget(Act.Idle, false, true))
        assertNull(musicGestureTarget(Act.TimerA(TimerState(1000, 0, ringing = true)), true, true))
    }
}
