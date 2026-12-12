package com.akira.island.service

import com.akira.island.core.ChronoInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockRecognitionTest {
    @Test fun restoresSamsungStopwatchFractionsOnlyForTheSameSecond() {
        assertEquals(9_280L, samsungPausedStopwatch(9_000L, 9_280L))
        assertEquals(17_960L, samsungPausedStopwatch(17_000L, 17_960L))
        assertEquals(9_000L, samsungPausedStopwatch(9_000L, 10_040L))
        assertEquals(9_000L, samsungPausedStopwatch(9_000L, null))
        assertEquals(9_280L, samsungPausedStopwatch(9_280L, 9_333L))
    }

    @Test fun readsOneUi85TimerAndStopwatchLabels() {
        assertEquals(ClockKind.TIMER, ClockWords.kind("定时器"))
        assertEquals(843_000L, ClockScreenParser.parse("14 分钟 3 秒钟"))
        assertEquals(3_600_000L, ClockScreenParser.parse("1 小时 0 分钟 0 秒钟"))
        assertEquals(4_630L, ClockScreenParser.parse("4.63秒"))
        assertEquals(ClockAction.PAUSE, ClockWords.action("停止"))
        assertEquals(ClockAction.START, ClockWords.action("继续"))
    }

    @Test fun readsChineseDurationsAndFullWidthDisplays() {
        assertEquals(3_723_450L, ClockScreenParser.parse("０１：０２：０３．４５"))
        assertEquals(3_723_000L, ClockScreenParser.parse("1小時 2分鐘 3秒"))
        assertEquals(330_000L, ClockScreenParser.find("倒计时还剩 5 分 30 秒"))
        assertEquals(12_340L, ClockScreenParser.find("秒錶 12.34秒"))
        assertEquals(299_000L, ClockScreenParser.find("Remaining 4:59"))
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

    @Test fun readsExplicitChineseCountdownWithoutAnOngoingFlag() {
        assertEquals(ClockNotificationReading(59_000L, paused = false),
            readClockNotification(listOf("提醒时间 12:30", "剩余时间：００：５９"), emptySet(), null, ongoing = false))
        assertEquals(ClockNotificationReading(90_000L, paused = false),
            readClockNotification(listOf("计时中", "01:30"), emptySet(), null, ongoing = false))
        assertEquals(ClockNotificationReading(59_000L, paused = true),
            readClockNotification(listOf("已暫停", "倒數計時還剩 59 秒"), emptySet(), null, ongoing = false))
        assertNull(readClockNotification(listOf("倒计时已完成", "剩余 00:59"), emptySet(), ClockKind.TIMER, ongoing = true))
    }

    @Test fun readsRealCountdownFromCustomNotification() {
        assertEquals(ClockNotificationReading(58_250L, paused = false),
            readClockNotification(listOf("时钟"), emptySet(), null, ongoing = false, chronometerRemaining = 58_250L))
        assertEquals(ClockNotificationReading(58_250L, paused = true),
            readClockNotification(listOf("倒计时"), setOf(ClockAction.START), ClockKind.TIMER, ongoing = false,
                chronometerRemaining = 58_250L))
        assertNull(readClockNotification(emptyList(), emptySet(), null, ongoing = false, chronometerRemaining = 0L))
    }

    @Test fun readsLabeledScreenDurationsWithoutReadingOrdinaryClockText() {
        assertEquals(59_000L, ClockScreenParser.remaining("剩余时间：００：５９"))
        assertEquals(90_000L, ClockScreenParser.remaining("倒數計時還剩 1 分 30 秒"))
        assertEquals(ClockKind.TIMER, ClockWords.kind("倒數計時"))
        assertNull(ClockScreenParser.remaining("北京时间：12:30"))
        assertNull(ClockScreenParser.remaining("剩余 12:30 开始"))
    }

    @Test fun recognizesSamsungCountdownDeadlineWithoutStandardChronometer() {
        assertEquals(60_000L, clockCountdownDeadline(60_000, 1_000, ClockKind.TIMER,
            ticking = false, explicitCountdown = false, ongoing = true, samsung = true))
        assertNull(clockCountdownDeadline(60_000, 1_000, null,
            ticking = false, explicitCountdown = false, ongoing = true, samsung = true))
        assertNull(clockCountdownDeadline(500, 1_000, ClockKind.TIMER,
            ticking = true, explicitCountdown = true, ongoing = true, samsung = true))
        assertNull(clockCountdownDeadline(60_000, 1_000, ClockKind.STOPWATCH,
            ticking = true, explicitCountdown = false, ongoing = true, samsung = true))
    }

    @Test fun combinesSamsungClockDigits() {
        assertEquals("00:04:59", ClockScreenParser.groupedDisplay(listOf("００", ":", "０４", ":", "５９"), ClockKind.TIMER))
        assertEquals("00:04:59", ClockScreenParser.groupedDisplay(listOf("00", "4", "59"), ClockKind.TIMER))
        assertEquals("00:14.27", ClockScreenParser.groupedDisplay(listOf("00:14", "27"), ClockKind.STOPWATCH))
        assertNull(ClockScreenParser.groupedDisplay(listOf("00", "04", "59"), null))
        assertNull(ClockScreenParser.groupedDisplay(listOf("00:14", "分段 27"), ClockKind.STOPWATCH))
    }

    @Test fun correctsSubsecondStopwatchDriftAndIgnoresWallClockChanges() {
        assertEquals(8_800L, clockScreenBase(9_000L, 8_800L, preciseStopwatch = true))
        assertEquals(9_000L, clockScreenBase(9_000L, 8_982L, preciseStopwatch = true))
        assertEquals(9_000L, clockScreenBase(9_000L, 8_800L, preciseStopwatch = false))
        val stopwatch = ChronoInfo("watch", "clock", "秒表", null, 99_000, false, 100_000, elapsedBase = 8_800)
        assertEquals(2_240L, stopwatch.elapsed(nowWall = 180_000, nowElapsed = 11_040))
        assertEquals(2_240L, stopwatch.copy(pausedMs = 2_240L).elapsed(nowWall = 190_000, nowElapsed = 21_040))
        assertEquals(4_000L, stopwatch.copy(countDown = true, elapsedBase = 12_040)
            .untilFinished(nowWall = 180_000, nowElapsed = 11_040))
    }
}
