package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 구매 직후와 구매 복원 때 호출한다. 서버가 Play에 구매를 확인(acknowledge 포함)한 뒤 현재 구독 상태를 돌려준다. */
class VerifyMembershipUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(purchaseToken: String, productId: String) =
        repository.verifyMembership(purchaseToken = purchaseToken, productId = productId)
}
