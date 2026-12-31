package com.hyeeyoung.wishboard.presentation.my.model

import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import com.hyeeyoung.wishboard.domain.model.user.Membership
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlusMenuTest {
    private fun membership(plan: String, status: FreeTrialStatus) = Membership(
        plan = plan,
        expiresAt = null,
        isFreeTrial = status == FreeTrialStatus.IN_PROGRESS,
        store = null,
        appAccountToken = "",
        freeTrialStatus = status,
    )

    @Test
    fun `구독 전이고 서버와 스토어 모두 체험 대상이면 무료 체험 메뉴다`() = assertEquals(
        PlusMenu.FREE_TRIAL,
        plusMenuOf(isPaid = false, hasFreeTrialHistory = false, isFreeTrialOfferedByStore = true),
    )

    @Test
    fun `서버에 이력이 없어도 스토어가 체험 대상이 아니라고 하면 사용해 보기 메뉴다`() = assertEquals(
        PlusMenu.TRY_PLUS,
        plusMenuOf(isPaid = false, hasFreeTrialHistory = false, isFreeTrialOfferedByStore = false),
    )

    @Test
    fun `서버에 체험 이력이 있으면 스토어가 오퍼를 줘도 사용해 보기 메뉴다`() = assertEquals(
        PlusMenu.TRY_PLUS,
        plusMenuOf(isPaid = false, hasFreeTrialHistory = true, isFreeTrialOfferedByStore = true),
    )

    @Test
    fun `이용 중이면 무료 체험 중이든 결제 후든 혜택 메뉴다`() {
        assertEquals(
            PlusMenu.BENEFITS,
            plusMenuOf(isPaid = true, hasFreeTrialHistory = true, isFreeTrialOfferedByStore = false),
        )
        assertEquals(
            PlusMenu.BENEFITS,
            plusMenuOf(isPaid = true, hasFreeTrialHistory = false, isFreeTrialOfferedByStore = true),
        )
    }

    @Test
    fun `배지는 체험 중이면 체험 중, 결제 후 이용 중이면 Plus, 구독 전이면 없다`() {
        assertEquals(PlusBadge.FREE_TRIAL, plusBadgeOf(membership("PLUS", FreeTrialStatus.IN_PROGRESS)))
        assertEquals(PlusBadge.PLUS, plusBadgeOf(membership("PLUS", FreeTrialStatus.USED)))
        assertEquals(PlusBadge.PLUS, plusBadgeOf(membership("PLUS", FreeTrialStatus.NOT_USED)))
        assertNull(plusBadgeOf(membership(Membership.PLAN_FREE, FreeTrialStatus.USED)))
    }
}
