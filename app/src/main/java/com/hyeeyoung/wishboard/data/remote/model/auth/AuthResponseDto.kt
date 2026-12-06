package com.hyeeyoung.wishboard.data.remote.model.auth

import com.hyeeyoung.wishboard.domain.model.auth.Token
import kotlinx.serialization.Serializable

@Serializable
data class AuthResponseDto(
    /** 서버 유저 ID. 믹스패널 유저 식별에 쓴다. 내려오지 않으면 null */
    val userId: Long? = null,
    /** 임시 닉네임, 수정 이력이 있는 유저는 null로 내려옴 */
    val temporaryNickname: String? = null,
    val token: Token,
)
