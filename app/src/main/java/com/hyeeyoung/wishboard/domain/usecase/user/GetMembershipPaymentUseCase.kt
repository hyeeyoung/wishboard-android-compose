package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 결제 내역 한 건의 상세(이용 기간, 주문 번호, 다음 결제)를 조회한다. */
class GetMembershipPaymentUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(id: Long) = repository.fetchMembershipPayment(id)
}
