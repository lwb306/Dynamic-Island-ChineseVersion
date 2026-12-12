package com.akira.island.service

import com.akira.island.data.GalaxyUltra
import com.akira.island.data.IslandSettings
import org.junit.Assert.*
import org.junit.Test

class GalaxyUltraTest {
    @Test fun modelScopeAndCameraAlignment() {
        assertTrue(GalaxyUltra.matches("samsung", "SM-S9480"))
        assertFalse(GalaxyUltra.matches("samsung", "SM-S9380"))
        assertFalse(GalaxyUltra.matches("other", "SM-S9480"))
        val original = IslandSettings(fineHeight = 310, offsetX = 8, width = 115, cameraGap = 24, notch = true)
        val aligned = GalaxyUltra.align(original)
        assertEquals(21f, aligned.topOffsetDp + aligned.heightDp / 2, 0.05f)
        assertEquals(0f, aligned.offsetXDp, 0f)
        assertTrue(aligned.cameraGap >= 30)
        assertEquals(original.widthDp, aligned.widthDp, 0f)
        assertFalse(aligned.notch)
        assertEquals(aligned, GalaxyUltra.align(aligned))
    }

    @Test fun compactBuffersLeaveFullSpaceForCardsAndTallCustomizations() {
        assertEquals(208, GalaxyUltra.bandDp(600, true, 31f, 6))
        assertEquals(600, GalaxyUltra.bandDp(600, false, 31f, 6))
        assertEquals(600, GalaxyUltra.bandDp(600, true, 90f, 36))
    }

    @Test fun systemWifiStateWinsAndResetsOnServiceStop() {
        val tracker = HotspotTracker()
        assertEquals(HotspotStatus(true), tracker.tethering(true, 20))
        assertEquals(HotspotStatus(true, 2), tracker.notification(HotspotSnapshot("hotspot", HotspotEvidence(true, 2), 21)))
        assertEquals(HotspotStatus(false), tracker.tethering(false, 25))
        assertEquals(HotspotStatus(false), tracker.broadcast(true, 26))
        assertEquals(HotspotStatus(false), tracker.notification(HotspotSnapshot("old", HotspotEvidence(true, 3), 22)))
        assertEquals(HotspotStatus(), tracker.broadcastUnavailable())
        assertEquals(HotspotStatus(true), tracker.broadcast(true, 31))
    }

    @Test fun slowerChecksRequireWorkingObservers() {
        assertEquals(60_000L, connectionCheckInterval(true, true, true, true, true, true, false))
        assertEquals(120_000L, connectionCheckInterval(true, true, true, false, true, false, true))
        assertEquals(2_000L, connectionCheckInterval(true, true, true, true, false, true, false))
        assertEquals(0L, connectionCheckInterval(true, false, true, true, true, true, false))
        assertEquals(2_000L, connectionCheckInterval(false, true, true, true, true, true, false))
    }

    @Test fun chineseCallsKeepNegativeActionsSeparate() {
        assertEquals(CallButton.DECLINE, callButton("拒绝接听"))
        assertEquals(CallButton.ANSWER, callButton("接\u200B听"))
        assertEquals(CallButton.HANG_UP, callButton("结束通话"))
        assertNull(callButton("拒绝并发送短信"))
        assertNull(callButton("不接听"))
    }

    @Test fun statusChipDirectionMarksDoNotBreakNumbersOrEmoji() {
        assertEquals("300米", LiveParser.findDistance(listOf("前方\u2066３００\u2069米右转")))
        assertEquals("¥128.50", PayScreenParser.amount("已支付￥\u200E１２８．５０"))
        assertEquals("👩‍💻", normalizeRecognitionText("👩‍💻"))
        assertEquals(HotspotEvidence(true, 2), HotspotNotificationParser.parse(true, true,
            listOf("移动热点", "已连接\u2066２\u2069台设备")))
    }
}
