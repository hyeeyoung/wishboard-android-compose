package com.hyeeyoung.wishboard.domain.usecase.user

import com.hyeeyoung.wishboard.domain.repository.UserRepository
import javax.inject.Inject

/** 마지막으로 조회한 유저 정보. 어디서든 유저 정보를 새로 조회하면 함께 갱신된다. */
class ObserveUserInfoUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    operator fun invoke() = repository.cachedUserInfo
}
