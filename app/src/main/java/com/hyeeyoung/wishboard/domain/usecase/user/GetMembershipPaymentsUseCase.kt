package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 본인의 구독 결제 내역 전체를 최신순으로 조회한다. */
class GetMembershipPaymentsUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke() = repository.fetchMembershipPayments()
}
