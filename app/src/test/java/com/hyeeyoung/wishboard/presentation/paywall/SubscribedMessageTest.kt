package com.hyeeyoung.wishboard.presentation.paywall

import org.junit.Assert.assertEquals
import org.junit.Test

class SubscribedMessageTest {
    @Test
    fun `무료 체험으로 시작하면 체험 일수를 알린다`() {
        assertEquals("7일 무료 체험을 시작했어요! 🥳", subscribedMessageOf(freeTrialDays = 7))
    }

    @Test
    fun `바로 결제하면 구독 시작을 알린다`() {
        assertEquals("Plus 구독을 시작했어요! 🥳", subscribedMessageOf(freeTrialDays = null))
    }
}
