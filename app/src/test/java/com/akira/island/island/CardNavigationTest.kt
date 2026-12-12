package com.akira.island.island

import androidx.compose.ui.graphics.Color
import com.akira.island.core.*
import com.akira.island.data.SideSwipe
import com.akira.island.service.HotspotStatus
import org.junit.Assert.*
import org.junit.Test

class CardNavigationTest {
    private val hotspot = Act.HotspotA(HotspotStatus(true, 1))
    private val timer = Act.TimerA(TimerState(1000, 2000))
    private val watch = Act.StopwatchA(StopwatchState(null, 100))
    private val music = Act.MediaA(MediaInfo("key", "player", "", "", null, null, Color.White,
        1000, 0, 0, 1f, true, true))

    @Test fun hotspotAloneHasAPathToToolsAndBack() {
        val cards = listOf(hotspot)
        for (mode in listOf(SideSwipe.ACTIVITIES, SideSwipe.TRACKS)) {
            assertEquals(CardDestination("idle", true), cardSwipe(hotspot, cards, false, mode, true))
            assertEquals(CardDestination("idle", true), cardSwipe(hotspot, cards, true, mode, false))
            assertEquals(Act.Idle, primaryWithPendingAlarm(cards, true, "idle"))
            assertEquals(CardDestination("hotspot", true), cardSwipe(Act.Idle, cards, true, mode, false))
        }
        assertNull(cardSwipe(hotspot, cards, true, SideSwipe.OFF, true))
        assertEquals(listOf(hotspot, Act.Idle), cards.hotspotPages())
    }

    @Test fun repeatedSwipesKeepTheirOrderAcrossSelections() {
        val source = listOf(timer, watch, hotspot)
        var current: Act = hotspot
        for (expected in listOf(timer, watch, hotspot, timer)) {
            val target = cardSwipe(current, source, false, SideSwipe.ACTIVITIES, true)!!
            assertFalse(target.expand)
            current = primaryWithPendingAlarm(source.withSelectedCard(target.id), false, target.id)
            assertEquals(expected, current)
        }
        assertEquals(CardDestination("hotspot", false), cardSwipe(current, source, false, SideSwipe.ACTIVITIES, false))
        assertEquals(listOf(timer, watch, hotspot), source)
    }

    @Test fun expandedOnlyPlayerIsReachableWithoutACompactDuplicate() {
        val source = listOf(watch, music, hotspot, Act.ChargingA(BatteryInfo(80)))
        assertFalse(music in source.visibleActivities(true, false))
        val expanded = source.visibleActivities(true, true)
        assertEquals(listOf(hotspot, Act.Idle, music, watch), expanded.hotspotPages())
        assertEquals(CardDestination("media", true), cardSwipe(Act.Idle, expanded, true, SideSwipe.TRACKS, true))
        assertEquals(music, primaryWithPendingAlarm(expanded.withSelectedCard("media"), true, "media"))
        assertNull(cardSwipe(music, source, false, SideSwipe.TRACKS, true))
    }

    @Test fun callsAndRingingTimersStayInFront() {
        val incoming = Act.CallA(CallInfo("call", "test", "", null, true, 0, 0, null, null, null, null))
        val ringing = Act.TimerA(TimerState(1000, 0, ringing = true))
        for (priority in listOf(incoming, ringing)) {
            val source = listOf(priority, hotspot)
            assertNull(cardSwipe(priority, source, true, SideSwipe.ACTIVITIES, true))
            assertEquals(priority, primaryWithPendingAlarm(source.withSelectedCard("hotspot"), true, "hotspot"))
            assertEquals(priority, primaryWithPendingAlarm(source, true, "idle"))
        }
    }

    @Test fun noHotspotLeavesExpandedGesturesAlone() {
        assertTrue(listOf(timer, music).hotspotPages().isEmpty())
        assertNull(cardSwipe(timer, listOf(timer, music), true, SideSwipe.ACTIVITIES, true))
        assertNull(cardSwipe(timer, listOf(timer), false, SideSwipe.ACTIVITIES, true))
    }
}
