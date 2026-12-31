package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 캐시한 유저 정보가 없거나 유효 시간이 지났을 때만 서버에서 다시 조회한다. */
class RefreshUserInfoIfStaleUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.refreshUserInfoIfStale()
}
