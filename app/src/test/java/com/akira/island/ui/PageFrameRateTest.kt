package com.akira.island.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageFrameRateTest {
    @Test fun targetIs120AndLegacyScreensUseAnAdvertisedRate() {
        assertEquals(120f, PAGE_FRAME_RATE, 0f)
        assertEquals(120f, legacyPageRate(listOf(144f, 90f, 120f, 60f)), 0f)
        assertEquals(119.88f, legacyPageRate(listOf(60f, 119.88f)), 0f)
        assertEquals(90f, legacyPageRate(listOf(60f, 90f)), 0f)
        assertEquals(0f, legacyPageRate(listOf(30f, 60f, Float.NaN)), 0f)
        assertEquals(0f, legacyPageRate(emptyList()), 0f)
    }

    @Test fun nestedPagerAndTabRestoreOnlyOnceAfterTheLastMotion() {
        val changes = mutableListOf<Float>()
        val requests = PageRateRequests {
            changes.add(PAGE_FRAME_RATE)
            val restore: () -> Unit = { changes.add(0f) }
            restore
        }
        requests.begin()
        requests.begin()
        requests.end()
        assertEquals(listOf(120f), changes)
        requests.end()
        assertEquals(listOf(120f, 0f), changes)
        requests.begin()
        requests.end()
        assertEquals(listOf(120f, 0f, 120f, 0f), changes)
    }

    @Test fun aSkippedRequestDoesNotPreventTheNextTransition() {
        var available = false
        var restored = 0
        val requests = PageRateRequests { if (available) ({ restored++ }) else null }
        requests.begin()
        requests.end()
        assertEquals(0, restored)
        available = true
        requests.begin()
        requests.end()
        assertEquals(1, restored)
    }
}
