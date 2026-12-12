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

    @Test fun allTabPairsEnterFromTheSideOfTheTappedLabel() {
        val pages = listOf(timer, Act.Galaxy, hotspot).hotspotPages()
        val motion = TabMotion()
        assertEquals(listOf(hotspot, Act.Idle, Act.Galaxy), pages.filter { it.isTabPage })
        for (from in 0..2) for (to in 0..2) {
            motion.tap(pages, pages[from].id, pages[to].id, rtl = false)
            assertEquals(from.compareTo(to), motion.direction(pages[to].id))
            motion.tap(pages, pages[from].id, pages[to].id, rtl = true)
            assertEquals(to.compareTo(from), motion.direction(pages[to].id))
        }
    }

    @Test fun swipesKeepPhysicalDirectionEvenWhenPagesWrapOrOneIsMissing() {
        val motion = TabMotion()
        for (cards in listOf(listOf(hotspot), listOf(Act.Galaxy), listOf(hotspot, Act.Galaxy))) {
            for (page in cards.hotspotPages()) for (left in listOf(true, false)) {
                val target = cardSwipe(page, cards, true, SideSwipe.ACTIVITIES, left)!!
                motion.swipe(target.id, left)
                assertEquals(if (left) -1 else 1, motion.direction(target.id))
                assertEquals(0, motion.direction(page.id))
            }
        }
    }

    @Test fun immediateReversalAndTabTapOverridePreviousSwipe() {
        val motion = TabMotion()
        val pages = listOf(hotspot, Act.Galaxy).hotspotPages()
        motion.swipe("idle", left = true)
        assertEquals(-1, motion.direction("idle"))
        motion.tap(pages, "idle", "hotspot", rtl = false)
        assertEquals(1, motion.direction("hotspot"))
        assertEquals(0, motion.direction("idle"))
        motion.tap(pages, "hotspot", "galaxy", rtl = false)
        assertEquals(-1, motion.direction("galaxy"))
        motion.tap(pages, "missing", "hotspot", rtl = false)
        assertEquals(0, motion.direction("hotspot"))
    }

    @Test fun leftwardTravelStartsIncomingPageOnRightAndClearsOutgoingPageOnLeft() {
        val motion = TabMotion()
        val pages = listOf(hotspot, Act.Galaxy).hotspotPages()
        motion.tap(pages, "hotspot", "idle", rtl = false)
        val exit = tabTravel(1200, motion.direction("idle"))
        assertTrue(exit < -1200)
        motion.swipe("idle", left = true)
        assertEquals(exit, tabTravel(1200, motion.direction("idle")))
        motion.swipe("hotspot", left = false)
        assertEquals(-exit, tabTravel(1200, motion.direction("hotspot")))
        assertEquals(0, tabTravel(1200, motion.direction("galaxy")))
    }

    @Test fun tappingAdjacentTabsMatchesSwipingToTheSamePage() {
        for (cards in listOf(listOf(hotspot, Act.Galaxy), listOf(Act.Galaxy), listOf(hotspot))) {
            for ((left, right) in cards.hotspotPages().zipWithNext()) {
                val motion = TabMotion()
                for ((from, to) in listOf(left to right, right to left)) {
                    val swipeLeft = from == left
                    val next = cardSwipe(from, cards, true, SideSwipe.ACTIVITIES, swipeLeft)!!
                    assertEquals(to.id, next.id)
                    motion.swipe(next.id, left = swipeLeft)
                    val swipeTravel = motion.direction(to.id)
                    motion.tap(cards.hotspotPages(), from.id, to.id, rtl = false)
                    assertEquals(swipeTravel, motion.direction(to.id))
                }
            }
        }
    }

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
