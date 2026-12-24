package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 서버가 알고 있는 현재 구독 상태. 결제에 넣을 appAccountToken 도 여기서 받는다. */
class GetMembershipUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke() = repository.fetchMembership()
}
