package com.akira.island.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockRecognitionTest {
    @Test fun readsChineseDurationsAndFullWidthDisplays() {
        assertEquals(3_723_450L, ClockScreenParser.parse("０１：０２：０３．４５"))
        assertEquals(3_723_000L, ClockScreenParser.parse("1小時 2分鐘 3秒"))
        assertEquals(330_000L, ClockScreenParser.find("倒计时还剩 5 分 30 秒"))
        assertEquals(12_340L, ClockScreenParser.find("秒錶 12.34秒"))
        assertEquals(299_000L, ClockScreenParser.find("Осталось 4:59"))
        assertEquals(300_000L, ClockScreenParser.find("番茄钟 1 05:00"))
        assertNull(ClockScreenParser.find("计时器 123:05:20"))
        assertNull(ClockScreenParser.parse("30 度"))
    }

    @Test fun classifiesLocalizedTabsAndActions() {
        assertEquals(ClockKind.TIMER, ClockWords.kind("倒計時 · 已暫停"))
        assertEquals(ClockKind.STOPWATCH, ClockWords.kind("秒表"))
        assertEquals(ClockKind.STOPWATCH, ClockWords.kind("stopwatch_notification"))
        assertNull(ClockWords.kind("世界时钟"))
        assertEquals(ClockAction.START, ClockWords.action("继续计时"))
        assertEquals(ClockAction.PAUSE, ClockWords.action("暫停按鈕"))
        assertEquals(ClockAction.RESET, ClockWords.action("清零"))
        assertEquals(ClockAction.PAUSE, ClockWords.action("Pause"))
        assertNull(ClockWords.action("计时器已暂停"))
        assertNull(ClockWords.action("Stopwatch"))
    }

    @Test fun acceptsClearlyIdentifiedClockNotificationsWithoutActions() {
        assertEquals(ClockNotificationReading(150_000L, paused = false),
            readClockNotification(listOf("倒计时", "剩余 2分30秒"), emptySet(), ClockKind.TIMER, ongoing = true))
        assertEquals(ClockNotificationReading(8_250L, paused = true),
            readClockNotification(listOf("碼錶已暫停", "０：０８．２５"), emptySet(), ClockKind.STOPWATCH, ongoing = false))
        assertEquals(ClockNotificationReading(8_250L, paused = true),
            readClockNotification(listOf("0:08.25"), setOf(ClockAction.START), null, ongoing = false))
        assertNull(readClockNotification(listOf("早上 07:30"), emptySet(), null, ongoing = true))
        assertNull(readClockNotification(listOf("Timer 02:30"), emptySet(), ClockKind.TIMER, ongoing = false))
        assertNull(readClockNotification(listOf("倒计时已结束 0:00"), emptySet(), ClockKind.TIMER, ongoing = true))
    }
}
