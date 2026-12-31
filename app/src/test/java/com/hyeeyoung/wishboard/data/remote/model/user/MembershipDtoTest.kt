package com.hyeeyoung.wishboard.data.remote.model.user

import com.hyeeyoung.wishboard.domain.model.user.FreeTrialStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MembershipDtoTest {
    @Test
    fun `무료 체험 상태를 그대로 옮긴다`() {
        val membership = MembershipDto(plan = "FREE", freeTrialStatus = "USED").toDomain()

        assertEquals(FreeTrialStatus.USED, membership.freeTrialStatus)
        assertTrue(membership.hasFreeTrialHistory)
    }

    @Test
    fun `체험을 쓴 적 없으면 이력이 없다`() =
        assertFalse(MembershipDto(plan = "FREE", freeTrialStatus = "NOT_USED").toDomain().hasFreeTrialHistory)

    @Test
    fun `상태가 없거나 모르는 값이면 체험 중 여부로 판단한다`() {
        assertEquals(
            FreeTrialStatus.IN_PROGRESS,
            MembershipDto(plan = "PLUS", freeTrial = true).toDomain().freeTrialStatus,
        )
        assertEquals(FreeTrialStatus.NOT_USED, MembershipDto(plan = "FREE").toDomain().freeTrialStatus)
        assertEquals(
            FreeTrialStatus.NOT_USED,
            MembershipDto(plan = "FREE", freeTrialStatus = "SOMETHING_NEW").toDomain().freeTrialStatus,
        )
    }
}
