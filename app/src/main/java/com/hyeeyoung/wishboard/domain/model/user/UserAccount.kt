package com.hyeeyoung.wishboard.domain.model.user

/** 유저 정보 조회 한 번으로 함께 받는 프로필과 구독 상태. 서버가 구독 정보를 내려주지 않으면 [membership]은 null */
data class UserAccount(
    val userInfo: UserInfo,
    val membership: Membership?,
)
