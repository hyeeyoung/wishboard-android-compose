package com.hyeeyoung.wishboard.presentation.paywall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaywallUiStateTest {
    @Test
    fun `연간 요금제의 월 환산 가격과 할인율을 계산한다`() {
        val state = PaywallUiState(
            yearly = PaywallPlanOption(PaywallPlan.YEARLY, price = 19_000, freeTrialDays = 7),
            monthly = PaywallPlanOption(PaywallPlan.MONTHLY, price = 1_900, freeTrialDays = 7),
        )

        assertEquals(1_584L, state.yearlyPricePerMonth)
        assertEquals(17, state.yearlyDiscountPercent)
    }

    @Test
    fun `연간 요금제가 더 싸지 않으면 할인율을 노출하지 않는다`() {
        val state = PaywallUiState(
            yearly = PaywallPlanOption(PaywallPlan.YEARLY, price = 24_000, freeTrialDays = null),
            monthly = PaywallPlanOption(PaywallPlan.MONTHLY, price = 2_000, freeTrialDays = null),
        )

        assertNull(state.yearlyDiscountPercent)
    }

    @Test
    fun `선택한 요금제의 옵션을 돌려준다`() {
        val state = PaywallUiState(selectedPlan = PaywallPlan.MONTHLY)

        assertEquals(PaywallPlan.MONTHLY, state.selectedOption.plan)
    }
}
