package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.model.user.UserAccount
import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 프로필과 구독 상태를 한 번의 조회로 함께 받는다. */
class GetUserAccountUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(): Result<UserAccount> = repository.fetchUserAccount()
}
