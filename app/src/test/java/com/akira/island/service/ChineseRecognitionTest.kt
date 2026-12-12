package com.akira.island.service

import com.akira.island.core.LiveKind
import com.akira.island.core.RecordingKind
import com.akira.island.core.TransferDirection
import com.akira.island.core.Turn
import com.akira.island.update.localNotes
import org.junit.Assert.*
import org.junit.Test

class ChineseRecognitionTest {
    @Test fun recognizesDirectionsDistancesAndDomesticTripStatuses() {
        assertEquals(Turn.LEFT, LiveParser.detectTurn(listOf("前方２００米左轉")))
        assertEquals(Turn.RIGHT, LiveParser.detectTurn(listOf("右转")))
        assertEquals(Turn.UTURN, LiveParser.detectTurn(listOf("向左掉头")))
        assertEquals("右转", LiveParser.instructionOf(listOf("下一步", "右转")))
        assertEquals("200米", LiveParser.findDistance(listOf("前方２００米左转")))
        assertEquals(2_300.0, NavigationUnits.meters("２．３ 公里"), 0.0)
        assertTrue(LiveParser.findEta(listOf("预计１８：４２到达，剩余１２分鐘"))!!.contains("12分鐘"))

        assertEquals(LiveKind.NAV, LiveApps.kind("com.autonavi.minimap", null))
        assertTrue(LiveParser.acceptsLiveText("com.autonavi.minimap", LiveKind.NAV, false, emptyList(), "右转", null, null))
        assertTrue(LiveParser.acceptsLiveText("com.sdu.didi.psnger", LiveKind.RIDE, false, listOf("司机已到达"), null, null, null))
        assertTrue(LiveParser.acceptsLiveText("com.sankuai.meituan", LiveKind.DELIVERY, false, listOf("骑手正在配送"), null, null, null))
        assertFalse(LiveParser.acceptsLiveText("com.sankuai.meituan", LiveKind.DELIVERY, false, listOf("优惠券到账"), null, null, null))
    }

    @Test fun recognizesChineseAmountsAndExcludesFailedPayments() {
        assertTrue(PayScreenParser.ready("请将手机靠近读卡器"))
        assertTrue(PayScreenParser.paid("支付成功，合计 １２８．５０ 元"))
        assertFalse(PayScreenParser.paid("支付成功提示：余额不足，支付失败"))
        assertFalse(PayScreenParser.paid("已付款，退款处理中"))
        assertEquals("¥128.50", PayScreenParser.amount("支付成功￥１２８．５０"))
        assertEquals("人民币128.50", PayScreenParser.amount("已付人民币128.50"))
        assertEquals("CNY:128.5", PaymentRules.amountKey("１２８．５０ 元"))
        assertEquals("HKD:128.5", PaymentRules.amountKey("128.50 港元"))
        assertEquals("JPY:128.5", PaymentRules.amountKey("128.50 日元"))
    }

    @Test fun recognizesHotspotCountsWithoutRelaxingSourceChecks() {
        val running = listOf("个人热点已开启", "已连接２台设备")
        assertEquals(HotspotEvidence(true, 2), HotspotNotificationParser.parse(true, false, running))
        assertNull(HotspotNotificationParser.parse(false, true, running))
        assertEquals(HotspotEvidence(false), HotspotNotificationParser.parse(true, true, listOf("個人熱點已自動關閉")))
        assertEquals(HotspotEvidence(true, 0), HotspotNotificationParser.parse(true, false, listOf("行動熱點", "無裝置連線")))
    }

    @Test fun recognizesChineseRecordingAndMediaActions() {
        assertTrue(isExplicitRecordingStatus("錄音已暫停"))
        assertTrue(isSpecificRecordingAction("结束录音"))
        assertFalse(isStopRecordingAction("暫停錄音"))
        val recording = classifyRecording("com.android.soundrecorder", "录音中", "", true, false, hasElapsedTime = true)
        assertEquals(RecordingKind.VOICE, recording.kind)
        val finished = classifyRecording("com.android.soundrecorder", "录音已保存", "", true, false)
        assertTrue(finished.finished)
        assertEquals(false, spotifySavedState("other", "加入喜愛的歌曲"))
        assertEquals(true, spotifySavedState("other", "取消收藏"))
    }

    @Test fun recognizesChineseTransferDirectionAndEstimatedTime() {
        val transfer = TransferDetailsParser.parse("下载速度：２．５ ＭＢ／秒，剩余１分３０秒")!!
        assertEquals(TransferDirection.DOWN, transfer.direction)
        assertEquals(2_500_000.0, transfer.bytesPerSecond!!, 0.0)
        assertEquals(90L, transfer.etaSeconds)
        assertEquals(TransferDirection.UP, TransferDetailsParser.parse("上傳速度：１．２５ MB/s")!!.direction)
        assertNull(TransferDetailsParser.parse("剩余 20 MB"))
    }

    @Test fun selectsChineseUpdateNotesWhenAvailable() {
        val notes = "## 简体中文\n- 中文更新\n## English\n- English update\n## Русский\n- Обновление"
        assertEquals(listOf("- 中文更新"), localNotes(notes))
        assertTrue(localNotes("## English\n- English update").isEmpty())
        assertEquals(listOf("### 新版本", "- 修复问题"), localNotes("### 新版本\n- 修复问题"))
    }

    @Test fun unsupportedLabelsDoNotTriggerActions() {
        assertNull(ClockWords.action("Пауза"))
        assertNull(ClockWords.kind("Секундомер"))
        assertFalse(isPauseRecordingAction("Приостановить запись"))
        assertNull(spotifySavedState("", "Сохранить"))
        assertFalse(PayScreenParser.paid("Оплата прошла"))
        assertNull(TransferDetailsParser.parse("Отправка: 2,5 МБ/с"))
    }

    @Test fun englishInputKeepsChineseDisplayUnits() {
        assertEquals("120米", LiveParser.findDistance(listOf("Turn left in 120 m")))
        assertEquals("预计 14:20 到达 · 5分钟", LiveParser.findEta(listOf("14:20 · 5 min")))
        assertEquals(ClockAction.PAUSE, ClockWords.action("Pause"))
        assertEquals(ClockAction.START, ClockWords.action("Resume"))
    }
}
