package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test

class PaymentDisplayRulesTest {
    @Test fun emptyExpandedTextKeepsThePaymentAmountFromNormalText() {
        for (big in listOf(null, "", "  ")) {
            val body = paymentNotificationBody(big, "购买 350 ₽")
            assertEquals("350 ₽", PayScreenParser.amount(body))
        }
        assertEquals("购买 500 BYN", paymentNotificationBody("购买 500 BYN", "Short"))
    }
    @Test fun fastNewSuccessIsNotAbsorbedAsInitialScreenContent() {
        val base = setOf("Hold near reader")
        val result = base + setOf("支付成功", "350 ₽")
        assertFalse(paymentBaselinePending(150, base, result))
        val fresh = result - base
        assertTrue(fresh.any(PayScreenParser::paid))
        assertEquals(listOf("350 ₽"), fresh.mapNotNull(PayScreenParser::amount))
    }
    @Test fun oldPaidHistoryAndOrdinaryLayoutUpdatesStillSettle() {
        val base = setOf("已付款", "100 ₽")
        assertTrue(paymentBaselinePending(150, base, base + "Hold near reader"))
        assertFalse(paymentBaselinePending(500, base, base))
    }
    @Test fun failureAndReadyTextNeverBecomeSuccess() {
        val base = setOf("Hold near reader")
        for (text in listOf("支付失败", "Payment unsuccessful", "余额 350 ₽")) {
            assertTrue(paymentBaselinePending(150, base, base + text))
            assertFalse(PayScreenParser.paid(text))
        }
    }
}
