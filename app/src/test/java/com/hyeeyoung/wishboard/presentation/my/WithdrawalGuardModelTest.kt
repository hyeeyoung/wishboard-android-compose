package com.hyeeyoung.wishboard.presentation.my

import com.hyeeyoung.wishboard.domain.model.user.BillingPeriod
import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WithdrawalGuardModelTest {
    private fun membership(
        plan: String = "PLUS",
        freeTrialStatus: FreeTrialStatus = FreeTrialStatus.USED,
        isAutoRenew: Boolean = true,
        store: String? = "GOOGLE",
        period: BillingPeriod? = BillingPeriod.MONTHLY,
        nextPaymentAt: String? = "2027-01-12 14:32:00",
        nextPaymentPrice: Double? = 1900.0,
    ) = Membership(
        plan = plan,
        expiresAt = "2027-01-12 14:32:00",
        isFreeTrial = freeTrialStatus == FreeTrialStatus.IN_PROGRESS,
        store = store,
        appAccountToken = "token",
        freeTrialStatus = freeTrialStatus,
        period = period,
        isAutoRenew = isAutoRenew,
        nextPaymentAt = nextPaymentAt,
        nextPaymentPrice = nextPaymentPrice,
    )

    @Test
    fun `구독이 없으면 안내하지 않는다`() {
        assertNull(withdrawalGuardOf(null))
        assertNull(withdrawalGuardOf(membership(plan = Membership.PLAN_FREE)))
    }

    @Test
    fun `자동 갱신 중이면 먼저 해지하라고 안내한다`() {
        val guard = withdrawalGuardOf(membership())!!

        assertEquals(WithdrawalGuardType.AUTO_RENEWING, guard.type)
        assertEquals("구독 해지하러 가기", guard.primaryLabel)
        assertEquals(
            "탈퇴해도 Google Play 구독은 자동으로 해지되지 않아요. 해지하지 않으면 탈퇴 후에도 매월 결제가 계속돼요.",
            guard.description,
        )
        assertEquals(
            listOf(WithdrawalGuardRow("다음 결제일", "2027.01.12"), WithdrawalGuardRow("결제 금액", "월 1,900원")),
            guard.rows,
        )
    }

    @Test
    fun `연간 구독과 App Store 결제는 문구가 바뀐다`() {
        val guard = withdrawalGuardOf(
            membership(store = "APPLE", period = BillingPeriod.YEARLY, nextPaymentPrice = 19000.0),
        )!!

        assertEquals(
            "탈퇴해도 App Store 구독은 자동으로 해지되지 않아요. 해지하지 않으면 탈퇴 후에도 매년 결제가 계속돼요.",
            guard.description,
        )
        assertEquals(WithdrawalGuardRow("결제 금액", "연 19,000원"), guard.rows.last())
    }

    @Test
    fun `다음 결제 정보가 없으면 만료일을 쓰고 금액은 뺀다`() {
        val guard = withdrawalGuardOf(membership(nextPaymentAt = null, nextPaymentPrice = null))!!

        assertEquals(listOf(WithdrawalGuardRow("다음 결제일", "2027.01.12")), guard.rows)
    }

    @Test
    fun `무료 체험 중이면 자동 갱신 여부와 상관없이 체험 안내를 띄운다`() {
        listOf(true, false).forEach { isAutoRenew ->
            val guard = withdrawalGuardOf(
                membership(freeTrialStatus = FreeTrialStatus.IN_PROGRESS, isAutoRenew = isAutoRenew),
            )!!

            assertEquals(WithdrawalGuardType.FREE_TRIAL, guard.type)
            assertEquals("계속 이용하기", guard.primaryLabel)
            assertEquals(listOf(WithdrawalGuardRow("Plus 이용 가능", "2027.01.11까지")), guard.rows)
        }
    }

    @Test
    fun `해지했고 기간이 남았으면 남은 혜택이 사라진다고 안내한다`() {
        val guard = withdrawalGuardOf(membership(isAutoRenew = false))!!

        assertEquals(WithdrawalGuardType.CANCELED, guard.type)
        assertEquals("남은 Plus 기간이 함께 사라져요", guard.title)
        assertEquals(listOf(WithdrawalGuardRow("Plus 이용 가능", "2027.01.11까지")), guard.rows)
    }
}
